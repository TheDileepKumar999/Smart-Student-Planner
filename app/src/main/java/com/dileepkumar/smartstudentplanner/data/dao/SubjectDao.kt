package com.dileepkumar.smartstudentplanner.data.dao

import androidx.room.*
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subject: SubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subjects: List<SubjectEntity>)

    @Update
    suspend fun update(subject: SubjectEntity)

    @Delete
    suspend fun delete(subject: SubjectEntity)

    @Query("DELETE FROM subjects WHERE id = :id AND studentId = :studentId")
    suspend fun deleteById(id: String, studentId: String)

    @Query("SELECT * FROM subjects WHERE studentId = :studentId AND isDeleted = 0 ORDER BY name ASC")
    fun getSubjectsForStudent(studentId: String): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE studentId = :studentId AND isDeleted = 0 ORDER BY name ASC")
    suspend fun getSubjectsListForStudent(studentId: String): List<SubjectEntity>

    @Query("SELECT * FROM subjects WHERE id = :id LIMIT 1")
    suspend fun getSubjectById(id: String): SubjectEntity?

    @Query("SELECT * FROM subjects WHERE id = :id LIMIT 1")
    fun getSubjectByIdFlow(id: String): Flow<SubjectEntity?>

    @Query("SELECT * FROM subjects WHERE studentId = :studentId AND isDeleted = 0 AND name LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchSubjects(studentId: String, query: String): Flow<List<SubjectEntity>>

    @Query("SELECT COUNT(*) FROM subjects WHERE studentId = :studentId AND isDeleted = 0")
    suspend fun getSubjectCount(studentId: String): Int
}
