package com.jimmyjim.ironsync.domain

import androidx.compose.runtime.Immutable
import com.jimmyjim.ironsync.data.config.DivisionSpec
import com.jimmyjim.ironsync.data.config.GroupTierConfig
import com.jimmyjim.ironsync.data.config.MuscleTierCatalog
import com.jimmyjim.ironsync.data.config.MuscleTierConfigLoader
import com.jimmyjim.ironsync.data.local.dao.PersonalRecordWithExercise
import com.jimmyjim.ironsync.data.local.dao.PrEntryWithMuscles
import java.util.logging.Logger
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.roundToInt

enum class TierDivision(val label: String, val colorArgb: Long) {
    WOOD("Wood", 0xFF9A663AL),       // Rich Warm Cedar
    BRONZE("Bronze", 0xFFC87D44L),   // Forged Royal Bronze
    SILVER("Silver", 0xFFC8D4E2L),   // Gleaming Chrome Silver
    GOLD("Gold", 0xFFEAC045L),       // Regal Imperial Gold
    PLATINUM("Platinum", 0xFF42C9BFL), // Noble Radiant Platinum
    DIAMOND("Diamond", 0xFF4D88FFL),  // Royal Sapphire
    MYTHIC("Mythic", 0xFF9D72F4L);   // Royal Lavender

    companion object {
        fun forTierIndex(tierIndex: Int): TierDivision =
            entries[tierIndex.coerceIn(0, entries.lastIndex)]
    }
}

@Immutable
data class StrengthTierRank(
    val index: Int,
    val tierIndex: Int,
    val tierName: String,
    val divisionNumber: Int,
    val divisionRoman: String,
    val division: TierDivision,
    val label: String
) {
    val scoreValue: Int get() = index + 1 // 1..21
    val subTierRoman: String get() = divisionRoman

    fun nextIn(ladder: List<StrengthTierRank>): StrengthTierRank? =
        ladder.getOrNull(index + 1)
}

@Immutable
data class PrLiftInput(
    val exerciseId: String,
    val weightKg: Double,
    val reps: Int
)

@Immutable
data class TierMappingResult(
    val tier: StrengthTierRank,
    val index: Int,
    val progress: Float
)

@Immutable
data class MuscleGroupTierStat(
    val group: GroupTierConfig,
    val tier: StrengthTierRank?,
    val bestNormalized1rmKg: Double?,
    val nextTier: StrengthTierRank?,
    val nextTierScoreKg: Double?,
    val progressToNext: Float
)

@Immutable
data class FullBodyTierReport(
    val fullBodyTier: StrengthTierRank?,
    val fullBodyScore: Double,
    val rankedGroupsCount: Int,
    val groups: List<GroupTierConfig>,
    val groupStats: Map<String, MuscleGroupTierStat>,
    val ladder: List<StrengthTierRank>,
    val warningsCount: Int = 0
)

object MuscleTierEngine {
    private val defaultLogger: Logger = Logger.getLogger(MuscleTierEngine::class.java.name)
    private val defaultWarningSink: (String) -> Unit = { msg -> defaultLogger.warning(msg) }

    val defaultCatalog: MuscleTierCatalog
        get() = MuscleTierConfigLoader.defaultCatalog

    val defaultLadder: List<StrengthTierRank> by lazy {
        generateTierLadder(defaultCatalog.tiers, defaultCatalog.divisions)
    }

    /**
     * Programmatically generates the 21-step ladder from config tiers × divisions.
     * Hierarchy within each tier ascends: 1 (I) -> 2 (II) -> 3 (III).
     */
    fun generateTierLadder(
        tiers: List<String>,
        divisions: List<DivisionSpec>
    ): List<StrengthTierRank> {
        require(tiers.isNotEmpty()) { "tiers must not be empty" }
        require(divisions.isNotEmpty()) { "divisions must not be empty" }
        val sortedDivisions = divisions.sortedBy { it.number }
        val ladder = ArrayList<StrengthTierRank>(tiers.size * sortedDivisions.size)
        tiers.forEachIndexed { tierIdx, tierName ->
            val divVisual = TierDivision.forTierIndex(tierIdx)
            sortedDivisions.forEach { div ->
                val idx = ladder.size
                ladder.add(
                    StrengthTierRank(
                        index = idx,
                        tierIndex = tierIdx,
                        tierName = tierName,
                        divisionNumber = div.number,
                        divisionRoman = div.roman,
                        division = divVisual,
                        label = "$tierName ${div.number}"
                    )
                )
            }
        }
        return ladder
    }

    /**
     * Epley 1RM formula in kg.
     * Returns weightKg directly when reps == 1; 0.0 for invalid weight or reps.
     */
    fun estimate1RmEpleyKg(weightKg: Double, reps: Int): Double {
        if (!weightKg.isFinite() || weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return weightKg * (1.0 + reps / 30.0)
    }

    /**
     * Converts an estimated 1RM in kg into equivalent reference-lift 1RM via difficulty k.
     */
    fun normalizeScoreKg(oneRmKg: Double, k: Double): Double {
        if (!oneRmKg.isFinite() || oneRmKg <= 0.0 || !k.isFinite() || k <= 0.0) return 0.0
        return oneRmKg / k
    }

    /**
     * Aggregates normalized lift scores for a single muscle group.
     * Isolated behind this helper so switching to top-N average later is a 1-function change.
     */
    fun aggregateGroupScore(normalizedScores: List<Double>): Double? =
        normalizedScores.filter { it.isFinite() && it > 0.0 }.maxOrNull()

    /**
     * Maps equivalent reference-lift score (kg) to tier index 0..(N-1) and progress [0, 1].
     * Uses linear normalized progression between calibrated per-group floorKg and capKg
     * so every division represents a steady, predictable kg increment without low-end inflation.
     */
    fun mapScoreToTier(
        scoreKg: Double,
        floorKg: Double,
        capKg: Double,
        ladder: List<StrengthTierRank> = defaultLadder
    ): TierMappingResult {
        require(ladder.isNotEmpty()) { "ladder must not be empty" }
        require(floorKg > 0.0 && capKg > floorKg) { "Require 0 < floorKg < capKg" }
        val total = ladder.size
        if (!scoreKg.isFinite() || scoreKg <= floorKg) {
            return TierMappingResult(tier = ladder.first(), index = 0, progress = 0f)
        }
        val t = (scoreKg - floorKg) / (capKg - floorKg)
        if (t >= 1.0) {
            return TierMappingResult(tier = ladder.last(), index = ladder.lastIndex, progress = 1f)
        }
        val scaled = t * total.toDouble()
        val idx = floor(scaled).toInt().coerceIn(0, total - 1)
        val progress = if (idx >= total - 1) {
            1f
        } else {
            (scaled - idx).toFloat().coerceIn(0f, 1f)
        }
        return TierMappingResult(tier = ladder[idx], index = idx, progress = progress)
    }

    /**
     * Inverse linear threshold (score kg needed to reach the given tier index).
     */
    fun thresholdScoreForIndex(
        targetIndex: Int,
        floorKg: Double,
        capKg: Double,
        ladderSize: Int = defaultLadder.size
    ): Double {
        if (targetIndex <= 0) return floorKg
        val t = (targetIndex.toDouble() / ladderSize.toDouble()).coerceIn(0.0, 1.0)
        return floorKg + t * (capKg - floorKg)
    }

    fun computeReport(
        entries: List<PrEntryWithMuscles>,
        catalog: MuscleTierCatalog = defaultCatalog,
        onWarning: (String) -> Unit = defaultWarningSink
    ): FullBodyTierReport {
        val inputs = entries.map { PrLiftInput(exerciseId = it.exerciseId, weightKg = it.weightKg, reps = it.reps) }
        return computeReportFromInputs(inputs, catalog, onWarning)
    }

    fun computeReportFromRecords(
        records: List<PersonalRecordWithExercise>,
        catalog: MuscleTierCatalog = defaultCatalog,
        onWarning: (String) -> Unit = defaultWarningSink
    ): FullBodyTierReport {
        val inputs = records.map { rec ->
            when {
                rec.best1rmKg > 0.0 -> {
                    val w = if (rec.best1rmReps > 0) rec.best1rmWeightKg.takeIf { it > 0.0 } ?: rec.best1rmKg else rec.best1rmKg
                    val r = if (rec.best1rmWeightKg > 0.0 && rec.best1rmReps > 0) rec.best1rmReps else 1
                    PrLiftInput(rec.exerciseId, w, r)
                }
                rec.maxWeightKg > 0.0 -> PrLiftInput(rec.exerciseId, rec.maxWeightKg, rec.maxWeightReps.coerceAtLeast(1))
                else -> PrLiftInput(rec.exerciseId, 0.0, rec.maxReps)
            }
        }
        return computeReportFromInputs(inputs, catalog, onWarning)
    }

    fun computeReportFromInputs(
        inputs: List<PrLiftInput>,
        catalog: MuscleTierCatalog = defaultCatalog,
        onWarning: (String) -> Unit = defaultWarningSink
    ): FullBodyTierReport {
        val ladder = generateTierLadder(catalog.tiers, catalog.divisions)
        val groupMap = catalog.groups.associateBy { it.id }
        val scoresByGroup = LinkedHashMap<String, MutableList<Double>>(catalog.groups.size)
        var warnings = 0

        for (input in inputs) {
            val oneRm = estimate1RmEpleyKg(input.weightKg, input.reps)
            if (oneRm <= 0.0) continue

            val cfg = catalog.exercises[input.exerciseId]
            if (cfg == null) {
                warnings++
                onWarning("Unknown exercise id '${input.exerciseId}' ignored by muscle tier scoring.")
                continue
            }
            val grp = groupMap[cfg.group]
            if (grp == null) {
                warnings++
                onWarning("Exercise '${input.exerciseId}' maps to unknown group '${cfg.group}'.")
                continue
            }
            val scoreKg = normalizeScoreKg(oneRm, cfg.k)
            if (scoreKg > 0.0) {
                scoresByGroup.getOrPut(grp.id) { mutableListOf() }.add(scoreKg)
            }
        }

        val stats = LinkedHashMap<String, MuscleGroupTierStat>(catalog.groups.size)
        var rankedCount = 0
        var indexSum = 0

        for (grp in catalog.groups) {
            val bestScore = aggregateGroupScore(scoresByGroup[grp.id].orEmpty())
            if (bestScore == null) {
                stats[grp.id] = MuscleGroupTierStat(
                    group = grp,
                    tier = null,
                    bestNormalized1rmKg = null,
                    nextTier = ladder.firstOrNull(),
                    nextTierScoreKg = grp.floorKg,
                    progressToNext = 0f
                )
            } else {
                val mapped = mapScoreToTier(bestScore, grp.floorKg, grp.capKg, ladder)
                val next = mapped.tier.nextIn(ladder)
                val nextScore = next?.let { thresholdScoreForIndex(it.index, grp.floorKg, grp.capKg, ladder.size) }
                rankedCount++
                indexSum += mapped.index
                stats[grp.id] = MuscleGroupTierStat(
                    group = grp,
                    tier = mapped.tier,
                    bestNormalized1rmKg = bestScore,
                    nextTier = next,
                    nextTierScoreKg = nextScore,
                    progressToNext = mapped.progress
                )
            }
        }

        val avgIndex = if (rankedCount > 0) indexSum.toDouble() / rankedCount.toDouble() else 0.0
        val fullBodyTier = if (rankedCount == 0) {
            null
        } else {
            ladder[avgIndex.roundToInt().coerceIn(0, ladder.lastIndex)]
        }

        return FullBodyTierReport(
            fullBodyTier = fullBodyTier,
            fullBodyScore = if (rankedCount > 0) avgIndex + 1.0 else 0.0,
            rankedGroupsCount = rankedCount,
            groups = catalog.groups,
            groupStats = stats,
            ladder = ladder,
            warningsCount = warnings
        )
    }
}
