package com.dileepkumar.smartstudentplanner.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "assignments",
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
        Index(value = ["studentId", "status"]),
        Index(value = ["studentId", "dueDate"])
    ]
)
data class AssignmentEntity(
    @PrimaryKey
    val id: String,
    val studentId: String,
    val subjectId: String,
    val title: String,
    val description: String? = null,
    val dueDate: Long,
    val priority: String = "MEDIUM", // LOW, MEDIUM, HIGH
    val status: String = "PENDING",  // PENDING, IN_PROGRESS, COMPLETED
    val reminderTime: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
