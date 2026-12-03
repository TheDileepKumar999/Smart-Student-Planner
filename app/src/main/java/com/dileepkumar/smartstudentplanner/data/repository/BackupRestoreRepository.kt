package com.dileepkumar.smartstudentplanner.data.repository

import android.content.Context
import android.net.Uri
import com.dileepkumar.smartstudentplanner.data.database.AppDatabase
import com.dileepkumar.smartstudentplanner.data.entities.*
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter

data class StudenfyBackupPayload(
    val version: Int = 1,
    val app: String = "Studenfy",
    val exportDate: Long = System.currentTimeMillis(),
    val studentProfile: StudentProfileEntity?,
    val subjects: List<SubjectEntity>,
    val timetableSlots: List<TimetableSlotEntity>,
    val attendanceRecords: List<AttendanceRecordEntity>,
    val assignments: List<AssignmentEntity>,
    val exams: List<ExamEntity>,
    val studySessions: List<StudySessionEntity>,
    val studyRoutines: List<StudyRoutineEntity> = emptyList(),
    val studyMaterials: List<StudyMaterialEntity> = emptyList()
)

class BackupRestoreRepository(
    private val context: Context,
    private val database: AppDatabase
) {
    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    suspend fun exportBackup(studentId: String, uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val student = database.studentProfileDao().getStudentById(studentId)
            val subjects = database.subjectDao().getSubjectsListForStudent(studentId)
            val slots = database.timetableDao().getAllRawSlots(studentId)
            val attendance = database.attendanceDao().getAllRawRecords(studentId)
            val assignments = database.assignmentDao().getAllRawAssignments(studentId)
            val exams = database.examDao().getAllRawExams(studentId)
            val sessions = database.studySessionDao().getAllRawSessions(studentId)
            val routines = database.studyRoutineDao().getAllRoutines(studentId)
            val materials = database.studyMaterialDao().getAllMaterials(studentId)

            val payload = StudenfyBackupPayload(
                studentProfile = student,
                subjects = subjects,
                timetableSlots = slots,
                attendanceRecords = attendance,
                assignments = assignments,
                exams = exams,
                studySessions = sessions,
                studyRoutines = routines,
                studyMaterials = materials
            )

            val json = gson.toJson(payload)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                OutputStreamWriter(stream).use { writer ->
                    writer.write(json)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importBackup(currentStudentId: String, uri: Uri, replaceCurrent: Boolean): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val stringBuilder = StringBuilder()
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        stringBuilder.append(line)
                    }
                }
            }

            val payload = gson.fromJson(stringBuilder.toString(), StudenfyBackupPayload::class.java)
                ?: return@withContext Result.failure(IllegalArgumentException("Invalid or empty backup file format."))

            if (payload.app != "Studenfy") {
                return@withContext Result.failure(IllegalArgumentException("This backup file was not created by Studenfy."))
            }

            if (replaceCurrent) {
                // Clear existing records for this student
                database.timetableDao().deleteSlotsForDay(currentStudentId, 1)
                database.timetableDao().deleteSlotsForDay(currentStudentId, 2)
                database.timetableDao().deleteSlotsForDay(currentStudentId, 3)
                database.timetableDao().deleteSlotsForDay(currentStudentId, 4)
                database.timetableDao().deleteSlotsForDay(currentStudentId, 5)
                database.timetableDao().deleteSlotsForDay(currentStudentId, 6)
                database.timetableDao().deleteSlotsForDay(currentStudentId, 7)
            }

            // Remap items to currentStudentId to ensure user-isolation
            val subjectsToInsert = payload.subjects.map { it.copy(studentId = currentStudentId) }
            database.subjectDao().insertAll(subjectsToInsert)

            val slotsToInsert = payload.timetableSlots.map { it.copy(studentId = currentStudentId) }
            database.timetableDao().insertAll(slotsToInsert)

            val attendanceToInsert = payload.attendanceRecords.map { it.copy(studentId = currentStudentId) }
            database.attendanceDao().insertAll(attendanceToInsert)

            val assignmentsToInsert = payload.assignments.map { it.copy(studentId = currentStudentId) }
            database.assignmentDao().insertAll(assignmentsToInsert)

            val examsToInsert = payload.exams.map { it.copy(studentId = currentStudentId) }
            database.examDao().insertAll(examsToInsert)

            val sessionsToInsert = payload.studySessions.map { it.copy(studentId = currentStudentId) }
            database.studySessionDao().insertAll(sessionsToInsert)

            val routinesToInsert = payload.studyRoutines.map { it.copy(studentId = currentStudentId) }
            database.studyRoutineDao().insertAll(routinesToInsert)

            val materialsToInsert = payload.studyMaterials.map { it.copy(studentId = currentStudentId) }
            database.studyMaterialDao().insertAll(materialsToInsert)

            val totalImported = subjectsToInsert.size + slotsToInsert.size + assignmentsToInsert.size + examsToInsert.size + routinesToInsert.size + materialsToInsert.size
            Result.success(totalImported)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
