package com.jimmyjim.ironsync

import com.jimmyjim.ironsync.data.local.entity.BodyMeasurementEntity
import com.jimmyjim.ironsync.domain.BodyMeasurementSite
import com.jimmyjim.ironsync.domain.MeasurementCodec
import com.jimmyjim.ironsync.domain.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class BodyMeasurementTest {
    @Test
    fun unitConversionBetweenCmAndInchesIsAccurate() {
        val cm = 38.1
        val inches = MeasurementCodec.cmToDisplay(cm, MeasurementUnit.IN)
        assertEquals(15.0, inches, 0.01)
        assertEquals(cm, MeasurementCodec.displayToCm(15.0, MeasurementUnit.IN), 0.01)
        assertEquals("15 in", MeasurementCodec.formatValue(cm, MeasurementUnit.IN))
        assertEquals("38.1 cm", MeasurementCodec.formatValue(cm, MeasurementUnit.CM))
    }

    @Test
    fun computesSiteGrowthPercentAndWeeklyRate() {
        val dayMs = 86_400_000L
        val t0 = 1_700_000_000_000L
        val t14 = t0 + 14 * dayMs
        val entries = listOf(
            BodyMeasurementEntity(id = "1", userId = "u1", siteId = BodyMeasurementSite.BICEPS.id, valueCm = 35.0, measuredAt = t0),
            BodyMeasurementEntity(id = "2", userId = "u1", siteId = BodyMeasurementSite.BICEPS.id, valueCm = 36.4, measuredAt = t14)
        )

        val report = MeasurementCodec.computeReport(entries, startMs = t0, endMs = t14)
        val biceps = report.statsBySite[BodyMeasurementSite.BICEPS]
        assertNotNull(biceps)
        assertEquals(36.4, biceps!!.latestCm!!, 0.001)
        assertEquals(1.4, biceps.deltaCm!!, 0.001)
        assertEquals(4.0, biceps.growthPercent!!, 0.001)
        assertEquals(0.7, biceps.weeklyRateCm!!, 0.001)
        assertEquals(1, report.trackedSitesCount)
    }
}
