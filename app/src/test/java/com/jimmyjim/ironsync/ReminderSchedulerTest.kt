package com.jimmyjim.ironsync

import com.jimmyjim.ironsync.notifications.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Calendar

class ReminderSchedulerTest {

    @Test
    fun `schedules same day 7pm before 7pm on weekdays`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 15, 14, 30, 0) // Tuesday 2:30 PM
            set(Calendar.MILLISECOND, 0)
        }
        val next = Calendar.getInstance().apply {
            timeInMillis = ReminderScheduler.computeNextReminderTimeMs(cal.timeInMillis)
        }
        assertEquals(2026, next.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, next.get(Calendar.MONTH))
        assertEquals(15, next.get(Calendar.DAY_OF_MONTH))
        assertEquals(19, next.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, next.get(Calendar.MINUTE))
    }

    @Test
    fun `skips sunday after saturday 7pm and lands on monday 7pm`() {
        val satEvening = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 19, 19, 5, 0) // Saturday 7:05 PM
            set(Calendar.MILLISECOND, 0)
        }
        val next = Calendar.getInstance().apply {
            timeInMillis = ReminderScheduler.computeNextReminderTimeMs(satEvening.timeInMillis)
        }
        assertEquals(Calendar.MONDAY, next.get(Calendar.DAY_OF_WEEK))
        assertEquals(21, next.get(Calendar.DAY_OF_MONTH))
        assertEquals(19, next.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun `never schedules on sunday when triggered on sunday`() {
        val sundayMorning = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 20, 10, 0, 0) // Sunday 10:00 AM
            set(Calendar.MILLISECOND, 0)
        }
        val next = Calendar.getInstance().apply {
            timeInMillis = ReminderScheduler.computeNextReminderTimeMs(sundayMorning.timeInMillis)
        }
        assertNotEquals(Calendar.SUNDAY, next.get(Calendar.DAY_OF_WEEK))
        assertEquals(Calendar.MONDAY, next.get(Calendar.DAY_OF_WEEK))
        assertEquals(19, next.get(Calendar.HOUR_OF_DAY))
    }
}
