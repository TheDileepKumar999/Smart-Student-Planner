package com.dileepkumar.smartstudentplanner.notifications

import android.content.Context
import androidx.work.*
import com.dileepkumar.smartstudentplanner.workers.DailyBriefingWorker
import java.util.*
import java.util.concurrent.TimeUnit

object NotificationScheduler {

    private const val BRIEFING_WORK_NAME = "studenfy_daily_briefing_work"

    fun scheduleDailyBriefing(context: Context, hourOfDay: Int = 20, minute: Int = 0) {
        val calendar = Calendar.getInstance()
        val now = calendar.timeInMillis

        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        if (calendar.timeInMillis <= now) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        val initialDelay = calendar.timeInMillis - now

        val constraints = Constraints.Builder()
            .setRequiresBatteryNotLow(false)
            .build()

        val dailyWorkRequest = PeriodicWorkRequestBuilder<DailyBriefingWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            BRIEFING_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            dailyWorkRequest
        )
    }

    fun cancelDailyBriefing(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(BRIEFING_WORK_NAME)
    }
}
