package com.dileepkumar.smartstudentplanner.data.repository

import com.dileepkumar.smartstudentplanner.data.dao.ExamDao
import com.dileepkumar.smartstudentplanner.data.entities.ExamEntity
import com.dileepkumar.smartstudentplanner.data.models.ExamWithSubject
import kotlinx.coroutines.flow.Flow

class ExamRepository(private val examDao: ExamDao) {

    fun getAllExamsFlow(studentId: String): Flow<List<ExamWithSubject>> {
        return examDao.getAllExamsWithSubjectFlow(studentId)
    }

    fun getUpcomingExamsFlow(studentId: String): Flow<List<ExamWithSubject>> {
        return examDao.getUpcomingExamsFlow(studentId, System.currentTimeMillis())
    }

    fun getUpcomingExamsCountFlow(studentId: String): Flow<Int> {
        return examDao.getUpcomingExamsCountFlow(studentId, System.currentTimeMillis())
    }

    suspend fun getUpcomingExamsCount(studentId: String): Int {
        return examDao.getUpcomingExamsCount(studentId, System.currentTimeMillis())
    }

    suspend fun saveExam(exam: ExamEntity) {
        examDao.insert(exam)
    }

    suspend fun updateExam(exam: ExamEntity) {
        examDao.update(exam)
    }

    suspend fun deleteExam(id: String, studentId: String) {
        examDao.deleteById(id, studentId)
    }

    suspend fun getExamById(id: String): ExamEntity? {
        return examDao.getById(id)
    }
}
