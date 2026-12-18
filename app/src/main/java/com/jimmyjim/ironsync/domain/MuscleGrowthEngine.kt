package com.jimmyjim.ironsync.domain

import androidx.compose.runtime.Immutable
import com.jimmyjim.ironsync.data.local.dao.PrEntryWithMuscles
import java.util.Calendar
import kotlin.math.pow
import kotlin.math.roundToInt

enum class GrowthPeriodPreset(val label: String, val days: Int?) {
    D7("7D", 7),
    D30("30D", 30),
    D90("90D", 90),
    Y1("1Y", 365),
    ALL("All", null),
    CUSTOM("Custom", null)
}

@Immutable
data class LiftGrowthContribution(
    val exerciseId: String,
    val exerciseName: String,
    val growthPercent: Double,
    val baseline1rmKg: Double,
    val peak1rmKg: Double,
    val entryCountInPeriod: Int,
    val isPrimary: Boolean
)

@Immutable
data class MuscleGrowthStat(
    val muscleId: String,
    val displayName: String,
    val growthPercent: Double?,
    val practicedExerciseCount: Int,
    val contributors: List<LiftGrowthContribution>,
    val peakStrength1rmKg: Double? = null,
    val relativeStrengthBw: Double? = null,
    val strengthIntensity: Float = 0f
) {
    val shortBadgeText: String
        get() = MuscleGrowthEngine.formatPercentBadge(growthPercent)
}

@Immutable
data class MuscleGrowthReport(
    val startMs: Long,
    val endMs: Long,
    val statsByMuscle: Map<String, MuscleGrowthStat>,
    val overallGrowthPercent: Double?,
    val activeMusclesCount: Int,
    val entriesInPeriodCount: Int,
    val bodyWeightKg: Double? = null,
    val usedFallbackBodyWeight: Boolean = true
)

object MuscleGrowthEngine {

    val ALL_MUSCLES: List<Pair<String, String>> = listOf(
        "chest" to "Chest",
        "shoulders" to "Shoulders",
        "biceps" to "Biceps",
        "triceps" to "Triceps",
        "forearm" to "Forearms",
        "trapezius" to "Traps",
        "back" to "Lats & Back",
        "lowerback" to "Lower Back",
        "abdomen" to "Abs",
        "obliques" to "Obliques",
        "glutes" to "Glutes",
        "quads" to "Quads",
        "hamstrings" to "Hamstrings",
        "calves" to "Calves"
    )

    private val DISPLAY_NAMES: Map<String, String> = ALL_MUSCLES.toMap()

    fun presetRange(preset: GrowthPeriodPreset, nowMs: Long = System.currentTimeMillis()): Pair<Long, Long> {
        if (preset == GrowthPeriodPreset.ALL || preset.days == null) {
            return 0L to nowMs
        }
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -preset.days)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis to nowMs
    }

    fun formatPercentBadge(pct: Double?): String {
        if (pct == null) return "0%"
        val rounded = (pct * 10.0).roundToInt() / 10.0
        val wholeOrDecimal = if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
        return when {
            rounded > 0.0 -> "+$wholeOrDecimal%"
            else -> "$wholeOrDecimal%"
        }
    }

    fun mapTokenToMuscleId(raw: String?): String? {
        val token = raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
        return when (token) {
            "chest", "pectorals", "upper chest" -> "chest"
            "shoulders", "front delts", "side delts", "rear delts", "delts", "rotator cuff" -> "shoulders"
            "biceps", "brachialis" -> "biceps"
            "triceps" -> "triceps"
            "forearm", "forearms", "lower arms", "wrists", "wrist flexors", "wrist extensors", "grip muscles", "hands" -> "forearm"
            "traps", "trapezius", "levator scapulae", "sternocleidomastoid", "neck" -> "trapezius"
            "back", "lats", "latissimus dorsi", "upper back", "rhomboids", "teres major" -> "back"
            "lowerback", "lower back", "spine", "erector spinae" -> "lowerback"
            "abs", "abdomen", "abdominals", "lower abs", "core", "serratus anterior", "hip flexors", "waist" -> "abdomen"
            "obliques" -> "obliques"
            "glutes", "abductors" -> "glutes"
            "quads", "quadriceps", "adductors", "inner thighs", "groin" -> "quads"
            "hamstrings" -> "hamstrings"
            "calves", "soleus", "gastrocnemius", "shins", "lower legs", "ankles", "ankle stabilizers", "feet" -> "calves"
            "upper arms" -> "biceps"
            "upper legs" -> "quads"
            else -> null
        }
    }

    fun resolveMusclesForExercise(
        bodyPart: String?,
        target: String?,
        secondaryMuscles: String?
    ): Pair<String?, Set<String>> {
        val primary = mapTokenToMuscleId(target) ?: mapTokenToMuscleId(bodyPart)
        val secondaries = secondaryMuscles
            .orEmpty()
            .split(',')
            .mapNotNull { mapTokenToMuscleId(it) }
            .filterTo(linkedSetOf()) { it != primary }
        return primary to secondaries
    }

    private const val DEFAULT_BODY_WEIGHT_KG = 75.0

    fun peakBwRatioForMuscle(muscleId: String): Double = when (muscleId) {
        "quads", "hamstrings", "glutes", "lowerback", "calves" -> 2.5
        "back", "chest" -> 2.0
        "shoulders", "triceps", "trapezius" -> 1.3
        "biceps", "forearm" -> 1.0
        "abdomen", "obliques" -> 1.2
        else -> 1.6
    }

    fun computeReport(
        entries: List<PrEntryWithMuscles>,
        startMs: Long,
        endMs: Long,
        bodyWeightKg: Double? = null
    ): MuscleGrowthReport {
        val rangeStart = minOf(startMs, endMs)
        val rangeEnd = maxOf(startMs, endMs)
        val validBw = bodyWeightKg?.takeIf { it > 20.0 }
        val effectiveBwKg = validBw ?: DEFAULT_BODY_WEIGHT_KG

        val entriesByExercise = entries.groupBy { it.exerciseId }

        val weightedSumByMuscle = mutableMapOf<String, Double>()
        val weightTotalByMuscle = mutableMapOf<String, Double>()
        val peakStrengthByMuscle = mutableMapOf<String, Double>()
        val contributorsByMuscle = mutableMapOf<String, MutableList<LiftGrowthContribution>>()
        var entriesInPeriod = 0

        for ((exerciseId, rawList) in entriesByExercise) {
            val sorted = rawList.sortedBy { it.achievedAt }
            val upToEnd = sorted.filter { it.achievedAt <= rangeEnd }
            val inPeriod = upToEnd.filter { it.achievedAt >= rangeStart }

            val sampleSource = inPeriod.lastOrNull() ?: upToEnd.lastOrNull() ?: continue
            val (primaryMuscle, secondaryMuscles) = resolveMusclesForExercise(
                bodyPart = sampleSource.bodyPart,
                target = sampleSource.target,
                secondaryMuscles = sampleSource.secondaryMuscles
            )
            if (primaryMuscle == null && secondaryMuscles.isEmpty()) continue

            // Always accumulate peak strength up to rangeEnd (accounting for body weight on bodyweight movements)
            val exercisePeakStrengthKg = upToEnd.maxOf { strengthScoreKg(it, effectiveBwKg) }
            if (primaryMuscle != null) {
                val prev = peakStrengthByMuscle[primaryMuscle] ?: 0.0
                if (exercisePeakStrengthKg > prev) peakStrengthByMuscle[primaryMuscle] = exercisePeakStrengthKg
            }
            for (sec in secondaryMuscles) {
                val weightedSec = exercisePeakStrengthKg * 0.22
                val prev = peakStrengthByMuscle[sec] ?: 0.0
                if (weightedSec > prev) peakStrengthByMuscle[sec] = weightedSec
            }

            if (inPeriod.isEmpty()) continue
            entriesInPeriod += inPeriod.size

            val sample = inPeriod.last()
            val prior = sorted.filter { it.achievedAt < rangeStart }
            val peakInPeriod = inPeriod.maxOf { scoreOf(it) }
            val baseline = when {
                prior.isNotEmpty() -> prior.maxOf { scoreOf(it) }
                inPeriod.size >= 2 -> scoreOf(inPeriod.first())
                else -> peakInPeriod
            }

            val growthPct = if (baseline > 0.0) {
                ((peakInPeriod - baseline) / baseline) * 100.0
            } else {
                0.0
            }

            fun addContribution(muscleId: String, weight: Double, isPrimary: Boolean) {
                weightedSumByMuscle[muscleId] = (weightedSumByMuscle[muscleId] ?: 0.0) + growthPct * weight
                weightTotalByMuscle[muscleId] = (weightTotalByMuscle[muscleId] ?: 0.0) + weight
                contributorsByMuscle.getOrPut(muscleId) { mutableListOf() }.add(
                    LiftGrowthContribution(
                        exerciseId = exerciseId,
                        exerciseName = sample.exerciseName,
                        growthPercent = growthPct,
                        baseline1rmKg = baseline,
                        peak1rmKg = peakInPeriod,
                        entryCountInPeriod = inPeriod.size,
                        isPrimary = isPrimary
                    )
                )
            }

            if (primaryMuscle != null) {
                addContribution(primaryMuscle, 1.0, isPrimary = true)
            }
            for (sec in secondaryMuscles) {
                addContribution(sec, 0.45, isPrimary = false)
            }
        }

        val stats = LinkedHashMap<String, MuscleGrowthStat>(ALL_MUSCLES.size)
        var activeCount = 0
        var activeSum = 0.0

        for ((id, name) in ALL_MUSCLES) {
            val totalWeight = weightTotalByMuscle[id] ?: 0.0
            val pct = if (totalWeight > 0.0) {
                activeCount++
                val v = (weightedSumByMuscle[id] ?: 0.0) / totalWeight
                activeSum += v
                v
            } else {
                null
            }
            val peakKg = peakStrengthByMuscle[id]?.takeIf { it > 0.0 }
            val relBw = peakKg?.let { it / effectiveBwKg }
            val intensity = if (relBw != null) {
                val ceiling = peakBwRatioForMuscle(id)
                val normalized = (relBw / ceiling).coerceIn(0.0, 1.0)
                normalized.toFloat().pow(1.25f).coerceIn(0.04f, 1.0f)
            } else {
                0f
            }
            val contributors = contributorsByMuscle[id]
                .orEmpty()
                .sortedWith(
                    compareByDescending<LiftGrowthContribution> { it.isPrimary }
                        .thenByDescending { it.growthPercent }
                )
            stats[id] = MuscleGrowthStat(
                muscleId = id,
                displayName = name,
                growthPercent = pct,
                practicedExerciseCount = contributors.size,
                contributors = contributors,
                peakStrength1rmKg = peakKg,
                relativeStrengthBw = relBw,
                strengthIntensity = intensity
            )
        }

        val overall = if (activeCount > 0) activeSum / activeCount else null

        return MuscleGrowthReport(
            startMs = rangeStart,
            endMs = rangeEnd,
            statsByMuscle = stats,
            overallGrowthPercent = overall,
            activeMusclesCount = activeCount,
            entriesInPeriodCount = entriesInPeriod,
            bodyWeightKg = validBw,
            usedFallbackBodyWeight = validBw == null
        )
    }

    private fun strengthScoreKg(entry: PrEntryWithMuscles, effectiveBodyWeightKg: Double): Double {
        if (entry.estimated1rmKg > 0.0) return entry.estimated1rmKg
        if (entry.weightKg > 0.0) return PrEngine.estimate1RmKg(entry.weightKg, entry.reps)
        // Bodyweight-only exercise (0 added kg): scale load from user bodyweight
        return PrEngine.estimate1RmKg(effectiveBodyWeightKg * 0.72, entry.reps)
    }

    private fun scoreOf(entry: PrEntryWithMuscles): Double {
        if (entry.estimated1rmKg > 0.0) return entry.estimated1rmKg
        if (entry.weightKg > 0.0) return PrEngine.estimate1RmKg(entry.weightKg, entry.reps)
        return entry.reps.toDouble()
    }
}
