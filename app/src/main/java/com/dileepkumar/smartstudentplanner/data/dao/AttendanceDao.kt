package com.dileepkumar.smartstudentplanner.data.dao

import androidx.room.*
import com.dileepkumar.smartstudentplanner.data.entities.AttendanceRecordEntity
import com.dileepkumar.smartstudentplanner.data.models.AttendanceWithSubject
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(record: AttendanceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<AttendanceRecordEntity>)

    @Delete
    suspend fun delete(record: AttendanceRecordEntity)

    @Query("DELETE FROM attendance_records WHERE studentId = :studentId AND subjectId = :subjectId AND date = :date")
    suspend fun deleteBySubjectAndDate(studentId: String, subjectId: String, date: String)

    @Transaction
    @Query("SELECT * FROM attendance_records WHERE studentId = :studentId ORDER BY date DESC, createdAt DESC")
    fun getAllAttendanceWithSubjectFlow(studentId: String): Flow<List<AttendanceWithSubject>>

    @Transaction
    @Query("SELECT * FROM attendance_records WHERE studentId = :studentId AND subjectId = :subjectId ORDER BY date DESC")
    fun getAttendanceForSubjectFlow(studentId: String, subjectId: String): Flow<List<AttendanceWithSubject>>

    @Transaction
    @Query("SELECT * FROM attendance_records WHERE studentId = :studentId AND date = :date")
    suspend fun getAttendanceForDate(studentId: String, date: String): List<AttendanceWithSubject>

    @Query("SELECT * FROM attendance_records WHERE studentId = :studentId AND subjectId = :subjectId AND date = :date LIMIT 1")
    suspend fun getRecord(studentId: String, subjectId: String, date: String): AttendanceRecordEntity?

    @Query("SELECT * FROM attendance_records WHERE studentId = :studentId")
    suspend fun getAllRawRecords(studentId: String): List<AttendanceRecordEntity>

    @Query("SELECT COUNT(*) FROM attendance_records WHERE studentId = :studentId AND subjectId = :subjectId AND status = 'PRESENT'")
    suspend fun getPresentCount(studentId: String, subjectId: String): Int

    @Query("SELECT COUNT(*) FROM attendance_records WHERE studentId = :studentId AND subjectId = :subjectId AND status = 'ABSENT'")
    suspend fun getAbsentCount(studentId: String, subjectId: String): Int

    @Query("SELECT COUNT(*) FROM attendance_records WHERE studentId = :studentId AND subjectId = :subjectId AND status = 'LEAVE'")
    suspend fun getLeaveCount(studentId: String, subjectId: String): Int

    @Query("SELECT COUNT(*) FROM attendance_records WHERE studentId = :studentId AND status = 'PRESENT'")
    suspend fun getTotalPresentCount(studentId: String): Int

    @Query("SELECT COUNT(*) FROM attendance_records WHERE studentId = :studentId AND status = 'ABSENT'")
    suspend fun getTotalAbsentCount(studentId: String): Int

    @Query("SELECT COUNT(*) FROM attendance_records WHERE studentId = :studentId AND status = 'LEAVE'")
    suspend fun getTotalLeaveCount(studentId: String): Int

    @Query("SELECT subjectId, status, COUNT(*) as count FROM attendance_records WHERE studentId = :studentId GROUP BY subjectId, status")
    suspend fun getAttendanceCountsGroupedBySubject(studentId: String): List<SubjectAttendanceCountRow>

    @Query("SELECT status, COUNT(*) as count FROM attendance_records WHERE studentId = :studentId GROUP BY status")
    suspend fun getOverallAttendanceCountsGrouped(studentId: String): List<OverallAttendanceCountRow>
}

data class SubjectAttendanceCountRow(
    val subjectId: String,
    val status: String,
    val count: Int
)

data class OverallAttendanceCountRow(
    val status: String,
    val count: Int
)
