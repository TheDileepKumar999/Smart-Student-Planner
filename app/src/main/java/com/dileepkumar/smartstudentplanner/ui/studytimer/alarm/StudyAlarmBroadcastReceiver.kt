package com.dileepkumar.smartstudentplanner.ui.studytimer.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.data.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class StudyAlarmBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d(TAG, "Received broadcast action: $action")

        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                handleDeviceRebootOrTimeChange(context)
            }

            StudyAlarmScheduler.ACTION_TRIGGER_ALARM -> {
                handleAlarmTrigger(context, intent)
            }

            StudyAlarmScheduler.ACTION_DISMISS_ALARM -> {
                val alarmId = intent.getLongExtra(StudyAlarmScheduler.EXTRA_ALARM_ID, 0L)
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(alarmId.toInt())
            }

            StudyAlarmScheduler.ACTION_SNOOZE_ALARM -> {
                val alarmId = intent.getLongExtra(StudyAlarmScheduler.EXTRA_ALARM_ID, 0L)
                val title = intent.getStringExtra(StudyAlarmScheduler.EXTRA_ALARM_TITLE) ?: "Study Alarm"
                val sound = intent.getStringExtra(StudyAlarmScheduler.EXTRA_ALARM_SOUND) ?: "alarm_sound_01"
                val vibrate = intent.getBooleanExtra(StudyAlarmScheduler.EXTRA_ALARM_VIBRATE, true)
                val snooze = intent.getIntExtra(StudyAlarmScheduler.EXTRA_ALARM_SNOOZE, 10)

                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(alarmId.toInt())

                StudyAlarmScheduler.scheduleSnooze(context, alarmId, title, sound, vibrate, snooze)
            }
        }
    }

    private fun handleAlarmTrigger(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(StudyAlarmScheduler.EXTRA_ALARM_ID, 0L)
        val title = intent.getStringExtra(StudyAlarmScheduler.EXTRA_ALARM_TITLE) ?: "Study Alarm"
        val soundResName = intent.getStringExtra(StudyAlarmScheduler.EXTRA_ALARM_SOUND) ?: "alarm_sound_01"
        val vibrate = intent.getBooleanExtra(StudyAlarmScheduler.EXTRA_ALARM_VIBRATE, true)
        val snooze = intent.getIntExtra(StudyAlarmScheduler.EXTRA_ALARM_SNOOZE, 10)

        // Setup notification channel
        val channelId = CHANNEL_ID_STUDY_ALARM
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val soundUri = Uri.parse("android.resource://${context.packageName}/raw/$soundResName")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Study Focus Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical alerts for study alarms, wake-up and revision schedules"
                enableVibration(vibrate)
                if (vibrate) {
                    vibrationPattern = longArrayOf(0, 500, 300, 500, 300, 800)
                }
                setSound(
                    soundUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setBypassDnd(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Full Screen Intent to launch StudyAlarmAlertActivity
        val fullScreenIntent = Intent(context, StudyAlarmAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_TITLE, title)
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_SOUND, soundResName)
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_SNOOZE, snooze)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            alarmId.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dismiss action
        val dismissIntent = Intent(context, StudyAlarmBroadcastReceiver::class.java).apply {
            action = StudyAlarmScheduler.ACTION_DISMISS_ALARM
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            (alarmId + 100000).toInt(),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Snooze action
        val snoozeIntent = Intent(context, StudyAlarmBroadcastReceiver::class.java).apply {
            action = StudyAlarmScheduler.ACTION_SNOOZE_ALARM
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_TITLE, title)
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_SOUND, soundResName)
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(StudyAlarmScheduler.EXTRA_ALARM_SNOOZE, snooze)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            (alarmId + 200000).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle("⏰ $title")
            .setContentText("Study alarm is ringing. Tap to open or choose an action.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .setAutoCancel(true)
            .setOngoing(true)
            .addAction(R.drawable.ic_close, "Dismiss", dismissPendingIntent)
            .addAction(R.drawable.ic_time, "Snooze ($snooze m)", snoozePendingIntent)
            .build()

        notificationManager.notify(alarmId.toInt(), notification)

        // Try direct launch as well
        try {
            context.startActivity(fullScreenIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Could not start alert activity directly from receiver (background restrictions)", e)
        }

        // Reschedule repeating alarm or mark one-time alarm disabled
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val alarm = db.studyAlarmDao().getAlarmById(alarmId)
                if (alarm != null) {
                    if (alarm.repeatDays.isBlank()) {
                        db.studyAlarmDao().updateAlarmEnabled(alarmId, false)
                    } else {
                        StudyAlarmScheduler.scheduleAlarm(context, alarm)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error updating alarm database state on trigger", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleDeviceRebootOrTimeChange(context: Context) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarms = AppDatabase.getInstance(context).studyAlarmDao().getAllActiveAlarms()
                Log.d(TAG, "Rescheduling ${alarms.size} active alarms after reboot/time change")
                alarms.forEach { alarm ->
                    StudyAlarmScheduler.scheduleAlarm(context, alarm)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to reschedule active alarms on reboot", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "StudyAlarmReceiver"
        const val CHANNEL_ID_STUDY_ALARM = "study_alarms_channel"
    }
}
