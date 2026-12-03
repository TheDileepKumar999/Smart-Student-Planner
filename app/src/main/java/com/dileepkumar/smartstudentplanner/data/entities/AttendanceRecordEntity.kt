package com.dileepkumar.smartstudentplanner.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["subjectId"]),
        Index(value = ["studentId", "subjectId", "date"], unique = true)
    ]
)
data class AttendanceRecordEntity(
    @PrimaryKey
    val id: String,
    val studentId: String,
    val subjectId: String,
    val date: String, // YYYY-MM-DD
    val status: String, // PRESENT, ABSENT, LEAVE
    val remarks: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
