package com.dileepkumar.smartstudentplanner.data.repository

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.dileepkumar.smartstudentplanner.utils.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "studenfy_settings")

class PreferencesRepository(private val context: Context) {
    private val keyTheme = stringPreferencesKey(Constants.PREF_KEY_THEME)
    private val keyDailyBriefingTime = stringPreferencesKey(Constants.PREF_KEY_DAILY_BRIEFING_TIME)
    private val keyDailyBriefingEnabled = booleanPreferencesKey(Constants.PREF_KEY_DAILY_BRIEFING_ENABLED)
    private val keyAttendanceThreshold = intPreferencesKey(Constants.PREF_KEY_ATTENDANCE_WARNING_THRESHOLD)
    private val keyQuietHoursEnabled = booleanPreferencesKey(Constants.PREF_KEY_QUIET_HOURS_ENABLED)
    private val keyQuietHoursStart = stringPreferencesKey(Constants.PREF_KEY_QUIET_HOURS_START)
    private val keyQuietHoursEnd = stringPreferencesKey(Constants.PREF_KEY_QUIET_HOURS_END)
    private val keyActiveStudentId = stringPreferencesKey(Constants.PREF_KEY_ACTIVE_STUDENT_ID)

    val themeFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyTheme] ?: "SYSTEM"
    }

    val dailyBriefingTimeFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyDailyBriefingTime] ?: "20:00"
    }

    val dailyBriefingEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyDailyBriefingEnabled] ?: true
    }

    val attendanceThresholdFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[keyAttendanceThreshold] ?: 75
    }

    val quietHoursEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyQuietHoursEnabled] ?: false
    }

    val quietHoursStartFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyQuietHoursStart] ?: "22:00"
    }

    val quietHoursEndFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyQuietHoursEnd] ?: "07:00"
    }

    val activeStudentIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyActiveStudentId] ?: Constants.DEFAULT_GUEST_ID
    }

    suspend fun setTheme(theme: String) {
        context.dataStore.edit { it[keyTheme] = theme }
    }

    suspend fun setDailyBriefingTime(time: String) {
        context.dataStore.edit { it[keyDailyBriefingTime] = time }
    }

    suspend fun setDailyBriefingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[keyDailyBriefingEnabled] = enabled }
    }

    suspend fun setAttendanceThreshold(threshold: Int) {
        context.dataStore.edit { it[keyAttendanceThreshold] = threshold }
    }

    suspend fun setQuietHours(enabled: Boolean, start: String, end: String) {
        context.dataStore.edit {
            it[keyQuietHoursEnabled] = enabled
            it[keyQuietHoursStart] = start
            it[keyQuietHoursEnd] = end
        }
    }

    suspend fun setActiveStudentId(studentId: String) {
        context.dataStore.edit { it[keyActiveStudentId] = studentId }
    }
}
