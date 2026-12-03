package com.dileepkumar.smartstudentplanner.data.repository

import android.content.Context
import com.dileepkumar.smartstudentplanner.data.dao.StudyAlarmDao
import com.dileepkumar.smartstudentplanner.data.entities.StudyAlarmEntity
import com.dileepkumar.smartstudentplanner.ui.studytimer.alarm.StudyAlarmScheduler
import kotlinx.coroutines.flow.Flow

class StudyAlarmRepository(
    private val context: Context,
    private val studyAlarmDao: StudyAlarmDao
) {

    fun getAlarmsForStudent(studentId: String): Flow<List<StudyAlarmEntity>> {
        return studyAlarmDao.getAlarmsForStudent(studentId)
    }

    suspend fun getActiveAlarmsForStudent(studentId: String): List<StudyAlarmEntity> {
        return studyAlarmDao.getActiveAlarmsForStudent(studentId)
    }

    suspend fun saveOrUpdateAlarm(alarm: StudyAlarmEntity): Long {
        val id = if (alarm.id == 0L) {
            studyAlarmDao.insertAlarm(alarm)
        } else {
            studyAlarmDao.updateAlarm(alarm)
            alarm.id
        }

        val updatedAlarm = if (alarm.id == 0L) alarm.copy(id = id) else alarm
        if (updatedAlarm.isEnabled) {
            StudyAlarmScheduler.scheduleAlarm(context, updatedAlarm)
        } else {
            StudyAlarmScheduler.cancelAlarm(context, updatedAlarm.id)
        }
        return id
    }

    suspend fun setAlarmEnabled(alarm: StudyAlarmEntity, isEnabled: Boolean) {
        val updated = alarm.copy(isEnabled = isEnabled)
        studyAlarmDao.updateAlarmEnabled(alarm.id, isEnabled)
        if (isEnabled) {
            StudyAlarmScheduler.scheduleAlarm(context, updated)
        } else {
            StudyAlarmScheduler.cancelAlarm(context, alarm.id)
        }
    }

    suspend fun deleteAlarm(alarm: StudyAlarmEntity) {
        StudyAlarmScheduler.cancelAlarm(context, alarm.id)
        studyAlarmDao.deleteAlarm(alarm)
    }
}
