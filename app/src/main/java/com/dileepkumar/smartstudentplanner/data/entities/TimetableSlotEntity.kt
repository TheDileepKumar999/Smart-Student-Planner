package com.dileepkumar.smartstudentplanner.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "timetable_slots",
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
        Index(value = ["studentId", "dayOfWeek"])
    ]
)
data class TimetableSlotEntity(
    @PrimaryKey
    val id: String,
    val studentId: String,
    val dayOfWeek: Int, // 1 = Monday, ..., 7 = Sunday
    val subjectId: String,
    val startTime: String, // HH:mm format e.g. "09:00"
    val endTime: String,   // HH:mm format e.g. "10:30"
    val roomNumber: String? = null,
    val teacherName: String? = null,
    val notes: String? = null,
    val isHoliday: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
