package com.dileepkumar.smartstudentplanner.viewmodel

import androidx.lifecycle.*
import com.dileepkumar.smartstudentplanner.data.entities.StudentProfileEntity
import com.dileepkumar.smartstudentplanner.data.repository.StudentRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val studentRepository: StudentRepository
) : ViewModel() {

    private val _studentProfile = MutableLiveData<StudentProfileEntity?>()
    val studentProfile: LiveData<StudentProfileEntity?> = _studentProfile

    init {
        observeProfile()
    }

    private fun observeProfile() {
        viewModelScope.launch {
            studentRepository.activeStudentFlow.collectLatest {
                _studentProfile.value = it ?: studentRepository.getActiveStudent()
            }
        }
    }

    fun updateProfile(name: String, college: String?, semester: String?, targetAttendance: Int, onComplete: () -> Unit) {
        viewModelScope.launch {
            val current = studentRepository.getActiveStudent()
            val updated = current.copy(
                name = name.trim().ifBlank { current.name },
                collegeName = college?.trim()?.ifBlank { null },
                semester = semester?.trim()?.ifBlank { null },
                targetAttendance = targetAttendance
            )
            studentRepository.saveOrUpdateStudent(updated)
            onComplete()
        }
    }

    fun updateProfilePhoto(photoPath: String?, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val current = studentRepository.getActiveStudent()
            studentRepository.updateProfilePhoto(current.id, photoPath)
            onComplete()
        }
    }

    fun removeProfilePhoto(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val current = studentRepository.getActiveStudent()
            com.dileepkumar.smartstudentplanner.utils.ImageUtils.deleteProfilePhoto(current.profilePhotoPath)
            studentRepository.updateProfilePhoto(current.id, null)
            onComplete()
        }
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            studentRepository.logout()
            onComplete()
        }
    }
}
