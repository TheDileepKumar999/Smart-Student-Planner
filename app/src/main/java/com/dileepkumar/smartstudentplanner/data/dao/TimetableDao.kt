package com.dileepkumar.smartstudentplanner.data.dao

import androidx.room.*
import com.dileepkumar.smartstudentplanner.data.entities.TimetableSlotEntity
import com.dileepkumar.smartstudentplanner.data.models.TimetableSlotWithSubject
import kotlinx.coroutines.flow.Flow

@Dao
interface TimetableDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSlot(slot: TimetableSlotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(slots: List<TimetableSlotEntity>)

    @Update
    suspend fun updateSlot(slot: TimetableSlotEntity)

    @Delete
    suspend fun deleteSlot(slot: TimetableSlotEntity)

    @Query("DELETE FROM timetable_slots WHERE id = :id AND studentId = :studentId")
    suspend fun deleteSlotById(id: String, studentId: String)

    @Query("DELETE FROM timetable_slots WHERE studentId = :studentId AND dayOfWeek = :dayOfWeek")
    suspend fun deleteSlotsForDay(studentId: String, dayOfWeek: Int)

    @Transaction
    @Query("SELECT * FROM timetable_slots WHERE studentId = :studentId AND dayOfWeek = :dayOfWeek ORDER BY startTime ASC")
    fun getSlotsForDayWithSubjectFlow(studentId: String, dayOfWeek: Int): Flow<List<TimetableSlotWithSubject>>

    @Transaction
    @Query("SELECT * FROM timetable_slots WHERE studentId = :studentId AND dayOfWeek = :dayOfWeek ORDER BY startTime ASC")
    suspend fun getSlotsForDayWithSubject(studentId: String, dayOfWeek: Int): List<TimetableSlotWithSubject>

    @Transaction
    @Query("SELECT * FROM timetable_slots WHERE studentId = :studentId ORDER BY dayOfWeek ASC, startTime ASC")
    fun getAllSlotsWithSubjectFlow(studentId: String): Flow<List<TimetableSlotWithSubject>>

    @Transaction
    @Query("SELECT * FROM timetable_slots WHERE studentId = :studentId ORDER BY dayOfWeek ASC, startTime ASC")
    suspend fun getAllSlotsWithSubject(studentId: String): List<TimetableSlotWithSubject>

    @Query("SELECT * FROM timetable_slots WHERE studentId = :studentId")
    suspend fun getAllRawSlots(studentId: String): List<TimetableSlotEntity>

    @Query("SELECT * FROM timetable_slots WHERE id = :id LIMIT 1")
    suspend fun getSlotById(id: String): TimetableSlotEntity?

    @Transaction
    @Query("SELECT * FROM timetable_slots WHERE id = :id LIMIT 1")
    suspend fun getSlotWithSubjectById(id: String): TimetableSlotWithSubject?

    @Query("""
        SELECT * FROM timetable_slots 
        WHERE studentId = :studentId 
        AND dayOfWeek = :dayOfWeek 
        AND id != :excludeSlotId 
        AND isHoliday = 0
        AND ((startTime < :endTime AND endTime > :startTime))
    """)
    suspend fun findOverlappingSlots(
        studentId: String,
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        excludeSlotId: String = ""
    ): List<TimetableSlotEntity>

    @Query("UPDATE timetable_slots SET isHoliday = :isHoliday WHERE studentId = :studentId AND dayOfWeek = :dayOfWeek")
    suspend fun setDayHoliday(studentId: String, dayOfWeek: Int, isHoliday: Boolean)
}
