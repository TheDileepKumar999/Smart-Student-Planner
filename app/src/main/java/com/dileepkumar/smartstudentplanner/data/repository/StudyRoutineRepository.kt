package com.dileepkumar.smartstudentplanner.data.repository

import com.dileepkumar.smartstudentplanner.data.dao.StudyRoutineDao
import com.dileepkumar.smartstudentplanner.data.entities.StudyRoutineEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

data class StudyRoutineStats(
    val totalPlannedMinutes: Int = 0,
    val completedMinutes: Int = 0,
    val totalSessions: Int = 0,
    val completedSessions: Int = 0,
    val pendingSessions: Int = 0
)

class StudyRoutineRepository(
    private val studyRoutineDao: StudyRoutineDao
) {

    fun getRoutinesForStudentFlow(studentId: String): Flow<List<StudyRoutineEntity>> {
        return studyRoutineDao.getRoutinesForStudentFlow(studentId)
    }

    fun getRoutinesForDayOfWeekFlow(studentId: String, dayOfWeek: Int): Flow<List<StudyRoutineEntity>> {
        return studyRoutineDao.getRoutinesForDayOfWeekFlow(studentId, dayOfWeek)
    }

    fun getRoutinesForDateFlow(studentId: String, startOfDay: Long, endOfDay: Long): Flow<List<StudyRoutineEntity>> {
        return studyRoutineDao.getRoutinesForDateFlow(studentId, startOfDay, endOfDay)
    }

    suspend fun addRoutine(routine: StudyRoutineEntity) = withContext(Dispatchers.IO) {
        studyRoutineDao.insert(routine)
    }

    suspend fun updateRoutine(routine: StudyRoutineEntity) = withContext(Dispatchers.IO) {
        studyRoutineDao.update(routine)
    }

    suspend fun deleteRoutine(routine: StudyRoutineEntity) = withContext(Dispatchers.IO) {
        studyRoutineDao.delete(routine)
    }

    suspend fun deleteRoutineById(id: String) = withContext(Dispatchers.IO) {
        studyRoutineDao.deleteById(id)
    }

    suspend fun setCompletionStatus(id: String, isCompleted: Boolean) = withContext(Dispatchers.IO) {
        studyRoutineDao.updateCompletionStatus(id, isCompleted)
    }

    suspend fun copyDayRoutine(
        studentId: String,
        sourceDayOfWeek: Int,
        targetDayOfWeek: Int,
        targetDate: Long
    ): Int = withContext(Dispatchers.IO) {
        val sourceRoutines = studyRoutineDao.getRoutinesForDayOfWeek(studentId, sourceDayOfWeek)
        if (sourceRoutines.isEmpty()) return@withContext 0

        val newRoutines = sourceRoutines.map { source ->
            source.copy(
                id = UUID.randomUUID().toString(),
                dayOfWeek = targetDayOfWeek,
                date = targetDate,
                isCompleted = false,
                createdAt = System.currentTimeMillis()
            )
        }
        studyRoutineDao.insertAll(newRoutines)
        newRoutines.size
    }

    fun calculateStats(routines: List<StudyRoutineEntity>): StudyRoutineStats {
        val totalSessions = routines.size
        val completedSessions = routines.count { it.isCompleted }
        val pendingSessions = totalSessions - completedSessions
        val totalPlannedMinutes = routines.sumOf { it.durationMinutes }
        val completedMinutes = routines.filter { it.isCompleted }.sumOf { it.durationMinutes }

        return StudyRoutineStats(
            totalPlannedMinutes = totalPlannedMinutes,
            completedMinutes = completedMinutes,
            totalSessions = totalSessions,
            completedSessions = completedSessions,
            pendingSessions = pendingSessions
        )
    }
}
