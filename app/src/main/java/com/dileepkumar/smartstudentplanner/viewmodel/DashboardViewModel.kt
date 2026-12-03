package com.dileepkumar.smartstudentplanner.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.*
import com.dileepkumar.smartstudentplanner.data.entities.StudentProfileEntity
import com.dileepkumar.smartstudentplanner.data.entities.StudyMaterialEntity
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.data.models.*
import com.dileepkumar.smartstudentplanner.data.repository.*
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class DashboardUiState(
    val student: StudentProfileEntity? = null,
    val todayClasses: List<TimetableSlotWithSubject> = emptyList(),
    val nextClass: TimetableSlotWithSubject? = null,
    val totalClassesToday: Int = 0,
    val attendancePercentage: Float = 100f,
    val pendingAssignmentsCount: Int = 0,
    val upcomingExamsCount: Int = 0,
    val tomorrowClasses: List<TimetableSlotWithSubject> = emptyList(),
    val isHolidayToday: Boolean = false,
    val studyMaterials: List<StudyMaterialEntity> = emptyList(),
    val allSubjects: List<SubjectEntity> = emptyList(),
    val categories: List<String> = listOf("All"),
    val selectedCategory: String = "All",
    val searchQuery: String = "",
    val isLoading: Boolean = true
)

class DashboardViewModel(
    private val studentRepository: StudentRepository,
    private val timetableRepository: TimetableRepository,
    private val attendanceRepository: AttendanceRepository,
    private val assignmentRepository: AssignmentRepository,
    private val examRepository: ExamRepository,
    private val studyMaterialRepository: StudyMaterialRepository,
    private val subjectRepository: SubjectRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableLiveData<DashboardUiState>(DashboardUiState())
    val uiState: LiveData<DashboardUiState> = _uiState

    private val _isRefreshing = MutableLiveData<Boolean>(false)
    val isRefreshing: LiveData<Boolean> = _isRefreshing

    private var rawMaterialsList: List<StudyMaterialEntity> = emptyList()

    init {
        loadDashboardData(showLoadingIndicator = true)
        observeActiveStudent()
        observeStudyMaterials()
    }

    fun refresh(context: Context, onComplete: ((Boolean, String?) -> Unit)? = null) {
        if (_isRefreshing.value == true) return
        _isRefreshing.value = true
        viewModelScope.launch {
            try {
                val syncResult = com.dileepkumar.smartstudentplanner.data.sync.DataSyncManager.sync(context, studentRepository)
                loadDashboardData(showLoadingIndicator = false)
                _isRefreshing.value = false
                val msg = when (syncResult) {
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success -> syncResult.message
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Error -> syncResult.message
                }
                onComplete?.invoke(syncResult is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success, msg)
            } catch (e: Exception) {
                _isRefreshing.value = false
                onComplete?.invoke(false, e.localizedMessage ?: "Failed to refresh")
            }
        }
    }

    private fun observeActiveStudent() {
        viewModelScope.launch {
            studentRepository.activeStudentFlow.collectLatest { student ->
                if (student != null) {
                    _uiState.value = _uiState.value?.copy(student = student)
                }
            }
        }
    }

    fun loadDashboardData(showLoadingIndicator: Boolean = false) {
        viewModelScope.launch {
            if (showLoadingIndicator) {
                _uiState.value = _uiState.value?.copy(isLoading = true)
            }

            val student = studentRepository.getActiveStudent()
            val todayDow = DateTimeUtils.getTodayDayOfWeek()
            val tomorrowDow = DateTimeUtils.getTomorrowDayOfWeek()

            val todaySlotsDeferred = async(Dispatchers.IO) { timetableRepository.getSlotsForDay(student.id, todayDow) }
            val tomorrowSlotsDeferred = async(Dispatchers.IO) { timetableRepository.getSlotsForDay(student.id, tomorrowDow) }
            val attendanceDeferred = async(Dispatchers.IO) { attendanceRepository.getOverallAttendancePercentage(student.id) }
            val pendingCountDeferred = async(Dispatchers.IO) { assignmentRepository.getPendingCount(student.id) }
            val upcomingExamsDeferred = async(Dispatchers.IO) { examRepository.getUpcomingExamsCount(student.id) }
            val subjectsDeferred = async(Dispatchers.IO) { subjectRepository.getSubjectsList(student.id) }

            val todaySlots = todaySlotsDeferred.await()
            val tomorrowSlots = tomorrowSlotsDeferred.await().filter { !it.slot.isHoliday }
            val attendancePercentage = attendanceDeferred.await()
            val pendingCount = pendingCountDeferred.await()
            val upcomingExams = upcomingExamsDeferred.await()
            val subjects = subjectsDeferred.await()

            val isHoliday = todaySlots.any { it.slot.isHoliday }
            val activeClasses = todaySlots.filter { !it.slot.isHoliday }

            // Find next class: first class whose endTime is in the future
            val nextClass = activeClasses.firstOrNull { slotWithSub ->
                !DateTimeUtils.isTimeInPast(slotWithSub.slot.endTime)
            }

            _uiState.value = _uiState.value?.copy(
                student = student,
                todayClasses = activeClasses,
                nextClass = nextClass,
                totalClassesToday = activeClasses.size,
                attendancePercentage = attendancePercentage,
                pendingAssignmentsCount = pendingCount,
                upcomingExamsCount = upcomingExams,
                tomorrowClasses = tomorrowSlots,
                allSubjects = subjects,
                isHolidayToday = isHoliday,
                isLoading = false
            )

            applyMaterialsFilter()
        }
    }

    private fun observeStudyMaterials() {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            studyMaterialRepository.getMaterialsFlow(student.id).collectLatest { materials ->
                rawMaterialsList = materials
                val dynamicCategories = mutableListOf("All")
                val uniqueCategories = materials.map { it.subjectName }.filter { it.isNotBlank() }.distinct()
                dynamicCategories.addAll(uniqueCategories)

                _uiState.value = _uiState.value?.copy(categories = dynamicCategories)
                applyMaterialsFilter()
            }
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value?.copy(searchQuery = query)
        applyMaterialsFilter()
    }

    fun setSelectedCategory(category: String) {
        _uiState.value = _uiState.value?.copy(selectedCategory = category)
        applyMaterialsFilter()
    }

    private fun applyMaterialsFilter() {
        val currentState = _uiState.value ?: return
        val category = currentState.selectedCategory
        val query = currentState.searchQuery.trim().lowercase()

        var filtered = rawMaterialsList

        if (category != "All") {
            filtered = filtered.filter { it.subjectName.equals(category, ignoreCase = true) }
        }

        if (query.isNotEmpty()) {
            filtered = filtered.filter {
                it.title.lowercase().contains(query) || it.subjectName.lowercase().contains(query)
            }
        }

        _uiState.value = currentState.copy(studyMaterials = filtered)
    }

    fun uploadDocument(
        context: Context,
        uri: Uri,
        subjectName: String,
        subjectColor: String,
        onProgress: ((Int) -> Unit)? = null,
        onResult: (Result<StudyMaterialEntity>) -> Unit
    ) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            val result = studyMaterialRepository.saveDocumentFromUri(
                context = context,
                studentId = student.id,
                uri = uri,
                assignedSubjectName = subjectName,
                assignedSubjectColor = subjectColor,
                onProgress = onProgress
            )
            onResult(result)
        }
    }

    fun uploadPdf(
        context: Context,
        uri: Uri,
        subjectName: String,
        subjectColor: String,
        onResult: (Result<StudyMaterialEntity>) -> Unit
    ) {
        uploadDocument(context, uri, subjectName, subjectColor, null, onResult)
    }

    fun updateMaterialTitleAndSubject(
        id: String,
        newTitle: String,
        newSubjectName: String,
        newSubjectColor: String
    ) {
        viewModelScope.launch {
            studyMaterialRepository.updateTitleAndSubject(id, newTitle, newSubjectName, newSubjectColor)
        }
    }

    fun deleteMaterial(material: StudyMaterialEntity) {
        viewModelScope.launch {
            studyMaterialRepository.deleteMaterial(material)
        }
    }
}
