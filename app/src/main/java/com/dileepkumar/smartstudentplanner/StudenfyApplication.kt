package com.dileepkumar.smartstudentplanner

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.dileepkumar.smartstudentplanner.data.database.AppDatabase
import com.dileepkumar.smartstudentplanner.data.repository.PreferencesRepository
import com.dileepkumar.smartstudentplanner.notifications.NotificationHelper
import com.dileepkumar.smartstudentplanner.notifications.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class StudenfyApplication : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set

    val studentRepository: com.dileepkumar.smartstudentplanner.data.repository.StudentRepository by lazy {
        com.dileepkumar.smartstudentplanner.data.repository.StudentRepository(
            database.studentProfileDao(),
            preferencesRepository
        )
    }

    override fun onCreate() {
        super.onCreate()

        // 1. Initialize core repositories lightweight handles
        database = AppDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)

        // 2. Offload non-essential initialization to background thread to reduce cold startup time
        CoroutineScope(Dispatchers.IO).launch {
            // Warm up database connection on background thread so first UI query is instant
            try {
                database.openHelper.readableDatabase
            } catch (_: Exception) {}

            // Setup notification channels and schedule daily briefing in background
            try {
                NotificationHelper(this@StudenfyApplication)
                NotificationScheduler.scheduleDailyBriefing(this@StudenfyApplication, 20, 0)
            } catch (_: Exception) {}
        }

        // 3. Fast theme preference application from background IO to main
        CoroutineScope(Dispatchers.IO).launch {
            val theme = preferencesRepository.themeFlow.first()
            withContext(Dispatchers.Main) {
                when (theme) {
                    "LIGHT" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                    "DARK" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                    else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                }
            }
        }
    }
}
