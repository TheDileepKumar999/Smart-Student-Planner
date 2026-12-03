package com.dileepkumar.smartstudentplanner.data.repository

import com.dileepkumar.smartstudentplanner.data.dao.StudentProfileDao
import com.dileepkumar.smartstudentplanner.data.entities.StudentProfileEntity
import com.dileepkumar.smartstudentplanner.utils.Constants
import com.dileepkumar.smartstudentplanner.utils.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class StudentRepository(
    private val studentDao: StudentProfileDao,
    private val preferencesRepository: PreferencesRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeStudentFlow: Flow<StudentProfileEntity?> = preferencesRepository.activeStudentIdFlow
        .flatMapLatest { id ->
            if (id.isNotBlank()) {
                studentDao.getStudentByIdFlow(id)
            } else {
                studentDao.getActiveStudentFlow()
            }
        }
        .map { student ->
            student ?: studentDao.getActiveStudent()
        }
        .distinctUntilChanged()

    @Volatile
    private var cachedStudent: StudentProfileEntity? = null

    suspend fun getActiveStudent(): StudentProfileEntity = withContext(Dispatchers.IO) {
        val activeId = preferencesRepository.activeStudentIdFlow.first()
        var student = if (activeId.isNotBlank()) {
            studentDao.getStudentById(activeId)
        } else null

        if (student == null) {
            student = studentDao.getActiveStudent()
        }

        if (student == null) {
            // Seed a default guest profile for instant offline use
            student = StudentProfileEntity(
                id = Constants.DEFAULT_GUEST_ID,
                name = Constants.DEFAULT_GUEST_NAME,
                email = "guest@studenfy.app",
                password = "",
                isGuest = true,
                targetAttendance = 75
            )
            studentDao.insertOrUpdate(student)
            preferencesRepository.setActiveStudentId(student.id)
        }
        cachedStudent = student
        student
    }

    suspend fun saveOrUpdateStudent(student: StudentProfileEntity) = withContext(Dispatchers.IO) {
        studentDao.insertOrUpdate(student)
        cachedStudent = student
        preferencesRepository.setActiveStudentId(student.id)
    }

    suspend fun updateProfilePhoto(studentId: String, photoPath: String?) = withContext(Dispatchers.IO) {
        studentDao.updateProfilePhoto(studentId, photoPath)
        val updated = studentDao.getStudentById(studentId)
        cachedStudent = updated ?: cachedStudent?.copy(profilePhotoPath = photoPath)
        photoPath?.let { ImageUtils.evictBitmapFromCache(it) }
    }

    suspend fun getStudentById(id: String): StudentProfileEntity? = withContext(Dispatchers.IO) {
        studentDao.getStudentById(id)
    }

    suspend fun registerStudent(name: String, email: String, pass: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val normalizedEmail = email.trim().lowercase()
            val existing = studentDao.getStudentByEmail(normalizedEmail)
            if (existing != null && !existing.isGuest) {
                return@withContext Result.failure(IllegalArgumentException("An account with this email already exists."))
            }

            val uid = UUID.randomUUID().toString()
            val profile = StudentProfileEntity(
                id = uid,
                name = name.trim(),
                email = normalizedEmail,
                password = pass,
                isGuest = false,
                lastSyncTime = System.currentTimeMillis()
            )
            studentDao.insertOrUpdate(profile)
            cachedStudent = profile
            preferencesRepository.setActiveStudentId(uid)
            Result.success(uid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginStudent(email: String, pass: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val normalizedEmail = email.trim().lowercase()
            val authenticated = studentDao.authenticateStudent(normalizedEmail, pass)
            if (authenticated != null) {
                cachedStudent = authenticated
                preferencesRepository.setActiveStudentId(authenticated.id)
                return@withContext Result.success(authenticated.id)
            }

            // Check if email exists to give a helpful message
            val studentExists = studentDao.getStudentByEmail(normalizedEmail)
            if (studentExists != null) {
                Result.failure(IllegalArgumentException("Incorrect password."))
            } else {
                Result.failure(IllegalArgumentException("No account found with this email. Please sign up."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetPassword(email: String, newPass: String = "123456"): Result<String> = withContext(Dispatchers.IO) {
        try {
            val normalizedEmail = email.trim().lowercase()
            val student = studentDao.getStudentByEmail(normalizedEmail)
            if (student != null) {
                studentDao.updatePassword(normalizedEmail, newPass)
                if (cachedStudent?.id == student.id) {
                    cachedStudent = cachedStudent?.copy(password = newPass)
                }
                Result.success("Password reset successfully! Your new password is: $newPass")
            } else {
                Result.failure(IllegalArgumentException("No account found with email: $email"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        // Reset active student to guest or default
        val guest = studentDao.getStudentById(Constants.DEFAULT_GUEST_ID) ?: StudentProfileEntity(
            id = Constants.DEFAULT_GUEST_ID,
            name = Constants.DEFAULT_GUEST_NAME,
            email = "guest@studenfy.app",
            password = "",
            isGuest = true,
            targetAttendance = 75
        )
        studentDao.insertOrUpdate(guest)
        cachedStudent = guest
        preferencesRepository.setActiveStudentId(guest.id)
    }

    suspend fun deleteStudent(studentId: String) = withContext(Dispatchers.IO) {
        if (cachedStudent?.id == studentId) {
            cachedStudent = null
        }
        studentDao.deleteById(studentId)
    }
}
