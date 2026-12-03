package com.dileepkumar.smartstudentplanner.viewmodel

import android.os.CountDownTimer
import androidx.lifecycle.*
import com.dileepkumar.smartstudentplanner.data.entities.StudyAlarmEntity
import com.dileepkumar.smartstudentplanner.data.entities.StudySessionEntity
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.data.repository.StudentRepository
import com.dileepkumar.smartstudentplanner.data.repository.StudyAlarmRepository
import com.dileepkumar.smartstudentplanner.data.repository.StudyTimerRepository
import com.dileepkumar.smartstudentplanner.data.repository.SubjectRepository
import com.dileepkumar.smartstudentplanner.ui.studytimer.alarm.StudyAlarmScheduler
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

enum class TimerState { IDLE, RUNNING, PAUSED }
enum class TimerPhase { FOCUS, BREAK }

class StudyTimerViewModel(
    private val studentRepository: StudentRepository,
    private val studyTimerRepository: StudyTimerRepository,
    private val subjectRepository: SubjectRepository,
    private val studyAlarmRepository: StudyAlarmRepository
) : ViewModel() {

    private val _timerState = MutableLiveData<TimerState>(TimerState.IDLE)
    val timerState: LiveData<TimerState> = _timerState

    private val _timerPhase = MutableLiveData<TimerPhase>(TimerPhase.FOCUS)
    val timerPhase: LiveData<TimerPhase> = _timerPhase

    private var focusDurationMinutes: Int = 25
    private var breakDurationMinutes: Int = 5

    private val _remainingSeconds = MutableLiveData<Long>(25 * 60L)
    val remainingSeconds: LiveData<Long> = _remainingSeconds

    private val _totalDurationSeconds = MutableLiveData<Long>(25 * 60L)
    val totalDurationSeconds: LiveData<Long> = _totalDurationSeconds

    private val _selectedSubject = MutableLiveData<SubjectEntity?>(null)
    val selectedSubject: LiveData<SubjectEntity?> = _selectedSubject

    private val _subjectsList = MutableLiveData<List<SubjectEntity>>(emptyList())
    val subjectsList: LiveData<List<SubjectEntity>> = _subjectsList

    private val _todayFocusMinutes = MutableLiveData<Int>(0)
    val todayFocusMinutes: LiveData<Int> = _todayFocusMinutes

    private val _studySessions = MutableLiveData<List<StudySessionEntity>>(emptyList())
    val studySessions: LiveData<List<StudySessionEntity>> = _studySessions

    // Dedicated Alarms System LiveData
    private val _alarms = MutableLiveData<List<StudyAlarmEntity>>(emptyList())
    val alarms: LiveData<List<StudyAlarmEntity>> = _alarms

    private val _nextUpcomingAlarmText = MutableLiveData<String>("No active alarms set")
    val nextUpcomingAlarmText: LiveData<String> = _nextUpcomingAlarmText

    private var countDownTimer: CountDownTimer? = null

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            subjectRepository.getSubjectsForStudent(student.id).collectLatest {
                _subjectsList.value = it
            }
        }

        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            studyTimerRepository.getTodayFocusMinutesFlow(student.id).collectLatest { mins ->
                _todayFocusMinutes.value = mins ?: 0
            }
        }

        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            studyTimerRepository.getAllSessionsFlow(student.id).collectLatest { sessions ->
                _studySessions.value = sessions
            }
        }

        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            studyAlarmRepository.getAlarmsForStudent(student.id).collectLatest { alarmList ->
                _alarms.value = alarmList
                updateNextUpcomingAlarm(alarmList)
            }
        }
    }

    private fun updateNextUpcomingAlarm(alarms: List<StudyAlarmEntity>) {
        val activeAlarms = alarms.filter { it.isEnabled }
        if (activeAlarms.isEmpty()) {
            _nextUpcomingAlarmText.value = "No active alarms set"
            return
        }

        var nearestAlarm: StudyAlarmEntity? = null
        var minTime = Long.MAX_VALUE

        activeAlarms.forEach { alarm ->
            val trigger = StudyAlarmScheduler.calculateNextTriggerMillis(alarm.hour, alarm.minute, alarm.repeatDays)
            if (trigger < minTime) {
                minTime = trigger
                nearestAlarm = alarm
            }
        }

        val nearest = nearestAlarm
        if (nearest != null) {
            val cal = Calendar.getInstance().apply { timeInMillis = minTime }
            val now = Calendar.getInstance()
            val isToday = cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) && cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
            val isTomorrow = cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) + 1 && cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)

            val dayPrefix = when {
                isToday -> "Today"
                isTomorrow -> "Tomorrow"
                else -> SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(cal.time)
            }
            val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(cal.time)
            _nextUpcomingAlarmText.value = "Next: $dayPrefix at $timeStr • ${nearest.title.ifBlank { "Study Alarm" }}"
        } else {
            _nextUpcomingAlarmText.value = "No active alarms set"
        }
    }

    fun saveAlarm(
        title: String,
        hour: Int,
        minute: Int,
        repeatDays: String,
        soundResName: String,
        soundTitle: String,
        vibrate: Boolean,
        snoozeDurationMinutes: Int,
        existingId: Long = 0L,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            val alarm = StudyAlarmEntity(
                id = existingId,
                studentId = student.id,
                title = title.trim().ifBlank { "Study Alarm" },
                hour = hour,
                minute = minute,
                repeatDays = repeatDays,
                isEnabled = true,
                soundResName = soundResName,
                soundTitle = soundTitle,
                vibrate = vibrate,
                snoozeDurationMinutes = snoozeDurationMinutes
            )
            studyAlarmRepository.saveOrUpdateAlarm(alarm)
            onComplete()
        }
    }

    fun toggleAlarm(alarm: StudyAlarmEntity, isEnabled: Boolean) {
        viewModelScope.launch {
            studyAlarmRepository.setAlarmEnabled(alarm, isEnabled)
        }
    }

    fun deleteAlarm(alarm: StudyAlarmEntity) {
        viewModelScope.launch {
            studyAlarmRepository.deleteAlarm(alarm)
        }
    }

    fun setDurations(focusMin: Int, breakMin: Int) {
        if (_timerState.value != TimerState.RUNNING) {
            focusDurationMinutes = focusMin
            breakDurationMinutes = breakMin
            _totalDurationSeconds.value = focusMin * 60L
            _remainingSeconds.value = focusMin * 60L
            _timerPhase.value = TimerPhase.FOCUS
            _timerState.value = TimerState.IDLE
        }
    }

    fun setSelectedSubject(subject: SubjectEntity?) {
        _selectedSubject.value = subject
    }

    fun startTimer() {
        val remaining = _remainingSeconds.value ?: (focusDurationMinutes * 60L)
        startCountDown(remaining * 1000L)
        _timerState.value = TimerState.RUNNING
    }

    fun pauseTimer() {
        countDownTimer?.cancel()
        _timerState.value = TimerState.PAUSED
    }

    fun resumeTimer() {
        val remaining = _remainingSeconds.value ?: return
        startCountDown(remaining * 1000L)
        _timerState.value = TimerState.RUNNING
    }

    fun resetTimer() {
        countDownTimer?.cancel()
        _timerPhase.value = TimerPhase.FOCUS
        val defaultSec = focusDurationMinutes * 60L
        _totalDurationSeconds.value = defaultSec
        _remainingSeconds.value = defaultSec
        _timerState.value = TimerState.IDLE
    }

    private fun startCountDown(millis: Long) {
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(millis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                _remainingSeconds.value = millisUntilFinished / 1000
            }

            override fun onFinish() {
                _remainingSeconds.value = 0
                handlePhaseComplete()
            }
        }.start()
    }

    private fun handlePhaseComplete() {
        if (_timerPhase.value == TimerPhase.FOCUS) {
            // Save completed focus session
            saveSession(focusDurationMinutes)

            // Switch to break
            _timerPhase.value = TimerPhase.BREAK
            val breakSec = breakDurationMinutes * 60L
            _totalDurationSeconds.value = breakSec
            _remainingSeconds.value = breakSec
            _timerState.value = TimerState.RUNNING
            startCountDown(breakSec * 1000L)
        } else {
            // Break complete -> back to focus idle
            resetTimer()
        }
    }

    private fun saveSession(durationMinutes: Int) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            val session = StudySessionEntity(
                id = UUID.randomUUID().toString(),
                studentId = student.id,
                subjectId = _selectedSubject.value?.id,
                durationMinutes = durationMinutes,
                sessionDate = System.currentTimeMillis(),
                mode = if (focusDurationMinutes == 25) "POMODORO" else "CUSTOM",
                notes = _selectedSubject.value?.name?.let { "Focus on $it" }
            )
            studyTimerRepository.saveSession(session)
        }
    }

    override fun onCleared() {
        super.onCleared()
        countDownTimer?.cancel()
    }
}
