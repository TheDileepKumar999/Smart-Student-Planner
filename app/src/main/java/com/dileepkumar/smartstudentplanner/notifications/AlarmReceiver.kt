package com.dileepkumar.smartstudentplanner.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dileepkumar.smartstudentplanner.utils.Constants

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Reschedule Daily Briefing on reboot
            NotificationScheduler.scheduleDailyBriefing(context, 20, 0)
        } else {
            val title = intent.getStringExtra("EXTRA_TITLE") ?: "Studenfy Reminder"
            val message = intent.getStringExtra("EXTRA_MESSAGE") ?: "You have an upcoming task."
            val channelId = intent.getStringExtra("EXTRA_CHANNEL_ID") ?: Constants.CHANNEL_ID_TASKS
            val id = intent.getIntExtra("EXTRA_ID", 2001)

            val targetTab = intent.getStringExtra("EXTRA_TARGET_TAB") ?: "tasks"
            val notificationHelper = NotificationHelper(context)
            notificationHelper.showNotification(
                id = id,
                channelId = channelId,
                title = title,
                message = message,
                targetTab = targetTab
            )
        }
    }
}
