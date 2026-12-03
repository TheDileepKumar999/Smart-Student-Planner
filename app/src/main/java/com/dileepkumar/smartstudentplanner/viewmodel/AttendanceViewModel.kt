package com.dileepkumar.smartstudentplanner.viewmodel

import androidx.lifecycle.*
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.data.models.AttendanceWithSubject
import com.dileepkumar.smartstudentplanner.data.models.SubjectAttendanceStats
import com.dileepkumar.smartstudentplanner.data.repository.AttendanceRepository
import com.dileepkumar.smartstudentplanner.data.repository.PreferencesRepository
import com.dileepkumar.smartstudentplanner.data.repository.StudentRepository
import com.dileepkumar.smartstudentplanner.data.repository.SubjectRepository
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AttendanceViewModel(
    private val studentRepository: StudentRepository,
    private val attendanceRepository: AttendanceRepository,
    private val subjectRepository: SubjectRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _subjectStats = MutableLiveData<List<SubjectAttendanceStats>>(emptyList())
    val subjectStats: LiveData<List<SubjectAttendanceStats>> = _subjectStats

    private val _overallPercentage = MutableLiveData<Float>(100f)
    val overallPercentage: LiveData<Float> = _overallPercentage

    private val _targetThreshold = MutableLiveData<Int>(75)
    val targetThreshold: LiveData<Int> = _targetThreshold

    private val _attendanceHistory = MutableLiveData<List<AttendanceWithSubject>>(emptyList())
    val attendanceHistory: LiveData<List<AttendanceWithSubject>> = _attendanceHistory

    private val _subjectsList = MutableLiveData<List<SubjectEntity>>(emptyList())
    val subjectsList: LiveData<List<SubjectEntity>> = _subjectsList

    private val _isRefreshing = MutableLiveData<Boolean>(false)
    val isRefreshing: LiveData<Boolean> = _isRefreshing

    init {
        loadData()
    }

    fun refresh(context: android.content.Context, onComplete: ((Boolean, String?) -> Unit)? = null) {
        if (_isRefreshing.value == true) return
        _isRefreshing.value = true
        viewModelScope.launch {
            try {
                val syncResult = com.dileepkumar.smartstudentplanner.data.sync.DataSyncManager.sync(context, studentRepository)
                val student = studentRepository.getActiveStudent()
                refreshStats(student.id)
                _isRefreshing.value = false
                val msg = when (syncResult) {
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success -> syncResult.message
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Error -> syncResult.message
                }
                onComplete?.invoke(syncResult is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success, msg)
            } catch (e: Exception) {
                _isRefreshing.value = false
                onComplete?.invoke(false, e.localizedMessage ?: "Failed to refresh attendance")
            }
        }
    }

    fun loadData() {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            _targetThreshold.value = student.targetAttendance

            // Load subjects
            subjectRepository.getSubjectsForStudent(student.id).collectLatest { list ->
                _subjectsList.value = list
                refreshStats(student.id)
            }
        }

        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            attendanceRepository.getAllAttendanceFlow(student.id).collectLatest { history ->
                _attendanceHistory.value = history
                refreshStats(student.id)
            }
        }
    }

    private suspend fun refreshStats(studentId: String) {
        val statsDeferred = viewModelScope.async(Dispatchers.IO) {
            attendanceRepository.getSubjectAttendanceStatsList(studentId)
        }
        val overallDeferred = viewModelScope.async(Dispatchers.IO) {
            attendanceRepository.getOverallAttendancePercentage(studentId)
        }
        _subjectStats.value = statsDeferred.await()
        _overallPercentage.value = overallDeferred.await()
    }

    fun markAttendance(
        subjectId: String,
        date: String = DateTimeUtils.getTodayDateString(),
        status: String,
        remarks: String? = null
    ) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            attendanceRepository.markAttendance(student.id, subjectId, date, status, remarks)
            refreshStats(student.id)
        }
    }

    fun clearAttendance(subjectId: String, date: String = DateTimeUtils.getTodayDateString()) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            attendanceRepository.clearAttendance(student.id, subjectId, date)
            refreshStats(student.id)
        }
    }
}
