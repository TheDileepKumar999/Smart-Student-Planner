package com.dileepkumar.smartstudentplanner.ui.studytimer.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.text.format.DateFormat
import android.util.Log
import com.dileepkumar.smartstudentplanner.MainActivity
import com.dileepkumar.smartstudentplanner.data.entities.StudyAlarmEntity
import java.util.*

object StudyAlarmScheduler {

    private const val TAG = "StudyAlarmScheduler"
    const val ACTION_TRIGGER_ALARM = "com.dileepkumar.smartstudentplanner.TRIGGER_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.dileepkumar.smartstudentplanner.SNOOZE_ALARM"
    const val ACTION_DISMISS_ALARM = "com.dileepkumar.smartstudentplanner.DISMISS_ALARM"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_TITLE = "extra_alarm_title"
    const val EXTRA_ALARM_SOUND = "extra_alarm_sound"
    const val EXTRA_ALARM_VIBRATE = "extra_alarm_vibrate"
    const val EXTRA_ALARM_SNOOZE = "extra_alarm_snooze"

    fun scheduleAlarm(context: Context, alarm: StudyAlarmEntity) {
        if (!alarm.isEnabled) {
            cancelAlarm(context, alarm.id)
            return
        }

        val triggerMillis = calculateNextTriggerMillis(alarm.hour, alarm.minute, alarm.repeatDays)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, StudyAlarmBroadcastReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_TITLE, alarm.title)
            putExtra(EXTRA_ALARM_SOUND, alarm.soundResName)
            putExtra(EXTRA_ALARM_VIBRATE, alarm.vibrate)
            putExtra(EXTRA_ALARM_SNOOZE, alarm.snoozeDurationMinutes)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Show Intent for AlarmClockInfo opens MainActivity
        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id.toInt(),
            Intent(context, MainActivity::class.java).apply {
                putExtra("TARGET_TAB", "timer")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerMillis, showIntent),
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerMillis, showIntent),
                    pendingIntent
                )
            }
            Log.d(TAG, "Scheduled alarm ID ${alarm.id} for $triggerMillis (${Date(triggerMillis)})")
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm permission denied, falling back to inexact window", se)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Error scheduling alarm ID ${alarm.id}", e)
        }
    }

    fun cancelAlarm(context: Context, alarmId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, StudyAlarmBroadcastReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.d(TAG, "Cancelled alarm ID $alarmId")
        }
    }

    fun scheduleSnooze(
        context: Context,
        alarmId: Long,
        title: String,
        soundResName: String,
        vibrate: Boolean,
        snoozeMinutes: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerMillis = System.currentTimeMillis() + (snoozeMinutes * 60 * 1000L)

        val intent = Intent(context, StudyAlarmBroadcastReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_TITLE, title)
            putExtra(EXTRA_ALARM_SOUND, soundResName)
            putExtra(EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(EXTRA_ALARM_SNOOZE, snoozeMinutes)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }
            Log.d(TAG, "Snoozed alarm ID $alarmId for $snoozeMinutes minutes")
        } catch (e: Exception) {
            Log.e(TAG, "Error snoozing alarm ID $alarmId", e)
        }
    }

    fun calculateNextTriggerMillis(hour: Int, minute: Int, repeatDays: String): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val daysSet = parseRepeatDays(repeatDays)

        // Case 1: One-time alarm (no repeat days selected)
        if (daysSet.isEmpty()) {
            if (target.timeInMillis <= now.timeInMillis) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }

        // Case 2: Repeating alarm on specific days of the week
        // Look up to 7 days ahead for the next matching day
        for (i in 0..7) {
            val candidate = Calendar.getInstance().apply {
                timeInMillis = target.timeInMillis
                add(Calendar.DAY_OF_YEAR, i)
            }
            val dayOfWeek = candidate.get(Calendar.DAY_OF_WEEK)
            if (daysSet.contains(dayOfWeek)) {
                if (candidate.timeInMillis > now.timeInMillis) {
                    return candidate.timeInMillis
                }
            }
        }

        // Fallback: next week matching first day
        target.add(Calendar.DAY_OF_YEAR, 7)
        return target.timeInMillis
    }

    fun parseRepeatDays(repeatDays: String): Set<Int> {
        if (repeatDays.isBlank()) return emptySet()
        val set = mutableSetOf<Int>()
        repeatDays.split(",").map { it.trim().uppercase(Locale.US) }.forEach { day ->
            when (day) {
                "SUN" -> set.add(Calendar.SUNDAY)
                "MON" -> set.add(Calendar.MONDAY)
                "TUE" -> set.add(Calendar.TUESDAY)
                "WED" -> set.add(Calendar.WEDNESDAY)
                "THU" -> set.add(Calendar.THURSDAY)
                "FRI" -> set.add(Calendar.FRIDAY)
                "SAT" -> set.add(Calendar.SATURDAY)
            }
        }
        return set
    }

    fun formatRepeatDaysSummary(repeatDays: String): String {
        if (repeatDays.isBlank()) return "Once"
        val days = repeatDays.split(",").map { it.trim().uppercase(Locale.US) }
        if (days.size == 7) return "Every day"
        if (days.size == 5 && !days.contains("SAT") && !days.contains("SUN")) return "Weekdays"
        if (days.size == 2 && days.contains("SAT") && days.contains("SUN")) return "Weekends"
        return days.joinToString(", ") {
            when (it) {
                "MON" -> "Mon"
                "TUE" -> "Tue"
                "WED" -> "Wed"
                "THU" -> "Thu"
                "FRI" -> "Fri"
                "SAT" -> "Sat"
                "SUN" -> "Sun"
                else -> it
            }
        }
    }

    fun formatAlarmTime(context: Context, hour: Int, minute: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        val is24Hour = DateFormat.is24HourFormat(context)
        val format = if (is24Hour) "HH:mm" else "hh:mm a"
        return android.text.format.DateFormat.format(format, cal).toString()
    }
}
