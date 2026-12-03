package com.dileepkumar.smartstudentplanner.data.dao

import androidx.room.*
import com.dileepkumar.smartstudentplanner.data.entities.StudentProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(student: StudentProfileEntity)

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    fun getStudentByIdFlow(id: String): Flow<StudentProfileEntity?>

    @Query("SELECT * FROM students WHERE id = :id LIMIT 1")
    suspend fun getStudentById(id: String): StudentProfileEntity?

    @Query("SELECT * FROM students WHERE email = :email LIMIT 1")
    suspend fun getStudentByEmail(email: String): StudentProfileEntity?

    @Query("SELECT * FROM students WHERE email = :email AND password = :password LIMIT 1")
    suspend fun authenticateStudent(email: String, password: String): StudentProfileEntity?

    @Query("UPDATE students SET password = :newPassword WHERE email = :email")
    suspend fun updatePassword(email: String, newPassword: String)

    @Query("UPDATE students SET profilePhotoPath = :photoPath WHERE id = :studentId")
    suspend fun updateProfilePhoto(studentId: String, photoPath: String?)

    @Query("SELECT * FROM students ORDER BY createdAt DESC LIMIT 1")
    suspend fun getActiveStudent(): StudentProfileEntity?

    @Query("SELECT * FROM students ORDER BY createdAt DESC LIMIT 1")
    fun getActiveStudentFlow(): Flow<StudentProfileEntity?>

    @Delete
    suspend fun delete(student: StudentProfileEntity)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteById(id: String)
}
