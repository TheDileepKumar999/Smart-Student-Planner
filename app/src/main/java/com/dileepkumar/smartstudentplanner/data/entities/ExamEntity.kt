package com.dileepkumar.smartstudentplanner.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exams",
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
        Index(value = ["studentId", "examDate"])
    ]
)
data class ExamEntity(
    @PrimaryKey
    val id: String,
    val studentId: String,
    val subjectId: String,
    val title: String,
    val examDate: Long, // timestamp
    val durationMinutes: Int = 60,
    val roomNumber: String? = null,
    val notes: String? = null,
    val reminderTime: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
