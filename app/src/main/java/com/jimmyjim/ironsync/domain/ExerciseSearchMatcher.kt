package com.jimmyjim.ironsync.domain

import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import kotlin.math.abs
import kotlin.math.min

/**
 * Typo-tolerant exercise search engine supporting:
 * - Common gym abbreviations & misspellings ("dumbell", "bnech", "ohp", "rdl", "pullup")
 * - Bounded Damerau-Levenshtein edit distance (transpositions, insertions, deletions, swaps)
 * - Collapsed-space matching ("pulldown" <-> "pull down")
 */
object ExerciseSearchMatcher {

    private val SYNONYM_REPLACEMENTS = mapOf(
        "dumbell" to "dumbbell",
        "dumbel" to "dumbbell",
        "dumbbells" to "dumbbell",
        "barbel" to "barbell",
        "barbels" to "barbell",
        "barbells" to "barbell",
        "bicep" to "biceps",
        "tricep" to "triceps",
        "sholder" to "shoulder",
        "sholders" to "shoulders",
        "deltoid" to "delts",
        "ohp" to "overhead press",
        "rdl" to "romanian deadlift",
        "bp" to "bench press",
        "dl" to "deadlift",
        "pullup" to "pull up",
        "pullups" to "pull up",
        "pushup" to "push up",
        "pushups" to "push up",
        "chinup" to "chin up",
        "chinups" to "chin up",
        "puldown" to "pulldown",
        "curls" to "curl",
        "squats" to "squat",
        "squatt" to "squat",
        "deadlfit" to "deadlift",
        "dedlift" to "deadlift",
        "bnech" to "bench",
        "bnch" to "bench",
        "inlcine" to "incline",
        "inclne" to "incline",
        "declne" to "decline",
        "kettelbell" to "kettlebell",
        "ketlebell" to "kettlebell",
        "cabel" to "cable",
        "machne" to "machine",
        "latral" to "lateral",
        "latereal" to "lateral",
        "abs" to "abdominals"
    )

    fun normalizeQuery(raw: String): String {
        val rawTokens = raw.trim().lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotBlank() }
        if (rawTokens.isEmpty()) return ""
        return rawTokens.joinToString(" ") { tok ->
            SYNONYM_REPLACEMENTS[tok] ?: tok
        }
    }

    fun fuzzySearch(
        candidates: List<ExerciseSummary>,
        rawQuery: String,
        bodyPart: String = "",
        equipment: String = "",
        category: String = "",
        limit: Int = 150
    ): List<ExerciseSummary> {
        val filtered = candidates.filter { ex ->
            ex.name.isNotBlank() &&
                (bodyPart.isBlank() || ex.bodyPart.equals(bodyPart, true) || ex.target.equals(bodyPart, true)) &&
                (equipment.isBlank() || ex.equipment.equals(equipment, true)) &&
                (category.isBlank() || ex.category.equals(category, true))
        }
        val normalized = normalizeQuery(rawQuery)
        if (normalized.isBlank()) return filtered.take(limit)

        val queryTokens = normalized.split(' ').filter { it.isNotBlank() }
        val collapsedQuery = queryTokens.joinToString("")

        data class Scored(val ex: ExerciseSummary, val score: Int, val order: Int)
        val hits = ArrayList<Scored>(64)

        for (i in filtered.indices) {
            val ex = filtered[i]
            val nameLower = ex.name.lowercase()
            val nameCollapsed = nameLower.replace(Regex("[^a-z0-9]"), "")
            val searchableWords = buildWords(ex)

            var score = 0
            var matchedTokens = 0

            if (nameLower.contains(normalized)) {
                score += 600
                if (nameLower.startsWith(normalized)) score += 250
            } else if (collapsedQuery.length >= 4 && nameCollapsed.contains(collapsedQuery)) {
                score += 480
            }

            for (qt in queryTokens) {
                val tokScore = bestTokenScore(qt, nameLower, searchableWords)
                if (tokScore > 0) {
                    matchedTokens++
                    score += tokScore
                }
            }

            // Require all query tokens (or >= all-but-one for 3+ word queries) to match fuzzily
            val minRequired = if (queryTokens.size >= 3) queryTokens.size - 1 else queryTokens.size
            if (matchedTokens >= minRequired && score > 0) {
                val coverageBonus = if (matchedTokens == queryTokens.size) 200 else 0
                hits += Scored(ex, score + coverageBonus, i)
            }
        }

        hits.sortWith(compareByDescending<Scored> { it.score }.thenBy { it.order })
        return hits.take(limit).map { it.ex }
    }

    private fun buildWords(ex: ExerciseSummary): List<String> {
        val combined = "${ex.name} ${ex.target} ${ex.bodyPart} ${ex.equipment}".lowercase()
        return combined.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
    }

    private fun bestTokenScore(qt: String, nameLower: String, words: List<String>): Int {
        if (qt.length <= 2) {
            return if (words.any { it.startsWith(qt) }) 80 else 0
        }
        var best = 0
        val maxDist = if (qt.length <= 4) 1 else 2
        for (w in words) {
            when {
                w == qt -> return 140
                w.startsWith(qt) -> best = maxOf(best, 115)
                qt.length >= 4 && w.contains(qt) -> best = maxOf(best, 95)
                abs(w.length - qt.length) <= maxDist -> {
                    val d = damerauLevenshtein(qt, w, maxDist)
                    if (d <= maxDist) {
                        val fuzzyScore = if (d == 1) 82 else 55
                        best = maxOf(best, fuzzyScore)
                    }
                }
            }
        }
        if (best == 0 && nameLower.contains(qt)) {
            best = 70
        }
        return best
    }

    /**
     * Optimal string alignment / Damerau-Levenshtein distance with early threshold exit.
     */
    internal fun damerauLevenshtein(a: String, b: String, maxAllowed: Int): Int {
        val m = a.length
        val n = b.length
        if (abs(m - n) > maxAllowed) return maxAllowed + 1
        if (m == 0) return n
        if (n == 0) return m

        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j

        for (i in 1..m) {
            var rowMin = Int.MAX_VALUE
            val ai = a[i - 1]
            for (j in 1..n) {
                val bj = b[j - 1]
                val cost = if (ai == bj) 0 else 1
                var v = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && ai == b[j - 2] && a[i - 2] == bj) {
                    v = min(v, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > maxAllowed) return maxAllowed + 1
        }
        return dp[m][n]
    }
}
