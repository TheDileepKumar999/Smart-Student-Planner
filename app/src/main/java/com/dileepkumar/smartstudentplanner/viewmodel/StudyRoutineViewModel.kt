package com.dileepkumar.smartstudentplanner.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.dileepkumar.smartstudentplanner.data.entities.StudyRoutineEntity
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.data.repository.*
import com.dileepkumar.smartstudentplanner.notifications.StudyRoutineReminderManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class StudyRoutineViewModel(
    private val studentRepository: StudentRepository,
    private val studyRoutineRepository: StudyRoutineRepository,
    private val subjectRepository: SubjectRepository,
    application: Application
) : AndroidViewModel(application) {

    private val _selectedDate = MutableLiveData<Long>()
    val selectedDate: LiveData<Long> = _selectedDate

    private val _selectedDayOfWeek = MutableLiveData<Int>()
    val selectedDayOfWeek: LiveData<Int> = _selectedDayOfWeek

    // "DAILY" vs "WEEKLY"
    private val _viewMode = MutableLiveData<String>("DAILY")
    val viewMode: LiveData<String> = _viewMode

    // "ALL", "PENDING", "COMPLETED"
    private val _filterStatus = MutableLiveData<String>("ALL")
    val filterStatus: LiveData<String> = _filterStatus

    private val _allRoutines = MutableLiveData<List<StudyRoutineEntity>>(emptyList())
    
    val allSubjects: LiveData<List<SubjectEntity>> = studentRepository.activeStudentFlow.asLiveData().switchMap { student ->
        if (student != null) {
            subjectRepository.getSubjectsForStudent(student.id).asLiveData()
        } else {
            MutableLiveData(emptyList())
        }
    }

    private var currentStudentId: String = ""

    val filteredRoutines: MediatorLiveData<List<StudyRoutineEntity>> = MediatorLiveData()
    val stats: MediatorLiveData<StudyRoutineStats> = MediatorLiveData()

    private val _isRefreshing = MutableLiveData<Boolean>(false)
    val isRefreshing: LiveData<Boolean> = _isRefreshing

    init {
        // Normalize today date
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        _selectedDate.value = cal.timeInMillis
        _selectedDayOfWeek.value = getDayOfWeekFromCalendar(cal.get(Calendar.DAY_OF_WEEK))

        observeStudentAndRoutines()

        filteredRoutines.addSource(_allRoutines) { updateFilteredAndStats() }
        filteredRoutines.addSource(_selectedDate) { updateFilteredAndStats() }
        filteredRoutines.addSource(_selectedDayOfWeek) { updateFilteredAndStats() }
        filteredRoutines.addSource(_viewMode) { updateFilteredAndStats() }
        filteredRoutines.addSource(_filterStatus) { updateFilteredAndStats() }
    }

    fun refresh(context: android.content.Context, onComplete: ((Boolean, String?) -> Unit)? = null) {
        if (_isRefreshing.value == true) return
        _isRefreshing.value = true
        viewModelScope.launch {
            try {
                val syncResult = com.dileepkumar.smartstudentplanner.data.sync.DataSyncManager.sync(context, studentRepository)
                val student = studentRepository.getActiveStudent()
                currentStudentId = student.id
                val freshRoutines = studyRoutineRepository.getRoutinesForStudentFlow(student.id).first()
                _allRoutines.value = freshRoutines
                _isRefreshing.value = false
                val msg = when (syncResult) {
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success -> syncResult.message
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Error -> syncResult.message
                }
                onComplete?.invoke(syncResult is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success, msg)
            } catch (e: Exception) {
                _isRefreshing.value = false
                onComplete?.invoke(false, e.localizedMessage ?: "Failed to refresh study routine")
            }
        }
    }

    private fun observeStudentAndRoutines() {
        viewModelScope.launch {
            studentRepository.activeStudentFlow.collectLatest { student ->
                if (student != null) {
                    currentStudentId = student.id
                    studyRoutineRepository.getRoutinesForStudentFlow(student.id).collectLatest { list ->
                        _allRoutines.postValue(list)
                    }
                }
            }
        }
    }

    private fun updateFilteredAndStats() {
        val all = _allRoutines.value.orEmpty()
        val mode = _viewMode.value ?: "DAILY"
        val filter = _filterStatus.value ?: "ALL"
        val selDay = _selectedDayOfWeek.value ?: 1
        val selDate = _selectedDate.value ?: 0L

        val endOfDay = selDate + (86400000L - 1000L)

        val byTimeScope = if (mode == "DAILY") {
            // Match same date OR same day of week
            all.filter {
                (it.date in selDate..endOfDay) || (it.dayOfWeek == selDay)
            }
        } else {
            // Weekly view shows all sessions for student
            all
        }

        val byStatus = when (filter) {
            "PENDING" -> byTimeScope.filter { !it.isCompleted }
            "COMPLETED" -> byTimeScope.filter { it.isCompleted }
            else -> byTimeScope
        }

        filteredRoutines.value = byStatus
        stats.value = studyRoutineRepository.calculateStats(byTimeScope)
    }

    fun setDate(epochMillis: Long) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        _selectedDate.value = cal.timeInMillis
        _selectedDayOfWeek.value = getDayOfWeekFromCalendar(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun setDayOfWeek(day: Int) {
        _selectedDayOfWeek.value = day
    }

    fun setViewMode(mode: String) {
        _viewMode.value = mode
    }

    fun setFilterStatus(status: String) {
        _filterStatus.value = status
    }

    fun addRoutine(
        title: String,
        subjectId: String?,
        subjectName: String,
        subjectColor: String,
        startTime: String,
        endTime: String,
        durationMinutes: Int,
        goal: String,
        notes: String?,
        hasReminder: Boolean,
        reminderMinutesBefore: Int,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            val studentId = currentStudentId.ifBlank {
                studentRepository.getActiveStudent().id
            }
            val routine = StudyRoutineEntity(
                id = java.util.UUID.randomUUID().toString(),
                studentId = studentId,
                title = title.trim(),
                subjectId = subjectId,
                subjectName = subjectName.trim(),
                subjectColor = subjectColor,
                date = _selectedDate.value ?: System.currentTimeMillis(),
                dayOfWeek = _selectedDayOfWeek.value ?: 1,
                startTime = startTime,
                endTime = endTime,
                durationMinutes = durationMinutes,
                goal = goal.trim(),
                notes = notes?.trim()?.ifBlank { null },
                isCompleted = false,
                hasReminder = hasReminder,
                reminderMinutesBefore = reminderMinutesBefore
            )
            studyRoutineRepository.addRoutine(routine)
            StudyRoutineReminderManager.scheduleReminder(getApplication(), routine)
            onComplete()
        }
    }

    fun updateRoutine(
        routine: StudyRoutineEntity,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            studyRoutineRepository.updateRoutine(routine)
            StudyRoutineReminderManager.cancelReminder(getApplication(), routine.id)
            if (routine.hasReminder && !routine.isCompleted) {
                StudyRoutineReminderManager.scheduleReminder(getApplication(), routine)
            }
            onComplete()
        }
    }

    fun deleteRoutine(routine: StudyRoutineEntity, onComplete: () -> Unit) {
        viewModelScope.launch {
            StudyRoutineReminderManager.cancelReminder(getApplication(), routine.id)
            studyRoutineRepository.deleteRoutine(routine)
            onComplete()
        }
    }

    fun toggleCompletion(routine: StudyRoutineEntity) {
        viewModelScope.launch {
            val newStatus = !routine.isCompleted
            studyRoutineRepository.setCompletionStatus(routine.id, newStatus)
            if (newStatus) {
                StudyRoutineReminderManager.cancelReminder(getApplication(), routine.id)
            } else if (routine.hasReminder) {
                StudyRoutineReminderManager.scheduleReminder(getApplication(), routine.copy(isCompleted = false))
            }
        }
    }

    fun copyRoutineToDay(sourceDay: Int, targetDay: Int, targetDate: Long, onResult: (Int) -> Unit) {
        viewModelScope.launch {
            val count = studyRoutineRepository.copyDayRoutine(
                studentId = currentStudentId,
                sourceDayOfWeek = sourceDay,
                targetDayOfWeek = targetDay,
                targetDate = targetDate
            )
            onResult(count)
        }
    }

    private fun getDayOfWeekFromCalendar(calDay: Int): Int {
        return when (calDay) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }
}
