package com.dileepkumar.smartstudentplanner.ui.attendance

import android.content.res.ColorStateList
import android.graphics.Color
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
import com.dileepkumar.smartstudentplanner.databinding.DialogMarkAttendanceBinding
import com.dileepkumar.smartstudentplanner.databinding.FragmentAttendanceBinding
import androidx.lifecycle.lifecycleScope
import com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import com.dileepkumar.smartstudentplanner.viewmodel.AttendanceViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AttendanceFragment : Fragment() {

    private var _binding: FragmentAttendanceBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AttendanceViewModel by viewModels {
        ViewModelFactory(requireActivity().application as StudenfyApplication)
    }

    private lateinit var subjectAttendanceAdapter: SubjectAttendanceAdapter
    private lateinit var historyAdapter: AttendanceHistoryAdapter
    private var availableSubjects: List<SubjectEntity> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAttendanceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        subjectAttendanceAdapter = SubjectAttendanceAdapter(
            onQuickPresent = { stats ->
                viewModel.markAttendance(stats.subjectId, status = "PRESENT")
                Toast.makeText(requireContext(), "Marked Present for ${stats.subjectName}", Toast.LENGTH_SHORT).show()
            },
            onQuickAbsent = { stats ->
                viewModel.markAttendance(stats.subjectId, status = "ABSENT")
                Toast.makeText(requireContext(), "Marked Absent for ${stats.subjectName}", Toast.LENGTH_SHORT).show()
            },
            onQuickLeave = { stats ->
                viewModel.markAttendance(stats.subjectId, status = "LEAVE")
                Toast.makeText(requireContext(), "Marked Leave for ${stats.subjectName}", Toast.LENGTH_SHORT).show()
            }
        )

        historyAdapter = AttendanceHistoryAdapter(
            onDeleteRecord = { item ->
                viewModel.clearAttendance(item.subject.id, item.record.date)
                Toast.makeText(requireContext(), "Record removed (Unrecorded)", Toast.LENGTH_SHORT).show()
            }
        )

        binding.rvSubjectAttendance.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = subjectAttendanceAdapter
        }

        binding.rvAttendanceHistory.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = historyAdapter
        }

        binding.fabMarkAttendance.setOnClickListener {
            showLogAttendanceDialog()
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

        viewModel.overallPercentage.observe(viewLifecycleOwner) { pct ->
            binding.tvOverallPercentage.text = String.format(Locale.getDefault(), "%.0f%%", pct)
            val threshold = viewModel.targetThreshold.value ?: 75
            if (pct >= threshold) {
                binding.chipOverallStatus.text = "On Track"
                binding.chipOverallStatus.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#D1FAE5"))
                binding.chipOverallStatus.setTextColor(Color.parseColor("#059669"))
                binding.cardWarning.visibility = View.GONE
            } else {
                binding.chipOverallStatus.text = "Below Target"
                binding.chipOverallStatus.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#FEE2E2"))
                binding.chipOverallStatus.setTextColor(Color.parseColor("#DC2626"))
                binding.cardWarning.visibility = View.VISIBLE
            }
        }

        viewModel.targetThreshold.observe(viewLifecycleOwner) { threshold ->
            binding.tvTargetThreshold.text = "Target: $threshold%"
        }

        viewModel.subjectStats.observe(viewLifecycleOwner) { stats ->
            if (stats.isNullOrEmpty()) {
                binding.rvSubjectAttendance.visibility = View.GONE
                binding.tvEmptySubjectStats.visibility = View.VISIBLE
            } else {
                binding.rvSubjectAttendance.visibility = View.VISIBLE
                binding.tvEmptySubjectStats.visibility = View.GONE
                subjectAttendanceAdapter.submitList(stats)
            }
        }

        viewModel.attendanceHistory.observe(viewLifecycleOwner) { history ->
            if (history.isNullOrEmpty()) {
                binding.rvAttendanceHistory.visibility = View.GONE
                binding.tvEmptyHistory.visibility = View.VISIBLE
            } else {
                binding.rvAttendanceHistory.visibility = View.VISIBLE
                binding.tvEmptyHistory.visibility = View.GONE
                historyAdapter.submitList(history)
            }
        }
    }

    private fun showLogAttendanceDialog() {
        val dialogBinding = DialogMarkAttendanceBinding.inflate(layoutInflater)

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

        dialogBinding.etDate.setText(DateTimeUtils.getTodayDateString())

        dialogBinding.etDate.setOnClickListener {
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Date")
                .setSelection(MaterialDatePicker.todayInUtcMilliseconds())
                .build()
            picker.addOnPositiveButtonClickListener { selection ->
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                dialogBinding.etDate.setText(sdf.format(Date(selection)))
            }
            picker.show(parentFragmentManager, "DATE_PICKER")
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnSaveAttendance.setOnClickListener {
            val subId = subjectController.getSelectedSubjectId() ?: selectedSubjectId
            if (subId == null) {
                Toast.makeText(requireContext(), "Please select or add a subject", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val date = dialogBinding.etDate.text.toString().trim()
            val status = when (dialogBinding.rgStatus.checkedRadioButtonId) {
                R.id.rbAbsent -> "ABSENT"
                R.id.rbLeave -> "LEAVE"
                else -> "PRESENT"
            }
            val remarks = dialogBinding.etRemarks.text.toString().trim()

            viewModel.markAttendance(
                subjectId = subId,
                date = date,
                status = status,
                remarks = remarks.ifBlank { null }
            )

            dialog.dismiss()
            Toast.makeText(requireContext(), "Attendance logged!", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
