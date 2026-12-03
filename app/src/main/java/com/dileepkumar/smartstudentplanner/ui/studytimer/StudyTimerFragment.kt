package com.dileepkumar.smartstudentplanner.ui.studytimer

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.data.entities.StudyAlarmEntity
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.databinding.DialogCustomTimerBinding
import com.dileepkumar.smartstudentplanner.databinding.DialogEditStudyAlarmBinding
import com.dileepkumar.smartstudentplanner.databinding.DialogSelectAlarmSoundBinding
import com.dileepkumar.smartstudentplanner.databinding.FragmentStudyTimerBinding
import com.dileepkumar.smartstudentplanner.ui.subjects.SubjectSelectionHelper
import com.dileepkumar.smartstudentplanner.ui.studytimer.alarm.*
import com.dileepkumar.smartstudentplanner.viewmodel.StudyTimerViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.TimerPhase
import com.dileepkumar.smartstudentplanner.viewmodel.TimerState
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.text.SimpleDateFormat
import java.util.*

class StudyTimerFragment : Fragment() {

    private var _binding: FragmentStudyTimerBinding? = null
    private val binding get() = _binding!!

    private val viewModel: StudyTimerViewModel by viewModels {
        ViewModelFactory(requireActivity().application as StudenfyApplication)
    }

    private lateinit var sessionAdapter: StudySessionAdapter
    private lateinit var alarmAdapter: StudyAlarmAdapter
    private var subjectsList: List<SubjectEntity> = emptyList()
    private var timerSubjectController: SubjectSelectionHelper.SubjectDropdownController? = null

    private var testMediaPlayer: MediaPlayer? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentStudyTimerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSegmentTabs()
        setupFocusTimer()
        setupAlarmsSection()
    }

    private fun setupSegmentTabs() {
        binding.toggleGroupTimerTabs.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            when (checkedId) {
                R.id.btnTabFocusTimer -> {
                    binding.layoutFocusTimerContent.visibility = View.VISIBLE
                    binding.layoutMyAlarmsContent.visibility = View.GONE
                }
                R.id.btnTabMyAlarms -> {
                    binding.layoutFocusTimerContent.visibility = View.GONE
                    binding.layoutMyAlarmsContent.visibility = View.VISIBLE
                }
            }
        }
    }

    private fun setupFocusTimer() {
        sessionAdapter = StudySessionAdapter()
        binding.rvSessionHistory.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = sessionAdapter
        }

        setupModeChips()

        binding.btnStartPauseTimer.setOnClickListener {
            when (viewModel.timerState.value) {
                TimerState.RUNNING -> viewModel.pauseTimer()
                TimerState.PAUSED -> viewModel.resumeTimer()
                else -> viewModel.startTimer()
            }
        }

        binding.btnResetTimer.setOnClickListener {
            viewModel.resetTimer()
        }

        viewModel.subjectsList.observe(viewLifecycleOwner) { subjects ->
            subjectsList = subjects
            if (timerSubjectController == null) {
                timerSubjectController = SubjectSelectionHelper.setupSubjectDropdown(
                    context = requireContext(),
                    autoCompleteTextView = binding.actvSubject,
                    subjects = subjects.toMutableList(),
                    defaultOption = "No specific subject",
                    coroutineScope = viewLifecycleOwner.lifecycleScope,
                    onSubjectSelected = { sub, _ ->
                        viewModel.setSelectedSubject(sub)
                    }
                )
            } else {
                timerSubjectController?.updateSubjects(subjects)
            }
        }

        viewModel.remainingSeconds.observe(viewLifecycleOwner) { seconds ->
            val mins = seconds / 60
            val secs = seconds % 60
            binding.tvCountdownText.text = String.format(Locale.US, "%02d:%02d", mins, secs)

            val total = viewModel.totalDurationSeconds.value ?: (25 * 60L)
            if (total > 0) {
                val progress = ((seconds.toFloat() / total.toFloat()) * 100).toInt()
                binding.cpiTimer.progress = progress
            }
        }

        viewModel.timerPhase.observe(viewLifecycleOwner) { phase ->
            if (phase == TimerPhase.BREAK) {
                binding.tvTimerPhase.text = getString(R.string.timer_break_state)
                binding.tvTimerPhase.setTextColor(ContextCompat.getColor(requireContext(), R.color.secondary))
                binding.cpiTimer.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.secondary))
            } else {
                binding.tvTimerPhase.text = getString(R.string.timer_focus_state)
                binding.tvTimerPhase.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary))
                binding.cpiTimer.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.primary))
            }
        }

        viewModel.timerState.observe(viewLifecycleOwner) { state ->
            when (state) {
                TimerState.RUNNING -> {
                    binding.btnStartPauseTimer.text = getString(R.string.btn_pause)
                    binding.btnStartPauseTimer.setIconResource(R.drawable.ic_pause)
                }
                TimerState.PAUSED -> {
                    binding.btnStartPauseTimer.text = getString(R.string.btn_resume)
                    binding.btnStartPauseTimer.setIconResource(R.drawable.ic_play)
                }
                TimerState.IDLE -> {
                    binding.btnStartPauseTimer.text = getString(R.string.btn_start)
                    binding.btnStartPauseTimer.setIconResource(R.drawable.ic_play)
                }
                null -> {}
            }
        }

        viewModel.todayFocusMinutes.observe(viewLifecycleOwner) { mins ->
            binding.tvTotalFocusToday.text = "$mins minutes"
        }

        viewModel.studySessions.observe(viewLifecycleOwner) { sessions ->
            if (sessions.isNullOrEmpty()) {
                binding.rvSessionHistory.visibility = View.GONE
                binding.tvEmptySessions.visibility = View.VISIBLE
            } else {
                binding.rvSessionHistory.visibility = View.VISIBLE
                binding.tvEmptySessions.visibility = View.GONE
                sessionAdapter.submitList(sessions)
            }
        }
    }

    private fun setupAlarmsSection() {
        alarmAdapter = StudyAlarmAdapter(
            onToggle = { alarm, isChecked ->
                viewModel.toggleAlarm(alarm, isChecked)
                val status = if (isChecked) "Alarm enabled" else "Alarm disabled"
                Toast.makeText(requireContext(), status, Toast.LENGTH_SHORT).show()
            },
            onEdit = { alarm ->
                showEditAlarmDialog(alarm)
            },
            onDelete = { alarm ->
                confirmDeleteAlarm(alarm)
            }
        )

        binding.rvStudyAlarms.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = alarmAdapter
        }

        binding.btnAddNewAlarm.setOnClickListener {
            showEditAlarmDialog(null)
        }

        viewModel.alarms.observe(viewLifecycleOwner) { alarmList ->
            if (alarmList.isNullOrEmpty()) {
                binding.rvStudyAlarms.visibility = View.GONE
                binding.tvEmptyAlarms.visibility = View.VISIBLE
            } else {
                binding.rvStudyAlarms.visibility = View.VISIBLE
                binding.tvEmptyAlarms.visibility = View.GONE
                alarmAdapter.submitList(alarmList)
            }
        }

        viewModel.nextUpcomingAlarmText.observe(viewLifecycleOwner) { nextText ->
            binding.tvNextAlarmBanner.text = nextText
        }
    }

    private fun showEditAlarmDialog(existingAlarm: StudyAlarmEntity?) {
        val dialogBinding = DialogEditStudyAlarmBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        var selectedHour = existingAlarm?.hour ?: 6
        var selectedMinute = existingAlarm?.minute ?: 30
        var selectedSoundRes = existingAlarm?.soundResName ?: "alarm_sound_01"
        var selectedSoundTitle = existingAlarm?.soundTitle ?: "01. Gentle Morning"

        dialogBinding.tvAlarmDialogTitle.text = if (existingAlarm == null) "Set Study Alarm" else "Edit Study Alarm"

        fun updateTimeDisplay() {
            dialogBinding.tvSelectedAlarmTime.text = StudyAlarmScheduler.formatAlarmTime(
                requireContext(),
                selectedHour,
                selectedMinute
            )
        }
        updateTimeDisplay()

        dialogBinding.cardPickTime.setOnClickListener {
            val is24Hour = DateFormat.is24HourFormat(requireContext())
            val clockFormat = if (is24Hour) TimeFormat.CLOCK_24H else TimeFormat.CLOCK_12H

            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(clockFormat)
                .setHour(selectedHour)
                .setMinute(selectedMinute)
                .setTitleText("Select Alarm Time")
                .build()

            picker.addOnPositiveButtonClickListener {
                selectedHour = picker.hour
                selectedMinute = picker.minute
                updateTimeDisplay()
            }
            picker.show(childFragmentManager, "time_picker")
        }

        // Title input & quick suggestions
        if (existingAlarm != null) {
            dialogBinding.etAlarmTitle.setText(existingAlarm.title)
        }

        dialogBinding.chipWakeUp.setOnClickListener { dialogBinding.etAlarmTitle.setText("Wake Up") }
        dialogBinding.chipMorningStudy.setOnClickListener { dialogBinding.etAlarmTitle.setText("Morning Study") }
        dialogBinding.chipRevision.setOnClickListener { dialogBinding.etAlarmTitle.setText("Revision") }
        dialogBinding.chipCollege.setOnClickListener { dialogBinding.etAlarmTitle.setText("College") }

        // Repeat days setup
        val existingDays = existingAlarm?.repeatDays.orEmpty().split(",").map { it.trim().uppercase(Locale.US) }
        dialogBinding.chipMon.isChecked = existingDays.contains("MON")
        dialogBinding.chipTue.isChecked = existingDays.contains("TUE")
        dialogBinding.chipWed.isChecked = existingDays.contains("WED")
        dialogBinding.chipThu.isChecked = existingDays.contains("THU")
        dialogBinding.chipFri.isChecked = existingDays.contains("FRI")
        dialogBinding.chipSat.isChecked = existingDays.contains("SAT")
        dialogBinding.chipSun.isChecked = existingDays.contains("SUN")

        // Sound display
        dialogBinding.tvChosenSound.text = "🎵 $selectedSoundTitle"

        dialogBinding.btnChooseSound.setOnClickListener {
            stopTestSound()
            showSoundSelectionDialog(selectedSoundRes) { chosenItem ->
                selectedSoundRes = chosenItem.resName
                selectedSoundTitle = chosenItem.title
                dialogBinding.tvChosenSound.text = "🎵 $selectedSoundTitle"
            }
        }

        dialogBinding.btnTestSound.setOnClickListener {
            toggleTestSound(selectedSoundRes, dialogBinding)
        }

        // Vibration
        dialogBinding.switchVibrate.isChecked = existingAlarm?.vibrate ?: true

        // Snooze duration
        val existingSnooze = existingAlarm?.snoozeDurationMinutes ?: 10
        when (existingSnooze) {
            5 -> dialogBinding.chipSnooze5.isChecked = true
            15 -> dialogBinding.chipSnooze15.isChecked = true
            else -> dialogBinding.chipSnooze10.isChecked = true
        }

        dialogBinding.btnCancelAlarmDialog.setOnClickListener {
            stopTestSound()
            dialog.dismiss()
        }

        dialogBinding.btnSaveAlarm.setOnClickListener {
            stopTestSound()
            val title = dialogBinding.etAlarmTitle.text.toString().trim()
            val repeatDaysList = mutableListOf<String>()
            if (dialogBinding.chipMon.isChecked) repeatDaysList.add("MON")
            if (dialogBinding.chipTue.isChecked) repeatDaysList.add("TUE")
            if (dialogBinding.chipWed.isChecked) repeatDaysList.add("WED")
            if (dialogBinding.chipThu.isChecked) repeatDaysList.add("THU")
            if (dialogBinding.chipFri.isChecked) repeatDaysList.add("FRI")
            if (dialogBinding.chipSat.isChecked) repeatDaysList.add("SAT")
            if (dialogBinding.chipSun.isChecked) repeatDaysList.add("SUN")

            val repeatDaysStr = repeatDaysList.joinToString(",")
            val vibrate = dialogBinding.switchVibrate.isChecked

            val snoozeMinutes = when {
                dialogBinding.chipSnooze5.isChecked -> 5
                dialogBinding.chipSnooze15.isChecked -> 15
                else -> 10
            }

            viewModel.saveAlarm(
                title = title,
                hour = selectedHour,
                minute = selectedMinute,
                repeatDays = repeatDaysStr,
                soundResName = selectedSoundRes,
                soundTitle = selectedSoundTitle,
                vibrate = vibrate,
                snoozeDurationMinutes = snoozeMinutes,
                existingId = existingAlarm?.id ?: 0L
            ) {
                Toast.makeText(requireContext(), "Alarm saved successfully!", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            stopTestSound()
        }

        dialog.show()
    }

    private fun toggleTestSound(soundResName: String, dialogBinding: DialogEditStudyAlarmBinding) {
        if (testMediaPlayer != null && testMediaPlayer!!.isPlaying) {
            stopTestSound()
            dialogBinding.btnTestSound.text = "Test"
            dialogBinding.btnTestSound.setIconResource(R.drawable.ic_play)
        } else {
            stopTestSound()
            try {
                val rawId = AlarmSoundCatalog.getRawResIdByName(requireContext(), soundResName)
                testMediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    val afd = resources.openRawResourceFd(rawId)
                    if (afd != null) {
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                    }
                    prepare()
                    start()
                    setOnCompletionListener {
                        stopTestSound()
                        dialogBinding.btnTestSound.text = "Test"
                        dialogBinding.btnTestSound.setIconResource(R.drawable.ic_play)
                    }
                }
                dialogBinding.btnTestSound.text = "Stop"
                dialogBinding.btnTestSound.setIconResource(R.drawable.ic_pause)
            } catch (e: Exception) {
                stopTestSound()
                Toast.makeText(requireContext(), "Unable to play sound preview", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun stopTestSound() {
        try {
            testMediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
            testMediaPlayer = null
        } catch (e: Exception) {
            // ignore
        }
    }

    private fun showSoundSelectionDialog(currentSoundRes: String, onSelected: (AlarmSoundItem) -> Unit) {
        val dialogBinding = DialogSelectAlarmSoundBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        val soundAdapter = AlarmSoundAdapter(
            sounds = AlarmSoundCatalog.SOUNDS,
            selectedResName = currentSoundRes,
            onSelect = { /* item selected */ }
        )

        dialogBinding.rvSoundList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = soundAdapter
        }

        dialogBinding.btnCancelSoundDialog.setOnClickListener {
            soundAdapter.stopAudio()
            dialog.dismiss()
        }

        dialogBinding.btnApplySoundDialog.setOnClickListener {
            val chosen = soundAdapter.getSelectedSound()
            soundAdapter.stopAudio()
            onSelected(chosen)
            dialog.dismiss()
        }

        dialog.setOnDismissListener {
            soundAdapter.stopAudio()
        }

        dialog.show()
    }

    private fun confirmDeleteAlarm(alarm: StudyAlarmEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Alarm")
            .setMessage("Are you sure you want to delete this study alarm for ${StudyAlarmScheduler.formatAlarmTime(requireContext(), alarm.hour, alarm.minute)} (${alarm.title})?")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteAlarm(alarm)
                Toast.makeText(requireContext(), "Alarm deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun setupModeChips() {
        binding.cgTimerModes.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            when (checkedIds.first()) {
                R.id.chipPomodoro -> viewModel.setDurations(25, 5)
                R.id.chipShort -> viewModel.setDurations(15, 3)
                R.id.chipDeep -> viewModel.setDurations(50, 10)
                R.id.chipCustom -> showCustomDurationDialog()
            }
        }
    }

    private fun showCustomDurationDialog() {
        val dialogBinding = DialogCustomTimerBinding.inflate(layoutInflater)
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnApply.setOnClickListener {
            val focusMin = dialogBinding.etFocusDuration.text.toString().toIntOrNull() ?: 25
            val breakMin = dialogBinding.etBreakDuration.text.toString().toIntOrNull() ?: 5
            viewModel.setDurations(focusMin.coerceAtLeast(1), breakMin.coerceAtLeast(1))
            dialog.dismiss()
            Toast.makeText(requireContext(), "Custom timer set: ${focusMin}m focus / ${breakMin}m break", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        timerSubjectController = null
        stopTestSound()
        _binding = null
    }
}
