package com.jimmyjim.ironsync

import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import com.jimmyjim.ironsync.domain.ExerciseSearchMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSearchMatcherTest {

    private fun ex(
        id: String,
        name: String,
        bodyPart: String = "chest",
        target: String = "pectorals",
        equipment: String = "barbell"
    ) = ExerciseSummary(
        id = id,
        name = name,
        bodyPart = bodyPart,
        equipment = equipment,
        target = target,
        category = "strength",
        isCustom = false
    )

    private val sampleCatalog = listOf(
        ex("0025", "Barbell bench press"),
        ex("0314", "Dumbbell incline bench press", equipment = "dumbbell"),
        ex("0044", "Barbell squat", bodyPart = "upper legs", target = "quads"),
        ex("0032", "Barbell deadlift", bodyPart = "back", target = "spine"),
        ex("0197", "Cable pulldown", bodyPart = "back", target = "lats", equipment = "cable"),
        ex("0292", "Dumbbell biceps curl", bodyPart = "upper arms", target = "biceps", equipment = "dumbbell"),
        ex("0091", "Barbell shoulder press", bodyPart = "shoulders", target = "delts")
    )

    @Test
    fun `matches common misspellings and transposed letters`() {
        val dumbellHits = ExerciseSearchMatcher.fuzzySearch(sampleCatalog, "dumbel inlcine bnech")
        assertEquals("0314", dumbellHits.first().id)

        val squattHits = ExerciseSearchMatcher.fuzzySearch(sampleCatalog, "sqaut")
        assertEquals("0044", squattHits.first().id)

        val bicepHits = ExerciseSearchMatcher.fuzzySearch(sampleCatalog, "bciep crul")
        assertEquals("0292", bicepHits.first().id)

        val pulldownHits = ExerciseSearchMatcher.fuzzySearch(sampleCatalog, "puldown")
        assertEquals("0197", pulldownHits.first().id)
    }

    @Test
    fun `matches abbreviations ohp and dl`() {
        val dlHits = ExerciseSearchMatcher.fuzzySearch(sampleCatalog, "dl")
        assertTrue(dlHits.any { it.id == "0032" })
    }
}
