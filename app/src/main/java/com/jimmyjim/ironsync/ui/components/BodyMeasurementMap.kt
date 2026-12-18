package com.jimmyjim.ironsync.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.data.local.entity.BodyMeasurementEntity
import com.jimmyjim.ironsync.domain.BodyMeasurementReport
import com.jimmyjim.ironsync.domain.BodyMeasurementSite
import com.jimmyjim.ironsync.domain.BodyMeasurementStat
import com.jimmyjim.ironsync.domain.GrowthPeriodPreset
import com.jimmyjim.ironsync.domain.MeasurementCodec
import com.jimmyjim.ironsync.domain.MeasurementUnit
import com.jimmyjim.ironsync.domain.MuscleGrowthEngine
import com.jimmyjim.ironsync.ui.theme.GymManeColors

@Composable
fun BodyMeasurementSection(
    report: BodyMeasurementReport,
    entries: List<BodyMeasurementEntity>,
    selectedPreset: GrowthPeriodPreset,
    unit: MeasurementUnit,
    onSelectPreset: (GrowthPeriodPreset) -> Unit,
    onSetCustomRange: (Long, Long) -> Unit,
    onLogMeasurement: (BodyMeasurementSite) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSite by remember { mutableStateOf<BodyMeasurementSite?>(null) }
    var showAllSites by remember { mutableStateOf(true) }
    var showCustomStartPicker by remember { mutableStateOf(false) }
    var pendingStartMs by remember { mutableStateOf<Long?>(null) }

    val defaultSite = remember(report) {
        report.statsBySite.values
            .filter { it.latestCm != null }
            .maxByOrNull { it.latestAtMs ?: 0L }
            ?.site ?: BodyMeasurementSite.BICEPS
    }
    val activeSite = selectedSite ?: defaultSite
    val activeStat = report.statsBySite[activeSite]

    SoftCard(modifier = modifier.fillMaxWidth(), padding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel("Body Measurements & Growth")
                Spacer(Modifier.height(4.dp))
                val headline = when {
                    report.overallGrowthPercent != null ->
                        "${MuscleGrowthEngine.formatPercentBadge(report.overallGrowthPercent)} avg across ${report.trackedSitesCount} sites"
                    else -> "Tap any body area to log size"
                }
                Text(
                    text = headline,
                    color = GymManeColors.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            GhostPillButton(
                label = "Log",
                icon = Icons.Default.Add,
                highlight = true,
                compact = true,
                onClick = { onLogMeasurement(activeSite) }
            )
        }

        Spacer(Modifier.height(12.dp))

        GrowthPeriodSelectorRow(
            selectedPreset = selectedPreset,
            startMs = report.startMs,
            endMs = report.endMs,
            entriesCount = report.entriesInPeriodCount,
            onSelectPreset = onSelectPreset,
            onSetCustomRange = onSetCustomRange,
            showStartPicker = showCustomStartPicker,
            onShowStartPicker = { showCustomStartPicker = it },
            pendingStartMs = pendingStartMs,
            onPendingStartMs = { pendingStartMs = it }
        )

        Spacer(Modifier.height(10.dp))

        // Map measurement sites onto anatomical muscles & show growth % / latest size on callout pills
        val overlays = remember(report, unit) {
            BodyMeasurementSite.entries.associate { site ->
                val stat = report.statsBySite[site]
                val pct = stat?.growthPercent
                val badgeText = when {
                    pct != null && stat.entryCount >= 2 -> MuscleGrowthEngine.formatPercentBadge(pct)
                    stat?.latestCm != null -> MeasurementCodec.formatValue(stat.latestCm, unit)
                    else -> "--"
                }
                site.muscleId to BodyMapCalloutOverlay(
                    id = site.muscleId,
                    topLabel = site.shortLabel,
                    bottomLabel = badgeText,
                    accentColor = if (stat?.latestCm != null) badgeAccentColor(pct) else GymManeColors.TextTertiary,
                    active = stat?.latestCm != null
                )
            }
        }
        val fills = remember(report) {
            buildMap<String, Double?> {
                BodySvgPaths.muscleFills.keys.forEach { muscleId ->
                    val mapped = BodyMeasurementSite.fromMuscleId(muscleId)
                    put(muscleId, mapped?.let { report.statsBySite[it]?.growthPercent })
                }
            }
        }

        AnatomicalBodyMapCanvas(
            fillPercentByMuscle = fills,
            calloutByMuscle = overlays,
            selectedMuscleId = activeSite.muscleId,
            onSelectMuscle = { hitMuscleId ->
                BodyMeasurementSite.fromMuscleId(hitMuscleId)?.let { site ->
                    selectedSite = site
                }
            }
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendSwatch(Color(0xFF3A3835), "Unlogged")
            Spacer(Modifier.width(12.dp))
            LegendSwatch(GymManeColors.Danger, "Decrease")
            Spacer(Modifier.width(12.dp))
            LegendSwatch(GymManeColors.Accent, "+0–12%")
            Spacer(Modifier.width(12.dp))
            LegendSwatch(GymManeColors.Sage, "+12%+")
        }

        if (activeStat != null) {
            Spacer(Modifier.height(12.dp))
            SelectedMeasurementSiteBox(
                stat = activeStat,
                siteEntries = remember(entries, activeSite) {
                    entries.filter { BodyMeasurementSite.fromId(it.siteId) == activeSite }
                        .sortedBy { it.measuredAt }
                },
                unit = unit,
                onLogClick = { onLogMeasurement(activeSite) },
                onDeleteEntry = onDeleteMeasurement
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(GymManeColors.BgRaised2)
                .border(1.dp, GymManeColors.Border, RoundedCornerShape(10.dp))
                .clickable { showAllSites = !showAllSites }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (showAllSites) "Hide all ${BodyMeasurementSite.entries.size} measurement sites" else "View all ${BodyMeasurementSite.entries.size} measurement sites",
                color = GymManeColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                imageVector = if (showAllSites) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = GymManeColors.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }

        if (showAllSites) {
            Spacer(Modifier.height(10.dp))
            BodyMeasurementSite.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { site ->
                        val stat = report.statsBySite[site]
                        val isSel = site == activeSite
                        val pctColor = if (stat?.latestCm != null) badgeAccentColor(stat.growthPercent) else GymManeColors.TextTertiary
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) GymManeColors.AccentSoft else GymManeColors.Bg)
                                .border(
                                    1.dp,
                                    if (isSel) GymManeColors.Accent else GymManeColors.Border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedSite = site }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = site.shortLabel,
                                    color = GymManeColors.Text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (stat?.growthPercent != null && stat.entryCount >= 2) {
                                        MuscleGrowthEngine.formatPercentBadge(stat.growthPercent)
                                    } else "--",
                                    color = pctColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                            Text(
                                text = stat?.latestCm?.let { MeasurementCodec.formatValue(it, unit) } ?: "Tap to log",
                                color = if (stat?.latestCm != null) GymManeColors.TextSecondary else GymManeColors.TextTertiary,
                                fontSize = 11.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SelectedMeasurementSiteBox(
    stat: BodyMeasurementStat,
    siteEntries: List<BodyMeasurementEntity>,
    unit: MeasurementUnit,
    onLogClick: () -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val pctColor = if (stat.latestCm != null) badgeAccentColor(stat.growthPercent) else GymManeColors.TextTertiary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GymManeColors.Bg)
            .border(1.dp, GymManeColors.Border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel("Selected Measurement")
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stat.site.label,
                    color = GymManeColors.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                val summaryLine = when {
                    stat.latestCm == null -> "No entries yet"
                    stat.deltaCm != null && stat.entryCount >= 2 -> buildString {
                        append(MeasurementCodec.formatValue(stat.latestCm, unit))
                        append(" (${MeasurementCodec.formatSignedDelta(stat.deltaCm, unit)})")
                        stat.weeklyRateCm?.let { rate ->
                            append(" · ${MeasurementCodec.formatSignedDelta(rate, unit)}/wk")
                        }
                    }
                    else -> "${MeasurementCodec.formatValue(stat.latestCm, unit)} · Baseline logged"
                }
                Text(
                    text = summaryLine,
                    color = GymManeColors.TextSecondary,
                    fontSize = 12.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            if (stat.growthPercent != null && stat.entryCount >= 2) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(pctColor.copy(alpha = 0.16f))
                        .border(1.dp, pctColor.copy(alpha = 0.5f), RoundedCornerShape(100.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = MuscleGrowthEngine.formatPercentBadge(stat.growthPercent),
                        color = pctColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            } else {
                GhostPillButton(
                    label = "Log ${stat.site.shortLabel}",
                    icon = Icons.Default.Add,
                    highlight = true,
                    compact = true,
                    onClick = onLogClick
                )
            }
        }

        if (siteEntries.isNotEmpty()) {
            GymManeLineChart(
                values = siteEntries.map { MeasurementCodec.cmToDisplay(it.valueCm, unit) },
                lineColor = pctColor.takeIf { stat.entryCount >= 2 } ?: GymManeColors.Accent,
                pointLabels = siteEntries.map { e ->
                    MeasurementCodec.formatValue(e.valueCm, unit) to formatShortDate(e.measuredAt)
                }
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                siteEntries.reversed().take(4).forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(GymManeColors.BgRaised2)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = MeasurementCodec.formatValue(entry.valueCm, unit),
                            color = GymManeColors.Text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Spacer(Modifier.width(8.dp))
                        val meta = listOfNotNull(
                            formatShortDate(entry.measuredAt),
                            entry.note.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        Text(
                            text = meta,
                            color = GymManeColors.TextSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onDeleteEntry(entry.id) }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = GymManeColors.TextTertiary, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}
