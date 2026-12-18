package com.jimmyjim.ironsync

import com.jimmyjim.ironsync.data.local.dao.PrEntryWithMuscles
import com.jimmyjim.ironsync.domain.MuscleGrowthEngine
import com.jimmyjim.ironsync.domain.PrEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleGrowthEngineTest {

    private fun entry(
        id: String,
        exId: String,
        exName: String,
        weightKg: Double,
        reps: Int,
        at: Long,
        bodyPart: String = "chest",
        target: String = "pectorals",
        secondary: String = "triceps, front delts"
    ) = PrEntryWithMuscles(
        id = id,
        exerciseId = exId,
        exerciseName = exName,
        weightKg = weightKg,
        reps = reps,
        estimated1rmKg = PrEngine.estimate1RmKg(weightKg, reps),
        achievedAt = at,
        bodyPart = bodyPart,
        target = target,
        secondaryMuscles = secondary
    )

    @Test
    fun `prior baseline before period calculates accurate growth percentage`() {
        val entries = listOf(
            entry("1", "bench", "Barbell Bench Press", 100.0, 1, at = 1_000L),
            entry("2", "bench", "Barbell Bench Press", 120.0, 1, at = 5_000L)
        )
        val report = MuscleGrowthEngine.computeReport(entries, startMs = 2_000L, endMs = 10_000L)

        val chest = report.statsByMuscle["chest"]
        assertNotNull(chest)
        assertEquals(20.0, chest!!.growthPercent!!, 0.01)
        assertEquals("+20%", chest.shortBadgeText)

        // Secondary muscles also receive the weighted lift percentage when no other direct lift exists
        assertEquals(20.0, report.statsByMuscle["triceps"]!!.growthPercent!!, 0.01)
        assertEquals(20.0, report.statsByMuscle["shoulders"]!!.growthPercent!!, 0.01)
        assertNull(report.statsByMuscle["quads"]!!.growthPercent)
        assertEquals("0%", report.statsByMuscle["quads"]!!.shortBadgeText)
    }

    @Test
    fun `multiple entries inside period with no prior baseline compare first to peak`() {
        val entries = listOf(
            entry("1", "squat", "Barbell Squat", 100.0, 1, at = 3_000L, bodyPart = "upper legs", target = "quads", secondary = "glutes, hamstrings"),
            entry("2", "squat", "Barbell Squat", 115.0, 1, at = 6_000L, bodyPart = "upper legs", target = "quads", secondary = "glutes, hamstrings")
        )
        val report = MuscleGrowthEngine.computeReport(entries, startMs = 1_000L, endMs = 10_000L)

        assertEquals(15.0, report.statsByMuscle["quads"]!!.growthPercent!!, 0.01)
        assertEquals(15.0, report.statsByMuscle["glutes"]!!.growthPercent!!, 0.01)
        assertEquals(15.0, report.statsByMuscle["hamstrings"]!!.growthPercent!!, 0.01)
    }

    @Test
    fun `single entry with no prior baseline yields zero percent growth`() {
        val entries = listOf(
            entry("1", "curl", "Barbell Curl", 40.0, 8, at = 5_000L, bodyPart = "upper arms", target = "biceps", secondary = "forearms")
        )
        val report = MuscleGrowthEngine.computeReport(entries, startMs = 1_000L, endMs = 10_000L)

        assertEquals(0.0, report.statsByMuscle["biceps"]!!.growthPercent!!, 0.001)
        assertEquals("0%", report.statsByMuscle["biceps"]!!.shortBadgeText)
    }

    @Test
    fun `custom date range excludes entries outside window`() {
        val entries = listOf(
            entry("1", "deadlift", "Deadlift", 100.0, 1, at = 1_000L, bodyPart = "back", target = "lats", secondary = "lower back, hamstrings"),
            entry("2", "deadlift", "Deadlift", 150.0, 1, at = 20_000L, bodyPart = "back", target = "lats", secondary = "lower back, hamstrings")
        )
        val report = MuscleGrowthEngine.computeReport(entries, startMs = 5_000L, endMs = 10_000L)

        assertEquals(0, report.entriesInPeriodCount)
        assertEquals(0, report.activeMusclesCount)
        assertNull(report.statsByMuscle["back"]!!.growthPercent)
    }

    @Test
    fun `primary exercise outweighs secondary stimulation in weighted average`() {
        val entries = listOf(
            // Bench +10% (chest primary 1.0, triceps secondary 0.45)
            entry("1", "bench", "Bench", 100.0, 1, at = 1_000L, bodyPart = "chest", target = "pectorals", secondary = "triceps"),
            entry("2", "bench", "Bench", 110.0, 1, at = 5_000L, bodyPart = "chest", target = "pectorals", secondary = "triceps"),
            // Triceps pushdown +30% (triceps primary 1.0)
            entry("3", "pd", "Pushdown", 50.0, 1, at = 1_000L, bodyPart = "upper arms", target = "triceps", secondary = ""),
            entry("4", "pd", "Pushdown", 65.0, 1, at = 6_000L, bodyPart = "upper arms", target = "triceps", secondary = "")
        )
        val report = MuscleGrowthEngine.computeReport(entries, startMs = 2_000L, endMs = 10_000L)
        // Triceps weighted avg = (10 * 0.45 + 30 * 1.0) / 1.45 = 34.5 / 1.45 = 23.793%
        assertEquals(23.79, report.statsByMuscle["triceps"]!!.growthPercent!!, 0.05)
    }

    @Test
    fun `strength intensity increases with strength and scales inversely with body weight`() {
        val entries = listOf(
            entry("1", "bench", "Barbell Bench Press", 90.0, 1, at = 5_000L, bodyPart = "chest", target = "pectorals", secondary = "triceps")
        )
        val lighterLifter = MuscleGrowthEngine.computeReport(entries, startMs = 0L, endMs = 10_000L, bodyWeightKg = 60.0)
        val heavierLifter = MuscleGrowthEngine.computeReport(entries, startMs = 0L, endMs = 10_000L, bodyWeightKg = 100.0)

        val lightChest = lighterLifter.statsByMuscle["chest"]!!
        val heavyChest = heavierLifter.statsByMuscle["chest"]!!
        assertEquals(1.5, lightChest.relativeStrengthBw!!, 0.01)
        assertEquals(0.9, heavyChest.relativeStrengthBw!!, 0.01)
        assertTrue(lightChest.strengthIntensity > heavyChest.strengthIntensity)
        assertEquals(0f, lighterLifter.statsByMuscle["quads"]!!.strengthIntensity, 0.0001f)
    }
}
