package com.dileepkumar.smartstudentplanner.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class StudentProfileEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val email: String,
    val password: String = "",
    val collegeName: String? = null,
    val semester: String? = null,
    val isGuest: Boolean = false,
    val targetAttendance: Int = 75,
    val profilePhotoPath: String? = null,
    val lastSyncTime: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
