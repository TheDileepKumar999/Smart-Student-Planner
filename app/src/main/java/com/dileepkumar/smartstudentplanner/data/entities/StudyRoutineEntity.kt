package com.dileepkumar.smartstudentplanner.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "study_routines",
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["studentId", "date"]),
        Index(value = ["studentId", "dayOfWeek"]),
        Index(value = ["studentId", "isCompleted"])
    ]
)
data class StudyRoutineEntity(
    @PrimaryKey
    val id: String,
    val studentId: String,
    val title: String,
    val subjectId: String? = null,
    val subjectName: String,
    val subjectColor: String = "#4F46E5",
    val date: Long, // Start of the selected day in epoch millis
    val dayOfWeek: Int, // 1 = Monday ... 7 = Sunday
    val startTime: String, // "HH:mm" format e.g. "18:00"
    val endTime: String,   // "HH:mm" format e.g. "19:30"
    val durationMinutes: Int,
    val goal: String,
    val notes: String? = null,
    val isCompleted: Boolean = false,
    val hasReminder: Boolean = true,
    val reminderMinutesBefore: Int = 15,
    val createdAt: Long = System.currentTimeMillis()
)
