package com.dileepkumar.smartstudentplanner.data.dao

import androidx.room.*
import com.dileepkumar.smartstudentplanner.data.entities.StudySessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: StudySessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<StudySessionEntity>)

    @Delete
    suspend fun delete(session: StudySessionEntity)

    @Query("SELECT * FROM study_sessions WHERE studentId = :studentId ORDER BY sessionDate DESC")
    fun getAllSessionsFlow(studentId: String): Flow<List<StudySessionEntity>>

    @Query("SELECT SUM(durationMinutes) FROM study_sessions WHERE studentId = :studentId AND sessionDate >= :startOfDayTimestamp")
    fun getTodayFocusMinutesFlow(studentId: String, startOfDayTimestamp: Long): Flow<Int?>

    @Query("SELECT SUM(durationMinutes) FROM study_sessions WHERE studentId = :studentId")
    fun getTotalFocusMinutesFlow(studentId: String): Flow<Int?>

    @Query("SELECT * FROM study_sessions WHERE studentId = :studentId")
    suspend fun getAllRawSessions(studentId: String): List<StudySessionEntity>
}
