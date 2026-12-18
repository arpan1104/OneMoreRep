package com.jimmyjim.ironsync.domain

import com.jimmyjim.ironsync.data.remote.DatabaseTableUsageDto
import com.jimmyjim.ironsync.data.remote.DatabaseUsageReportDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseUsageEstimatorTest {

    private fun sampleReport(
        prRecent: Int = 80,
        bwRecent: Int = 20,
        tokensRecent: Int = 160
    ) = DatabaseUsageReportDto(
        collectedAtMs = 1_797_575_762_998L,
        dbTotalBytes = 13_219_507L,
        dbFreeLimitBytes = 524_288_000L,
        publicTotalBytes = 630_784L,
        authTotalBytes = 1_613_824L,
        storageSchemaBytes = 442_368L,
        realtimeSchemaBytes = 311_296L,
        systemCatalogBytes = 10_221_235L,
        storageBucketBytes = 12_695_496L,
        storageBucketFreeLimitBytes = 1_073_741_824L,
        storageBucketFiles = 1,
        avatarPhotoBytes = 23_084L,
        avatarPhotoCount = 4,
        registeredUsersCount = 5,
        refreshTokensCount = tokensRecent,
        refreshTokensRecentCount = tokensRecent,
        projectAgeDays = 4.0,
        recentWindowDays = 4.0,
        prEntriesTotalCount = prRecent,
        bodyWeightsTotalCount = bwRecent,
        prEntriesRecentCount = prRecent,
        bodyWeightsRecentCount = bwRecent,
        tables = listOf(
            DatabaseTableUsageDto("profiles", "Profiles & Avatars", "profiles", 5, 8_192, 32_768, 155_648, 196_608),
            DatabaseTableUsageDto("pr_entries", "Workout PR Logs", "workouts", 79, 16_384, 32_768, 40_960, 90_112),
            DatabaseTableUsageDto("personal_records", "Best Lift Summaries", "workouts", 65, 16_384, 16_384, 40_960, 73_728),
            DatabaseTableUsageDto("crew_friends", "Crew Connections", "social", 13, 8_192, 32_768, 32_768, 73_728),
            DatabaseTableUsageDto("body_weights", "Body Weight Logs", "body_metrics", 18, 8_192, 32_768, 8_192, 49_152)
        )
    )

    @Test
    fun `computes storage quotas, remaining headroom, and category grouping accurately`() {
        val analysis = DatabaseUsageEstimator.analyze(sampleReport())

        assertEquals(524_288_000L - 13_219_507L, analysis.dbRemainingBytes)
        assertTrue(analysis.dbUsagePercent in 2.4f..2.6f)
        assertTrue(analysis.storageUsagePercent in 1.1f..1.3f)

        val topCat = analysis.categoryBreakdowns.first()
        assertEquals(UsageDataCategory.PROFILES, topCat.category)
        assertEquals(196_608L, topCat.bytes)

        val workoutCat = analysis.categoryBreakdowns.first { it.category == UsageDataCategory.WORKOUTS }
        assertEquals(90_112L + 73_728L, workoutCat.bytes)
        assertEquals(79L + 65L, workoutCat.rows)

        assertTrue(analysis.headroom.additionalPrEntries > 1_000_000L)
        assertTrue(analysis.headroom.additionalAvatarPhotos > 50_000L)
    }

    @Test
    fun `handles idle database without dividing by zero and distinguishes heavy stress scenarios`() {
        val idleAnalysis = DatabaseUsageEstimator.analyze(
            sampleReport(prRecent = 0, bwRecent = 0, tokensRecent = 0)
        )
        val idleCurrent = idleAnalysis.projections.getValue(UsageProjectionScenario.CURRENT_PACE)
        assertTrue(idleCurrent.estimatedDaysToDbLimit.isInfinite())
        assertEquals("100+ yrs (Idle)", DatabaseUsageEstimator.formatRunwayDuration(idleCurrent.estimatedDaysToDbLimit))

        val activeAnalysis = DatabaseUsageEstimator.analyze(sampleReport())
        val currentProj = activeAnalysis.projections.getValue(UsageProjectionScenario.CURRENT_PACE)
        val heavyProj = activeAnalysis.projections.getValue(UsageProjectionScenario.HEAVY_CREW)
        val scale100Proj = activeAnalysis.projections.getValue(UsageProjectionScenario.GROWING_100)

        assertTrue(currentProj.totalDailyBytes > 0.0)
        assertTrue(heavyProj.totalDailyBytes > currentProj.totalDailyBytes)
        assertTrue(scale100Proj.totalDailyBytes > heavyProj.totalDailyBytes)
        assertTrue(currentProj.estimatedDaysToDbLimit > heavyProj.estimatedDaysToDbLimit)
        assertTrue(heavyProj.estimatedDaysToDbLimit > scale100Proj.estimatedDaysToDbLimit)
    }
}
