package com.dileepkumar.smartstudentplanner.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "subjects",
    indices = [Index(value = ["studentId"]), Index(value = ["studentId", "name"])]
)
data class SubjectEntity(
    @PrimaryKey
    val id: String,
    val studentId: String,
    val name: String,
    val code: String? = null,
    val teacherName: String? = null,
    val roomNumber: String? = null,
    val colorHex: String = "#4F46E5",
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
