package com.dileepkumar.smartstudentplanner.viewmodel

import androidx.lifecycle.*
import com.dileepkumar.smartstudentplanner.data.entities.AssignmentEntity
import com.dileepkumar.smartstudentplanner.data.entities.ExamEntity
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.data.models.AssignmentWithSubject
import com.dileepkumar.smartstudentplanner.data.models.ExamWithSubject
import com.dileepkumar.smartstudentplanner.data.repository.AssignmentRepository
import com.dileepkumar.smartstudentplanner.data.repository.ExamRepository
import com.dileepkumar.smartstudentplanner.data.repository.StudentRepository
import com.dileepkumar.smartstudentplanner.data.repository.SubjectRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.UUID

class TaskViewModel(
    private val studentRepository: StudentRepository,
    private val assignmentRepository: AssignmentRepository,
    private val examRepository: ExamRepository,
    private val subjectRepository: SubjectRepository
) : ViewModel() {

    private val _assignments = MutableLiveData<List<AssignmentWithSubject>>(emptyList())
    val assignments: LiveData<List<AssignmentWithSubject>> = _assignments

    private val _exams = MutableLiveData<List<ExamWithSubject>>(emptyList())
    val exams: LiveData<List<ExamWithSubject>> = _exams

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
                loadData()
                _isRefreshing.value = false
                val msg = when (syncResult) {
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success -> syncResult.message
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Error -> syncResult.message
                }
                onComplete?.invoke(syncResult is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success, msg)
            } catch (e: Exception) {
                _isRefreshing.value = false
                onComplete?.invoke(false, e.localizedMessage ?: "Failed to refresh tasks")
            }
        }
    }

    private fun loadData() {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            subjectRepository.getSubjectsForStudent(student.id).collectLatest { list ->
                _subjectsList.value = list
            }
        }

        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            assignmentRepository.getAllAssignmentsFlow(student.id).collectLatest { list ->
                _assignments.value = list
            }
        }

        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            examRepository.getAllExamsFlow(student.id).collectLatest { list ->
                _exams.value = list
            }
        }
    }

    // Assignment actions
    fun saveAssignment(
        id: String?,
        subjectId: String,
        title: String,
        description: String?,
        dueDate: Long,
        priority: String,
        status: String = "PENDING",
        onComplete: (Boolean, String?) -> Unit
    ) {
        if (title.isBlank()) {
            onComplete(false, "Title cannot be empty.")
            return
        }

        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            val assignment = AssignmentEntity(
                id = id ?: UUID.randomUUID().toString(),
                studentId = student.id,
                subjectId = subjectId,
                title = title.trim(),
                description = description?.trim()?.ifBlank { null },
                dueDate = dueDate,
                priority = priority,
                status = status,
                createdAt = System.currentTimeMillis()
            )
            assignmentRepository.saveAssignment(assignment)
            onComplete(true, null)
        }
    }

    fun toggleAssignmentStatus(assignment: AssignmentEntity) {
        val newStatus = if (assignment.status == "COMPLETED") "PENDING" else "COMPLETED"
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            assignmentRepository.updateStatus(assignment.id, student.id, newStatus)
        }
    }

    fun deleteAssignment(id: String) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            assignmentRepository.deleteAssignment(id, student.id)
        }
    }

    // Exam actions
    fun saveExam(
        id: String?,
        subjectId: String,
        title: String,
        examDate: Long,
        durationMinutes: Int,
        roomNumber: String?,
        notes: String?,
        onComplete: (Boolean, String?) -> Unit
    ) {
        if (title.isBlank()) {
            onComplete(false, "Exam title cannot be empty.")
            return
        }

        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            val exam = ExamEntity(
                id = id ?: UUID.randomUUID().toString(),
                studentId = student.id,
                subjectId = subjectId,
                title = title.trim(),
                examDate = examDate,
                durationMinutes = durationMinutes,
                roomNumber = roomNumber?.trim()?.ifBlank { null },
                notes = notes?.trim()?.ifBlank { null },
                createdAt = System.currentTimeMillis()
            )
            examRepository.saveExam(exam)
            onComplete(true, null)
        }
    }

    fun deleteExam(id: String) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            examRepository.deleteExam(id, student.id)
        }
    }
}
