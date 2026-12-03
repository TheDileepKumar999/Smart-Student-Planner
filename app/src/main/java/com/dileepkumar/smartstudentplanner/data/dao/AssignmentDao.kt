package com.dileepkumar.smartstudentplanner.data.dao

import androidx.room.*
import com.dileepkumar.smartstudentplanner.data.entities.AssignmentEntity
import com.dileepkumar.smartstudentplanner.data.models.AssignmentWithSubject
import kotlinx.coroutines.flow.Flow

@Dao
interface AssignmentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(assignment: AssignmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(assignments: List<AssignmentEntity>)

    @Update
    suspend fun update(assignment: AssignmentEntity)

    @Delete
    suspend fun delete(assignment: AssignmentEntity)

    @Query("DELETE FROM assignments WHERE id = :id AND studentId = :studentId")
    suspend fun deleteById(id: String, studentId: String)

    @Transaction
    @Query("SELECT * FROM assignments WHERE studentId = :studentId ORDER BY dueDate ASC")
    fun getAllAssignmentsWithSubjectFlow(studentId: String): Flow<List<AssignmentWithSubject>>

    @Transaction
    @Query("SELECT * FROM assignments WHERE studentId = :studentId AND status != 'COMPLETED' ORDER BY dueDate ASC")
    fun getPendingAssignmentsWithSubjectFlow(studentId: String): Flow<List<AssignmentWithSubject>>

    @Transaction
    @Query("SELECT * FROM assignments WHERE studentId = :studentId AND status != 'COMPLETED' AND dueDate < :currentTime ORDER BY dueDate ASC")
    fun getOverdueAssignmentsFlow(studentId: String, currentTime: Long): Flow<List<AssignmentWithSubject>>

    @Transaction
    @Query("SELECT * FROM assignments WHERE studentId = :studentId AND status != 'COMPLETED' AND dueDate BETWEEN :startTime AND :endTime ORDER BY dueDate ASC")
    fun getAssignmentsDueBetweenFlow(studentId: String, startTime: Long, endTime: Long): Flow<List<AssignmentWithSubject>>

    @Query("SELECT COUNT(*) FROM assignments WHERE studentId = :studentId AND status != 'COMPLETED'")
    suspend fun getPendingCount(studentId: String): Int

    @Query("SELECT COUNT(*) FROM assignments WHERE studentId = :studentId AND status != 'COMPLETED'")
    fun getPendingCountFlow(studentId: String): Flow<Int>

    @Query("SELECT * FROM assignments WHERE studentId = :studentId")
    suspend fun getAllRawAssignments(studentId: String): List<AssignmentEntity>

    @Query("SELECT * FROM assignments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AssignmentEntity?

    @Query("UPDATE assignments SET status = :status WHERE id = :id AND studentId = :studentId")
    suspend fun updateStatus(id: String, studentId: String, status: String)
}
