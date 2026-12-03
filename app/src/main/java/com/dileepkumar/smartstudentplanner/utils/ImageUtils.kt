package com.dileepkumar.smartstudentplanner.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.util.Log
import android.util.LruCache
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object ImageUtils {

    private const val TAG = "ImageUtils"
    private const val MAX_IMAGE_DIMENSION = 720
    private const val JPEG_QUALITY = 85

    // In-memory cache for decoded profile photos (up to 1/8th of app memory)
    private val maxMemory = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSize = (maxMemory / 8).coerceAtLeast(1024)
    private val memoryCache = object : LruCache<String, Bitmap>(cacheSize) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    fun getCachedBitmap(key: String): Bitmap? {
        return memoryCache.get(key)
    }

    fun putBitmapInCache(key: String, bitmap: Bitmap) {
        memoryCache.put(key, bitmap)
    }

    fun evictBitmapFromCache(key: String) {
        memoryCache.remove(key)
    }

    fun clearBitmapCache() {
        memoryCache.evictAll()
    }

    /**
     * Asynchronously loads, downsamples, corrects orientation, and caches a bitmap on Dispatchers.IO.
     * Supports persistent file paths, file:// URIs, and content:// URIs with permission handling.
     * Prevents UI stutter and dropped frames.
     */
    suspend fun loadOptimizedBitmap(
        context: Context,
        imageSource: String?,
        targetWidth: Int = 256,
        targetHeight: Int = 256
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (imageSource.isNullOrBlank()) return@withContext null

        try {
            val cached = memoryCache.get(imageSource)
            if (cached != null && !cached.isRecycled) {
                return@withContext cached
            }

            var bitmap: Bitmap? = null

            if (imageSource.startsWith("content://")) {
                val uri = Uri.parse(imageSource)
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {}

                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }

                val w = boundsOptions.outWidth
                val h = boundsOptions.outHeight
                if (w > 0 && h > 0) {
                    var inSampleSize = 1
                    var halfW = w / 2
                    var halfH = h / 2
                    while ((halfW / inSampleSize) >= targetWidth && (halfH / inSampleSize) >= targetHeight) {
                        inSampleSize *= 2
                    }

                    val decodeOptions = BitmapFactory.Options().apply {
                        this.inSampleSize = inSampleSize
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }

                    val sampled = context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOptions)
                    }

                    if (sampled != null) {
                        val oriented = context.contentResolver.openInputStream(uri)?.use { stream ->
                            fixExifOrientationFromStream(stream, sampled)
                        } ?: sampled
                        bitmap = oriented
                    }
                }
            } else {
                val filePath = if (imageSource.startsWith("file://")) {
                    Uri.parse(imageSource).path ?: imageSource.removePrefix("file://")
                } else {
                    imageSource
                }

                var file = File(filePath)
                if (!file.exists()) {
                    val relativeFile = File(context.filesDir, filePath)
                    if (relativeFile.exists()) {
                        file = relativeFile
                    }
                }

                if (file.exists()) {
                    val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, boundsOptions)
                    val w = boundsOptions.outWidth
                    val h = boundsOptions.outHeight
                    if (w > 0 && h > 0) {
                        var inSampleSize = 1
                        var halfW = w / 2
                        var halfH = h / 2
                        while ((halfW / inSampleSize) >= targetWidth && (halfH / inSampleSize) >= targetHeight) {
                            inSampleSize *= 2
                        }

                        val decodeOptions = BitmapFactory.Options().apply {
                            this.inSampleSize = inSampleSize
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }

                        val sampled = BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
                        if (sampled != null) {
                            bitmap = fixExifOrientationFromFile(file.absolutePath, sampled)
                        }
                    }
                }
            }

            if (bitmap != null) {
                memoryCache.put(imageSource, bitmap)
            }
            bitmap
        } catch (e: Exception) {
            Log.e(TAG, "Error loading optimized bitmap: $imageSource", e)
            null
        }
    }

    /**
     * Legacy signature fallback for callers passing raw file path.
     */
    suspend fun loadOptimizedBitmap(
        filePath: String,
        targetWidth: Int = 256,
        targetHeight: Int = 256
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cached = memoryCache.get(filePath)
        if (cached != null && !cached.isRecycled) {
            return@withContext cached
        }

        val file = File(filePath)
        if (!file.exists()) return@withContext null

        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(filePath, boundsOptions)

        var sampleSize = 1
        if (boundsOptions.outHeight > targetHeight || boundsOptions.outWidth > targetWidth) {
            val halfHeight = boundsOptions.outHeight / 2
            val halfWidth = boundsOptions.outWidth / 2
            while ((halfHeight / sampleSize) >= targetHeight && (halfWidth / sampleSize) >= targetWidth) {
                sampleSize *= 2
            }
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }

        val bitmap = BitmapFactory.decodeFile(filePath, decodeOptions) ?: return@withContext null
        val oriented = fixExifOrientationFromFile(filePath, bitmap)
        memoryCache.put(filePath, oriented)
        oriented
    }

    /**
     * Efficiently reads, scales, corrects orientation, and compresses an image
     * into private internal storage: filesDir/profile_photos/profile_{studentId}.jpg.
     * Works with Android Photo Picker, camera captures, and gallery URIs.
     * Returns the absolute path of the saved file or null if failed.
     */
    fun saveProfilePhoto(context: Context, studentId: String, sourceUri: Uri): String? {
        val safeStudentId = studentId.trim().ifBlank { "active_student" }
        val tempFile = File(context.cacheDir, "temp_avatar_${System.currentTimeMillis()}.tmp")

        return try {
            val resolver = context.contentResolver

            // 1. Copy source stream ONCE to a temporary local cache file.
            // This prevents non-seekable stream issues from Photo Picker content URIs.
            val inputStream: InputStream? = try {
                resolver.openInputStream(sourceUri)
            } catch (e: SecurityException) {
                Log.e(TAG, "SecurityException opening stream for URI: $sourceUri", e)
                return null
            }

            if (inputStream == null) {
                Log.e(TAG, "ContentResolver returned null InputStream for URI: $sourceUri")
                return null
            }

            inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }

            if (!tempFile.exists() || tempFile.length() == 0L) {
                Log.e(TAG, "Temp image file is empty or does not exist")
                return null
            }

            // 2. Decode image bounds from the local file
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(tempFile.absolutePath, boundsOptions)

            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) {
                Log.e(TAG, "Invalid image bounds: ${srcWidth}x${srcHeight}")
                return null
            }

            // 3. Compute inSampleSize to prevent OutOfMemoryError
            var inSampleSize = 1
            var maxDim = maxOf(srcWidth, srcHeight)
            while (maxDim / 2 >= MAX_IMAGE_DIMENSION) {
                inSampleSize *= 2
                maxDim /= 2
            }

            // 4. Decode sampled bitmap from file
            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val sampledBitmap = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOptions)
            if (sampledBitmap == null) {
                Log.e(TAG, "BitmapFactory failed to decode sampled bitmap from: ${tempFile.absolutePath}")
                return null
            }

            // 5. Correct EXIF orientation using the local file
            val orientedBitmap = fixExifOrientationFromFile(tempFile.absolutePath, sampledBitmap)

            // 6. Scale & crop to square avatar
            val finalBitmap = scaleSquareBitmap(orientedBitmap, MAX_IMAGE_DIMENSION)

            // 7. Save to private internal storage
            val photosDir = File(context.filesDir, "profile_photos").apply {
                if (!exists()) mkdirs()
            }
            val destinationFile = File(photosDir, "profile_${safeStudentId}.jpg")
            FileOutputStream(destinationFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                out.flush()
            }

            // Recycle intermediate bitmaps if new instances were created
            if (finalBitmap != orientedBitmap && !orientedBitmap.isRecycled) {
                orientedBitmap.recycle()
            }
            if (orientedBitmap != sampledBitmap && !sampledBitmap.isRecycled) {
                sampledBitmap.recycle()
            }

            destinationFile.absolutePath.let { evictBitmapFromCache(it) }
            Log.d(TAG, "Profile photo saved successfully at: ${destinationFile.absolutePath}")
            destinationFile.absolutePath
        } catch (oom: OutOfMemoryError) {
            Log.e(TAG, "OutOfMemoryError while processing profile photo", oom)
            null
        } catch (e: Exception) {
            Log.e(TAG, "Exception while saving profile photo", e)
            null
        } finally {
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private fun fixExifOrientationFromFile(filePath: String, bitmap: Bitmap): Bitmap {
        return try {
            val exif = ExifInterface(filePath)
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
                else -> return bitmap
            }

            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap && !bitmap.isRecycled) {
                bitmap.recycle()
            }
            rotated
        } catch (e: Exception) {
            Log.w(TAG, "Could not extract or apply EXIF orientation", e)
            bitmap
        }
    }

    private fun fixExifOrientationFromStream(inputStream: InputStream, bitmap: Bitmap): Bitmap {
        return try {
            val exif = ExifInterface(inputStream)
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
                else -> return bitmap
            }

            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap && !bitmap.isRecycled) {
                bitmap.recycle()
            }
            rotated
        } catch (e: Exception) {
            Log.w(TAG, "Could not extract or apply EXIF orientation from stream", e)
            bitmap
        }
    }

    private fun scaleSquareBitmap(bitmap: Bitmap, targetDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        val cropSize = minOf(width, height)
        val xOffset = (width - cropSize) / 2
        val yOffset = (height - cropSize) / 2

        val cropped = Bitmap.createBitmap(bitmap, xOffset, yOffset, cropSize, cropSize)
        val scaled = if (cropSize != targetDimension) {
            Bitmap.createScaledBitmap(cropped, targetDimension, targetDimension, true)
        } else {
            cropped
        }

        if (scaled != cropped && !cropped.isRecycled) {
            cropped.recycle()
        }
        return scaled
    }

    fun deleteProfilePhoto(photoPath: String?): Boolean {
        if (photoPath.isNullOrBlank()) return false
        photoPath.let { evictBitmapFromCache(it) }
        return try {
            val file = File(photoPath)
            if (file.exists()) file.delete() else false
        } catch (e: Exception) {
            Log.w(TAG, "Error deleting profile photo at: $photoPath", e)
            false
        }
    }

    fun createTempCameraUri(context: Context): Pair<Uri, File>? {
        return try {
            val cameraDir = File(context.cacheDir, "camera").apply {
                if (!exists()) mkdirs()
            }
            val tempFile = File.createTempFile("camera_avatar_", ".jpg", cameraDir)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile
            )
            Pair(uri, tempFile)
        } catch (e: Exception) {
            Log.e(TAG, "Error creating camera temp URI", e)
            null
        }
    }
}
