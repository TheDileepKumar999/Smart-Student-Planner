package com.dileepkumar.smartstudentplanner.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dileepkumar.smartstudentplanner.data.database.AppDatabase
import com.dileepkumar.smartstudentplanner.data.repository.PreferencesRepository
import com.dileepkumar.smartstudentplanner.notifications.NotificationHelper
import com.dileepkumar.smartstudentplanner.utils.Constants
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import kotlinx.coroutines.flow.first

class DailyBriefingWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getInstance(applicationContext)
        val preferences = PreferencesRepository(applicationContext)

        val enabled = preferences.dailyBriefingEnabledFlow.first()
        if (!enabled) return Result.success()

        val activeStudent = database.studentProfileDao().getActiveStudent() ?: return Result.success()

        val tomorrowDow = DateTimeUtils.getTomorrowDayOfWeek()
        val tomorrowClasses = database.timetableDao().getSlotsForDayWithSubject(activeStudent.id, tomorrowDow)
            .filter { !it.slot.isHoliday }

        val startTomorrow = DateTimeUtils.getStartOfTomorrowMillis()
        val endTomorrow = DateTimeUtils.getEndOfTomorrowMillis()
        val dueTomorrowCount = database.assignmentDao().getAllRawAssignments(activeStudent.id)
            .count { it.status != "COMPLETED" && it.dueDate in startTomorrow..endTomorrow }

        val title = "Tomorrow's Schedule Briefing"
        val message = if (tomorrowClasses.isEmpty()) {
            if (dueTomorrowCount > 0) {
                "No classes scheduled tomorrow, but you have $dueTomorrowCount assignment(s) due."
            } else {
                "No classes scheduled for tomorrow. Enjoy your break!"
            }
        } else {
            val firstClass = tomorrowClasses.minByOrNull { it.slot.startTime }
            val firstClassInfo = if (firstClass != null) {
                " First up: ${firstClass.subject.name} at ${DateTimeUtils.formatTime12Hour(firstClass.slot.startTime)}."
            } else ""
            "You have ${tomorrowClasses.size} class(es) and $dueTomorrowCount assignment(s) due tomorrow.$firstClassInfo"
        }

        val notificationHelper = NotificationHelper(applicationContext)
        notificationHelper.showNotification(
            id = 1001,
            channelId = Constants.CHANNEL_ID_CLASSES,
            title = title,
            message = message,
            targetTab = "timetable"
        )

        return Result.success()
    }
}
