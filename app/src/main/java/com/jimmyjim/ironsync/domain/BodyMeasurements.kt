package com.jimmyjim.ironsync.domain

import androidx.compose.runtime.Immutable
import com.jimmyjim.ironsync.data.local.entity.BodyMeasurementEntity
import kotlin.math.abs
import kotlin.math.roundToInt

enum class MeasurementUnit(val label: String) {
    CM("cm"),
    IN("in")
}

/**
 * Anthropometric sites mapped directly to anatomical regions in [BodySvgPaths].
 */
enum class BodyMeasurementSite(
    val id: String,
    val label: String,
    val shortLabel: String,
    val muscleId: String
) {
    CHEST("chest", "Chest", "Chest", "chest"),
    SHOULDERS("shoulders", "Shoulders", "Delts", "shoulders"),
    NECK("neck", "Neck", "Neck", "trapezius"),
    BICEPS("biceps", "Arms (Biceps)", "Arms", "biceps"),
    FOREARM("forearm", "Forearms", "Forearms", "forearm"),
    WAIST("waist", "Waist", "Waist", "abdomen"),
    HIPS("hips", "Hips / Glutes", "Glutes", "glutes"),
    THIGH("thigh", "Thighs", "Quads", "quads"),
    CALF("calf", "Calves", "Calves", "calves");

    companion object {
        fun fromId(id: String?): BodyMeasurementSite =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CHEST

        fun fromMuscleId(muscleId: String): BodyMeasurementSite? = when (muscleId) {
            "chest" -> CHEST
            "shoulders" -> SHOULDERS
            "trapezius", "back", "lowerback" -> NECK
            "biceps", "triceps" -> BICEPS
            "forearm" -> FOREARM
            "abdomen", "obliques" -> WAIST
            "glutes" -> HIPS
            "quads", "hamstrings" -> THIGH
            "calves" -> CALF
            else -> null
        }
    }
}

@Immutable
data class BodyMeasurementStat(
    val site: BodyMeasurementSite,
    val latestCm: Double?,
    val baselineCm: Double?,
    val latestAtMs: Long?,
    val deltaCm: Double?,
    val growthPercent: Double?,
    val weeklyRateCm: Double?,
    val entryCount: Int
)

@Immutable
data class BodyMeasurementReport(
    val startMs: Long,
    val endMs: Long,
    val statsBySite: Map<BodyMeasurementSite, BodyMeasurementStat>,
    val overallGrowthPercent: Double?,
    val trackedSitesCount: Int,
    val entriesInPeriodCount: Int
)

object MeasurementCodec {
    private const val CM_PER_INCH = 2.54

    fun cmToDisplay(cm: Double, unit: MeasurementUnit): Double =
        when (unit) {
            MeasurementUnit.CM -> cm
            MeasurementUnit.IN -> cm / CM_PER_INCH
        }

    fun displayToCm(value: Double, unit: MeasurementUnit): Double =
        when (unit) {
            MeasurementUnit.CM -> value
            MeasurementUnit.IN -> value * CM_PER_INCH
        }

    fun formatValue(cm: Double, unit: MeasurementUnit): String {
        val v = cmToDisplay(cm, unit)
        val rounded = (v * 10.0).roundToInt() / 10.0
        val num = if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
        return "$num ${unit.label}"
    }

    fun formatSignedDelta(deltaCm: Double, unit: MeasurementUnit): String {
        val v = cmToDisplay(deltaCm, unit)
        val rounded = (v * 10.0).roundToInt() / 10.0
        val absText = if (abs(rounded) % 1.0 == 0.0) abs(rounded).toInt().toString() else abs(rounded).toString()
        return when {
            rounded > 0.0 -> "+$absText ${unit.label}"
            rounded < 0.0 -> "-$absText ${unit.label}"
            else -> "0 ${unit.label}"
        }
    }

    fun computeReport(
        entries: List<BodyMeasurementEntity>,
        startMs: Long,
        endMs: Long
    ): BodyMeasurementReport {
        val boundedEnd = if (endMs <= 0L) Long.MAX_VALUE else endMs
        val upToEnd = entries.filter { it.measuredAt <= boundedEnd && it.valueCm > 0.0 }
        val bySite = upToEnd.groupBy { BodyMeasurementSite.fromId(it.siteId) }

        val stats = LinkedHashMap<BodyMeasurementSite, BodyMeasurementStat>(BodyMeasurementSite.entries.size)
        var periodCount = 0
        val activeGrowths = ArrayList<Double>()

        for (site in BodyMeasurementSite.entries) {
            val allForSite = bySite[site].orEmpty().sortedBy { it.measuredAt }
            val inRange = allForSite.filter { it.measuredAt >= startMs }
            periodCount += inRange.size

            val latest = inRange.lastOrNull() ?: allForSite.lastOrNull()
            val beforeStart = allForSite.lastOrNull { it.measuredAt < startMs }
            val baseline = beforeStart ?: inRange.firstOrNull()

            if (latest == null) {
                stats[site] = BodyMeasurementStat(
                    site = site,
                    latestCm = null,
                    baselineCm = null,
                    latestAtMs = null,
                    deltaCm = null,
                    growthPercent = null,
                    weeklyRateCm = null,
                    entryCount = allForSite.size
                )
            } else {
                val baseVal = baseline?.valueCm ?: latest.valueCm
                val baseTime = baseline?.measuredAt ?: latest.measuredAt
                val delta = latest.valueCm - baseVal
                val pct = if (baseVal > 0.0) (delta / baseVal) * 100.0 else 0.0
                val elapsedDays = ((latest.measuredAt - baseTime).coerceAtLeast(0L)) / 86_400_000.0
                val weeklyRate = if (elapsedDays >= 1.0) delta / (elapsedDays / 7.0) else null
                if (allForSite.size >= 2 || inRange.isNotEmpty()) {
                    activeGrowths += pct
                }
                stats[site] = BodyMeasurementStat(
                    site = site,
                    latestCm = latest.valueCm,
                    baselineCm = baseVal,
                    latestAtMs = latest.measuredAt,
                    deltaCm = delta,
                    growthPercent = pct,
                    weeklyRateCm = weeklyRate,
                    entryCount = allForSite.size
                )
            }
        }

        val overall = if (activeGrowths.isNotEmpty()) activeGrowths.average() else null
        return BodyMeasurementReport(
            startMs = startMs,
            endMs = endMs,
            statsBySite = stats,
            overallGrowthPercent = overall,
            trackedSitesCount = stats.values.count { it.latestCm != null },
            entriesInPeriodCount = periodCount
        )
    }
}
