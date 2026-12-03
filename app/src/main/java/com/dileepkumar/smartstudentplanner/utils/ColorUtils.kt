package com.dileepkumar.smartstudentplanner.utils

import android.graphics.Color

object ColorUtils {
    val PRESET_COLORS = listOf(
        "#4F46E5", // Indigo
        "#0D9488", // Teal
        "#2563EB", // Blue
        "#7C3AED", // Purple
        "#DB2777", // Pink
        "#D97706", // Amber
        "#059669", // Emerald
        "#DC2626", // Red
        "#0284C7", // Sky
        "#475569"  // Slate
    )

    fun parseColor(colorHex: String?, defaultColor: Int = Color.parseColor("#4F46E5")): Int {
        if (colorHex.isNullOrBlank()) return defaultColor
        return try {
            Color.parseColor(colorHex)
        } catch (e: Exception) {
            defaultColor
        }
    }
}
