package com.dileepkumar.smartstudentplanner.ui.studytimer.alarm

import android.content.Context
import androidx.annotation.RawRes
import com.dileepkumar.smartstudentplanner.R

data class AlarmSoundItem(
    val id: Int,
    val resName: String,
    @RawRes val rawResId: Int,
    val title: String,
    val description: String
)

object AlarmSoundCatalog {

    val SOUNDS: List<AlarmSoundItem> = listOf(
        AlarmSoundItem(1, "alarm_sound_01", R.raw.alarm_sound_01, "01. Gentle Morning", "Soothing harp arpeggio for calm awakening"),
        AlarmSoundItem(2, "alarm_sound_02", R.raw.alarm_sound_02, "02. Sunrise Bell", "Bright melodic bell chime with rich resonance"),
        AlarmSoundItem(3, "alarm_sound_03", R.raw.alarm_sound_03, "03. Zen Chimes", "Peaceful pentatonic temple chime harmony"),
        AlarmSoundItem(4, "alarm_sound_04", R.raw.alarm_sound_04, "04. Radiant Dawn", "Uplifting major triads for a positive morning"),
        AlarmSoundItem(5, "alarm_sound_05", R.raw.alarm_sound_05, "05. Digital Clock", "Crisp classic rhythmic electronic alarm beeps"),
        AlarmSoundItem(6, "alarm_sound_06", R.raw.alarm_sound_06, "06. Cosmic Pulse", "Futuristic synthesizer pulse with resonant decay"),
        AlarmSoundItem(7, "alarm_sound_07", R.raw.alarm_sound_07, "07. Focus Marimba", "Lively woody marimba melody for deep focus"),
        AlarmSoundItem(8, "alarm_sound_08", R.raw.alarm_sound_08, "08. Forest Breeze", "Calm nature wind cascade with harmonic overtones"),
        AlarmSoundItem(9, "alarm_sound_09", R.raw.alarm_sound_09, "09. Crystal Echo", "Sparkling high crystalline tinkling bells"),
        AlarmSoundItem(10, "alarm_sound_10", R.raw.alarm_sound_10, "10. Energy Pulse", "Driving modern pulse designed to get you moving"),
        AlarmSoundItem(11, "alarm_sound_11", R.raw.alarm_sound_11, "11. Deep Gong", "Deep meditative singing bowl with warm acoustic sustain"),
        AlarmSoundItem(12, "alarm_sound_12", R.raw.alarm_sound_12, "12. Academic Bell", "Vibrant campus bell chime for study and lectures"),
        AlarmSoundItem(13, "alarm_sound_13", R.raw.alarm_sound_13, "13. Twilight Melody", "Mellow evening notes for late study or night alarms"),
        AlarmSoundItem(14, "alarm_sound_14", R.raw.alarm_sound_14, "14. Starlight Chime", "Celestial sparkling bells for early bird sessions"),
        AlarmSoundItem(15, "alarm_sound_15", R.raw.alarm_sound_15, "15. Dynamic Wakeup", "Progressive crescendo rhythm for deep sleepers"),
        AlarmSoundItem(16, "alarm_sound_16", R.raw.alarm_sound_16, "16. Classic Twin Bell", "Authentic bedside metal twin-bell mechanical ringing"),
        AlarmSoundItem(17, "alarm_sound_17", R.raw.alarm_sound_17, "17. Digital Clock Beep-Beep", "Crisp digital quartz clock double-beep cadence"),
        AlarmSoundItem(18, "alarm_sound_18", R.raw.alarm_sound_18, "18. Mechanical Bell Clatter", "Rapid vintage wind-up desk alarm clapper clang"),
        AlarmSoundItem(19, "alarm_sound_19", R.raw.alarm_sound_19, "19. Four-Beep Digital Alarm", "Iconic 4-pip LCD bedside clock wake-up alert"),
        AlarmSoundItem(20, "alarm_sound_20", R.raw.alarm_sound_20, "20. Bedside Electric Buzzer", "Retro 1980s bedside clock radio harsh morning buzzer"),
        AlarmSoundItem(21, "alarm_sound_21", R.raw.alarm_sound_21, "21. Rapid Wake-Up Beeps", "Urgent high-cadence morning wake-up beeps"),
        AlarmSoundItem(22, "alarm_sound_22", R.raw.alarm_sound_22, "22. Dual-Tone Alternating Clock", "Two-tone alternating pitch electronic desk alarm"),
        AlarmSoundItem(23, "alarm_sound_23", R.raw.alarm_sound_23, "23. Heavy Hammer Alarm Bell", "Deep metallic brass bell clapper for heavy sleepers"),
        AlarmSoundItem(24, "alarm_sound_24", R.raw.alarm_sound_24, "24. Urgent Triple Pulse", "Persistent 3-pulse modern digital alarm rhythm"),
        AlarmSoundItem(25, "alarm_sound_25", R.raw.alarm_sound_25, "25. Industrial Clock Buzzer", "Loud electromechanical rasping buzzer pulse"),
        AlarmSoundItem(26, "alarm_sound_26", R.raw.alarm_sound_26, "26. High-Pitch Staccato Alarm", "Sharp 5-pip staccato burst digital wake-up alarm"),
        AlarmSoundItem(27, "alarm_sound_27", R.raw.alarm_sound_27, "27. Vintage Wind-Up Ring", "Antique dual-chime mechanical desk alarm"),
        AlarmSoundItem(28, "alarm_sound_28", R.raw.alarm_sound_28, "28. Crescendo Digital Alarm", "Progressive multi-stage digital alarm with rising intensity"),
        AlarmSoundItem(29, "alarm_sound_29", R.raw.alarm_sound_29, "29. Dual Electronic Chirp Clock", "Distinctive downward sweep dual-chirp digital alarm"),
        AlarmSoundItem(30, "alarm_sound_30", R.raw.alarm_sound_30, "30. Continuous Heavy Bell Ring", "Loud full-force rapid brass bell wake-up gong")
    )

    fun getSoundByResName(resName: String): AlarmSoundItem {
        return SOUNDS.firstOrNull { it.resName == resName } ?: SOUNDS[0]
    }

    fun getRawResIdByName(context: Context, resName: String): Int {
        val sound = SOUNDS.firstOrNull { it.resName == resName }
        return sound?.rawResId ?: R.raw.alarm_sound_01
    }
}
