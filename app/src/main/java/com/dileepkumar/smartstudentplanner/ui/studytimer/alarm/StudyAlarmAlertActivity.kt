package com.dileepkumar.smartstudentplanner.ui.studytimer.alarm

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.*
import android.text.format.DateFormat
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.dileepkumar.smartstudentplanner.databinding.ActivityStudyAlarmAlertBinding
import java.text.SimpleDateFormat
import java.util.*

class StudyAlarmAlertActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudyAlarmAlertBinding
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    private var alarmId: Long = 0L
    private var alarmTitle: String = "Study Alarm"
    private var soundResName: String = "alarm_sound_01"
    private var shouldVibrate: Boolean = true
    private var snoozeMinutes: Int = 10

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wakeUpAndUnlock()

        binding = ActivityStudyAlarmAlertBinding.inflate(layoutInflater)
        setContentView(binding.root)

        alarmId = intent.getLongExtra(StudyAlarmScheduler.EXTRA_ALARM_ID, 0L)
        alarmTitle = intent.getStringExtra(StudyAlarmScheduler.EXTRA_ALARM_TITLE) ?: "Study Alarm"
        soundResName = intent.getStringExtra(StudyAlarmScheduler.EXTRA_ALARM_SOUND) ?: "alarm_sound_01"
        shouldVibrate = intent.getBooleanExtra(StudyAlarmScheduler.EXTRA_ALARM_VIBRATE, true)
        snoozeMinutes = intent.getIntExtra(StudyAlarmScheduler.EXTRA_ALARM_SNOOZE, 10).coerceAtLeast(1)

        setupUI()
        startAlarmSoundAndVibration()
    }

    private fun wakeUpAndUnlock() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                        WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun setupUI() {
        val now = Calendar.getInstance()
        val is24Hour = DateFormat.is24HourFormat(this)
        
        if (is24Hour) {
            binding.tvAlarmClockTime.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now.time)
            binding.tvAlarmClockAmPm.visibility = android.view.View.GONE
        } else {
            binding.tvAlarmClockTime.text = SimpleDateFormat("hh:mm", Locale.getDefault()).format(now.time)
            binding.tvAlarmClockAmPm.text = SimpleDateFormat("a", Locale.getDefault()).format(now.time)
            binding.tvAlarmClockAmPm.visibility = android.view.View.VISIBLE
        }

        binding.tvAlarmDate.text = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(now.time)
        binding.tvAlarmTitle.text = alarmTitle

        val soundItem = AlarmSoundCatalog.getSoundByResName(soundResName)
        binding.tvSoundName.text = "🎵 Sound: ${soundItem.title}"
        binding.btnSnooze.text = "Snooze ($snoozeMinutes mins)"

        binding.btnDismiss.setOnClickListener {
            dismissAlarm()
        }

        binding.btnSnooze.setOnClickListener {
            snoozeAlarm()
        }
    }

    private fun startAlarmSoundAndVibration() {
        try {
            val rawId = AlarmSoundCatalog.getRawResIdByName(this, soundResName)
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                val afd = resources.openRawResourceFd(rawId)
                if (afd != null) {
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                }
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start alarm sound playback", e)
        }

        if (shouldVibrate) {
            startVibration()
        }
    }

    private fun startVibration() {
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            val pattern = longArrayOf(0, 600, 400, 600, 400, 1000)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start alarm vibration", e)
        }
    }

    private fun stopAlarmSoundAndVibration() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
            mediaPlayer = null
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping media player", e)
        }

        try {
            vibrator?.cancel()
            vibrator = null
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping vibration", e)
        }
    }

    private fun dismissAlarm() {
        stopAlarmSoundAndVibration()
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.cancel(alarmId.toInt())
        Toast.makeText(this, "Alarm dismissed", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun snoozeAlarm() {
        stopAlarmSoundAndVibration()
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.cancel(alarmId.toInt())

        StudyAlarmScheduler.scheduleSnooze(
            context = this,
            alarmId = alarmId,
            title = alarmTitle,
            soundResName = soundResName,
            vibrate = shouldVibrate,
            snoozeMinutes = snoozeMinutes
        )

        Toast.makeText(this, "Alarm snoozed for $snoozeMinutes minutes", Toast.LENGTH_LONG).show()
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAlarmSoundAndVibration()
    }

    companion object {
        private const val TAG = "StudyAlarmAlertActivity"
    }
}
