package com.dileepkumar.smartstudentplanner.data.repository

import com.dileepkumar.smartstudentplanner.data.dao.AttendanceDao
import com.dileepkumar.smartstudentplanner.data.dao.SubjectDao
import com.dileepkumar.smartstudentplanner.data.entities.AttendanceRecordEntity
import com.dileepkumar.smartstudentplanner.data.models.AttendanceWithSubject
import com.dileepkumar.smartstudentplanner.data.models.SubjectAttendanceStats
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class AttendanceRepository(
    private val attendanceDao: AttendanceDao,
    private val subjectDao: SubjectDao
) {

    fun getAllAttendanceFlow(studentId: String): Flow<List<AttendanceWithSubject>> {
        return attendanceDao.getAllAttendanceWithSubjectFlow(studentId)
    }

    fun getAttendanceForSubjectFlow(studentId: String, subjectId: String): Flow<List<AttendanceWithSubject>> {
        return attendanceDao.getAttendanceForSubjectFlow(studentId, subjectId)
    }

    suspend fun getAttendanceForDate(studentId: String, date: String): List<AttendanceWithSubject> {
        return attendanceDao.getAttendanceForDate(studentId, date)
    }

    suspend fun markAttendance(
        studentId: String,
        subjectId: String,
        date: String,
        status: String,
        remarks: String? = null
    ) {
        val existing = attendanceDao.getRecord(studentId, subjectId, date)
        val record = existing?.copy(status = status, remarks = remarks) ?: AttendanceRecordEntity(
            id = UUID.randomUUID().toString(),
            studentId = studentId,
            subjectId = subjectId,
            date = date,
            status = status,
            remarks = remarks
        )
        attendanceDao.insertOrUpdate(record)
    }

    suspend fun clearAttendance(studentId: String, subjectId: String, date: String) {
        attendanceDao.deleteBySubjectAndDate(studentId, subjectId, date)
    }

    suspend fun getSubjectAttendanceStatsList(studentId: String): List<SubjectAttendanceStats> {
        val subjects = subjectDao.getSubjectsListForStudent(studentId)
        val countRows = attendanceDao.getAttendanceCountsGroupedBySubject(studentId)
        val groupedCounts = countRows.groupBy { it.subjectId }

        return subjects.map { subject ->
            val rows = groupedCounts[subject.id].orEmpty()
            val present = rows.find { it.status == "PRESENT" }?.count ?: 0
            val absent = rows.find { it.status == "ABSENT" }?.count ?: 0
            val leave = rows.find { it.status == "LEAVE" }?.count ?: 0
            val effectiveTotal = present + absent
            val percentage = if (effectiveTotal > 0) {
                (present.toFloat() / effectiveTotal.toFloat()) * 100f
            } else {
                100f
            }

            SubjectAttendanceStats(
                subjectId = subject.id,
                subjectName = subject.name,
                subjectColor = subject.colorHex,
                totalClasses = present + absent + leave,
                presentCount = present,
                absentCount = absent,
                leaveCount = leave,
                percentage = percentage
            )
        }
    }

    suspend fun getOverallAttendancePercentage(studentId: String): Float {
        val rows = attendanceDao.getOverallAttendanceCountsGrouped(studentId)
        val totalPresent = rows.find { it.status == "PRESENT" }?.count ?: 0
        val totalAbsent = rows.find { it.status == "ABSENT" }?.count ?: 0
        val effective = totalPresent + totalAbsent
        return if (effective > 0) {
            (totalPresent.toFloat() / effective.toFloat()) * 100f
        } else {
            100f
        }
    }
}
