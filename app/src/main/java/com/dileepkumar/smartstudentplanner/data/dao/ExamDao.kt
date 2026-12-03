package com.dileepkumar.smartstudentplanner.data.dao

import androidx.room.*
import com.dileepkumar.smartstudentplanner.data.entities.ExamEntity
import com.dileepkumar.smartstudentplanner.data.models.ExamWithSubject
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(exam: ExamEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exams: List<ExamEntity>)

    @Update
    suspend fun update(exam: ExamEntity)

    @Delete
    suspend fun delete(exam: ExamEntity)

    @Query("DELETE FROM exams WHERE id = :id AND studentId = :studentId")
    suspend fun deleteById(id: String, studentId: String)

    @Transaction
    @Query("SELECT * FROM exams WHERE studentId = :studentId ORDER BY examDate ASC")
    fun getAllExamsWithSubjectFlow(studentId: String): Flow<List<ExamWithSubject>>

    @Transaction
    @Query("SELECT * FROM exams WHERE studentId = :studentId AND examDate >= :currentTime ORDER BY examDate ASC")
    fun getUpcomingExamsFlow(studentId: String, currentTime: Long): Flow<List<ExamWithSubject>>

    @Query("SELECT COUNT(*) FROM exams WHERE studentId = :studentId AND examDate >= :currentTime")
    suspend fun getUpcomingExamsCount(studentId: String, currentTime: Long): Int

    @Query("SELECT COUNT(*) FROM exams WHERE studentId = :studentId AND examDate >= :currentTime")
    fun getUpcomingExamsCountFlow(studentId: String, currentTime: Long): Flow<Int>

    @Query("SELECT * FROM exams WHERE studentId = :studentId")
    suspend fun getAllRawExams(studentId: String): List<ExamEntity>

    @Query("SELECT * FROM exams WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExamEntity?
}
