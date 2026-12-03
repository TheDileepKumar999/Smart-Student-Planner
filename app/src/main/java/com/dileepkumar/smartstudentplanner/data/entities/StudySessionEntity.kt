package com.dileepkumar.smartstudentplanner.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "study_sessions",
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["studentId", "sessionDate"])
    ]
)
data class StudySessionEntity(
    @PrimaryKey
    val id: String,
    val studentId: String,
    val subjectId: String? = null,
    val durationMinutes: Int,
    val sessionDate: Long = System.currentTimeMillis(),
    val mode: String = "POMODORO", // POMODORO, CUSTOM
    val notes: String? = null
)
