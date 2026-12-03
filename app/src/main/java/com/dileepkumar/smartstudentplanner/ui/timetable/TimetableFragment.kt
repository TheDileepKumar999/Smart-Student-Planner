package com.dileepkumar.smartstudentplanner.ui.timetable

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.RadioButton
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.data.models.TimetableSlotWithSubject
import com.dileepkumar.smartstudentplanner.databinding.DialogAddEditClassBinding
import com.dileepkumar.smartstudentplanner.databinding.DialogCopyDayBinding
import com.dileepkumar.smartstudentplanner.databinding.FragmentTimetableBinding
import androidx.lifecycle.lifecycleScope
import com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import com.dileepkumar.smartstudentplanner.viewmodel.TimetableViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Locale

class TimetableFragment : Fragment() {

    private var _binding: FragmentTimetableBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TimetableViewModel by viewModels {
        ViewModelFactory(requireActivity().application as StudenfyApplication)
    }

    private lateinit var timetableAdapter: TimetableAdapter
    private var availableSubjects: List<SubjectEntity> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTimetableBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        timetableAdapter = TimetableAdapter(
            onEditClick = { slotWithSubject -> showAddEditClassDialog(slotWithSubject) },
            onDeleteClick = { slotWithSubject -> confirmDeleteSlot(slotWithSubject) }
        )

        binding.rvTimetableSlots.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = timetableAdapter
        }

        setupDayChips()

        binding.fabAddClass.setOnClickListener {
            showAddEditClassDialog(null)
        }

        binding.btnEmptyAddClass.setOnClickListener {
            showAddEditClassDialog(null)
        }

        binding.btnHolidayToggle.setOnClickListener {
            viewModel.toggleHoliday {
                Toast.makeText(requireContext(), "Holiday status updated", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnCopyDay.setOnClickListener {
            showCopyDayDialog()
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

        viewModel.subjectsList.observe(viewLifecycleOwner) { subjects ->
            availableSubjects = subjects
        }

        viewModel.slotsForDay.observe(viewLifecycleOwner) { slots ->
            if (slots.isNullOrEmpty()) {
                binding.rvTimetableSlots.visibility = View.GONE
                binding.layoutEmptyTimetable.visibility = View.VISIBLE
            } else {
                binding.rvTimetableSlots.visibility = View.VISIBLE
                binding.layoutEmptyTimetable.visibility = View.GONE
                timetableAdapter.submitList(slots)
            }
        }

        viewModel.isDayHoliday.observe(viewLifecycleOwner) { isHoliday ->
            binding.cardHolidayBanner.visibility = if (isHoliday) View.VISIBLE else View.GONE
            binding.btnHolidayToggle.text = if (isHoliday) "Unmark Holiday" else "Mark Holiday"
        }
    }

    private fun setupDayChips() {
        val currentDow = viewModel.selectedDayOfWeek.value ?: DateTimeUtils.getTodayDayOfWeek()
        when (currentDow) {
            1 -> binding.chipMon.isChecked = true
            2 -> binding.chipTue.isChecked = true
            3 -> binding.chipWed.isChecked = true
            4 -> binding.chipThu.isChecked = true
            5 -> binding.chipFri.isChecked = true
            6 -> binding.chipSat.isChecked = true
            7 -> binding.chipSun.isChecked = true
        }

        binding.cgDays.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            val selectedDay = when (checkedIds.first()) {
                R.id.chipMon -> 1
                R.id.chipTue -> 2
                R.id.chipWed -> 3
                R.id.chipThu -> 4
                R.id.chipFri -> 5
                R.id.chipSat -> 6
                R.id.chipSun -> 7
                else -> 1
            }
            viewModel.selectDay(selectedDay)
        }
    }

    private fun showAddEditClassDialog(existing: TimetableSlotWithSubject?) {
        val dialogBinding = DialogAddEditClassBinding.inflate(layoutInflater)
        val isEditing = existing != null

        dialogBinding.tvClassDialogTitle.text = if (isEditing) getString(R.string.edit_class) else getString(R.string.add_class)

        // Setup Searchable Subject dropdown with "+ Add New Subject"
        var selectedSubjectId: String? = existing?.subject?.id ?: availableSubjects.firstOrNull()?.id
        val subjectController = SubjectSelectionHelper.setupSubjectDropdown(
            context = requireContext(),
            autoCompleteTextView = dialogBinding.actvSubject,
            subjects = availableSubjects.toMutableList(),
            selectedSubjectId = selectedSubjectId,
            selectedSubjectName = existing?.subject?.name ?: availableSubjects.firstOrNull()?.name,
            coroutineScope = viewLifecycleOwner.lifecycleScope,
            onSubjectSelected = { sub, _ ->
                if (sub != null) {
                    selectedSubjectId = sub.id
                    if (dialogBinding.etTeacher.text.isNullOrBlank()) {
                        dialogBinding.etTeacher.setText(sub.teacherName.orEmpty())
                    }
                    if (dialogBinding.etRoom.text.isNullOrBlank()) {
                        dialogBinding.etRoom.setText(sub.roomNumber.orEmpty())
                    }
                }
            }
        )

        if (existing != null) {
            dialogBinding.etStartTime.setText(existing.slot.startTime)
            dialogBinding.etEndTime.setText(existing.slot.endTime)
            dialogBinding.etRoom.setText(existing.slot.roomNumber.orEmpty())
            dialogBinding.etTeacher.setText(existing.slot.teacherName.orEmpty())
            dialogBinding.etNotes.setText(existing.slot.notes.orEmpty())
        } else {
            dialogBinding.etStartTime.setText("09:00")
            dialogBinding.etEndTime.setText("10:00")
            availableSubjects.firstOrNull()?.let { sub ->
                if (dialogBinding.etTeacher.text.isNullOrBlank()) {
                    dialogBinding.etTeacher.setText(sub.teacherName.orEmpty())
                }
                if (dialogBinding.etRoom.text.isNullOrBlank()) {
                    dialogBinding.etRoom.setText(sub.roomNumber.orEmpty())
                }
            }
        }

        // Time pickers
        dialogBinding.etStartTime.setOnClickListener {
            val current = dialogBinding.etStartTime.text.toString().ifBlank { "09:00" }
            val parts = current.split(":")
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(parts[0].toIntOrNull() ?: 9)
                .setMinute(parts[1].toIntOrNull() ?: 0)
                .setTitleText("Select Start Time")
                .build()
            picker.addOnPositiveButtonClickListener {
                val formatted = String.format(Locale.US, "%02d:%02d", picker.hour, picker.minute)
                dialogBinding.etStartTime.setText(formatted)
            }
            picker.show(parentFragmentManager, "START_TIME_PICKER")
        }

        dialogBinding.etEndTime.setOnClickListener {
            val current = dialogBinding.etEndTime.text.toString().ifBlank { "10:00" }
            val parts = current.split(":")
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(parts[0].toIntOrNull() ?: 10)
                .setMinute(parts[1].toIntOrNull() ?: 0)
                .setTitleText("Select End Time")
                .build()
            picker.addOnPositiveButtonClickListener {
                val formatted = String.format(Locale.US, "%02d:%02d", picker.hour, picker.minute)
                dialogBinding.etEndTime.setText(formatted)
            }
            picker.show(parentFragmentManager, "END_TIME_PICKER")
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnSaveClass.setOnClickListener {
            val subId = subjectController.getSelectedSubjectId() ?: selectedSubjectId
            if (subId == null) {
                Toast.makeText(requireContext(), "Please select or add a subject", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val startTime = dialogBinding.etStartTime.text.toString().trim()
            val endTime = dialogBinding.etEndTime.text.toString().trim()
            val room = dialogBinding.etRoom.text.toString().trim()
            val teacher = dialogBinding.etTeacher.text.toString().trim()
            val notes = dialogBinding.etNotes.text.toString().trim()

            fun save(ignoreOverlap: Boolean) {
                viewModel.validateAndSaveClass(
                    slotId = existing?.slot?.id,
                    subjectId = subId,
                    startTime = startTime,
                    endTime = endTime,
                    room = room,
                    teacher = teacher,
                    notes = notes,
                    ignoreOverlap = ignoreOverlap,
                    onOverlapWarning = { warning ->
                        MaterialAlertDialogBuilder(requireContext())
                            .setTitle("Time Overlap Detected")
                            .setMessage("$warning\nDo you want to save anyway?")
                            .setPositiveButton("Save Anyway") { _, _ -> save(true) }
                            .setNegativeButton("Change Time", null)
                            .show()
                    },
                    onComplete = { success, error ->
                        if (success) {
                            dialog.dismiss()
                            Toast.makeText(requireContext(), if (isEditing) "Class updated!" else "Class added!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(requireContext(), error ?: "Validation failed", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            save(false)
        }

        dialog.show()
    }

    private fun showCopyDayDialog() {
        val dialogBinding = DialogCopyDayBinding.inflate(layoutInflater)
        val currentDay = viewModel.selectedDayOfWeek.value ?: 1
        val currentDayName = DateTimeUtils.getDayName(currentDay)
        dialogBinding.tvCopyPrompt.text = getString(R.string.copy_day_prompt, currentDayName)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnConfirmCopy.setOnClickListener {
            val selectedRadioId = dialogBinding.rgDays.checkedRadioButtonId
            if (selectedRadioId == -1) {
                Toast.makeText(requireContext(), "Please choose a day", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val targetDay = when (selectedRadioId) {
                R.id.rbMonday -> 1
                R.id.rbTuesday -> 2
                R.id.rbWednesday -> 3
                R.id.rbThursday -> 4
                R.id.rbFriday -> 5
                R.id.rbSaturday -> 6
                R.id.rbSunday -> 7
                else -> 1
            }

            if (targetDay == currentDay) {
                Toast.makeText(requireContext(), "Target day cannot be the same day", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.copyScheduleToDay(targetDay) {
                dialog.dismiss()
                Toast.makeText(requireContext(), "Timetable copied to ${DateTimeUtils.getDayName(targetDay)}!", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }

    private fun confirmDeleteSlot(item: TimetableSlotWithSubject) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_class_title)
            .setMessage(R.string.delete_class_message)
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.deleteSlot(item.slot.id) {
                    Toast.makeText(requireContext(), "Class deleted", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
