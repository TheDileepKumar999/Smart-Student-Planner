package com.dileepkumar.smartstudentplanner.data.repository

import com.dileepkumar.smartstudentplanner.data.dao.AssignmentDao
import com.dileepkumar.smartstudentplanner.data.entities.AssignmentEntity
import com.dileepkumar.smartstudentplanner.data.models.AssignmentWithSubject
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import kotlinx.coroutines.flow.Flow

class AssignmentRepository(private val assignmentDao: AssignmentDao) {

    fun getAllAssignmentsFlow(studentId: String): Flow<List<AssignmentWithSubject>> {
        return assignmentDao.getAllAssignmentsWithSubjectFlow(studentId)
    }

    fun getPendingAssignmentsFlow(studentId: String): Flow<List<AssignmentWithSubject>> {
        return assignmentDao.getPendingAssignmentsWithSubjectFlow(studentId)
    }

    fun getOverdueAssignmentsFlow(studentId: String): Flow<List<AssignmentWithSubject>> {
        return assignmentDao.getOverdueAssignmentsFlow(studentId, System.currentTimeMillis())
    }

    fun getDueTomorrowAssignmentsFlow(studentId: String): Flow<List<AssignmentWithSubject>> {
        val startTomorrow = DateTimeUtils.getStartOfTomorrowMillis()
        val endTomorrow = DateTimeUtils.getEndOfTomorrowMillis()
        return assignmentDao.getAssignmentsDueBetweenFlow(studentId, startTomorrow, endTomorrow)
    }

    fun getPendingCountFlow(studentId: String): Flow<Int> {
        return assignmentDao.getPendingCountFlow(studentId)
    }

    suspend fun getPendingCount(studentId: String): Int {
        return assignmentDao.getPendingCount(studentId)
    }

    suspend fun saveAssignment(assignment: AssignmentEntity) {
        assignmentDao.insert(assignment)
    }

    suspend fun updateAssignment(assignment: AssignmentEntity) {
        assignmentDao.update(assignment)
    }

    suspend fun updateStatus(id: String, studentId: String, status: String) {
        assignmentDao.updateStatus(id, studentId, status)
    }

    suspend fun deleteAssignment(id: String, studentId: String) {
        assignmentDao.deleteById(id, studentId)
    }

    suspend fun getAssignmentById(id: String): AssignmentEntity? {
        return assignmentDao.getById(id)
    }
}
