package com.dileepkumar.smartstudentplanner.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "study_materials",
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["studentId", "subjectName"]),
        Index(value = ["studentId", "lastOpenedTimestamp"])
    ]
)
data class StudyMaterialEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val studentId: String,
    val title: String,
    val originalFileName: String,
    val localFilePath: String,
    val fileType: String = "PDF",
    val fileSizeBytes: Long = 0L,
    val pageCount: Int = 1,
    val subjectId: String? = null,
    val subjectName: String = "General",
    val subjectColor: String = "#4F46E5",
    val lastReadPage: Int = 1,
    val totalPages: Int = 1,
    val bookmarks: String = "", // Comma-separated page numbers, e.g. "1,4,12"
    val lastOpenedTimestamp: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)
