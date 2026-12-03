package com.dileepkumar.smartstudentplanner.ui.studyroutine

import android.app.TimePickerDialog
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
import com.dileepkumar.smartstudentplanner.data.entities.StudyRoutineEntity
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.databinding.DialogAddEditStudyRoutineBinding
import com.dileepkumar.smartstudentplanner.databinding.DialogCopyStudyRoutineBinding
import com.dileepkumar.smartstudentplanner.databinding.FragmentStudyRoutineBinding
import androidx.lifecycle.lifecycleScope
import com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import com.dileepkumar.smartstudentplanner.viewmodel.StudyRoutineViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.*

class StudyRoutineFragment : Fragment() {

    private var _binding: FragmentStudyRoutineBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StudyRoutineViewModel by viewModels {
        ViewModelFactory(requireActivity().application as StudenfyApplication)
    }

    private lateinit var adapter: StudyRoutineAdapter
    private var availableSubjects: List<SubjectEntity> = emptyList()

    private val dayNames = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStudyRoutineBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = StudyRoutineAdapter(
            onToggleComplete = { routine ->
                viewModel.toggleCompletion(routine)
            },
            onEdit = { routine ->
                showAddEditRoutineDialog(routine)
            },
            onDelete = { routine ->
                confirmDeleteRoutine(routine)
            }
        )
        binding.rvStudyRoutines.layoutManager = LinearLayoutManager(requireContext())
        binding.rvStudyRoutines.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.fabAddRoutine.setOnClickListener {
            showAddEditRoutineDialog(null)
        }

        binding.btnEmptyAddSession.setOnClickListener {
            showAddEditRoutineDialog(null)
        }

        binding.btnCopyRoutine.setOnClickListener {
            showCopyRoutineDialog()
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

        // Toggle View Mode (Daily vs Weekly)
        binding.toggleViewMode.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                if (checkedId == R.id.btnDailyMode) {
                    viewModel.setViewMode("DAILY")
                    binding.cardDateNav.visibility = View.VISIBLE
                } else if (checkedId == R.id.btnWeeklyMode) {
                    viewModel.setViewMode("WEEKLY")
                    binding.cardDateNav.visibility = View.GONE
                }
            }
        }

        // Previous / Next Day Buttons
        binding.btnPrevDay.setOnClickListener {
            val current = viewModel.selectedDate.value ?: System.currentTimeMillis()
            viewModel.setDate(current - 86400000L)
        }

        binding.btnNextDay.setOnClickListener {
            val current = viewModel.selectedDate.value ?: System.currentTimeMillis()
            viewModel.setDate(current + 86400000L)
        }

        binding.layoutDateSelector.setOnClickListener {
            showDatePicker()
        }

        // Filter chips
        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            when (checkedIds.firstOrNull()) {
                R.id.chipPending -> viewModel.setFilterStatus("PENDING")
                R.id.chipCompleted -> viewModel.setFilterStatus("COMPLETED")
                else -> viewModel.setFilterStatus("ALL")
            }
        }
    }

    private fun observeViewModel() {
        viewModel.isRefreshing.observe(viewLifecycleOwner) { isRefreshing ->
            binding.swipeRefreshLayout.isRefreshing = isRefreshing
        }

        viewModel.allSubjects.observe(viewLifecycleOwner) { subjects ->
            availableSubjects = subjects
        }

        viewModel.selectedDate.observe(viewLifecycleOwner) { epochMillis ->
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
            binding.tvCurrentDate.text = "${sdf.format(Date(epochMillis))} (Tap to change)"
        }

        viewModel.selectedDayOfWeek.observe(viewLifecycleOwner) { day ->
            binding.tvCurrentDayName.text = DateTimeUtils.getDayName(day)
        }

        viewModel.filteredRoutines.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            if (list.isNullOrEmpty()) {
                binding.rvStudyRoutines.visibility = View.GONE
                binding.layoutEmptyRoutine.visibility = View.VISIBLE
            } else {
                binding.rvStudyRoutines.visibility = View.VISIBLE
                binding.layoutEmptyRoutine.visibility = View.GONE
            }
        }

        viewModel.stats.observe(viewLifecycleOwner) { stats ->
            val hours = stats.totalPlannedMinutes / 60
            val mins = stats.totalPlannedMinutes % 60
            binding.tvTotalPlannedTime.text = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
            binding.tvCompletedSessionsCount.text = stats.completedSessions.toString()
            binding.tvPendingSessionsCount.text = stats.pendingSessions.toString()
        }
    }

    private fun showDatePicker() {
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Select Study Date")
            .setSelection(viewModel.selectedDate.value ?: System.currentTimeMillis())
            .build()

        picker.addOnPositiveButtonClickListener { selection ->
            viewModel.setDate(selection)
        }
        picker.show(childFragmentManager, "STUDY_DATE_PICKER")
    }

    private fun showAddEditRoutineDialog(existingRoutine: StudyRoutineEntity?) {
        val dialogBinding = DialogAddEditStudyRoutineBinding.inflate(layoutInflater)
        val isEdit = existingRoutine != null

        dialogBinding.tvRoutineDialogTitle.text = if (isEdit) "Edit Study Session" else "Add Study Session"

        // Setup searchable subjects dropdown with "+ Add New Subject"
        val subjectController = SubjectSelectionHelper.setupSubjectDropdown(
            context = requireContext(),
            autoCompleteTextView = dialogBinding.actvSubject,
            subjects = availableSubjects.toMutableList(),
            selectedSubjectName = existingRoutine?.subjectName ?: "General Study",
            defaultOption = "General Study",
            coroutineScope = viewLifecycleOwner.lifecycleScope,
            onSubjectSelected = { _, _ -> }
        )

        // Setup days dropdown
        val dayAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, dayNames)
        dialogBinding.actvDayOfWeek.setAdapter(dayAdapter)

        // Reminder intervals
        val reminderOptions = listOf("5 minutes before", "10 minutes before", "15 minutes before", "30 minutes before")
        val reminderAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, reminderOptions)
        dialogBinding.actvReminderMinutes.setAdapter(reminderAdapter)

        var selectedStartTime = existingRoutine?.startTime ?: "18:00"
        var selectedEndTime = existingRoutine?.endTime ?: "19:30"
        var selectedDateEpoch = existingRoutine?.date ?: (viewModel.selectedDate.value ?: System.currentTimeMillis())
        var selectedDay = existingRoutine?.dayOfWeek ?: (viewModel.selectedDayOfWeek.value ?: 1)

        fun updateDurationText() {
            val startMin = DateTimeUtils.timeToMinutes(selectedStartTime)
            val endMin = DateTimeUtils.timeToMinutes(selectedEndTime)
            val dur = if (endMin > startMin) endMin - startMin else (endMin + 1440 - startMin)
            val h = dur / 60
            val m = dur % 60
            val text = if (h > 0) "${dur} minutes (${h}h ${m}m)" else "${dur} minutes"
            dialogBinding.tvCalculatedDuration.text = "Planned Duration: $text"
        }

        if (isEdit) {
            dialogBinding.etTitle.setText(existingRoutine!!.title)
            dialogBinding.actvDayOfWeek.setText(DateTimeUtils.getDayName(selectedDay), false)
            dialogBinding.etStartTime.setText(selectedStartTime)
            dialogBinding.etEndTime.setText(selectedEndTime)
            dialogBinding.etGoal.setText(existingRoutine.goal)
            dialogBinding.etNotes.setText(existingRoutine.notes.orEmpty())
            dialogBinding.switchReminder.isChecked = existingRoutine.hasReminder
            dialogBinding.actvReminderMinutes.setText("${existingRoutine.reminderMinutesBefore} minutes before", false)
        } else {
            dialogBinding.actvDayOfWeek.setText(DateTimeUtils.getDayName(selectedDay), false)
            dialogBinding.etStartTime.setText(selectedStartTime)
            dialogBinding.etEndTime.setText(selectedEndTime)
            dialogBinding.actvReminderMinutes.setText("15 minutes before", false)
        }

        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        dialogBinding.btnPickDate.text = sdf.format(Date(selectedDateEpoch))
        updateDurationText()

        dialogBinding.btnPickDate.setOnClickListener {
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Select Date")
                .setSelection(selectedDateEpoch)
                .build()
            picker.addOnPositiveButtonClickListener { sel ->
                selectedDateEpoch = sel
                dialogBinding.btnPickDate.text = sdf.format(Date(sel))
                val cal = Calendar.getInstance().apply { timeInMillis = sel }
                val dayNum = when (cal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> 1
                    Calendar.TUESDAY -> 2
                    Calendar.WEDNESDAY -> 3
                    Calendar.THURSDAY -> 4
                    Calendar.FRIDAY -> 5
                    Calendar.SATURDAY -> 6
                    Calendar.SUNDAY -> 7
                    else -> 1
                }
                selectedDay = dayNum
                dialogBinding.actvDayOfWeek.setText(DateTimeUtils.getDayName(dayNum), false)
            }
            picker.show(childFragmentManager, "SESSION_DATE_PICKER")
        }

        dialogBinding.etStartTime.setOnClickListener {
            val parts = selectedStartTime.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: 18
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
            TimePickerDialog(requireContext(), { _, hourOfDay, minute ->
                selectedStartTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                dialogBinding.etStartTime.setText(selectedStartTime)
                updateDurationText()
            }, h, m, true).show()
        }

        dialogBinding.etEndTime.setOnClickListener {
            val parts = selectedEndTime.split(":")
            val h = parts.getOrNull(0)?.toIntOrNull() ?: 19
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 30
            TimePickerDialog(requireContext(), { _, hourOfDay, minute ->
                selectedEndTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
                dialogBinding.etEndTime.setText(selectedEndTime)
                updateDurationText()
            }, h, m, true).show()
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancelRoutine.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnSaveRoutine.setOnClickListener {
            val title = dialogBinding.etTitle.text.toString().trim()
            val subjectName = subjectController.selectedDisplayName.ifBlank { "General Study" }
            val goal = dialogBinding.etGoal.text.toString().trim()
            val notes = dialogBinding.etNotes.text.toString().trim()
            val hasReminder = dialogBinding.switchReminder.isChecked

            val remText = dialogBinding.actvReminderMinutes.text.toString()
            val remMinutes = when {
                remText.startsWith("5") -> 5
                remText.startsWith("10") -> 10
                remText.startsWith("30") -> 30
                else -> 15
            }

            if (title.isBlank()) {
                dialogBinding.tilTitle.error = "Title cannot be empty"
                return@setOnClickListener
            }
            if (goal.isBlank()) {
                dialogBinding.tilGoal.error = "Goal cannot be empty"
                return@setOnClickListener
            }

            val matchedSub = subjectController.selectedSubject
            val subjectId = matchedSub?.id
            val subjectColor = matchedSub?.colorHex ?: "#4F46E5"

            val startMin = DateTimeUtils.timeToMinutes(selectedStartTime)
            val endMin = DateTimeUtils.timeToMinutes(selectedEndTime)
            val duration = if (endMin > startMin) endMin - startMin else (endMin + 1440 - startMin)

            val dayText = dialogBinding.actvDayOfWeek.text.toString()
            val dayIdx = dayNames.indexOfFirst { it.equals(dayText, ignoreCase = true) }
            if (dayIdx >= 0) {
                selectedDay = dayIdx + 1
            }

            if (isEdit) {
                val updated = existingRoutine!!.copy(
                    title = title,
                    subjectId = subjectId,
                    subjectName = subjectName,
                    subjectColor = subjectColor,
                    date = selectedDateEpoch,
                    dayOfWeek = selectedDay,
                    startTime = selectedStartTime,
                    endTime = selectedEndTime,
                    durationMinutes = duration,
                    goal = goal,
                    notes = notes.ifBlank { null },
                    hasReminder = hasReminder,
                    reminderMinutesBefore = remMinutes
                )
                viewModel.updateRoutine(updated) {
                    Toast.makeText(requireContext(), "Study session updated!", Toast.LENGTH_SHORT).show()
                }
            } else {
                viewModel.addRoutine(
                    title = title,
                    subjectId = subjectId,
                    subjectName = subjectName,
                    subjectColor = subjectColor,
                    startTime = selectedStartTime,
                    endTime = selectedEndTime,
                    durationMinutes = duration,
                    goal = goal,
                    notes = notes,
                    hasReminder = hasReminder,
                    reminderMinutesBefore = remMinutes
                ) {
                    Toast.makeText(requireContext(), "Study session added!", Toast.LENGTH_SHORT).show()
                }
            }
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showCopyRoutineDialog() {
        val currentDay = viewModel.selectedDayOfWeek.value ?: 1
        val sourceDayName = DateTimeUtils.getDayName(currentDay)

        val dialogBinding = DialogCopyStudyRoutineBinding.inflate(layoutInflater)
        dialogBinding.tvSourceDay.text = "Source Day: $sourceDayName"

        val targetOptions = dayNames.filter { !it.equals(sourceDayName, ignoreCase = true) }
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, targetOptions)
        dialogBinding.actvTargetDay.setAdapter(adapter)
        dialogBinding.actvTargetDay.setText(targetOptions.firstOrNull().orEmpty(), false)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancelCopy.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnConfirmCopy.setOnClickListener {
            val targetName = dialogBinding.actvTargetDay.text.toString()
            val targetDayIndex = dayNames.indexOfFirst { it.equals(targetName, ignoreCase = true) }
            if (targetDayIndex < 0) {
                Toast.makeText(requireContext(), "Please select a target day", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val targetDay = targetDayIndex + 1
            val targetDate = viewModel.selectedDate.value ?: System.currentTimeMillis()

            viewModel.copyRoutineToDay(currentDay, targetDay, targetDate) { count ->
                if (count > 0) {
                    Toast.makeText(requireContext(), "Copied $count study session(s) to $targetName!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "No sessions found on $sourceDayName to copy.", Toast.LENGTH_SHORT).show()
                }
            }
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun confirmDeleteRoutine(routine: StudyRoutineEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Study Session")
            .setMessage("Are you sure you want to delete '${routine.title}'?")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteRoutine(routine) {
                    Toast.makeText(requireContext(), "Session deleted", Toast.LENGTH_SHORT).show()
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
