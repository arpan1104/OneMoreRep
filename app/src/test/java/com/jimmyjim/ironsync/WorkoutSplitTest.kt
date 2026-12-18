package com.jimmyjim.ironsync

import com.jimmyjim.ironsync.domain.SplitDay
import com.jimmyjim.ironsync.domain.SplitMuscleGroup
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class WorkoutSplitTest {

    private fun timeForDay(dayOfWeek: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 14, 10, 0, 0) // 2026-12-14 is Monday
            set(Calendar.MILLISECOND, 0)
            while (get(Calendar.DAY_OF_WEEK) != dayOfWeek) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    @Test
    fun `sunday never triggers daily split popup even if split has entries`() {
        val split = mapOf(
            SplitDay.MONDAY to listOf(SplitMuscleGroup.CHEST),
            SplitDay.SUNDAY to listOf(SplitMuscleGroup.LEGS)
        )
        val sundayMs = timeForDay(Calendar.SUNDAY)
        val (day, groups) = WorkoutSplitCodec.todayMuscleGroups(split, sundayMs)
        assertEquals(SplitDay.SUNDAY, day)
        assertTrue(groups.isEmpty())
        assertFalse(WorkoutSplitCodec.shouldShowDailyPopup(split, null, false, sundayMs))
    }

    @Test
    fun `later dismisses for session while no suppresses rest of same day`() {
        val split = mapOf(SplitDay.MONDAY to listOf(SplitMuscleGroup.CHEST, SplitMuscleGroup.TRICEPS))
        val mondayMs = timeForDay(Calendar.MONDAY)
        val mondayKey = WorkoutSplitCodec.dateKeyFor(mondayMs)

        // Fresh launch -> show
        assertTrue(WorkoutSplitCodec.shouldShowDailyPopup(split, null, false, mondayMs))
        // Tapped Later -> suppressed in current session
        assertFalse(WorkoutSplitCodec.shouldShowDailyPopup(split, null, true, mondayMs))
        // Reopened app (new session) -> shows again
        assertTrue(WorkoutSplitCodec.shouldShowDailyPopup(split, null, false, mondayMs))
        // Tapped No -> suppressed for today
        assertFalse(WorkoutSplitCodec.shouldShowDailyPopup(split, mondayKey, false, mondayMs))
        // Next day (Tuesday, if configured) -> shows again
        val tuesdaySplit = split + (SplitDay.TUESDAY to listOf(SplitMuscleGroup.BACK))
        val tuesdayMs = timeForDay(Calendar.TUESDAY)
        assertTrue(WorkoutSplitCodec.shouldShowDailyPopup(tuesdaySplit, mondayKey, false, tuesdayMs))
    }

    @Test
    fun `split and key lifts roundtrip encode and decode cleanly`() {
        val split = mapOf(
            SplitDay.MONDAY to listOf(SplitMuscleGroup.CHEST, SplitMuscleGroup.SHOULDERS),
            SplitDay.WEDNESDAY to listOf(SplitMuscleGroup.BACK, SplitMuscleGroup.BICEPS)
        )
        val decoded = WorkoutSplitCodec.decodeSplit(WorkoutSplitCodec.encodeSplit(split))
        assertEquals(split, decoded)

        val customLifts = listOf("0289", "3593", "0085", "0652")
        val decodedLifts = WorkoutSplitCodec.decodeKeyLifts(WorkoutSplitCodec.encodeKeyLifts(customLifts))
        assertEquals(customLifts, decodedLifts)
    }
}
