package com.jimmyjim.ironsync.domain

import com.jimmyjim.ironsync.data.local.entity.PersonalRecordEntity
import com.jimmyjim.ironsync.data.local.entity.PrEntryEntity
import com.jimmyjim.ironsync.data.local.entity.SyncStatus
import kotlin.math.pow
import kotlin.math.roundToInt

enum class WeightUnit { KG, LB }

enum class OneRmFormula(val id: String, val label: String, val subtitle: String) {
    EPLEY("epley", "Epley", "Standard (w × (1 + r / 30))"),
    BRZYCKI("brzycki", "Brzycki", "Strict low-rep (36 / (37 - r))"),
    LOMBARDI("lombardi", "Lombardi", "Power curve (w × r^0.10)");

    companion object {
        fun fromId(id: String?): OneRmFormula =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: EPLEY
    }
}

object PrEngine {
    private const val KG_TO_LB = 2.20462262185

    @Volatile
    var activeFormula: OneRmFormula = OneRmFormula.EPLEY

    @Volatile
    var useHalfStepPrecision: Boolean = false

    fun estimate1RmKg(
        weightKg: Double,
        reps: Int,
        formula: OneRmFormula = activeFormula
    ): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return when (formula) {
            OneRmFormula.EPLEY -> weightKg * (1.0 + reps / 30.0)
            OneRmFormula.BRZYCKI -> {
                val denom = (37 - reps).coerceAtLeast(1)
                weightKg * (36.0 / denom)
            }
            OneRmFormula.LOMBARDI -> weightKg * reps.toDouble().pow(0.10)
        }
    }

    fun kgToDisplay(kg: Double, unit: WeightUnit): Double =
        if (unit == WeightUnit.KG) kg else kg * KG_TO_LB

    fun displayToKg(value: Double, unit: WeightUnit): Double =
        if (unit == WeightUnit.KG) value else value / KG_TO_LB

    fun formatNumber(value: Double): String {
        val rounded = if (useHalfStepPrecision) {
            (value * 2.0).roundToInt() / 2.0
        } else {
            (value * 10.0).roundToInt() / 10.0
        }
        return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
    }

    fun formatWeight(kg: Double, unit: WeightUnit): String {
        val suffix = if (unit == WeightUnit.KG) "kg" else "lb"
        return "${formatNumber(kgToDisplay(kg, unit))} $suffix"
    }

    fun buildFtsQuery(rawQuery: String): String {
        val tokens = rawQuery
            .trim()
            .split(Regex("[^A-Za-z0-9]+"))
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return ""
        return tokens.joinToString(" ") { "${it.lowercase()}*" }
    }

    /**
     * Recomputes the materialized [PersonalRecordEntity] from all manual [PrEntryEntity] rows
     * for a `(userId, exerciseId)` pair. Returns null if no entries remain.
     */
    fun recomputeRecord(
        userId: String,
        exerciseId: String,
        entries: List<PrEntryEntity>,
        nowMs: Long = System.currentTimeMillis()
    ): PersonalRecordEntity? {
        if (entries.isEmpty()) return null
        val exerciseName = entries.last().exerciseName

        var maxWeightKg = 0.0
        var maxWeightReps = 0
        var maxWeightDate = 0L

        var best1rmKg = 0.0
        var best1rmWeightKg = 0.0
        var best1rmReps = 0
        var best1rmDate = 0L

        var maxReps = 0
        var maxRepsWeightKg = 0.0
        var maxRepsDate = 0L

        for (entry in entries) {
            val e1rm = if (entry.estimated1rmKg > 0.0) {
                entry.estimated1rmKg
            } else {
                estimate1RmKg(entry.weightKg, entry.reps)
            }

            if (entry.weightKg > maxWeightKg ||
                (entry.weightKg == maxWeightKg && entry.reps > maxWeightReps)
            ) {
                maxWeightKg = entry.weightKg
                maxWeightReps = entry.reps
                maxWeightDate = entry.achievedAt
            }

            if (e1rm > best1rmKg) {
                best1rmKg = e1rm
                best1rmWeightKg = entry.weightKg
                best1rmReps = entry.reps
                best1rmDate = entry.achievedAt
            }

            if (entry.reps > maxReps ||
                (entry.reps == maxReps && entry.weightKg > maxRepsWeightKg)
            ) {
                maxReps = entry.reps
                maxRepsWeightKg = entry.weightKg
                maxRepsDate = entry.achievedAt
            }
        }

        return PersonalRecordEntity(
            userId = userId,
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            maxWeightKg = maxWeightKg,
            maxWeightReps = maxWeightReps,
            maxWeightDate = maxWeightDate,
            best1rmKg = best1rmKg,
            best1rmWeightKg = best1rmWeightKg,
            best1rmReps = best1rmReps,
            best1rmDate = best1rmDate,
            maxReps = maxReps,
            maxRepsWeightKg = maxRepsWeightKg,
            maxRepsDate = maxRepsDate,
            updatedAt = nowMs,
            syncStatus = SyncStatus.PENDING
        )
    }
}
