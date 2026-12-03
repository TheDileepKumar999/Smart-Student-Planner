package com.dileepkumar.smartstudentplanner.viewmodel

import androidx.lifecycle.*
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.data.repository.StudentRepository
import com.dileepkumar.smartstudentplanner.data.repository.SubjectRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class SubjectViewModel(
    private val studentRepository: StudentRepository,
    private val subjectRepository: SubjectRepository
) : ViewModel() {

    private val _subjects = MutableLiveData<List<SubjectEntity>>(emptyList())
    val subjects: LiveData<List<SubjectEntity>> = _subjects

    private val _isRefreshing = MutableLiveData<Boolean>(false)
    val isRefreshing: LiveData<Boolean> = _isRefreshing

    private val searchQuery = MutableStateFlow("")

    init {
        observeSubjects()
    }

    fun refresh(context: android.content.Context, onComplete: ((Boolean, String?) -> Unit)? = null) {
        if (_isRefreshing.value == true) return
        _isRefreshing.value = true
        viewModelScope.launch {
            try {
                val syncResult = com.dileepkumar.smartstudentplanner.data.sync.DataSyncManager.sync(context, studentRepository)
                val student = studentRepository.getActiveStudent()
                val freshList = subjectRepository.getSubjectsList(student.id)
                _subjects.value = freshList
                _isRefreshing.value = false
                val msg = when (syncResult) {
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success -> syncResult.message
                    is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Error -> syncResult.message
                }
                onComplete?.invoke(syncResult is com.dileepkumar.smartstudentplanner.data.sync.SyncResult.Success, msg)
            } catch (e: Exception) {
                _isRefreshing.value = false
                onComplete?.invoke(false, e.localizedMessage ?: "Failed to refresh subjects")
            }
        }
    }

    private fun observeSubjects() {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            searchQuery.flatMapLatest { query ->
                if (query.isBlank()) {
                    subjectRepository.getSubjectsForStudent(student.id)
                } else {
                    subjectRepository.searchSubjects(student.id, query)
                }
            }.collectLatest { list ->
                _subjects.value = list
            }
        }
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun saveSubject(
        id: String?,
        name: String,
        code: String?,
        teacher: String?,
        room: String?,
        colorHex: String,
        notes: String?,
        onComplete: (Boolean, String?) -> Unit
    ) {
        if (name.isBlank()) {
            onComplete(false, "Subject name cannot be empty.")
            return
        }

        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            val existingSubjects = subjectRepository.getSubjectsList(student.id)
            val trimmedName = name.trim()
            if (existingSubjects.any { it.id != id && it.name.trim().equals(trimmedName, ignoreCase = true) }) {
                onComplete(false, "Subject \"$trimmedName\" already exists.")
                return@launch
            }
            val subjectId = id ?: UUID.randomUUID().toString()
            val subject = SubjectEntity(
                id = subjectId,
                studentId = student.id,
                name = name.trim(),
                code = code?.trim()?.ifBlank { null },
                teacherName = teacher?.trim()?.ifBlank { null },
                roomNumber = room?.trim()?.ifBlank { null },
                colorHex = colorHex,
                notes = notes?.trim()?.ifBlank { null },
                createdAt = System.currentTimeMillis()
            )
            subjectRepository.saveSubject(subject)
            onComplete(true, null)
        }
    }

    fun deleteSubject(id: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            val student = studentRepository.getActiveStudent()
            subjectRepository.deleteSubject(id, student.id)
            onComplete()
        }
    }
}
