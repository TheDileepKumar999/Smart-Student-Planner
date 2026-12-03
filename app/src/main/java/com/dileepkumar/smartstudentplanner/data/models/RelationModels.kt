package com.dileepkumar.smartstudentplanner.data.models

import androidx.room.Embedded
import androidx.room.Relation
import com.dileepkumar.smartstudentplanner.data.entities.*

data class TimetableSlotWithSubject(
    @Embedded
    val slot: TimetableSlotEntity,
    @Relation(
        parentColumn = "subjectId",
        entityColumn = "id"
    )
    val subject: SubjectEntity
)

data class AssignmentWithSubject(
    @Embedded
    val assignment: AssignmentEntity,
    @Relation(
        parentColumn = "subjectId",
        entityColumn = "id"
    )
    val subject: SubjectEntity
)

data class ExamWithSubject(
    @Embedded
    val exam: ExamEntity,
    @Relation(
        parentColumn = "subjectId",
        entityColumn = "id"
    )
    val subject: SubjectEntity
)

data class AttendanceWithSubject(
    @Embedded
    val record: AttendanceRecordEntity,
    @Relation(
        parentColumn = "subjectId",
        entityColumn = "id"
    )
    val subject: SubjectEntity
)

data class SubjectAttendanceStats(
    val subjectId: String,
    val subjectName: String,
    val subjectColor: String,
    val totalClasses: Int,
    val presentCount: Int,
    val absentCount: Int,
    val leaveCount: Int,
    val percentage: Float
)
