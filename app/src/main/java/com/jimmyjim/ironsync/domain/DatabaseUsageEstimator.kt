package com.jimmyjim.ironsync.domain

import androidx.compose.runtime.Immutable
import com.jimmyjim.ironsync.data.remote.DatabaseTableUsageDto
import com.jimmyjim.ironsync.data.remote.DatabaseUsageReportDto
import java.util.Locale
import kotlin.math.roundToLong

enum class UsageProjectionScenario(
    val id: String,
    val label: String,
    val subtitle: String
) {
    CURRENT_PACE("current", "Current", "Live observed crew pace"),
    HEAVY_CREW("heavy", "10 Heavy", "10 lifters × 50 PRs/day"),
    GROWING_100("scale100", "100 Lifters", "100 lifters × 12 PRs/day")
}

enum class UsageDataCategory(val id: String, val label: String, val accentHex: Long) {
    PROFILES("profiles", "Profiles & Avatars", 0xFFD9A184L),
    WORKOUTS("workouts", "PR Logs & Best Records", 0xFFE8C15AL),
    BODY_METRICS("body_metrics", "Body Weight & Measurements", 0xFF8FA377L),
    SOCIAL("social", "Crew Connections", 0xFF7FA8C9L),
    EXERCISES("exercises", "Custom Exercises", 0xFF42C9BFL),
    SYSTEM("system", "Notifications & OTA Config", 0xFF9D72F4L)
}

@Immutable
data class UsageSchemaSlice(
    val label: String,
    val detail: String,
    val bytes: Long,
    val shareFraction: Float,
    val colorHex: Long
)

@Immutable
data class UsageCategoryBreakdown(
    val category: UsageDataCategory,
    val bytes: Long,
    val rows: Long,
    val heapBytes: Long,
    val indexBytes: Long,
    val extraBytes: Long,
    val shareOfPublicFraction: Float,
    val shareOfDbFraction: Float,
    val extraNote: String? = null
)

@Immutable
data class UsageTableDetail(
    val tableName: String,
    val label: String,
    val category: UsageDataCategory,
    val liveRows: Long,
    val heapBytes: Long,
    val indexBytes: Long,
    val extraBytes: Long,
    val totalBytes: Long
)

@Immutable
data class UsageScenarioProjection(
    val scenario: UsageProjectionScenario,
    val workoutDailyBytes: Double,
    val authChurnDailyBytes: Double,
    val totalDailyBytes: Double,
    val monthlyBytes: Double,
    val yearlyBytes: Double,
    val estimatedDaysToDbLimit: Double
)

@Immutable
data class UsageHeadroomCapacity(
    val additionalPrEntries: Long,
    val additionalBodyWeights: Long,
    val additionalMeasurements: Long,
    val additionalAvatarPhotos: Long,
    val additionalCustomExercises: Long
)

@Immutable
data class DatabaseUsageAnalysis(
    val collectedAtMs: Long,
    val dbTotalBytes: Long,
    val dbFreeLimitBytes: Long,
    val dbRemainingBytes: Long,
    val dbUsagePercent: Float,
    val storageBucketBytes: Long,
    val storageLimitBytes: Long,
    val storageRemainingBytes: Long,
    val storageUsagePercent: Float,
    val storageFilesCount: Int,
    val registeredUsersCount: Int,
    val refreshTokensCount: Int,
    val avatarPhotoBytes: Long,
    val avatarPhotoCount: Int,
    val projectAgeDays: Double,
    val recentWindowDays: Double,
    val observedPrsPerDay: Double,
    val observedWeighInsPerDay: Double,
    val observedMeasurementsPerDay: Double,
    val observedTokensPerDay: Double,
    val publicTotalBytes: Long,
    val authTotalBytes: Long,
    val platformTotalBytes: Long,
    val systemCatalogBytes: Long,
    val schemaSlices: List<UsageSchemaSlice>,
    val categoryBreakdowns: List<UsageCategoryBreakdown>,
    val tableDetails: List<UsageTableDetail>,
    val projections: Map<UsageProjectionScenario, UsageScenarioProjection>,
    val headroom: UsageHeadroomCapacity
)

object DatabaseUsageEstimator {
    const val SUPABASE_FREE_DB_BYTES: Long = 524_288_000L        // 500 MB (500 * 1024 * 1024)
    const val SUPABASE_FREE_STORAGE_BYTES: Long = 1_073_741_824L // 1 GB (1024 * 1024 * 1024)
    const val SUPABASE_FREE_MAU_LIMIT: Int = 50_000
    const val APP_MAX_USERS_LIMIT: Int = AuthCapacityPolicy.MAX_REGISTERED_USERS

    private const val PR_ENTRY_MARGINAL_BYTES = 340.0
    private const val BODY_WEIGHT_MARGINAL_BYTES = 240.0
    private const val BODY_MEASUREMENT_MARGINAL_BYTES = 260.0
    private const val CUSTOM_EXERCISE_MARGINAL_BYTES = 760.0
    private const val NOTIFICATION_MARGINAL_BYTES = 320.0
    private const val AUTH_REFRESH_MARGINAL_BYTES = 280.0
    private const val DEFAULT_AVATAR_BYTES = 6_500L

    fun analyze(raw: DatabaseUsageReportDto): DatabaseUsageAnalysis {
        val dbLimit = raw.dbFreeLimitBytes.takeIf { it > 0L } ?: SUPABASE_FREE_DB_BYTES
        val dbUsed = raw.dbTotalBytes.coerceAtLeast(0L)
        val dbRemaining = (dbLimit - dbUsed).coerceAtLeast(0L)
        val dbPct = ((dbUsed.toDouble() / dbLimit.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)

        val storageLimit = raw.storageBucketFreeLimitBytes.takeIf { it > 0L } ?: SUPABASE_FREE_STORAGE_BYTES
        val storageUsed = raw.storageBucketBytes.coerceAtLeast(0L)
        val storageRemaining = (storageLimit - storageUsed).coerceAtLeast(0L)
        val storagePct = ((storageUsed.toDouble() / storageLimit.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)

        val platformBytes = (raw.storageSchemaBytes + raw.realtimeSchemaBytes).coerceAtLeast(0L)
        val publicBytes = raw.publicTotalBytes.coerceAtLeast(0L)
        val authBytes = raw.authTotalBytes.coerceAtLeast(0L)
        val catalogBytes = raw.systemCatalogBytes.coerceAtLeast(0L)
        val schemaDenom = (publicBytes + authBytes + platformBytes + catalogBytes).coerceAtLeast(1L).toFloat()

        val schemaSlices = listOf(
            UsageSchemaSlice(
                label = "Workout & Social Data (public)",
                detail = "PR logs, profiles, avatars, weights, friends",
                bytes = publicBytes,
                shareFraction = publicBytes / schemaDenom,
                colorHex = 0xFFD9A184L
            ),
            UsageSchemaSlice(
                label = "Auth, Sessions & Tokens (auth)",
                detail = "${raw.registeredUsersCount} users · ${raw.refreshTokensCount} refresh tokens",
                bytes = authBytes,
                shareFraction = authBytes / schemaDenom,
                colorHex = 0xFF7FA8C9L
            ),
            UsageSchemaSlice(
                label = "Storage & Realtime Meta",
                detail = "Bucket index & live subscriptions",
                bytes = platformBytes,
                shareFraction = platformBytes / schemaDenom,
                colorHex = 0xFF42C9BFL
            ),
            UsageSchemaSlice(
                label = "Postgres System Baseline",
                detail = "Fixed catalogs, extensions & WAL metadata",
                bytes = catalogBytes,
                shareFraction = catalogBytes / schemaDenom,
                colorHex = 0xFF6B7280L
            )
        )

        val tablesMapped = raw.tables.map { dto ->
            val cat = categoryForTable(dto)
            UsageTableDetail(
                tableName = dto.tableName,
                label = dto.label.ifBlank { dto.tableName },
                category = cat,
                liveRows = dto.liveRows.coerceAtLeast(0L),
                heapBytes = dto.heapBytes.coerceAtLeast(0L),
                indexBytes = dto.indexBytes.coerceAtLeast(0L),
                extraBytes = dto.toastBytes.coerceAtLeast(0L),
                totalBytes = dto.totalBytes.coerceAtLeast(0L)
            )
        }.sortedByDescending { it.totalBytes }

        val grouped = tablesMapped.groupBy { it.category }
        val categoryDenom = publicBytes.coerceAtLeast(1L).toFloat()
        val totalDbDenom = dbUsed.coerceAtLeast(1L).toFloat()

        val categoryBreakdowns = UsageDataCategory.entries.mapNotNull { cat ->
            val groupTables = grouped[cat].orEmpty()
            if (groupTables.isEmpty()) return@mapNotNull null
            val bytes = groupTables.sumOf { it.totalBytes }
            val extraNote = if (cat == UsageDataCategory.PROFILES && raw.avatarPhotoCount > 0) {
                "${raw.avatarPhotoCount} photos (${formatBytes(raw.avatarPhotoBytes)} base64)"
            } else null
            UsageCategoryBreakdown(
                category = cat,
                bytes = bytes,
                rows = groupTables.sumOf { it.liveRows },
                heapBytes = groupTables.sumOf { it.heapBytes },
                indexBytes = groupTables.sumOf { it.indexBytes },
                extraBytes = groupTables.sumOf { it.extraBytes },
                shareOfPublicFraction = (bytes / categoryDenom).coerceIn(0f, 1f),
                shareOfDbFraction = (bytes / totalDbDenom).coerceIn(0f, 1f),
                extraNote = extraNote
            )
        }.sortedByDescending { it.bytes }

        val ageDays = raw.projectAgeDays.coerceAtLeast(1.0)
        val recentDays = raw.recentWindowDays.coerceIn(1.0, 30.0)

        fun ratePerDay(recentCount: Int, totalCount: Int): Double =
            if (recentCount > 0) recentCount / recentDays else totalCount / ageDays

        val prPerDay = ratePerDay(raw.prEntriesRecentCount, raw.prEntriesTotalCount)
        val bwPerDay = ratePerDay(raw.bodyWeightsRecentCount, raw.bodyWeightsTotalCount)
        val bmPerDay = ratePerDay(raw.bodyMeasurementsRecentCount, raw.bodyMeasurementsTotalCount)
        val customPerDay = ratePerDay(raw.customExercisesRecentCount, raw.customExercisesTotalCount)
        val notifPerDay = ratePerDay(raw.notificationsRecentCount, raw.notificationsTotalCount)
        val tokensPerDay = ratePerDay(raw.refreshTokensRecentCount, raw.refreshTokensCount)

        val currentWorkoutDaily = prPerDay * PR_ENTRY_MARGINAL_BYTES +
            bwPerDay * BODY_WEIGHT_MARGINAL_BYTES +
            bmPerDay * BODY_MEASUREMENT_MARGINAL_BYTES +
            customPerDay * CUSTOM_EXERCISE_MARGINAL_BYTES +
            notifPerDay * NOTIFICATION_MARGINAL_BYTES
        val currentAuthDaily = tokensPerDay * AUTH_REFRESH_MARGINAL_BYTES

        fun buildProjection(
            scenario: UsageProjectionScenario,
            workoutDaily: Double,
            authDaily: Double
        ): UsageScenarioProjection {
            val totalDaily = (workoutDaily + authDaily).coerceAtLeast(0.0)
            val daysRemaining = if (totalDaily <= 0.0001) {
                Double.POSITIVE_INFINITY
            } else {
                dbRemaining.toDouble() / totalDaily
            }
            return UsageScenarioProjection(
                scenario = scenario,
                workoutDailyBytes = workoutDaily,
                authChurnDailyBytes = authDaily,
                totalDailyBytes = totalDaily,
                monthlyBytes = totalDaily * 30.0,
                yearlyBytes = totalDaily * 365.25,
                estimatedDaysToDbLimit = daysRemaining
            )
        }

        val heavyWorkoutDaily = 10.0 * (50.0 * PR_ENTRY_MARGINAL_BYTES + 1.0 * BODY_WEIGHT_MARGINAL_BYTES)
        val heavyAuthDaily = 10.0 * 4.0 * AUTH_REFRESH_MARGINAL_BYTES

        val scale100WorkoutDaily = 100.0 * (12.0 * PR_ENTRY_MARGINAL_BYTES + 0.5 * BODY_WEIGHT_MARGINAL_BYTES)
        val scale100AuthDaily = 100.0 * 3.0 * AUTH_REFRESH_MARGINAL_BYTES

        val projections = linkedMapOf(
            UsageProjectionScenario.CURRENT_PACE to buildProjection(
                UsageProjectionScenario.CURRENT_PACE,
                currentWorkoutDaily,
                currentAuthDaily
            ),
            UsageProjectionScenario.HEAVY_CREW to buildProjection(
                UsageProjectionScenario.HEAVY_CREW,
                heavyWorkoutDaily,
                heavyAuthDaily
            ),
            UsageProjectionScenario.GROWING_100 to buildProjection(
                UsageProjectionScenario.GROWING_100,
                scale100WorkoutDaily,
                scale100AuthDaily
            )
        )

        val avgAvatarBytes = if (raw.avatarPhotoCount > 0 && raw.avatarPhotoBytes > 0L) {
            (raw.avatarPhotoBytes / raw.avatarPhotoCount).coerceAtLeast(2_048L)
        } else {
            DEFAULT_AVATAR_BYTES
        }

        val headroom = UsageHeadroomCapacity(
            additionalPrEntries = (dbRemaining / PR_ENTRY_MARGINAL_BYTES).roundToLong(),
            additionalBodyWeights = (dbRemaining / BODY_WEIGHT_MARGINAL_BYTES).roundToLong(),
            additionalMeasurements = (dbRemaining / BODY_MEASUREMENT_MARGINAL_BYTES).roundToLong(),
            additionalAvatarPhotos = dbRemaining / avgAvatarBytes,
            additionalCustomExercises = (dbRemaining / CUSTOM_EXERCISE_MARGINAL_BYTES).roundToLong()
        )

        return DatabaseUsageAnalysis(
            collectedAtMs = raw.collectedAtMs,
            dbTotalBytes = dbUsed,
            dbFreeLimitBytes = dbLimit,
            dbRemainingBytes = dbRemaining,
            dbUsagePercent = dbPct,
            storageBucketBytes = storageUsed,
            storageLimitBytes = storageLimit,
            storageRemainingBytes = storageRemaining,
            storageUsagePercent = storagePct,
            storageFilesCount = raw.storageBucketFiles.coerceAtLeast(0),
            registeredUsersCount = raw.registeredUsersCount.coerceAtLeast(0),
            refreshTokensCount = raw.refreshTokensCount.coerceAtLeast(0),
            avatarPhotoBytes = raw.avatarPhotoBytes.coerceAtLeast(0L),
            avatarPhotoCount = raw.avatarPhotoCount.coerceAtLeast(0),
            projectAgeDays = ageDays,
            recentWindowDays = recentDays,
            observedPrsPerDay = prPerDay,
            observedWeighInsPerDay = bwPerDay,
            observedMeasurementsPerDay = bmPerDay,
            observedTokensPerDay = tokensPerDay,
            publicTotalBytes = publicBytes,
            authTotalBytes = authBytes,
            platformTotalBytes = platformBytes,
            systemCatalogBytes = catalogBytes,
            schemaSlices = schemaSlices,
            categoryBreakdowns = categoryBreakdowns,
            tableDetails = tablesMapped,
            projections = projections,
            headroom = headroom
        )
    }

    private fun categoryForTable(dto: DatabaseTableUsageDto): UsageDataCategory =
        when (dto.category.lowercase(Locale.US)) {
            "profiles" -> UsageDataCategory.PROFILES
            "workouts" -> UsageDataCategory.WORKOUTS
            "body_metrics" -> UsageDataCategory.BODY_METRICS
            "social" -> UsageDataCategory.SOCIAL
            "exercises" -> UsageDataCategory.EXERCISES
            else -> UsageDataCategory.SYSTEM
        }

    fun formatBytes(bytes: Long): String {
        val b = bytes.coerceAtLeast(0L)
        return when {
            b >= 1_073_741_824L -> String.format(Locale.US, "%.2f GB", b / 1_073_741_824.0)
            b >= 1_048_576L -> String.format(Locale.US, "%.2f MB", b / 1_048_576.0)
            b >= 1_024L -> String.format(Locale.US, "%.1f KB", b / 1_024.0)
            else -> "$b B"
        }
    }

    fun formatRatePerDay(bytesPerDay: Double): String {
        val b = bytesPerDay.coerceAtLeast(0.0)
        return when {
            b >= 1_048_576.0 -> String.format(Locale.US, "%.2f MB/day", b / 1_048_576.0)
            b >= 1_024.0 -> String.format(Locale.US, "%.1f KB/day", b / 1_024.0)
            else -> "${b.roundToLong()} B/day"
        }
    }

    fun formatRunwayDuration(days: Double): String {
        if (!days.isFinite() || days > 365_250.0) return "100+ yrs (Idle)"
        if (days < 1.0) return "< 1 day"
        val years = days / 365.25
        return when {
            years >= 10.0 -> String.format(Locale.US, "~%.0f years", years)
            years >= 1.5 -> String.format(Locale.US, "~%.1f years", years)
            days >= 60.0 -> String.format(Locale.US, "~%.1f months", days / 30.0)
            else -> String.format(Locale.US, "~%.0f days", days)
        }
    }

    fun formatCompactCount(count: Long): String = when {
        count >= 1_000_000L -> String.format(Locale.US, "%.2fM", count / 1_000_000.0)
        count >= 1_000L -> String.format(Locale.US, "%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}
