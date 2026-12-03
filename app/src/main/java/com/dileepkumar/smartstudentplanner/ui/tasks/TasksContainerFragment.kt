package com.dileepkumar.smartstudentplanner.ui.tasks

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.databinding.DialogAddEditAssignmentBinding
import com.dileepkumar.smartstudentplanner.databinding.DialogAddEditExamBinding
import com.dileepkumar.smartstudentplanner.databinding.FragmentTasksContainerBinding
import androidx.lifecycle.lifecycleScope
import com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import com.dileepkumar.smartstudentplanner.viewmodel.TaskViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayout

class TasksContainerFragment : Fragment() {

    private var _binding: FragmentTasksContainerBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TaskViewModel by viewModels {
        ViewModelFactory(requireActivity().application as StudenfyApplication)
    }

    private lateinit var assignmentAdapter: AssignmentAdapter
    private lateinit var examAdapter: ExamAdapter
    private var availableSubjects: List<SubjectEntity> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTasksContainerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        assignmentAdapter = AssignmentAdapter(
            onToggleStatus = { item -> viewModel.toggleAssignmentStatus(item.assignment) },
            onDeleteClick = { item ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.delete_assignment_confirm)
                    .setMessage("Remove '${item.assignment.title}'?")
                    .setPositiveButton(R.string.delete) { _, _ -> viewModel.deleteAssignment(item.assignment.id) }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        )

        examAdapter = ExamAdapter(
            onDeleteClick = { item ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.delete_exam_confirm)
                    .setMessage("Remove '${item.exam.title}'?")
                    .setPositiveButton(R.string.delete) { _, _ -> viewModel.deleteExam(item.exam.id) }
                    .setNegativeButton(R.string.cancel, null)
                    .show()
            }
        )

        binding.rvAssignments.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = assignmentAdapter
        }

        binding.rvExams.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = examAdapter
        }

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                if (tab?.position == 0) {
                    binding.llAssignmentsContainer.visibility = View.VISIBLE
                    binding.llExamsContainer.visibility = View.GONE
                } else {
                    binding.llAssignmentsContainer.visibility = View.GONE
                    binding.llExamsContainer.visibility = View.VISIBLE
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        binding.fabAddTask.setOnClickListener {
            if (binding.tabLayout.selectedTabPosition == 0) {
                showAddAssignmentDialog()
            } else {
                showAddExamDialog()
            }
        }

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
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        viewModel.isRefreshing.observe(viewLifecycleOwner) { isRefreshing ->
            binding.swipeRefreshLayout.isRefreshing = isRefreshing
        }

        viewModel.subjectsList.observe(viewLifecycleOwner) {
            availableSubjects = it
        }

        viewModel.assignments.observe(viewLifecycleOwner) { list ->
            if (list.isNullOrEmpty()) {
                binding.rvAssignments.visibility = View.GONE
                binding.tvEmptyAssignments.visibility = View.VISIBLE
            } else {
                binding.rvAssignments.visibility = View.VISIBLE
                binding.tvEmptyAssignments.visibility = View.GONE
                assignmentAdapter.submitList(list)
            }
        }

        viewModel.exams.observe(viewLifecycleOwner) { list ->
            if (list.isNullOrEmpty()) {
                binding.rvExams.visibility = View.GONE
                binding.tvEmptyExams.visibility = View.VISIBLE
            } else {
                binding.rvExams.visibility = View.VISIBLE
                binding.tvEmptyExams.visibility = View.GONE
                examAdapter.submitList(list)
            }
        }
    }

    private fun showAddAssignmentDialog() {
        val dialogBinding = DialogAddEditAssignmentBinding.inflate(layoutInflater)

        // Setup Searchable Subject dropdown with "+ Add New Subject"
        var selectedSubjectId: String? = availableSubjects.firstOrNull()?.id
        val subjectController = SubjectSelectionHelper.setupSubjectDropdown(
            context = requireContext(),
            autoCompleteTextView = dialogBinding.actvSubject,
            subjects = availableSubjects.toMutableList(),
            selectedSubjectId = selectedSubjectId,
            selectedSubjectName = availableSubjects.firstOrNull()?.name,
            coroutineScope = viewLifecycleOwner.lifecycleScope,
            onSubjectSelected = { sub, _ ->
                if (sub != null) {
                    selectedSubjectId = sub.id
                }
            }
        )

        var selectedDueDate = System.currentTimeMillis() + 86400000L * 2 // 2 days later
        dialogBinding.etDueDate.setText(DateTimeUtils.formatDate(selectedDueDate))

        dialogBinding.etDueDate.setOnClickListener {
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Due Date")
                .setSelection(selectedDueDate)
                .build()
            picker.addOnPositiveButtonClickListener { selection ->
                selectedDueDate = selection
                dialogBinding.etDueDate.setText(DateTimeUtils.formatDate(selection))
            }
            picker.show(parentFragmentManager, "ASSIGNMENT_DATE_PICKER")
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnSaveAssignment.setOnClickListener {
            val subId = subjectController.getSelectedSubjectId() ?: selectedSubjectId
            if (subId == null) {
                Toast.makeText(requireContext(), "Please select or add a subject", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val title = dialogBinding.etTitle.text.toString().trim()
            val desc = dialogBinding.etDescription.text.toString().trim()
            val priority = when (dialogBinding.rgPriority.checkedRadioButtonId) {
                R.id.rbHigh -> "HIGH"
                R.id.rbLow -> "LOW"
                else -> "MEDIUM"
            }

            viewModel.saveAssignment(
                id = null,
                subjectId = subId,
                title = title,
                description = desc,
                dueDate = selectedDueDate,
                priority = priority
            ) { success, error ->
                if (success) {
                    dialog.dismiss()
                    Toast.makeText(requireContext(), "Assignment added!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), error ?: "Validation error", Toast.LENGTH_SHORT).show()
                }
            }
        }

        dialog.show()
    }

    private fun showAddExamDialog() {
        val dialogBinding = DialogAddEditExamBinding.inflate(layoutInflater)

        // Setup Searchable Subject dropdown with "+ Add New Subject"
        var selectedSubjectId: String? = availableSubjects.firstOrNull()?.id
        val subjectController = SubjectSelectionHelper.setupSubjectDropdown(
            context = requireContext(),
            autoCompleteTextView = dialogBinding.actvSubject,
            subjects = availableSubjects.toMutableList(),
            selectedSubjectId = selectedSubjectId,
            selectedSubjectName = availableSubjects.firstOrNull()?.name,
            coroutineScope = viewLifecycleOwner.lifecycleScope,
            onSubjectSelected = { sub, _ ->
                if (sub != null) {
                    selectedSubjectId = sub.id
                }
            }
        )

        var selectedExamDate = System.currentTimeMillis() + 86400000L * 7 // 7 days later
        dialogBinding.etExamDate.setText(DateTimeUtils.formatDate(selectedExamDate))

        dialogBinding.etExamDate.setOnClickListener {
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Exam Date")
                .setSelection(selectedExamDate)
                .build()
            picker.addOnPositiveButtonClickListener { selection ->
                selectedExamDate = selection
                dialogBinding.etExamDate.setText(DateTimeUtils.formatDate(selection))
            }
            picker.show(parentFragmentManager, "EXAM_DATE_PICKER")
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnSaveExam.setOnClickListener {
            val subId = subjectController.getSelectedSubjectId() ?: selectedSubjectId
            if (subId == null) {
                Toast.makeText(requireContext(), "Please select or add a subject", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val title = dialogBinding.etTitle.text.toString().trim()
            val duration = dialogBinding.etDuration.text.toString().toIntOrNull() ?: 120
            val room = dialogBinding.etRoom.text.toString().trim()
            val notes = dialogBinding.etNotes.text.toString().trim()

            viewModel.saveExam(
                id = null,
                subjectId = subId,
                title = title,
                examDate = selectedExamDate,
                durationMinutes = duration,
                roomNumber = room,
                notes = notes
            ) { success, error ->
                if (success) {
                    dialog.dismiss()
                    Toast.makeText(requireContext(), "Exam schedule added!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), error ?: "Validation error", Toast.LENGTH_SHORT).show()
                }
            }
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
