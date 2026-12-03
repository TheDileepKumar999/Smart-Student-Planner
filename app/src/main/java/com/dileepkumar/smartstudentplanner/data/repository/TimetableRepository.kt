package com.dileepkumar.smartstudentplanner.data.repository

import com.dileepkumar.smartstudentplanner.data.dao.TimetableDao
import com.dileepkumar.smartstudentplanner.data.entities.TimetableSlotEntity
import com.dileepkumar.smartstudentplanner.data.models.TimetableSlotWithSubject
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TimetableRepository(private val timetableDao: TimetableDao) {

    fun getSlotsForDayFlow(studentId: String, dayOfWeek: Int): Flow<List<TimetableSlotWithSubject>> {
        return timetableDao.getSlotsForDayWithSubjectFlow(studentId, dayOfWeek)
    }

    suspend fun getSlotsForDay(studentId: String, dayOfWeek: Int): List<TimetableSlotWithSubject> {
        return timetableDao.getSlotsForDayWithSubject(studentId, dayOfWeek)
    }

    fun getAllSlotsFlow(studentId: String): Flow<List<TimetableSlotWithSubject>> {
        return timetableDao.getAllSlotsWithSubjectFlow(studentId)
    }

    suspend fun getAllSlots(studentId: String): List<TimetableSlotWithSubject> {
        return timetableDao.getAllSlotsWithSubject(studentId)
    }

    suspend fun saveSlot(slot: TimetableSlotEntity) {
        timetableDao.insertSlot(slot)
    }

    suspend fun updateSlot(slot: TimetableSlotEntity) {
        timetableDao.updateSlot(slot)
    }

    suspend fun deleteSlot(id: String, studentId: String) {
        timetableDao.deleteSlotById(id, studentId)
    }

    suspend fun checkOverlap(
        studentId: String,
        dayOfWeek: Int,
        startTime: String,
        endTime: String,
        excludeSlotId: String = ""
    ): List<TimetableSlotEntity> {
        return timetableDao.findOverlappingSlots(studentId, dayOfWeek, startTime, endTime, excludeSlotId)
    }

    suspend fun copyDaySchedule(studentId: String, fromDay: Int, toDay: Int) {
        val sourceSlots = timetableDao.getSlotsForDayWithSubject(studentId, fromDay)
        // Clear destination day
        timetableDao.deleteSlotsForDay(studentId, toDay)
        // Insert copied slots with new UUIDs and target dayOfWeek
        val newSlots = sourceSlots.map { item ->
            item.slot.copy(
                id = UUID.randomUUID().toString(),
                dayOfWeek = toDay,
                createdAt = System.currentTimeMillis()
            )
        }
        timetableDao.insertAll(newSlots)
    }

    suspend fun setDayHoliday(studentId: String, dayOfWeek: Int, isHoliday: Boolean) {
        timetableDao.setDayHoliday(studentId, dayOfWeek, isHoliday)
    }
}
