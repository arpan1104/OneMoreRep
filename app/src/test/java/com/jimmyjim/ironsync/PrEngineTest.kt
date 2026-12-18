package com.jimmyjim.ironsync

import com.jimmyjim.ironsync.data.local.entity.PrEntryEntity
import com.jimmyjim.ironsync.domain.OneRmFormula
import com.jimmyjim.ironsync.domain.PrEngine
import com.jimmyjim.ironsync.domain.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PrEngineTest {

    @Test
    fun `epley brzycki and lombardi 1rm formulas compute expected estimates`() {
        assertEquals(100.0, PrEngine.estimate1RmKg(100.0, 1, OneRmFormula.EPLEY), 0.001)
        assertEquals(120.0, PrEngine.estimate1RmKg(100.0, 6, OneRmFormula.EPLEY), 0.001)
        // Brzycki: 100 * 36 / (37 - 6) = 116.129
        assertEquals(116.129, PrEngine.estimate1RmKg(100.0, 6, OneRmFormula.BRZYCKI), 0.01)
        // Lombardi: 100 * 6^0.10 = 119.623
        assertEquals(119.623, PrEngine.estimate1RmKg(100.0, 6, OneRmFormula.LOMBARDI), 0.01)
    }

    @Test
    fun `recomputeRecord finds max weight, best 1rm, and max reps across manual entries`() {
        val e1 = PrEntryEntity(
            id = "1",
            userId = "u1",
            exerciseId = "0025",
            exerciseName = "Barbell bench press",
            weightKg = 100.0,
            reps = 5,
            estimated1rmKg = PrEngine.estimate1RmKg(100.0, 5),
            achievedAt = 1000L
        )
        val e2 = PrEntryEntity(
            id = "2",
            userId = "u1",
            exerciseId = "0025",
            exerciseName = "Barbell bench press",
            weightKg = 110.0,
            reps = 1,
            estimated1rmKg = 110.0,
            achievedAt = 2000L
        )
        val e3 = PrEntryEntity(
            id = "3",
            userId = "u1",
            exerciseId = "0025",
            exerciseName = "Barbell bench press",
            weightKg = 80.0,
            reps = 12,
            estimated1rmKg = PrEngine.estimate1RmKg(80.0, 12),
            achievedAt = 3000L
        )

        val record = PrEngine.recomputeRecord("u1", "0025", listOf(e1, e2, e3), nowMs = 5000L)
        assertNotNull(record)
        assertEquals(110.0, record!!.maxWeightKg, 0.001)
        assertEquals(1, record.maxWeightReps)
        // e1 has 100 * (1 + 5/30) = 116.67 kg estimated 1RM (higher than 110x1 and 80x12=112)
        assertEquals(116.666, record.best1rmKg, 0.01)
        assertEquals(12, record.maxReps)
        assertEquals(80.0, record.maxRepsWeightKg, 0.001)
    }

    @Test
    fun `recomputeRecord returns null when all entries deleted`() {
        assertNull(PrEngine.recomputeRecord("u1", "0025", emptyList()))
    }

    @Test
    fun `fts query strips special symbols and lowercases`() {
        assertEquals("3* 4* sit* up*", PrEngine.buildFtsQuery("3/4 Sit-Up"))
        assertEquals("", PrEngine.buildFtsQuery("   ---   "))
    }

    @Test
    fun `unit conversion roundtrips accurately`() {
        val kg = 82.5
        val lb = PrEngine.kgToDisplay(kg, WeightUnit.LB)
        assertEquals(181.88, lb, 0.05)
        assertEquals(kg, PrEngine.displayToKg(lb, WeightUnit.LB), 0.001)
    }
}
