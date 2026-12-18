package com.jimmyjim.ironsync

import com.jimmyjim.ironsync.domain.MuscleTierEngine
import com.jimmyjim.ironsync.domain.PrLiftInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuscleTierEngineTest {

    @Test
    fun `ladder is programmatically generated with 21 steps in ascending 1 2 3 hierarchy`() {
        val ladder = MuscleTierEngine.defaultLadder
        assertEquals(21, ladder.size)
        assertEquals("Wood 1", ladder.first().label)
        assertEquals("Wood 2", ladder[1].label)
        assertEquals("Wood 3", ladder[2].label)
        assertEquals("Bronze 1", ladder[3].label)
        assertEquals("Mythic 1", ladder[18].label)
        assertEquals("Mythic 2", ladder[19].label)
        assertEquals("Mythic 3", ladder.last().label)

        // Strict monotonic 1,2,3 division numbering per tier
        ladder.chunked(3).forEachIndexed { tierIdx, chunk ->
            assertEquals(listOf(1, 2, 3), chunk.map { it.divisionNumber })
            assertTrue(chunk.all { it.tierIndex == tierIdx })
        }
    }

    @Test
    fun `epley 1rm handles reps 1 exact weight, multi-rep formula, and invalid inputs`() {
        assertEquals(100.0, MuscleTierEngine.estimate1RmEpleyKg(100.0, 1), 1e-6)
        assertEquals(100.0 * (1.0 + 10.0 / 30.0), MuscleTierEngine.estimate1RmEpleyKg(100.0, 10), 1e-6)
        assertEquals(0.0, MuscleTierEngine.estimate1RmEpleyKg(0.0, 8), 1e-6)
        assertEquals(0.0, MuscleTierEngine.estimate1RmEpleyKg(-50.0, 5), 1e-6)
        assertEquals(0.0, MuscleTierEngine.estimate1RmEpleyKg(80.0, 0), 1e-6)
        assertEquals(0.0, MuscleTierEngine.estimate1RmEpleyKg(Double.NaN, 5), 1e-6)
        assertEquals(0.0, MuscleTierEngine.estimate1RmEpleyKg(Double.POSITIVE_INFINITY, 5), 1e-6)
    }

    @Test
    fun `normalization equalizes 100kg incline at k 0_8 and 125kg flat at k 1_0`() {
        val inclineReport = MuscleTierEngine.computeReportFromInputs(
            listOf(PrLiftInput("incline_bench", weightKg = 100.0, reps = 1))
        )
        val flatReport = MuscleTierEngine.computeReportFromInputs(
            listOf(PrLiftInput("bench_press", weightKg = 125.0, reps = 1))
        )

        val inclineStat = inclineReport.groupStats["chest"]!!
        val flatStat = flatReport.groupStats["chest"]!!

        assertEquals(125.0, inclineStat.bestNormalized1rmKg!!, 1e-6)
        assertEquals(125.0, flatStat.bestNormalized1rmKg!!, 1e-6)
        assertEquals(inclineStat.tier, flatStat.tier)
        assertEquals(inclineStat.progressToNext, flatStat.progressToNext, 1e-5f)
    }

    @Test
    fun `floor, cap, and below-floor above-cap boundaries behave accurately`() {
        val floorKg = 25.0
        val capKg = 160.0

        val belowFloor = MuscleTierEngine.mapScoreToTier(10.0, floorKg, capKg)
        assertEquals(0, belowFloor.index)
        assertEquals("Wood 1", belowFloor.tier.label)
        assertEquals(0f, belowFloor.progress, 1e-6f)

        val atFloor = MuscleTierEngine.mapScoreToTier(25.0, floorKg, capKg)
        assertEquals(0, atFloor.index)
        assertEquals("Wood 1", atFloor.tier.label)
        assertEquals(0f, atFloor.progress, 1e-6f)

        val atCap = MuscleTierEngine.mapScoreToTier(160.0, floorKg, capKg)
        assertEquals(20, atCap.index)
        assertEquals("Mythic 3", atCap.tier.label)
        assertEquals(1f, atCap.progress, 1e-6f)

        val aboveCap = MuscleTierEngine.mapScoreToTier(220.0, floorKg, capKg)
        assertEquals(20, aboveCap.index)
        assertEquals("Mythic 3", aboveCap.tier.label)
        assertEquals(1f, aboveCap.progress, 1e-6f)
    }

    @Test
    fun `progress fraction equals fractional part of linear scaled index`() {
        val floorKg = 25.0
        val capKg = 160.0
        val targetScaled = 7.65
        val scoreKg = floorKg + (targetScaled / 21.0) * (capKg - floorKg)

        val mapped = MuscleTierEngine.mapScoreToTier(scoreKg, floorKg, capKg)
        assertEquals(7, mapped.index)
        assertEquals(0.65f, mapped.progress, 1e-4f)
    }

    @Test
    fun `leg curl stays in legs rather than inflating biceps and bw dips calibrate accurately`() {
        val report = MuscleTierEngine.computeReportFromInputs(
            listOf(
                PrLiftInput("0586", 60.0, 1), // Lever lying leg curl -> legs (NOT biceps!)
                PrLiftInput("0251", 85.4, 1)  // Chest dip -> chest (~68kg eq, NOT Mythic!)
            )
        )
        assertNull(report.groupStats["biceps"]?.tier)
        assertNotNull(report.groupStats["legs"]?.tier)
        val chestIdx = report.groupStats["chest"]!!.tier!!.index
        assertTrue(chestIdx in 4..10) // Realistic Bronze/Silver band
    }

    @Test
    fun `same weight across different difficulty exercises yields accurate difficulty-adjusted tiers`() {
        // 100kg Leg Press (k=2.4) is much easier than 100kg Back Squat (k=1.0),
        // which is much lower than 55kg Barbell Curl (k=1.0 vs biceps cap 75kg)
        val legPressReport = MuscleTierEngine.computeReportFromInputs(listOf(PrLiftInput("0739", 100.0, 1)))
        val squatReport = MuscleTierEngine.computeReportFromInputs(listOf(PrLiftInput("3593", 100.0, 1)))
        val curlReport = MuscleTierEngine.computeReportFromInputs(listOf(PrLiftInput("0031", 55.0, 1)))

        val legPressIdx = legPressReport.groupStats["legs"]!!.tier!!.index
        val squatIdx = squatReport.groupStats["legs"]!!.tier!!.index
        val curlIdx = curlReport.groupStats["biceps"]!!.tier!!.index

        assertTrue(squatIdx > legPressIdx)
        assertTrue(curlIdx > squatIdx)
    }

    @Test
    fun `empty, invalid, and unknown exercise inputs are handled safely and log warnings`() {
        val emptyReport = MuscleTierEngine.computeReportFromInputs(emptyList())
        assertNull(emptyReport.fullBodyTier)
        assertEquals(0, emptyReport.rankedGroupsCount)
        assertEquals(7, emptyReport.groups.size)
        assertNull(emptyReport.groupStats["chest"]?.tier)

        val warnings = mutableListOf<String>()
        val mixedReport = MuscleTierEngine.computeReportFromInputs(
            inputs = listOf(
                PrLiftInput("unknown_lift_999", 100.0, 5), // unknown -> warn & ignore
                PrLiftInput("bench_press", 0.0, 10), // unweighted / 0 kg -> ignore silently
                PrLiftInput("bench_press", -20.0, 5), // negative -> ignore silently
                PrLiftInput("db_press", 45.0, 1) // valid chest: 45 / 0.45 = 100 kg
            ),
            onWarning = { warnings.add(it) }
        )

        assertEquals(1, warnings.size)
        assertEquals(1, mixedReport.warningsCount)
        assertEquals(1, mixedReport.rankedGroupsCount)
        assertEquals(100.0, mixedReport.groupStats["chest"]!!.bestNormalized1rmKg!!, 1e-6)
        assertNotNull(mixedReport.fullBodyTier)
    }

    @Test
    fun `default config catalog includes starter keys and all seeded exercises`() {
        val cfg = MuscleTierEngine.defaultCatalog
        assertTrue(cfg.exercises.containsKey("bench_press"))
        assertTrue(cfg.exercises.containsKey("incline_bench"))
        assertTrue(cfg.exercises.containsKey("db_press"))
        assertTrue(cfg.exercises.containsKey("back_squat"))
        assertTrue(cfg.exercises.containsKey("leg_press"))
        assertTrue(cfg.exercises.containsKey("0025"))
        assertTrue(cfg.exercises.containsKey("3593"))
        assertTrue(cfg.exercises.size >= 5600)
        assertEquals(listOf("chest", "back", "legs", "shoulders", "biceps", "triceps", "core"), cfg.groups.map { it.id })
    }
}
