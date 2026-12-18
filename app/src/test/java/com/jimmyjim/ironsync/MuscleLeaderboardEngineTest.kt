package com.jimmyjim.ironsync

import com.jimmyjim.ironsync.data.local.dao.PersonalRecordWithExercise
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import com.jimmyjim.ironsync.domain.ComparisonWinner
import com.jimmyjim.ironsync.domain.MuscleLeaderboardCriterion
import com.jimmyjim.ironsync.domain.MuscleLeaderboardEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MuscleLeaderboardEngineTest {

    private fun rec(
        userId: String,
        exerciseId: String,
        name: String,
        target: String,
        bodyPart: String,
        best1rmKg: Double,
        maxWeightKg: Double = best1rmKg,
        reps: Int = 5
    ) = PersonalRecordWithExercise(
        userId = userId,
        exerciseId = exerciseId,
        exerciseName = name,
        maxWeightKg = maxWeightKg,
        maxWeightReps = reps,
        maxWeightDate = 1000L,
        best1rmKg = best1rmKg,
        best1rmWeightKg = maxWeightKg,
        best1rmReps = reps,
        best1rmDate = 1000L,
        maxReps = reps,
        maxRepsWeightKg = maxWeightKg,
        maxRepsDate = 1000L,
        updatedAt = 1000L,
        bodyPart = bodyPart,
        target = target,
        equipment = "barbell"
    )

    @Test
    fun `maps all seven muscle criteria cleanly`() {
        assertEquals(MuscleLeaderboardCriterion.CHEST, MuscleLeaderboardEngine.mapToCriterion("pectorals", "chest"))
        assertEquals(MuscleLeaderboardCriterion.SHOULDER, MuscleLeaderboardEngine.mapToCriterion("delts", "shoulders"))
        assertEquals(MuscleLeaderboardCriterion.BACK, MuscleLeaderboardEngine.mapToCriterion("lats", "back"))
        assertEquals(MuscleLeaderboardCriterion.BICEP, MuscleLeaderboardEngine.mapToCriterion("biceps", "upper arms", "Barbell curl"))
        assertEquals(MuscleLeaderboardCriterion.TRICEP, MuscleLeaderboardEngine.mapToCriterion("triceps", "upper arms", "Cable pushdown"))
        assertEquals(MuscleLeaderboardCriterion.LEG, MuscleLeaderboardEngine.mapToCriterion("quads", "upper legs"))
        assertEquals(MuscleLeaderboardCriterion.ABS, MuscleLeaderboardEngine.mapToCriterion("abs", "waist"))
        assertNull(MuscleLeaderboardEngine.mapToCriterion("cardiovascular system", "cardio"))
    }

    @Test
    fun `leaderboard scores only common exercises among competitors and supports full body`() {
        val me = ProfileEntity(id = "u1", displayName = "Arpan")
        val friend = ProfileEntity(id = "u2", displayName = "Sam")

        val records = listOf(
            // Common chest lift (Bench) + non-common chest lifts
            rec("u1", "0025", "Bench Press", "pectorals", "chest", 100.0),
            rec("u1", "0314", "Incline Press", "pectorals", "chest", 70.0),
            rec("u2", "0025", "Bench Press", "pectorals", "chest", 120.0),
            rec("u2", "9999", "Cable Fly", "pectorals", "chest", 95.0),
            // Common leg lift (Squat)
            rec("u1", "3593", "Squat", "quads", "upper legs", 140.0),
            rec("u2", "3593", "Squat", "quads", "upper legs", 110.0)
        )

        val chestRanks = MuscleLeaderboardEngine.computeLeaderboard(
            profiles = listOf(me, friend),
            allRecords = records,
            currentUserId = "u1",
            criterion = MuscleLeaderboardCriterion.CHEST
        )
        assertEquals(2, chestRanks.size)
        // Only Bench Press (0025) is common in Chest
        assertEquals("u2", chestRanks[0].userId)
        assertEquals(120.0, chestRanks[0].totalScoreKg, 0.01)
        assertEquals(1, chestRanks[0].commonExerciseCount)
        assertEquals("u1", chestRanks[1].userId)
        assertEquals(100.0, chestRanks[1].totalScoreKg, 0.01)

        // Full Body sums common lifts across Chest + Legs: Arpan (100 + 140 = 240) beats Sam (120 + 110 = 230)
        val fullBodyRanks = MuscleLeaderboardEngine.computeLeaderboard(
            profiles = listOf(me, friend),
            allRecords = records,
            currentUserId = "u1",
            criterion = MuscleLeaderboardCriterion.FULL_BODY
        )
        assertEquals(2, fullBodyRanks.size)
        assertEquals("u1", fullBodyRanks[0].userId)
        assertEquals(240.0, fullBodyRanks[0].totalScoreKg, 0.01)
        assertEquals(2, fullBodyRanks[0].commonExerciseCount)
        assertEquals("u2", fullBodyRanks[1].userId)
        assertEquals(230.0, fullBodyRanks[1].totalScoreKg, 0.01)

        // Disjoint muscle exercises yield empty leaderboard
        val disjoint = listOf(
            rec("u1", "0001", "Dumbbell Fly", "pectorals", "chest", 60.0),
            rec("u2", "0002", "Machine Press", "pectorals", "chest", 90.0)
        )
        val emptyRanks = MuscleLeaderboardEngine.computeLeaderboard(
            profiles = listOf(me, friend),
            allRecords = disjoint,
            currentUserId = "u1",
            criterion = MuscleLeaderboardCriterion.CHEST
        )
        assertEquals(0, emptyRanks.size)
    }

    @Test
    fun `compareRecords computes wins ties and deltas accurately`() {
        val mine = listOf(
            rec("u1", "0025", "Bench Press", "pectorals", "chest", 100.0),
            rec("u1", "3593", "Squat", "quads", "upper legs", 140.0),
            rec("u1", "0294", "Bicep Curl", "biceps", "upper arms", 40.0)
        )
        val friend = listOf(
            rec("u2", "0025", "Bench Press", "pectorals", "chest", 110.0),
            rec("u2", "3593", "Squat", "quads", "upper legs", 125.0),
            rec("u2", "0032", "Deadlift", "glutes", "upper legs", 180.0)
        )

        val summary = MuscleLeaderboardEngine.compareRecords(mine, friend)
        assertEquals(1, summary.yourWins)
        assertEquals(1, summary.friendWins)
        assertEquals(0, summary.ties)
        assertEquals(4, summary.items.size)

        val bench = summary.items.first { it.exerciseId == "0025" }
        assertEquals(ComparisonWinner.FRIEND, bench.winner)
        assertEquals(-10.0, bench.deltaKg, 0.01)

        val squat = summary.items.first { it.exerciseId == "3593" }
        assertEquals(ComparisonWinner.YOU, squat.winner)
        assertEquals(15.0, squat.deltaKg, 0.01)
    }
}
