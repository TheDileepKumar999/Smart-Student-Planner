package com.dileepkumar.smartstudentplanner.data.dao

import androidx.room.*
import com.dileepkumar.smartstudentplanner.data.entities.StudyRoutineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyRoutineDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(routine: StudyRoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(routines: List<StudyRoutineEntity>)

    @Update
    suspend fun update(routine: StudyRoutineEntity)

    @Delete
    suspend fun delete(routine: StudyRoutineEntity)

    @Query("DELETE FROM study_routines WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE study_routines SET isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateCompletionStatus(id: String, isCompleted: Boolean)

    @Query("SELECT * FROM study_routines WHERE studentId = :studentId ORDER BY startTime ASC")
    fun getRoutinesForStudentFlow(studentId: String): Flow<List<StudyRoutineEntity>>

    @Query("SELECT * FROM study_routines WHERE studentId = :studentId AND dayOfWeek = :dayOfWeek ORDER BY startTime ASC")
    fun getRoutinesForDayOfWeekFlow(studentId: String, dayOfWeek: Int): Flow<List<StudyRoutineEntity>>

    @Query("SELECT * FROM study_routines WHERE studentId = :studentId AND dayOfWeek = :dayOfWeek ORDER BY startTime ASC")
    suspend fun getRoutinesForDayOfWeek(studentId: String, dayOfWeek: Int): List<StudyRoutineEntity>

    @Query("SELECT * FROM study_routines WHERE studentId = :studentId AND date >= :startOfDay AND date <= :endOfDay ORDER BY startTime ASC")
    fun getRoutinesForDateFlow(studentId: String, startOfDay: Long, endOfDay: Long): Flow<List<StudyRoutineEntity>>

    @Query("SELECT * FROM study_routines WHERE studentId = :studentId")
    suspend fun getAllRoutines(studentId: String): List<StudyRoutineEntity>
}
