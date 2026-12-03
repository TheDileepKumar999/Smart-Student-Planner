package com.dileepkumar.smartstudentplanner.ui.profile.editphoto

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.databinding.ActivityEditPhotoBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class EditPhotoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditPhotoBinding
    private var studentId: String = "active_student"
    private var sourceUri: Uri? = null
    private var sourcePath: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditPhotoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Handle edge-to-edge window insets on top bar and bottom controls
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootEditPhoto) { _, windowInsets ->
            val statusBarInsets = windowInsets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val navBarInsets = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())

            binding.topBar.updatePadding(top = statusBarInsets.top)
            binding.layoutBottomControls.updatePadding(bottom = navBarInsets.bottom)
            windowInsets
        }

        studentId = intent.getStringExtra(EXTRA_STUDENT_ID)?.trim()?.ifBlank { "active_student" } ?: "active_student"
        sourceUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_IMAGE_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_IMAGE_URI)
        }
        sourcePath = intent.getStringExtra(EXTRA_IMAGE_PATH)

        setupListeners()
        loadImage()
    }

    private fun setupListeners() {
        binding.btnCancel.setOnClickListener {
            setResult(Activity.RESULT_CANCELED)
            finish()
        }

        binding.btnReset.setOnClickListener {
            binding.cropImageView.reset()
            binding.chipCircle.isChecked = true
        }

        binding.btnZoomIn.setOnClickListener {
            binding.cropImageView.zoomIn()
        }

        binding.btnZoomOut.setOnClickListener {
            binding.cropImageView.zoomOut()
        }

        binding.btnRotateLeft.setOnClickListener {
            binding.cropImageView.rotateLeft()
        }

        binding.btnRotateRight.setOnClickListener {
            binding.cropImageView.rotateRight()
        }

        binding.chipGroupShape.setOnCheckedStateChangeListener { _, checkedIds ->
            when {
                checkedIds.contains(R.id.chipCircle) -> binding.cropImageView.setCropShape(CropShape.CIRCLE)
                checkedIds.contains(R.id.chipRounded) -> binding.cropImageView.setCropShape(CropShape.ROUNDED_SQUARE)
                checkedIds.contains(R.id.chipSquare) -> binding.cropImageView.setCropShape(CropShape.SQUARE)
            }
        }

        binding.btnSave.setOnClickListener {
            saveCroppedPhoto()
        }
    }

    private fun loadImage() {
        val uri = sourceUri
        val path = sourcePath

        if (uri == null && path.isNullOrBlank()) {
            Toast.makeText(this, "No image provided for editing", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.cropImageView.visibility = View.INVISIBLE

        lifecycleScope.launch(Dispatchers.IO) {
            val bitmap = decodeSourceBitmap(this@EditPhotoActivity, uri, path)
            withContext(Dispatchers.Main) {
                binding.progressBar.visibility = View.GONE
                if (bitmap != null) {
                    binding.cropImageView.visibility = View.VISIBLE
                    binding.cropImageView.setImageBitmap(bitmap)
                } else {
                    Toast.makeText(this@EditPhotoActivity, "Failed to load image for editing", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    private fun saveCroppedPhoto() {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnSave.isEnabled = false
        binding.btnReset.isEnabled = false

        val croppedBitmap = binding.cropImageView.getCroppedBitmap(TARGET_AVATAR_DIMENSION)
        if (croppedBitmap == null) {
            binding.progressBar.visibility = View.GONE
            binding.btnSave.isEnabled = true
            binding.btnReset.isEnabled = true
            Toast.makeText(this, "Failed to crop image. Please try again.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val savedPath = try {
                val photosDir = File(filesDir, "profile_photos").apply {
                    if (!exists()) mkdirs()
                }
                val outputFile = File(photosDir, "profile_${studentId}.png")
                FileOutputStream(outputFile).use { out ->
                    croppedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    out.flush()
                }
                croppedBitmap.recycle()
                com.dileepkumar.smartstudentplanner.utils.ImageUtils.evictBitmapFromCache(outputFile.absolutePath)
                outputFile.absolutePath
            } catch (e: Exception) {
                Log.e(TAG, "Error saving cropped photo", e)
                null
            }

            withContext(Dispatchers.Main) {
                binding.progressBar.visibility = View.GONE
                if (savedPath != null) {
                    val resultIntent = Intent().apply {
                        putExtra(EXTRA_SAVED_PATH, savedPath)
                    }
                    setResult(Activity.RESULT_OK, resultIntent)
                    finish()
                } else {
                    binding.btnSave.isEnabled = true
                    binding.btnReset.isEnabled = true
                    Toast.makeText(this@EditPhotoActivity, "Failed to save photo", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    companion object {
        private const val TAG = "EditPhotoActivity"
        private const val TARGET_AVATAR_DIMENSION = 720
        const val EXTRA_IMAGE_URI = "extra_image_uri"
        const val EXTRA_IMAGE_PATH = "extra_image_path"
        const val EXTRA_STUDENT_ID = "extra_student_id"
        const val EXTRA_SAVED_PATH = "extra_saved_path"

        fun newIntent(context: Context, studentId: String, imageUri: Uri): Intent {
            return Intent(context, EditPhotoActivity::class.java).apply {
                putExtra(EXTRA_STUDENT_ID, studentId)
                putExtra(EXTRA_IMAGE_URI, imageUri)
            }
        }

        fun newIntent(context: Context, studentId: String, imagePath: String): Intent {
            return Intent(context, EditPhotoActivity::class.java).apply {
                putExtra(EXTRA_STUDENT_ID, studentId)
                putExtra(EXTRA_IMAGE_PATH, imagePath)
            }
        }

        /**
         * Safely decodes an image from URI or File Path, avoiding OOM on high-res camera photos
         * and correctly applying EXIF orientation.
         */
        private fun decodeSourceBitmap(context: Context, uri: Uri?, filePath: String?): Bitmap? {
            val tempFile = File(context.cacheDir, "edit_temp_${System.currentTimeMillis()}.tmp")

            return try {
                // If URI is given, copy once to temp file to ensure seekable stream
                if (uri != null) {
                    val stream: InputStream? = try {
                        context.contentResolver.openInputStream(uri)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to open stream for URI: $uri", e)
                        null
                    }
                    if (stream == null) return null

                    stream.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            input.copyTo(output)
                            output.flush()
                        }
                    }
                } else if (!filePath.isNullOrBlank()) {
                    val src = File(filePath)
                    if (!src.exists()) return null
                    src.copyTo(tempFile, overwrite = true)
                } else {
                    return null
                }

                if (!tempFile.exists() || tempFile.length() == 0L) return null

                // Decode bounds
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(tempFile.absolutePath, boundsOptions)
                val srcWidth = boundsOptions.outWidth
                val srcHeight = boundsOptions.outHeight
                if (srcWidth <= 0 || srcHeight <= 0) return null

                // Downsample to max ~1440px for editor canvas to keep memory smooth
                var inSampleSize = 1
                var maxDim = maxOf(srcWidth, srcHeight)
                while (maxDim / 2 >= 1440) {
                    inSampleSize *= 2
                    maxDim /= 2
                }

                val decodeOptions = BitmapFactory.Options().apply {
                    this.inSampleSize = inSampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val sampled = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOptions) ?: return null

                // Read EXIF from file
                val exif = ExifInterface(tempFile.absolutePath)
                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )

                val matrix = Matrix()
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1.0f, 1.0f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1.0f, -1.0f)
                    else -> return sampled
                }

                val oriented = Bitmap.createBitmap(sampled, 0, 0, sampled.width, sampled.height, matrix, true)
                if (oriented != sampled && !sampled.isRecycled) {
                    sampled.recycle()
                }
                oriented
            } catch (oom: OutOfMemoryError) {
                Log.e(TAG, "OutOfMemoryError while loading source photo for editor", oom)
                null
            } catch (e: Exception) {
                Log.e(TAG, "Error decoding image for editor", e)
                null
            } finally {
                if (tempFile.exists()) {
                    tempFile.delete()
                }
            }
        }
    }
}
