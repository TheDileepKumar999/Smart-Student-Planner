package com.dileepkumar.smartstudentplanner.ui.dashboard

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.data.entities.StudyMaterialEntity
import com.dileepkumar.smartstudentplanner.databinding.DialogAddEditStudyMaterialBinding
import com.dileepkumar.smartstudentplanner.databinding.FragmentDashboardBinding
import com.dileepkumar.smartstudentplanner.ui.studymaterials.DocxViewerActivity
import com.dileepkumar.smartstudentplanner.ui.studymaterials.PdfReaderActivity
import com.dileepkumar.smartstudentplanner.ui.studymaterials.StudyMaterialAdapter
import com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import com.dileepkumar.smartstudentplanner.utils.ImageUtils
import com.dileepkumar.smartstudentplanner.viewmodel.DashboardViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory
import java.util.Locale
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DashboardViewModel by viewModels {
        ViewModelFactory(requireActivity().application as StudenfyApplication)
    }

    private lateinit var classesAdapter: TodayClassesAdapter
    private lateinit var materialsAdapter: StudyMaterialAdapter

    private var lastRenderedCategories: List<String>? = null
    private var lastSelectedCategory: String? = null
    private var lastAvatarPath: String? = null

    private val pdfPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri>? ->
        if (!uris.isNullOrEmpty()) {
            handleSelectedPdfs(uris)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTodayClasses()
        setupStudyMaterials()
        setupQuickActions()
        setupSwipeRefresh()
        observeViewModel()
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.apply {
            setColorSchemeResources(
                R.color.primary,
                R.color.secondary,
                R.color.tertiary
            )
            setOnRefreshListener {
                viewModel.refresh(requireContext().applicationContext) { success, message ->
                    isRefreshing = false
                    if (!success && message != null) {
                        android.widget.Toast.makeText(requireContext(), message, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun setupTodayClasses() {
        classesAdapter = TodayClassesAdapter { _ ->
            findNavController().navigate(R.id.navigation_timetable)
        }

        binding.rvTodayClasses.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = classesAdapter
            isNestedScrollingEnabled = false
            setItemViewCacheSize(10)
        }

        binding.tvDate.text = DateTimeUtils.formatDate(System.currentTimeMillis())
    }

    private fun setupStudyMaterials() {
        materialsAdapter = StudyMaterialAdapter(
            onItemClick = { material ->
                if (material.fileType.equals("DOCX", ignoreCase = true)) {
                    DocxViewerActivity.start(requireContext(), material.id)
                } else {
                    PdfReaderActivity.start(requireContext(), material.id)
                }
            },
            onRenameClick = { material ->
                showRenameMaterialDialog(material)
            },
            onDeleteClick = { material ->
                confirmDeleteMaterial(material)
            }
        )

        binding.rvStudyMaterials.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = materialsAdapter
            isNestedScrollingEnabled = false
            setItemViewCacheSize(10)
        }

        binding.btnUploadPdf.setOnClickListener {
            pdfPickerLauncher.launch(SUPPORTED_MIME_TYPES)
        }

        binding.btnEmptyUploadPdf.setOnClickListener {
            pdfPickerLauncher.launch(SUPPORTED_MIME_TYPES)
        }

        binding.etSearchMaterials.doAfterTextChanged { text ->
            viewModel.setSearchQuery(text?.toString().orEmpty())
        }
    }

    private fun setupQuickActions() {
        binding.btnQuickAddSubject.setOnClickListener {
            findNavController().navigate(R.id.navigation_subjects)
        }

        binding.btnQuickAddClass.setOnClickListener {
            findNavController().navigate(R.id.navigation_timetable)
        }

        binding.btnQuickAddTask.setOnClickListener {
            findNavController().navigate(R.id.navigation_tasks)
        }

        binding.btnQuickStudyRoutine?.setOnClickListener {
            findNavController().navigate(R.id.navigation_study_routine)
        }

        binding.ivDashboardAvatar?.setOnClickListener {
            findNavController().navigate(R.id.navigation_profile)
        }

        binding.cardStatClassesToday?.setOnClickListener {
            findNavController().navigate(R.id.navigation_timetable)
        }

        binding.cardStatAttendance?.setOnClickListener {
            findNavController().navigate(R.id.navigation_attendance)
        }

        binding.cardStatPendingTasks?.setOnClickListener {
            findNavController().navigate(R.id.navigation_tasks)
        }

        binding.cardNextClass?.setOnClickListener {
            findNavController().navigate(R.id.navigation_timetable)
        }

        binding.cardTomorrowPreview?.setOnClickListener {
            findNavController().navigate(R.id.navigation_timetable)
        }
    }

    private fun observeViewModel() {
        viewModel.isRefreshing.observe(viewLifecycleOwner) { isRefreshing ->
            binding.swipeRefreshLayout.isRefreshing = isRefreshing
        }

        viewModel.uiState.observe(viewLifecycleOwner) { state ->
            // Student name & profile photo
            val name = state.student?.name ?: "Student"
            binding.tvGreeting.text = "Hello, $name 👋"

            updateDashboardAvatar(state.student?.profilePhotoPath)

            // Stats
            binding.tvStatClassesToday.text = state.totalClassesToday.toString()
            binding.tvStatAttendance.text = String.format(Locale.getDefault(), "%.0f%%", state.attendancePercentage)
            binding.tvStatPendingTasks.text = state.pendingAssignmentsCount.toString()

            binding.tvTotalClasses.text = "${state.totalClassesToday} classes"

            // Next class card
            if (state.nextClass != null) {
                binding.cardNextClass.visibility = View.VISIBLE
                val sub = state.nextClass.subject
                val slot = state.nextClass.slot
                binding.tvNextClassSubject.text = sub.name
                val timeStr = "${DateTimeUtils.formatTime12Hour(slot.startTime)} - ${DateTimeUtils.formatTime12Hour(slot.endTime)}"
                binding.tvNextClassTime.text = timeStr
                binding.tvNextClassRoom.text = slot.roomNumber ?: "Room N/A"
            } else {
                binding.cardNextClass.visibility = View.GONE
            }

            // Classes list
            if (state.todayClasses.isEmpty()) {
                binding.rvTodayClasses.visibility = View.GONE
                binding.tvEmptyTodayClasses.visibility = View.VISIBLE
                if (state.isHolidayToday) {
                    binding.tvEmptyTodayClasses.text = "Today is marked as a Holiday! 🎉"
                } else {
                    binding.tvEmptyTodayClasses.text = getString(R.string.no_classes_today)
                }
            } else {
                binding.rvTodayClasses.visibility = View.VISIBLE
                binding.tvEmptyTodayClasses.visibility = View.GONE
                classesAdapter.submitList(state.todayClasses)
            }

            // Tomorrow preview
            val tomorrowCount = state.tomorrowClasses.size
            if (tomorrowCount > 0) {
                binding.tvTomorrowSummary.text = "You have $tomorrowCount class(es) scheduled for tomorrow."
            } else {
                binding.tvTomorrowSummary.text = "No classes scheduled for tomorrow."
            }

            // Category Chips for Study Materials
            updateCategoryChips(state.categories, state.selectedCategory)

            // Study Materials list or empty state
            if (state.studyMaterials.isEmpty()) {
                binding.rvStudyMaterials.visibility = View.GONE
                binding.layoutEmptyMaterials.visibility = View.VISIBLE
            } else {
                binding.rvStudyMaterials.visibility = View.VISIBLE
                binding.layoutEmptyMaterials.visibility = View.GONE
                materialsAdapter.submitList(state.studyMaterials)
            }
        }
    }

    private fun updateCategoryChips(categories: List<String>, selected: String) {
        val group = binding.cgMaterialCategories
        if (categories == lastRenderedCategories) {
            if (selected != lastSelectedCategory) {
                lastSelectedCategory = selected
                for (i in 0 until group.childCount) {
                    val chip = group.getChildAt(i) as? Chip
                    chip?.isChecked = chip?.text?.toString().equals(selected, ignoreCase = true)
                }
            }
            return
        }

        lastRenderedCategories = categories.toList()
        lastSelectedCategory = selected
        group.removeAllViews()

        for (category in categories) {
            val chip = Chip(requireContext()).apply {
                text = category
                isCheckable = true
                isClickable = true
                isChecked = category.equals(selected, ignoreCase = true)
                setOnClickListener {
                    viewModel.setSelectedCategory(category)
                }
            }
            group.addView(chip)
        }
    }

    private fun updateDashboardAvatar(photoPath: String?) {
        val avatarView = binding.ivDashboardAvatar ?: return

        if (photoPath.isNullOrBlank()) {
            lastAvatarPath = null
            avatarView.setPlaceholderAvatar()
            return
        }

        // Fast synchronous path from memory cache
        val cached = ImageUtils.getCachedBitmap(photoPath)
        if (cached != null && !cached.isRecycled) {
            avatarView.setProfileBitmap(cached)
            lastAvatarPath = photoPath
            return
        }

        lastAvatarPath = photoPath
        viewLifecycleOwner.lifecycleScope.launch {
            val bitmap = ImageUtils.loadOptimizedBitmap(
                context = requireContext(),
                imageSource = photoPath,
                targetWidth = 192,
                targetHeight = 192
            )
            if (_binding != null) {
                if (bitmap != null && !bitmap.isRecycled) {
                    avatarView.setProfileBitmap(bitmap)
                } else {
                    avatarView.setPlaceholderAvatar()
                }
            }
        }
    }

    private fun handleSelectedPdfs(uris: List<Uri>) {
        if (uris.size == 1) {
            promptSubjectAndUploadSingleDocument(uris[0])
        } else {
            promptSubjectAndUploadMultipleDocuments(uris)
        }
    }

    private fun promptSubjectAndUploadSingleDocument(uri: Uri) {
        val dialogBinding = DialogAddEditStudyMaterialBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.tvMaterialDialogTitle.text = "Upload Study Material"

        val allSubs = viewModel.uiState.value?.allSubjects.orEmpty()
        val subjectController = SubjectSelectionHelper.setupSubjectDropdown(
            context = requireContext(),
            autoCompleteTextView = dialogBinding.etMaterialSubject,
            subjects = allSubs.toMutableList(),
            defaultOption = "General",
            coroutineScope = viewLifecycleOwner.lifecycleScope,
            onSubjectSelected = { _, _ -> }
        )

        dialogBinding.btnCancelMaterialDialog.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSaveMaterialDialog.setOnClickListener {
            val selectedSub = subjectController.selectedSubject
            val subjectName = subjectController.selectedDisplayName.ifBlank { "General" }
            val subjectColor = selectedSub?.colorHex ?: "#4F46E5"

            val progressDialog = MaterialAlertDialogBuilder(requireContext())
                .setTitle("Uploading Document")
                .setMessage("Importing and validating document...")
                .setCancelable(false)
                .show()

            viewModel.uploadDocument(
                context = requireContext(),
                uri = uri,
                subjectName = subjectName,
                subjectColor = subjectColor,
                onProgress = { percent ->
                    activity?.runOnUiThread {
                        progressDialog.setMessage("Uploading document... $percent%")
                    }
                }
            ) { result ->
                progressDialog.dismiss()
                result.onSuccess { material ->
                    Toast.makeText(requireContext(), "${material.fileType} \"${material.title}\" uploaded successfully!", Toast.LENGTH_SHORT).show()
                }.onFailure { e ->
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Upload Failed")
                        .setMessage(e.message ?: "Failed to process the selected file.")
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun promptSubjectAndUploadMultipleDocuments(uris: List<Uri>) {
        val allSubs = viewModel.uiState.value?.allSubjects.orEmpty()
        val subjectNames = mutableListOf("General")
        subjectNames.addAll(allSubs.map { it.name }.filter { !it.equals("General", ignoreCase = true) })
        subjectNames.add(SubjectSelectionHelper.ADD_NEW_SUBJECT_OPTION)

        val items = subjectNames.toTypedArray()
        var selectedIndex = 0

        fun performBatchUpload(chosenSubject: String, subjectColor: String) {
            val progressDialog = MaterialAlertDialogBuilder(requireContext())
                .setTitle("Importing Documents")
                .setMessage("Uploading 0 of ${uris.size} files...")
                .setCancelable(false)
                .show()

            var processedCount = 0
            var successCount = 0
            val failedMessages = mutableListOf<String>()

            for (uri in uris) {
                viewModel.uploadDocument(
                    context = requireContext(),
                    uri = uri,
                    subjectName = chosenSubject,
                    subjectColor = subjectColor
                ) { result ->
                    processedCount++
                    if (result.isSuccess) {
                        successCount++
                    } else {
                        val err = result.exceptionOrNull()?.message ?: "Unknown error"
                        failedMessages.add(err)
                    }

                    progressDialog.setMessage("Processed $processedCount of ${uris.size} files...")

                    if (processedCount == uris.size) {
                        progressDialog.dismiss()
                        if (failedMessages.isEmpty()) {
                            Toast.makeText(
                                requireContext(),
                                "Successfully imported $successCount documents into $chosenSubject",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            MaterialAlertDialogBuilder(requireContext())
                                .setTitle("Batch Import Results")
                                .setMessage("Successfully uploaded $successCount of ${uris.size} files.\nErrors:\n${failedMessages.distinct().joinToString("\n• ", prefix = "• ")}")
                                .setPositiveButton("OK", null)
                                .show()
                        }
                    }
                }
            }
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Assign Subject for ${uris.size} Documents")
            .setSingleChoiceItems(items, 0) { _, which ->
                selectedIndex = which
            }
            .setPositiveButton("Upload All") { _, _ ->
                val chosenSubject = items[selectedIndex]
                if (chosenSubject == SubjectSelectionHelper.ADD_NEW_SUBJECT_OPTION) {
                    SubjectSelectionHelper.showAddSubjectDialog(
                        context = requireContext(),
                        currentSubjects = allSubs,
                        defaultOption = "General",
                        coroutineScope = viewLifecycleOwner.lifecycleScope,
                        onSubjectAdded = { newSub ->
                            performBatchUpload(newSub.name, newSub.colorHex)
                        }
                    )
                } else {
                    val matchingSub = allSubs.firstOrNull { it.name.equals(chosenSubject, ignoreCase = true) }
                    val subjectColor = matchingSub?.colorHex ?: "#4F46E5"
                    performBatchUpload(chosenSubject, subjectColor)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showRenameMaterialDialog(material: StudyMaterialEntity) {
        val dialogBinding = DialogAddEditStudyMaterialBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.tvMaterialDialogTitle.text = "Rename & Edit Material"
        dialogBinding.etMaterialTitle.setText(material.title)

        val allSubs = viewModel.uiState.value?.allSubjects.orEmpty()
        val subjectController = SubjectSelectionHelper.setupSubjectDropdown(
            context = requireContext(),
            autoCompleteTextView = dialogBinding.etMaterialSubject,
            subjects = allSubs.toMutableList(),
            selectedSubjectName = material.subjectName,
            defaultOption = "General",
            coroutineScope = viewLifecycleOwner.lifecycleScope,
            onSubjectSelected = { _, _ -> }
        )

        dialogBinding.btnCancelMaterialDialog.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSaveMaterialDialog.setOnClickListener {
            val newTitle = dialogBinding.etMaterialTitle.text.toString().trim()
            val selectedSub = subjectController.selectedSubject
            val newSubject = subjectController.selectedDisplayName.ifBlank { "General" }

            if (newTitle.isBlank()) {
                Toast.makeText(requireContext(), "Title cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val newColor = selectedSub?.colorHex ?: material.subjectColor

            viewModel.updateMaterialTitleAndSubject(material.id, newTitle, newSubject, newColor)
            Toast.makeText(requireContext(), "Updated study material", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun confirmDeleteMaterial(material: StudyMaterialEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Study Material")
            .setMessage("Are you sure you want to delete \"${material.title}\"?\nThis will remove the file from your local storage.")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteMaterial(material)
                Toast.makeText(requireContext(), "Material deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadDashboardData(showLoadingIndicator = false)
        updateDashboardAvatar(viewModel.uiState.value?.student?.profilePhotoPath)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        val SUPPORTED_MIME_TYPES = arrayOf(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/msword"
        )
    }
}
