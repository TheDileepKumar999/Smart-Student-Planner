package com.dileepkumar.smartstudentplanner.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.dileepkumar.smartstudentplanner.data.entities.StudyRoutineEntity
import com.dileepkumar.smartstudentplanner.utils.Constants
import java.util.Calendar

object StudyRoutineReminderManager {

    fun scheduleReminder(context: Context, routine: StudyRoutineEntity) {
        if (!routine.hasReminder || routine.isCompleted) {
            cancelReminder(context, routine.id)
            return
        }

        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

            // Calculate trigger time
            val cal = Calendar.getInstance().apply {
                timeInMillis = routine.date
                val parts = routine.startTime.split(":")
                val hour = parts.getOrNull(0)?.toIntOrNull() ?: 18
                val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, min)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.MINUTE, -routine.reminderMinutesBefore)
            }

            val triggerTime = cal.timeInMillis
            if (triggerTime <= System.currentTimeMillis()) {
                return // Routine time is in the past
            }

            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = "com.dileepkumar.smartstudentplanner.STUDY_ROUTINE_ALARM"
                putExtra("EXTRA_ID", routine.id.hashCode())
                putExtra("EXTRA_TITLE", "📖 Study Routine: ${routine.title}")
                putExtra("EXTRA_MESSAGE", "${routine.subjectName} starts at ${routine.startTime}. Goal: ${routine.goal}")
                putExtra("EXTRA_CHANNEL_ID", Constants.CHANNEL_ID_TASKS)
                putExtra("EXTRA_TARGET_TAB", "tasks")
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                routine.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelReminder(context: Context, routineId: String) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = "com.dileepkumar.smartstudentplanner.STUDY_ROUTINE_ALARM"
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                routineId.hashCode(),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
