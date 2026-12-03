package com.dileepkumar.smartstudentplanner.data.repository

import com.dileepkumar.smartstudentplanner.data.dao.StudySessionDao
import com.dileepkumar.smartstudentplanner.data.entities.StudySessionEntity
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import kotlinx.coroutines.flow.Flow

class StudyTimerRepository(private val studySessionDao: StudySessionDao) {

    fun getAllSessionsFlow(studentId: String): Flow<List<StudySessionEntity>> {
        return studySessionDao.getAllSessionsFlow(studentId)
    }

    fun getTodayFocusMinutesFlow(studentId: String): Flow<Int?> {
        val startOfDay = DateTimeUtils.getStartOfTodayMillis()
        return studySessionDao.getTodayFocusMinutesFlow(studentId, startOfDay)
    }

    fun getTotalFocusMinutesFlow(studentId: String): Flow<Int?> {
        return studySessionDao.getTotalFocusMinutesFlow(studentId)
    }

    suspend fun saveSession(session: StudySessionEntity) {
        studySessionDao.insert(session)
    }

    suspend fun deleteSession(session: StudySessionEntity) {
        studySessionDao.delete(session)
    }
}
