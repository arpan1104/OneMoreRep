package com.jimmyjim.ironsync.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class SplitMuscleGroup(
    val id: String,
    val label: String,
    val queryTokens: List<String>
) {
    CHEST("chest", "Chest", listOf("chest", "pectorals")),
    BACK("back", "Back", listOf("back", "lats", "upper back", "spine", "traps")),
    SHOULDERS("shoulders", "Shoulders", listOf("shoulders", "front delts", "side delts", "rear delts")),
    BICEPS("biceps", "Biceps", listOf("biceps")),
    TRICEPS("triceps", "Triceps", listOf("triceps")),
    ARMS("upper arms", "Arms", listOf("upper arms", "biceps", "triceps", "forearms", "lower arms")),
    LEGS("upper legs", "Legs", listOf("upper legs", "lower legs", "quads", "hamstrings", "glutes", "calves")),
    GLUTES("glutes", "Glutes", listOf("glutes")),
    CORE("waist", "Core / Abs", listOf("waist", "abs", "obliques")),
    FULL_BODY("full body", "Full Body", listOf("full body"));

    companion object {
        fun fromId(id: String): SplitMuscleGroup? =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) }
    }
}

enum class SplitDay(val calendarDayOfWeek: Int, val shortLabel: String, val fullLabel: String) {
    MONDAY(Calendar.MONDAY, "Mon", "Monday"),
    TUESDAY(Calendar.TUESDAY, "Tue", "Tuesday"),
    WEDNESDAY(Calendar.WEDNESDAY, "Wed", "Wednesday"),
    THURSDAY(Calendar.THURSDAY, "Thu", "Thursday"),
    FRIDAY(Calendar.FRIDAY, "Fri", "Friday"),
    SATURDAY(Calendar.SATURDAY, "Sat", "Saturday"),
    SUNDAY(Calendar.SUNDAY, "Sun", "Sunday");

    companion object {
        val TRAINABLE_DAYS: List<SplitDay> = listOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY)

        fun fromCalendarDay(dayOfWeek: Int): SplitDay =
            entries.firstOrNull { it.calendarDayOfWeek == dayOfWeek } ?: MONDAY
    }
}

object WorkoutSplitCodec {
    private val json = Json { ignoreUnknownKeys = true }

    val DEFAULT_KEY_LIFT_IDS: List<String> = listOf("0025", "3593", "0032", "1162")

    fun encodeKeyLifts(ids: List<String>): String {
        val clean = ids.filter { it.isNotBlank() }.distinct().take(6)
        return if (clean.isEmpty()) "" else json.encodeToString(clean)
    }

    fun decodeKeyLifts(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return DEFAULT_KEY_LIFT_IDS
        val parsed = runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull().orEmpty()
        return parsed.filter { it.isNotBlank() }.distinct().ifEmpty { DEFAULT_KEY_LIFT_IDS }
    }

    fun encodeSplit(split: Map<SplitDay, List<SplitMuscleGroup>>): String {
        val raw = split.entries
            .filter { (day, groups) -> day != SplitDay.SUNDAY && groups.isNotEmpty() }
            .associate { (day, groups) -> day.name to groups.map { it.id } }
        return if (raw.isEmpty()) "" else json.encodeToString(raw)
    }

    fun decodeSplit(raw: String?): Map<SplitDay, List<SplitMuscleGroup>> {
        if (raw.isNullOrBlank()) return emptyMap()
        val parsed = runCatching { json.decodeFromString<Map<String, List<String>>>(raw) }.getOrNull().orEmpty()
        val out = LinkedHashMap<SplitDay, List<SplitMuscleGroup>>()
        for ((dayKey, groupIds) in parsed) {
            val day = runCatching { SplitDay.valueOf(dayKey) }.getOrNull() ?: continue
            if (day == SplitDay.SUNDAY) continue
            val groups = groupIds.mapNotNull { SplitMuscleGroup.fromId(it) }.distinct()
            if (groups.isNotEmpty()) out[day] = groups
        }
        return out
    }

    fun dateKeyFor(timeMs: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timeMs))

    fun todayMuscleGroups(
        split: Map<SplitDay, List<SplitMuscleGroup>>,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<SplitDay, List<SplitMuscleGroup>> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val day = SplitDay.fromCalendarDay(cal.get(Calendar.DAY_OF_WEEK))
        if (day == SplitDay.SUNDAY) return day to emptyList()
        return day to (split[day].orEmpty())
    }

    fun shouldShowDailyPopup(
        split: Map<SplitDay, List<SplitMuscleGroup>>,
        dismissedDateKey: String?,
        dismissedForSession: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (dismissedForSession) return false
        val (day, groups) = todayMuscleGroups(split, nowMs)
        if (day == SplitDay.SUNDAY || groups.isEmpty()) return false
        return dismissedDateKey != dateKeyFor(nowMs)
    }

    fun queryTokensFor(groups: List<SplitMuscleGroup>): List<String> =
        groups.flatMap { it.queryTokens }.distinct()

    fun formatMuscleGroupsHeadline(groups: List<SplitMuscleGroup>): String =
        groups.joinToString(" & ") { it.label }
}
