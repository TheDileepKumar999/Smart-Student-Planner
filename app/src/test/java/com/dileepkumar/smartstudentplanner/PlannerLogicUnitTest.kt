package com.dileepkumar.smartstudentplanner

import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import org.junit.Assert.*
import org.junit.Test

class PlannerLogicUnitTest {

    @Test
    fun testTimeConversionToMinutes() {
        assertEquals(540, DateTimeUtils.timeToMinutes("09:00"))
        assertEquals(630, DateTimeUtils.timeToMinutes("10:30"))
        assertEquals(0, DateTimeUtils.timeToMinutes("00:00"))
        assertEquals(1439, DateTimeUtils.timeToMinutes("23:59"))
    }

    @Test
    fun testFormatTime12Hour() {
        assertEquals("09:00 AM", DateTimeUtils.formatTime12Hour("09:00"))
        assertEquals("12:00 PM", DateTimeUtils.formatTime12Hour("12:00"))
        assertEquals("01:30 PM", DateTimeUtils.formatTime12Hour("13:30"))
        assertEquals("08:15 PM", DateTimeUtils.formatTime12Hour("20:15"))
    }

    @Test
    fun testDayNameLookup() {
        assertEquals("Monday", DateTimeUtils.getDayName(1))
        assertEquals("Tuesday", DateTimeUtils.getDayName(2))
        assertEquals("Wednesday", DateTimeUtils.getDayName(3))
        assertEquals("Thursday", DateTimeUtils.getDayName(4))
        assertEquals("Friday", DateTimeUtils.getDayName(5))
        assertEquals("Saturday", DateTimeUtils.getDayName(6))
        assertEquals("Sunday", DateTimeUtils.getDayName(7))
    }

    @Test
    fun testAttendancePercentageCalculation() {
        // Formula: Present / (Present + Absent) * 100
        val present = 18
        val absent = 2
        val leave = 5 // Leaves do not penalize attendance
        val effectiveTotal = present + absent
        val percentage = (present.toFloat() / effectiveTotal.toFloat()) * 100f
        assertEquals(90.0f, percentage, 0.01f)

        // 0 classes attended or held should be 100%
        val zeroTotal = 0
        val zeroPct = if (zeroTotal > 0) (0f / zeroTotal) * 100f else 100f
        assertEquals(100.0f, zeroPct, 0.01f)
    }

    @Test
    fun testTimetableOverlapAlgorithm() {
        // Class A: 09:00 - 10:30 (540 - 630)
        // Class B overlapping: 10:00 - 11:00 (600 - 660) -> overlaps!
        fun isOverlapping(startA: Int, endA: Int, startB: Int, endB: Int): Boolean {
            return startA < endB && endA > startB
        }

        assertTrue(isOverlapping(540, 630, 600, 660)) // Overlaps
        assertFalse(isOverlapping(540, 600, 600, 660)) // Consecutive - does not overlap!
        assertFalse(isOverlapping(540, 600, 630, 700)) // Separate - does not overlap
        assertTrue(isOverlapping(540, 700, 560, 600)) // Inside - overlaps
    }
}
