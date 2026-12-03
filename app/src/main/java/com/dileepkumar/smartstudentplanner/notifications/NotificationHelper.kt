package com.dileepkumar.smartstudentplanner.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.dileepkumar.smartstudentplanner.MainActivity
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.utils.Constants

class NotificationHelper(private val context: Context) {

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val classesChannel = NotificationChannel(
                Constants.CHANNEL_ID_CLASSES,
                Constants.CHANNEL_NAME_CLASSES,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminders for tomorrow's classes and schedule"
            }

            val attendanceChannel = NotificationChannel(
                Constants.CHANNEL_ID_ATTENDANCE,
                Constants.CHANNEL_NAME_ATTENDANCE,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders to log attendance for completed classes"
            }

            val tasksChannel = NotificationChannel(
                Constants.CHANNEL_ID_TASKS,
                Constants.CHANNEL_NAME_TASKS,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts for upcoming assignments and exams"
            }

            val timerChannel = NotificationChannel(
                Constants.CHANNEL_ID_TIMER,
                Constants.CHANNEL_NAME_TIMER,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Running study timer notification"
            }

            manager.createNotificationChannels(
                listOf(classesChannel, attendanceChannel, tasksChannel, timerChannel)
            )
        }
    }

    fun showNotification(
        id: Int,
        channelId: String,
        title: String,
        message: String,
        targetTab: String? = null
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (targetTab != null) {
                putExtra("TARGET_TAB", targetTab)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (e: SecurityException) {
            // Android 13+ permission not granted yet
        }
    }
}
