package com.dileepkumar.smartstudentplanner.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "study_alarms",
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["isEnabled"])
    ]
)
data class StudyAlarmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val studentId: String,
    val title: String,
    val hour: Int,
    val minute: Int,
    val repeatDays: String = "", // Comma-separated: e.g. "MON,TUE,WED,THU,FRI,SAT,SUN" or "" for once
    val isEnabled: Boolean = true,
    val soundResName: String = "alarm_sound_01",
    val soundTitle: String = "01. Gentle Morning",
    val vibrate: Boolean = true,
    val snoozeDurationMinutes: Int = 10,
    val createdAt: Long = System.currentTimeMillis()
)
