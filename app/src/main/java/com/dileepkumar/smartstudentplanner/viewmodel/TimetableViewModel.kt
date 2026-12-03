package com.dileepkumar.smartstudentplanner.viewmodel

import androidx.lifecycle.*
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.data.entities.TimetableSlotEntity
import com.dileepkumar.smartstudentplanner.data.models.TimetableSlotWithSubject
import com.dileepkumar.smartstudentplanner.data.repository.StudentRepository
import com.dileepkumar.smartstudentplanner.data.repository.SubjectRepository
import com.dileepkumar.smartstudentplanner.data.repository.TimetableRepository
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.UUID

class TimetableViewModel(
    private val studentRepository: StudentRepository,
    private val timetableRepository: TimetableRepository,
    private val subjectRepository: SubjectRepository
) : ViewModel() {

    private val _selectedDayOfWeek = MutableLiveData<Int>(DateTimeUtils.getTodayDayOfWeek())
    val selectedDayOfWeek: LiveData<Int> = _selectedDayOfWeek

    private val _slotsForDay = MutableLiveData<List<TimetableSlotWithSubject>>(emptyList())
    val slotsForDay: LiveData<List<TimetableSlotWithSubject>> = _slotsForDay

    private val _subjectsList = MutableLiveData<List<SubjectEntity>>(emptyList())
    val subjectsList: LiveData<List<SubjectEntity>> = _subjectsList

    private val _isDayHoliday = MutableLiveData<Boolean>(false)
    val isDayHoliday: LiveData<Boolean> = _isDayHoliday

    private val _isRefreshing = MutableLiveData<Boolean>(false)
    val isRefreshing: LiveData<Boolean> = _isRefreshing

    init {
        loadSubjects()
        observeDaySlots(_selectedDayOfWeek.value ?: 1)
    }

    fun refresh(context: android.content.Context, onComplete: ((Boolean, String?) -> Unit)? = null) {
        if (_isRefreshing.value == true) return
        _isRefreshing.value = true
        viewModelScope.launch {
            try {
                val syncResult = com.dileepkumar.smartstudentplanner.data.sync.DataSyncManager.sync(context, studentRepository)
                val student = studentRepository.getActiveStudent()
                loadSubjects()
                val currentDay = _selectedDayOfWeek.value ?: DateTimeUtils.getTodayDayOfWeek()
                val slots = timetableRepository.getSlotsForDay(student.id, currentDay)
                _slotsForDay.value = slots
                _isRefreshing.value = false
                val msg = when (syncResult) {
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success -> syncResult.message
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Error -> syncResult.message
                }
                onComplete?.invoke(syncResult is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success, msg)
            } catch (e: Exception) {
                _isRefreshing.value = false
                onComplete?.invoke(false, e.localizedMessage ?: "Failed to refresh timetable")
            }
        }
    }

    private fun loadSubjects() {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            subjectRepository.getSubjectsForStudent(student.id).collectLatest { list ->
                _subjectsList.value = list
            }
        }
    }

    fun selectDay(dayOfWeek: Int) {
        _selectedDayOfWeek.value = dayOfWeek
        observeDaySlots(dayOfWeek)
    }

    private var daySlotsJob: Job? = null

    private fun observeDaySlots(dayOfWeek: Int) {
        daySlotsJob?.cancel()
        daySlotsJob = viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            timetableRepository.getSlotsForDayFlow(student.id, dayOfWeek).collectLatest { list ->
                _slotsForDay.value = list
                _isDayHoliday.value = list.any { it.slot.isHoliday }
            }
        }
    }

    fun validateAndSaveClass(
        slotId: String?,
        subjectId: String,
        startTime: String,
        endTime: String,
        room: String?,
        teacher: String?,
        notes: String?,
        ignoreOverlap: Boolean = false,
        onOverlapWarning: (String) -> Unit,
        onComplete: (Boolean, String?) -> Unit
    ) {
        if (DateTimeUtils.timeToMinutes(startTime) >= DateTimeUtils.timeToMinutes(endTime)) {
            onComplete(false, "End time must be after start time.")
            return
        }

        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            val day = _selectedDayOfWeek.value ?: 1

            if (!ignoreOverlap) {
                val overlapping = timetableRepository.checkOverlap(
                    studentId = student.id,
                    dayOfWeek = day,
                    startTime = startTime,
                    endTime = endTime,
                    excludeSlotId = slotId ?: ""
                )
                if (overlapping.isNotEmpty()) {
                    val overlapSlot = overlapping.first()
                    onOverlapWarning("Class overlaps with existing slot (${overlapSlot.startTime} - ${overlapSlot.endTime}).")
                    return@launch
                }
            }

            val finalId = slotId ?: UUID.randomUUID().toString()
            val slot = TimetableSlotEntity(
                id = finalId,
                studentId = student.id,
                dayOfWeek = day,
                subjectId = subjectId,
                startTime = startTime,
                endTime = endTime,
                roomNumber = room?.trim()?.ifBlank { null },
                teacherName = teacher?.trim()?.ifBlank { null },
                notes = notes?.trim()?.ifBlank { null },
                isHoliday = false,
                createdAt = System.currentTimeMillis()
            )

            timetableRepository.saveSlot(slot)
            onComplete(true, null)
        }
    }

    fun deleteSlot(id: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            timetableRepository.deleteSlot(id, student.id)
            onComplete()
        }
    }

    fun copyScheduleToDay(targetDayOfWeek: Int, onComplete: () -> Unit) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            val currentDay = _selectedDayOfWeek.value ?: 1
            timetableRepository.copyDaySchedule(student.id, currentDay, targetDayOfWeek)
            onComplete()
        }
    }

    fun toggleHoliday(onComplete: () -> Unit) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            val currentDay = _selectedDayOfWeek.value ?: 1
            val newHolidayState = !(_isDayHoliday.value ?: false)
            timetableRepository.setDayHoliday(student.id, currentDay, newHolidayState)
            _isDayHoliday.value = newHolidayState
            onComplete()
        }
    }
}
