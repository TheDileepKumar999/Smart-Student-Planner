package com.dileepkumar.smartstudentplanner.data.dao

import androidx.room.*
import com.dileepkumar.smartstudentplanner.data.entities.StudyAlarmEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyAlarmDao {

    @Query("SELECT * FROM study_alarms WHERE studentId = :studentId ORDER BY hour ASC, minute ASC")
    fun getAlarmsForStudent(studentId: String): Flow<List<StudyAlarmEntity>>

    @Query("SELECT * FROM study_alarms WHERE studentId = :studentId AND isEnabled = 1 ORDER BY hour ASC, minute ASC")
    suspend fun getActiveAlarmsForStudent(studentId: String): List<StudyAlarmEntity>

    @Query("SELECT * FROM study_alarms WHERE isEnabled = 1")
    suspend fun getAllActiveAlarms(): List<StudyAlarmEntity>

    @Query("SELECT * FROM study_alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: Long): StudyAlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: StudyAlarmEntity): Long

    @Update
    suspend fun updateAlarm(alarm: StudyAlarmEntity)

    @Query("UPDATE study_alarms SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun updateAlarmEnabled(id: Long, isEnabled: Boolean)

    @Delete
    suspend fun deleteAlarm(alarm: StudyAlarmEntity)

    @Query("DELETE FROM study_alarms WHERE id = :id")
    suspend fun deleteAlarmById(id: Long)
}
