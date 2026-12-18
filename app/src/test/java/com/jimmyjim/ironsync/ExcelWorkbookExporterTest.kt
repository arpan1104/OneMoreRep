package com.jimmyjim.ironsync

import com.jimmyjim.ironsync.data.local.dao.PersonalRecordWithExercise
import com.jimmyjim.ironsync.data.local.dao.PrEntryHistoryWithExercise
import com.jimmyjim.ironsync.data.local.entity.BodyMeasurementEntity
import com.jimmyjim.ironsync.data.local.entity.BodyWeightEntity
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import com.jimmyjim.ironsync.domain.ExcelWorkbookExporter
import com.jimmyjim.ironsync.domain.MeasurementUnit
import com.jimmyjim.ironsync.domain.SplitDay
import com.jimmyjim.ironsync.domain.SplitMuscleGroup
import com.jimmyjim.ironsync.domain.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class ExcelWorkbookExporterTest {

    @Test
    fun `exports valid 5-sheet xlsx archive with escaped xml and values`() {
        val profile = ProfileEntity(
            id = "u1",
            displayName = "Arpan & Crew",
            email = "arpan@example.com",
            preferredUnit = "KG",
            goalWeightKg = 78.5
        )
        val records = listOf(
            PersonalRecordWithExercise(
                userId = "u1",
                exerciseId = "0025",
                exerciseName = "Barbell Bench Press <Heavy>",
                maxWeightKg = 100.0,
                maxWeightReps = 3,
                maxWeightDate = 1_700_000_000_000L,
                best1rmKg = 110.0,
                best1rmWeightKg = 100.0,
                best1rmReps = 3,
                best1rmDate = 1_700_000_000_000L,
                maxReps = 12,
                maxRepsWeightKg = 70.0,
                maxRepsDate = 1_699_000_000_000L,
                updatedAt = 1_700_000_000_000L,
                bodyPart = "chest",
                target = "pectorals",
                equipment = "barbell"
            )
        )
        val entries = listOf(
            PrEntryHistoryWithExercise(
                id = "e1",
                userId = "u1",
                exerciseId = "0025",
                exerciseName = "Barbell Bench Press <Heavy>",
                weightKg = 100.0,
                reps = 3,
                estimated1rmKg = 110.0,
                note = "paused & belted",
                achievedAt = 1_700_000_000_000L,
                bodyPart = "chest",
                target = "pectorals"
            )
        )
        val weights = listOf(
            BodyWeightEntity(
                id = "w1",
                userId = "u1",
                weightKg = 76.2,
                note = "morning fasted",
                measuredAt = 1_700_000_000_000L
            )
        )
        val measurements = listOf(
            BodyMeasurementEntity(
                id = "m1",
                userId = "u1",
                siteId = "biceps",
                valueCm = 40.5,
                note = "flexed",
                measuredAt = 1_700_000_000_000L
            )
        )

        val bytes = ExcelWorkbookExporter.export(
            ExcelWorkbookExporter.ExportPayload(
                profile = profile,
                weightUnit = WeightUnit.KG,
                measurementUnit = MeasurementUnit.CM,
                workoutSplit = mapOf(SplitDay.MONDAY to listOf(SplitMuscleGroup.CHEST, SplitMuscleGroup.TRICEPS)),
                records = records,
                entries = entries,
                bodyWeights = weights,
                bodyMeasurements = measurements,
                exportedAtMs = 1_700_000_000_000L
            )
        )

        val entriesByPath = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entriesByPath[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }

        assertTrue(entriesByPath.containsKey("[Content_Types].xml"))
        assertTrue(entriesByPath.containsKey("_rels/.rels"))
        assertTrue(entriesByPath.containsKey("xl/workbook.xml"))
        assertTrue(entriesByPath.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entriesByPath.containsKey("xl/styles.xml"))
        for (i in 1..5) {
            assertTrue("Missing sheet$i.xml", entriesByPath.containsKey("xl/worksheets/sheet$i.xml"))
        }

        val workbookXml = entriesByPath.getValue("xl/workbook.xml")
        assertTrue(workbookXml.contains("Summary"))
        assertTrue(workbookXml.contains("Personal Records"))
        assertTrue(workbookXml.contains("All PR Entries"))
        assertTrue(workbookXml.contains("Body Weight"))
        assertTrue(workbookXml.contains("Body Measurements"))

        val summaryXml = entriesByPath.getValue("xl/worksheets/sheet1.xml")
        assertTrue(summaryXml.contains("Arpan &amp; Crew"))
        assertTrue(summaryXml.contains("Chest, Triceps"))

        val prXml = entriesByPath.getValue("xl/worksheets/sheet2.xml")
        assertTrue(prXml.contains("Barbell Bench Press &lt;Heavy&gt;"))
        assertEquals(1, Regex("""Barbell Bench Press &lt;Heavy&gt;""").findAll(prXml).count())

        val entriesXml = entriesByPath.getValue("xl/worksheets/sheet3.xml")
        assertTrue(entriesXml.contains("paused &amp; belted"))
    }
}
