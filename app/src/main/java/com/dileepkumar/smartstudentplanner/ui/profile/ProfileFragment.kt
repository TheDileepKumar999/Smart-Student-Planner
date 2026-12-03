package com.dileepkumar.smartstudentplanner.ui.profile

import android.app.Activity
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.databinding.DialogPreviewPhotoBinding
import com.dileepkumar.smartstudentplanner.databinding.FragmentProfileBinding
import com.dileepkumar.smartstudentplanner.ui.auth.WelcomeActivity
import com.dileepkumar.smartstudentplanner.ui.profile.editphoto.EditPhotoActivity
import com.dileepkumar.smartstudentplanner.utils.ImageUtils
import com.dileepkumar.smartstudentplanner.viewmodel.ProfileViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels {
        ViewModelFactory(requireActivity().application as StudenfyApplication)
    }

    private var currentStudentId: String = ""
    private var currentPhotoPath: String? = null
    private var pendingCameraUri: Uri? = null

    // Dedicated Photo Crop & Edit activity launcher
    private val editPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val savedPath = result.data?.getStringExtra(EditPhotoActivity.EXTRA_SAVED_PATH)
            if (!savedPath.isNullOrBlank()) {
                currentPhotoPath = savedPath
                loadProfilePhoto(savedPath)
                viewModel.updateProfilePhoto(savedPath) {
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.photo_updated_success),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Android Photo Picker launcher -> opens dedicated Photo Editor screen
    private val pickVisualMediaLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            openPhotoEditor(uri)
        }
    }

    // Camera capture launcher -> opens dedicated Photo Editor screen
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            openPhotoEditor(pendingCameraUri!!)
        }
    }

    // Camera permission launcher
    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCamera()
        } else {
            Toast.makeText(requireContext(), "Camera permission is required to capture a photo", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.studentProfile.observe(viewLifecycleOwner) { student ->
            if (student != null) {
                currentStudentId = student.id
                currentPhotoPath = student.profilePhotoPath

                binding.tvProfileName.text = student.name
                binding.tvProfileEmail.text = student.email
                binding.etFullName.setText(student.name)
                binding.etCollege.setText(student.collegeName.orEmpty())
                binding.etSemester.setText(student.semester.orEmpty())
                binding.etTargetAttendance.setText(student.targetAttendance.toString())

                if (student.isGuest) {
                    binding.chipAccountType.text = "Offline Guest Account"
                } else {
                    binding.chipAccountType.text = "Student Account (Local & Private)"
                }

                loadProfilePhoto(student.profilePhotoPath)
            }
        }

        // Photo action triggers
        binding.layoutAvatarContainer.setOnClickListener { showPhotoOptionsDialog() }
        binding.ivAvatar.setOnClickListener { showPhotoOptionsDialog() }
        binding.btnChangePhotoBadge.setOnClickListener { showPhotoOptionsDialog() }
        binding.btnChangePhoto.setOnClickListener { showPhotoOptionsDialog() }

        // My Study Routine navigation
        binding.cardStudyRoutine.setOnClickListener {
            findNavController().navigate(R.id.navigation_study_routine)
        }

        // App Settings navigation
        binding.cardSettings.setOnClickListener {
            findNavController().navigate(R.id.navigation_settings)
        }

        binding.btnSaveProfile.setOnClickListener {
            val name = binding.etFullName.text.toString().trim()
            val college = binding.etCollege.text.toString().trim()
            val semester = binding.etSemester.text.toString().trim()
            val target = binding.etTargetAttendance.text.toString().toIntOrNull() ?: 75

            viewModel.updateProfile(name, college, semester, target) {
                Toast.makeText(requireContext(), "Profile updated!", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Log Out") { _, _ ->
                    viewModel.logout {
                        val intent = Intent(requireContext(), WelcomeActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        startActivity(intent)
                        requireActivity().finish()
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun loadProfilePhoto(path: String?) {
        if (!path.isNullOrBlank()) {
            val cached = ImageUtils.getCachedBitmap(path)
            if (cached != null && !cached.isRecycled) {
                binding.ivAvatar.setProfileBitmap(cached)
                binding.btnChangePhoto.text = "Change Photo"
                return
            }

            lifecycleScope.launch {
                val bitmap = ImageUtils.loadOptimizedBitmap(
                    context = requireContext(),
                    imageSource = path,
                    targetWidth = 256,
                    targetHeight = 256
                )
                if (_binding != null) {
                    if (bitmap != null && !bitmap.isRecycled) {
                        binding.ivAvatar.setProfileBitmap(bitmap)
                        binding.btnChangePhoto.text = "Change Photo"
                    } else {
                        applyDefaultAvatar()
                    }
                }
            }
            return
        }
        applyDefaultAvatar()
    }

    private fun applyDefaultAvatar() {
        binding.ivAvatar.setPlaceholderAvatar()
        binding.btnChangePhoto.text = "Add Profile Photo"
    }

    private fun showPhotoOptionsDialog() {
        val hasPhoto = !currentPhotoPath.isNullOrBlank() && (
            currentPhotoPath!!.startsWith("content://") ||
            File(currentPhotoPath!!).exists() ||
            File(requireContext().filesDir, currentPhotoPath!!).exists()
        )

        val options = if (hasPhoto) {
            arrayOf("📸 Take Photo", "🖼️ Choose from Gallery", "✂️ Crop & Edit Current Photo", "👁️ Preview Photo", "🗑️ Remove Photo")
        } else {
            arrayOf("📸 Take Photo", "🖼️ Choose from Gallery")
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (hasPhoto) "Edit Profile Photo" else "Add Profile Photo")
            .setItems(options) { _, which ->
                when (options[which]) {
                    "📸 Take Photo" -> checkCameraPermissionAndLaunch()
                    "🖼️ Choose from Gallery" -> launchGalleryPicker()
                    "✂️ Crop & Edit Current Photo" -> openPhotoEditorForCurrentPhoto()
                    "👁️ Preview Photo" -> showPreviewDialog()
                    "🗑️ Remove Photo" -> confirmRemovePhoto()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openPhotoEditor(sourceUri: Uri) {
        val studentId = if (currentStudentId.isNotBlank()) {
            currentStudentId
        } else {
            viewModel.studentProfile.value?.id ?: "active_student"
        }
        val intent = EditPhotoActivity.newIntent(requireContext(), studentId, sourceUri)
        editPhotoLauncher.launch(intent)
    }

    private fun openPhotoEditorForCurrentPhoto() {
        val path = currentPhotoPath ?: return
        val studentId = if (currentStudentId.isNotBlank()) {
            currentStudentId
        } else {
            viewModel.studentProfile.value?.id ?: "active_student"
        }
        val intent = EditPhotoActivity.newIntent(requireContext(), studentId, path)
        editPhotoLauncher.launch(intent)
    }

    private fun checkCameraPermissionAndLaunch() {
        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            launchCamera()
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        val pair = ImageUtils.createTempCameraUri(requireContext())
        if (pair != null) {
            pendingCameraUri = pair.first
            takePictureLauncher.launch(pair.first)
        } else {
            Toast.makeText(requireContext(), "Unable to initialize camera storage", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchGalleryPicker() {
        pickVisualMediaLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    private fun processAndSavePhoto(sourceUri: Uri) {
        val context = requireContext().applicationContext
        val studentId = if (currentStudentId.isNotBlank()) {
            currentStudentId
        } else {
            viewModel.studentProfile.value?.id ?: "active_student"
        }

        binding.progressAvatar.visibility = View.VISIBLE
        binding.ivAvatar.alpha = 0.5f
        binding.btnChangePhoto.isEnabled = false
        binding.btnChangePhotoBadge.isEnabled = false

        lifecycleScope.launch(Dispatchers.IO) {
            val savedPath = try {
                ImageUtils.saveProfilePhoto(context, studentId, sourceUri)
            } catch (e: Exception) {
                android.util.Log.e("ProfileFragment", "Error processing photo", e)
                null
            }

            withContext(Dispatchers.Main) {
                if (_binding != null) {
                    binding.progressAvatar.visibility = View.GONE
                    binding.ivAvatar.alpha = 1.0f
                    binding.btnChangePhoto.isEnabled = true
                    binding.btnChangePhotoBadge.isEnabled = true
                }

                if (savedPath != null) {
                    currentPhotoPath = savedPath
                    loadProfilePhoto(savedPath)
                    viewModel.updateProfilePhoto(savedPath) {
                        Toast.makeText(requireContext(), "Profile photo updated successfully!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    android.util.Log.e("ProfileFragment", "ImageUtils.saveProfilePhoto failed for: $sourceUri")
                    Toast.makeText(requireContext(), "Failed to process image. Please try again.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showPreviewDialog() {
        val path = currentPhotoPath ?: return
        lifecycleScope.launch {
            val bitmap = ImageUtils.loadOptimizedBitmap(requireContext(), path, 1024, 1024) ?: return@launch
            if (_binding == null) return@launch

            val dialogBinding = DialogPreviewPhotoBinding.inflate(layoutInflater)
            dialogBinding.ivFullPreview.setImageBitmap(bitmap)

            val dialog = MaterialAlertDialogBuilder(requireContext())
                .setView(dialogBinding.root)
                .create()

            dialogBinding.btnClosePreview.setOnClickListener {
                dialog.dismiss()
            }

            dialogBinding.btnEditFromPreview.setOnClickListener {
                dialog.dismiss()
                openPhotoEditorForCurrentPhoto()
            }

            dialogBinding.btnRemoveFromPreview.setOnClickListener {
                dialog.dismiss()
                confirmRemovePhoto()
            }

            dialog.show()
        }
    }

    private fun confirmRemovePhoto() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Remove Profile Photo")
            .setMessage("Are you sure you want to remove your profile photo?")
            .setPositiveButton("Remove") { _, _ ->
                viewModel.removeProfilePhoto {
                    Toast.makeText(requireContext(), "Profile photo removed", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
