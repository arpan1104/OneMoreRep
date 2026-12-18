package com.jimmyjim.ironsync.ui.components

import android.graphics.RectF
import android.graphics.Region
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.PathParser
import com.jimmyjim.ironsync.data.config.GroupTierConfig
import com.jimmyjim.ironsync.domain.FullBodyTierReport
import com.jimmyjim.ironsync.domain.GrowthPeriodPreset
import com.jimmyjim.ironsync.domain.MuscleGroupTierStat
import com.jimmyjim.ironsync.domain.MuscleGrowthEngine
import com.jimmyjim.ironsync.domain.MuscleGrowthReport
import com.jimmyjim.ironsync.domain.MuscleGrowthStat
import com.jimmyjim.ironsync.domain.PrEngine
import com.jimmyjim.ironsync.domain.StrengthTierRank
import com.jimmyjim.ironsync.domain.TierDivision
import com.jimmyjim.ironsync.domain.WeightUnit
import java.util.Locale
import com.jimmyjim.ironsync.ui.theme.AppPerformanceMode
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import com.jimmyjim.ironsync.ui.theme.LocalPerformanceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.roundToInt

private const val SVG_OFFSET_X = 65f
private const val VIRTUAL_W = 665f // 65 left + 535 body + 65 right
private const val VIRTUAL_H = 462f

@Immutable
internal data class ParsedBodyPaths(
    val baseLite: List<Path>,
    val baseMain: List<Path>,
    val muscles: Map<String, List<Path>>,
    val hitRegions: Map<String, Region>
)

internal object BodyPathCache {
    @Volatile
    private var cached: ParsedBodyPaths? = null

    suspend fun getOrParse(): ParsedBodyPaths {
        cached?.let { return it }
        return withContext(Dispatchers.Default) {
            cached ?: parseAll().also { cached = it }
        }
    }

    private fun parseAll(): ParsedBodyPaths {
        val clip = Region(0, 0, BodySvgPaths.VIEW_W.toInt(), BodySvgPaths.VIEW_H.toInt())
        val baseLite = BodySvgPaths.bodyBaseLite.map { d ->
            PathParser.createPathFromPathData(d).asComposePath()
        }
        val baseMain = BodySvgPaths.bodyBaseMain.map { d ->
            PathParser.createPathFromPathData(d).asComposePath()
        }
        val muscles = LinkedHashMap<String, List<Path>>(BodySvgPaths.muscleFills.size)
        val hitRegions = LinkedHashMap<String, Region>(BodySvgPaths.muscleFills.size)
        val bounds = RectF()

        for ((id, pathStrings) in BodySvgPaths.muscleFills) {
            val composePaths = ArrayList<Path>(pathStrings.size)
            val combinedRegion = Region()
            for (d in pathStrings) {
                val androidPath = PathParser.createPathFromPathData(d)
                composePaths.add(androidPath.asComposePath())
                androidPath.computeBounds(bounds, true)
                val r = Region()
                r.setPath(androidPath, clip)
                combinedRegion.op(r, Region.Op.UNION)
            }
            muscles[id] = composePaths
            hitRegions[id] = combinedRegion
        }
        return ParsedBodyPaths(
            baseLite = baseLite,
            baseMain = baseMain,
            muscles = muscles,
            hitRegions = hitRegions
        )
    }
}

private data class MuscleCalloutAnchor(
    val muscleId: String,
    val shortName: String,
    val anchorX: Float, // in BodySvgPaths 0..535 space
    val anchorY: Float, // in BodySvgPaths 0..462 space
    val pillX: Float,   // center X in BodySvgPaths space (can be < 0 or > 535 for side lanes)
    val pillY: Float    // center Y in BodySvgPaths space
)

internal data class BodyMapCalloutOverlay(
    val id: String,
    val topLabel: String,
    val bottomLabel: String,
    val accentColor: Color,
    val active: Boolean,
    val tierIcon: StrengthTierRank? = null,
    val showTierIcon: Boolean = false
)

private val CALLOUT_ANCHORS = listOf(
    // Front figure (left lane + center-left gap)
    MuscleCalloutAnchor("shoulders", "Delts", anchorX = 64f, anchorY = 94f, pillX = -16f, pillY = 62f),
    MuscleCalloutAnchor("biceps", "Biceps", anchorX = 56f, anchorY = 136f, pillX = -16f, pillY = 118f),
    MuscleCalloutAnchor("forearm", "Forearms", anchorX = 36f, anchorY = 186f, pillX = -16f, pillY = 282f),
    MuscleCalloutAnchor("quads", "Quads", anchorX = 86f, anchorY = 266f, pillX = -16f, pillY = 344f),
    MuscleCalloutAnchor("chest", "Chest", anchorX = 136f, anchorY = 102f, pillX = 218f, pillY = 48f),
    MuscleCalloutAnchor("abdomen", "Abs", anchorX = 122f, anchorY = 162f, pillX = 268f, pillY = 112f),
    MuscleCalloutAnchor("obliques", "Obliques", anchorX = 140f, anchorY = 192f, pillX = 214f, pillY = 282f),

    // Back figure (center-right gap + right lane)
    MuscleCalloutAnchor("trapezius", "Traps", anchorX = 411f, anchorY = 76f, pillX = 318f, pillY = 48f),
    MuscleCalloutAnchor("glutes", "Glutes", anchorX = 392f, anchorY = 214f, pillX = 316f, pillY = 282f),
    MuscleCalloutAnchor("triceps", "Triceps", anchorX = 470f, anchorY = 132f, pillX = 551f, pillY = 62f),
    MuscleCalloutAnchor("back", "Lats", anchorX = 438f, anchorY = 136f, pillX = 551f, pillY = 118f),
    MuscleCalloutAnchor("lowerback", "Low Back", anchorX = 422f, anchorY = 174f, pillX = 551f, pillY = 282f),
    MuscleCalloutAnchor("hamstrings", "Hams", anchorX = 444f, anchorY = 272f, pillX = 551f, pillY = 340f),
    MuscleCalloutAnchor("calves", "Calves", anchorX = 442f, anchorY = 366f, pillX = 551f, pillY = 398f)
)

private val IDLE_MUSCLE_COLOR = Color(0xFF262423)
private val BASE_SILHOUETTE_COLOR = Color(0xFF242321)
private val BASE_INNER_COLOR = Color(0xFF1C1B19)
private val GROWTH_HIGH = Color(0xFF8FA377)
private val RED_FAINT = Color(0xFF381214)
private val RED_LOW = Color(0xFF681414)
private val RED_MID = Color(0xFFB01818)
private val RED_HIGH = Color(0xFFE62218)
private val RED_PEAK = Color(0xFFFF4D38)

internal fun muscleStrengthRedColor(intensity: Float): Color {
    if (intensity <= 0.01f) return IDLE_MUSCLE_COLOR
    val t = intensity.coerceIn(0f, 1f)
    return when {
        t < 0.28f -> lerp(RED_FAINT, RED_LOW, (t / 0.28f).coerceIn(0f, 1f))
        t < 0.55f -> lerp(RED_LOW, RED_MID, ((t - 0.28f) / 0.27f).coerceIn(0f, 1f))
        t < 0.78f -> lerp(RED_MID, RED_HIGH, ((t - 0.55f) / 0.23f).coerceIn(0f, 1f))
        else -> lerp(RED_HIGH, RED_PEAK, ((t - 0.78f) / 0.22f).coerceIn(0f, 1f))
    }
}

internal fun badgeAccentColor(pct: Double?): Color {
    if (pct == null) return GymManeColors.TextTertiary
    return when {
        pct > 0.05 -> if (pct >= 12.0) GymManeColors.Sage else GymManeColors.Accent
        pct < -0.5 -> GymManeColors.Danger
        else -> GymManeColors.TextSecondary
    }
}

internal fun muscleFillColor(pct: Double?): Color {
    if (pct == null) return IDLE_MUSCLE_COLOR
    val mid = GymManeColors.Accent
    val low = lerp(GymManeColors.Brass, Color.Black, 0.25f)
    return when {
        pct < -0.5 -> GymManeColors.Danger.copy(alpha = 0.78f)
        pct <= 0.05 -> Color(0xFF5B554E) // baseline logged, 0% change yet
        pct < 12.0 -> lerp(low, mid, (pct / 12.0).toFloat().coerceIn(0f, 1f))
        else -> lerp(mid, GROWTH_HIGH, ((pct - 12.0) / 28.0).toFloat().coerceIn(0f, 1f))
    }
}

@Composable
fun MuscleGrowthSection(
    report: MuscleGrowthReport,
    selectedPreset: GrowthPeriodPreset,
    unit: WeightUnit,
    onSelectPreset: (GrowthPeriodPreset) -> Unit,
    onSetCustomRange: (Long, Long) -> Unit,
    onLogPrClick: () -> Unit,
    tierReport: FullBodyTierReport? = null,
    initialShowTierView: Boolean = false,
    modifier: Modifier = Modifier
) {
    var selectedMuscleId by remember { mutableStateOf<String?>(null) }
    var selectedTierGroupId by remember { mutableStateOf<String?>(null) }
    var showTierView by remember(initialShowTierView) { mutableStateOf(initialShowTierView) }
    var showAllMusclesGrid by remember { mutableStateOf(false) }
    var showCustomStartPicker by remember { mutableStateOf(false) }
    var pendingStartMs by remember { mutableStateOf<Long?>(null) }

    // Default selection to highest-intensity / growth active muscle when data exists and user hasn't picked one
    val topMuscleId = remember(report) {
        report.statsByMuscle.values
            .filter { it.strengthIntensity > 0f || it.growthPercent != null }
            .maxByOrNull { it.strengthIntensity.toDouble() + ((it.growthPercent ?: 0.0) / 100.0) }
            ?.muscleId
    }
    val activeSelectedId = selectedMuscleId ?: topMuscleId
    val selectedStat = activeSelectedId?.let { report.statsByMuscle[it] }

    val activeSelectedGroup = remember(selectedTierGroupId, tierReport) {
        val picked = selectedTierGroupId?.let { id -> tierReport?.groups?.firstOrNull { it.id == id } }
        picked ?: tierReport?.groups?.maxByOrNull { g -> tierReport.groupStats[g.id]?.tier?.scoreValue ?: 0 }
    }
    val selectedTierStat = activeSelectedGroup?.let { tierReport?.groupStats?.get(it.id) }

    SoftCard(modifier = modifier.fillMaxWidth().animateContentSize(), padding = 16.dp) {
        if (tierReport != null) {
            GymManeSegmented(
                options = listOf("Red Heatmap", "Strength Tiers"),
                selectedIndex = if (showTierView) 1 else 0,
                onSelect = { showTierView = it == 1 }
            )
            Spacer(Modifier.height(12.dp))
        }

        AnimatedContent(
            targetState = showTierView && tierReport != null,
            transitionSpec = { slidePageTransition(forward = targetState) },
            label = "bodyMapModeSwitch"
        ) { isTierMode ->
        Column(modifier = Modifier.fillMaxWidth()) {
        if (isTierMode && tierReport != null) {
            var showFullBodyTierName by remember { mutableStateOf(false) }
            // Tier View Header + Full-Body Icon Crest Showcase
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showFullBodyTierName = !showFullBodyTierName },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionLabel("Full-Body Strength Tier")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (tierReport.rankedGroupsCount > 0) {
                            "${tierReport.rankedGroupsCount} of ${tierReport.groups.size} muscle groups ranked"
                        } else {
                            "Log PRs to unlock rank tiers"
                        },
                        color = GymManeColors.Text,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (showFullBodyTierName) {
                            "Full-Body Tier: ${tierReport.fullBodyTier?.label ?: "Unranked"}"
                        } else {
                            "Tap crest to view tier · Absolute difficulty-normalized PRs"
                        },
                        color = if (showFullBodyTierName) GymManeColors.Text else GymManeColors.TextSecondary,
                        fontWeight = if (showFullBodyTierName) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(10.dp))
                StrengthTierIcon(
                    tier = tierReport.fullBodyTier,
                    sizeDp = 48,
                    animated = true
                )
            }

            Spacer(Modifier.height(12.dp))

            FullTierBodyCanvas(
                tierReport = tierReport,
                selectedGroup = activeSelectedGroup,
                onSelectGroup = { grp ->
                    selectedTierGroupId = if (selectedTierGroupId == grp.id) null else grp.id
                }
            )

            Spacer(Modifier.height(10.dp))

            // Icon Crest Division Ladder Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TierDivision.entries.forEach { div ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(Color(div.colorArgb).copy(alpha = 0.10f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        TierDivisionIcon(division = div, sizeDp = 16, animated = false)
                        Text(div.label, color = GymManeColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (selectedTierStat != null) {
                Spacer(Modifier.height(12.dp))
                SelectedMajorGroupTierBox(
                    stat = selectedTierStat,
                    unit = unit,
                    onLogPrClick = onLogPrClick
                )
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel("${tierReport.groups.size} Muscle Groups")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tierReport.groups.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { grp ->
                            val st = tierReport.groupStats[grp.id]
                            val tier = st?.tier
                            val tierColor = if (tier != null) Color(tier.division.colorArgb) else GymManeColors.TextTertiary
                            val isSel = activeSelectedGroup?.id == grp.id
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) GymManeColors.BgRaised2 else GymManeColors.Bg)
                                    .border(
                                        1.dp,
                                        if (isSel) GymManeColors.TextTertiary else GymManeColors.Border,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedTierGroupId = grp.id }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = grp.label,
                                    color = GymManeColors.Text,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StrengthTierIcon(
                                    tier = tier,
                                    sizeDp = 30,
                                    animated = true
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {

        // Header row (Red Heatmap)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel("Muscle Strength Heatmap")
                Spacer(Modifier.height(4.dp))
                val headline = when {
                    report.overallGrowthPercent != null ->
                        "${MuscleGrowthEngine.formatPercentBadge(report.overallGrowthPercent)} avg across ${report.activeMusclesCount} muscles"
                    else -> "Log PRs to heat up muscles"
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
                val bwNote = if (report.bodyWeightKg != null) {
                    "Red intensity scaled to ${PrEngine.formatWeight(report.bodyWeightKg, unit)} body weight"
                } else {
                    "Estimated vs ${PrEngine.formatWeight(75.0, unit)} default BW · log weight for exact score"
                }
                Text(
                    text = bwNote,
                    color = GymManeColors.TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (report.overallGrowthPercent != null) {
                val overallColor = badgeAccentColor(report.overallGrowthPercent)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(overallColor.copy(alpha = 0.16f))
                        .border(1.dp, overallColor.copy(alpha = 0.5f), RoundedCornerShape(100.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = MuscleGrowthEngine.formatPercentBadge(report.overallGrowthPercent),
                        color = overallColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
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

        // Full Anatomical Muscle Body Diagram with % Labels on every muscle
        FullMuscleBodyCanvas(
            stats = report.statsByMuscle,
            selectedMuscleId = activeSelectedId,
            onSelectMuscle = { id ->
                selectedMuscleId = if (selectedMuscleId == id) null else id
            }
        )

        Spacer(Modifier.height(8.dp))

        // Color Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendSwatch(IDLE_MUSCLE_COLOR, "None")
            Spacer(Modifier.width(8.dp))
            LegendSwatch(RED_FAINT, "Low")
            Spacer(Modifier.width(8.dp))
            LegendSwatch(RED_MID, "Solid")
            Spacer(Modifier.width(8.dp))
            LegendSwatch(RED_HIGH, "Strong")
            Spacer(Modifier.width(8.dp))
            LegendSwatch(RED_PEAK, "Peak × BW")
        }

        // Selected Muscle Breakdown Card
        if (selectedStat != null) {
            Spacer(Modifier.height(12.dp))
            SelectedMuscleDetailBox(
                stat = selectedStat,
                unit = unit,
                onLogPrClick = onLogPrClick
            )
        }

        // Toggleable 14-muscle breakdown list
        Spacer(Modifier.height(10.dp))
        val gridTick = rememberHapticTick()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(GymManeColors.BgRaised2)
                .border(1.dp, GymManeColors.Border, RoundedCornerShape(10.dp))
                .clickable {
                    gridTick(HapticFeedbackType.TextHandleMove)
                    showAllMusclesGrid = !showAllMusclesGrid
                }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (showAllMusclesGrid) "Hide all 14 muscle percentages" else "View all 14 muscle percentages",
                color = GymManeColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                imageVector = if (showAllMusclesGrid) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = GymManeColors.TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }

        AnimatedVisibility(
            visible = showAllMusclesGrid,
            enter = expandVertically(tween(220)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
        ) {
            Column {
                Spacer(Modifier.height(10.dp))
                val orderedStats = remember(report) {
                    MuscleGrowthEngine.ALL_MUSCLES.mapNotNull { (id, _) -> report.statsByMuscle[id] }
                        .sortedByDescending { it.growthPercent ?: -9999.0 }
                }
                orderedStats.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { stat ->
                            val isSel = stat.muscleId == activeSelectedId
                            val color = badgeAccentColor(stat.growthPercent)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) GymManeColors.AccentSoft else GymManeColors.Bg)
                                    .border(
                                        1.dp,
                                        if (isSel) GymManeColors.Accent else GymManeColors.Border,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedMuscleId = stat.muscleId }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stat.displayName,
                                    color = GymManeColors.Text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = stat.shortBadgeText,
                                    color = color,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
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
        }
        }
    }
}

@Composable
internal fun GrowthPeriodSelectorRow(
    selectedPreset: GrowthPeriodPreset,
    startMs: Long,
    endMs: Long,
    entriesCount: Int,
    onSelectPreset: (GrowthPeriodPreset) -> Unit,
    onSetCustomRange: (Long, Long) -> Unit,
    showStartPicker: Boolean,
    onShowStartPicker: (Boolean) -> Unit,
    pendingStartMs: Long?,
    onPendingStartMs: (Long?) -> Unit
) {
    val tick = rememberHapticTick()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GrowthPeriodPreset.entries.forEach { preset ->
            val isSelected = selectedPreset == preset
            val chipColor = if (isSelected) GymManeColors.Accent else GymManeColors.TextSecondary
            val bg = if (isSelected) GymManeColors.AccentSoft else GymManeColors.BgRaised2
            val border = if (isSelected) GymManeColors.Accent.copy(alpha = 0.65f) else GymManeColors.Border
            Row(
                modifier = Modifier
                    .squashStretchTap()
                    .clip(RoundedCornerShape(100.dp))
                    .background(bg)
                    .border(1.dp, border, RoundedCornerShape(100.dp))
                    .clickable {
                        tick(HapticFeedbackType.TextHandleMove)
                        if (preset == GrowthPeriodPreset.CUSTOM) {
                            onShowStartPicker(true)
                        } else {
                            onSelectPreset(preset)
                        }
                    }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (preset == GrowthPeriodPreset.CUSTOM) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = "Custom date range",
                        tint = chipColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = preset.label,
                    color = chipColor,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                )
            }
        }
    }

    Spacer(Modifier.height(6.dp))
    val rangeLabel = remember(startMs, endMs, entriesCount, selectedPreset) {
        if (selectedPreset == GrowthPeriodPreset.ALL && startMs == 0L) {
            "All recorded history · $entriesCount entries"
        } else {
            "${formatShortDate(startMs)} – ${formatShortDate(endMs)} · $entriesCount entries"
        }
    }
    Text(
        text = rangeLabel,
        color = GymManeColors.TextTertiary,
        fontSize = 11.sp
    )

    if (showStartPicker) {
        CustomDateStepDialog(
            title = "Select Start Date",
            confirmLabel = "Next",
            initialSelectedMs = startMs.takeIf { it > 0L } ?: (System.currentTimeMillis() - 30L * 86_400_000L),
            onDismiss = { onShowStartPicker(false) },
            onConfirm = { pickedStart ->
                onPendingStartMs(startOfDayMs(pickedStart))
                onShowStartPicker(false)
            }
        )
    }

    if (pendingStartMs != null) {
        CustomDateStepDialog(
            title = "Select End Date",
            confirmLabel = "Apply",
            initialSelectedMs = endMs,
            onDismiss = { onPendingStartMs(null) },
            onConfirm = { pickedEnd ->
                onPendingStartMs(null)
                onSetCustomRange(pendingStartMs, endOfDayMs(pickedEnd))
            }
        )
    }
}

@Composable
private fun FullTierBodyCanvas(
    tierReport: FullBodyTierReport,
    selectedGroup: GroupTierConfig?,
    onSelectGroup: (GroupTierConfig) -> Unit
) {
    val subToGroup = remember(tierReport.groups) {
        buildMap {
            tierReport.groups.forEach { grp ->
                grp.svgMuscleIds.forEach { subId -> put(subId, grp) }
            }
        }
    }
    val overlays = remember(tierReport) {
        buildMap {
            tierReport.groups.forEach { grp ->
                val anchorId = grp.svgMuscleIds.firstOrNull() ?: return@forEach
                val stat = tierReport.groupStats[grp.id]
                val tier = stat?.tier
                val tierColor = if (tier != null) Color(tier.division.colorArgb) else GymManeColors.TextTertiary
                put(
                    anchorId,
                    BodyMapCalloutOverlay(
                        id = anchorId,
                        topLabel = grp.label,
                        bottomLabel = tier?.label ?: "—",
                        accentColor = tierColor,
                        active = tier != null,
                        tierIcon = tier,
                        showTierIcon = true
                    )
                )
            }
        }
    }
    val fills = remember(tierReport, subToGroup) {
        BodySvgPaths.muscleFills.keys.associateWith { id ->
            val grp = subToGroup[id]
            val tier = grp?.let { tierReport.groupStats[it.id]?.tier }
            if (tier != null) {
                val blend = when (tier.divisionNumber) {
                    3 -> 0.88f
                    2 -> 0.74f
                    else -> 0.62f
                }
                lerp(IDLE_MUSCLE_COLOR, Color(tier.division.colorArgb), blend)
            } else {
                IDLE_MUSCLE_COLOR
            }
        }
    }
    val selectedIds = remember(selectedGroup) {
        selectedGroup?.svgMuscleIds?.toSet() ?: emptySet()
    }
    val selectedAnchorId = selectedGroup?.svgMuscleIds?.firstOrNull()

    AnatomicalBodyMapCanvas(
        fillPercentByMuscle = emptyMap(),
        calloutByMuscle = overlays,
        selectedMuscleId = selectedAnchorId,
        selectedMuscleIds = selectedIds,
        calloutWidthDp = 48.dp,
        onSelectMuscle = { tappedSubId ->
            subToGroup[tappedSubId]?.let(onSelectGroup)
        },
        fillColorOverrides = fills
    )
}

@Composable
private fun SelectedMajorGroupTierBox(
    stat: MuscleGroupTierStat,
    unit: WeightUnit,
    onLogPrClick: () -> Unit
) {
    val tierColor = stat.tier?.let { Color(it.division.colorArgb) } ?: GymManeColors.TextTertiary
    val animatedProgress by animateFloatAsState(
        targetValue = stat.progressToNext.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessLow),
        label = "tierBarProgress"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateEntrance(slideYDp = 8f)
            .clip(RoundedCornerShape(14.dp))
            .background(GymManeColors.Bg)
            .border(1.dp, GymManeColors.Border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel(if (stat.group.isPlaceholder) "Muscle Group · Tunable" else "Muscle Group")
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stat.group.label,
                        color = GymManeColors.Text,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stat.tier?.label ?: "Unranked",
                        color = tierColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            StrengthTierIcon(tier = stat.tier, sizeDp = 44, animated = true)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Equivalent Ref. 1RM", color = GymManeColors.TextTertiary, fontSize = 11.sp)
                Text(
                    text = stat.bestNormalized1rmKg?.let { PrEngine.formatWeight(it, unit) } ?: "—",
                    color = GymManeColors.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Ladder Span (Floor–Cap)", color = GymManeColors.TextTertiary, fontSize = 11.sp)
                Text(
                    text = "${PrEngine.formatWeight(stat.group.floorKg, unit)} – ${PrEngine.formatWeight(stat.group.capKg, unit)}",
                    color = tierColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        val next = stat.nextTier
        val nextScore = stat.nextTierScoreKg
        if (stat.tier == null) {
            GhostPillButton(
                label = "Log ${stat.group.label} PR",
                icon = Icons.Default.Add,
                onClick = onLogPrClick
            )
        } else if (next != null && nextScore != null) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Next: ${next.label} (${PrEngine.formatWeight(nextScore, unit)})",
                            color = GymManeColors.TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        StrengthTierIcon(tier = next, sizeDp = 22, animated = false)
                    }
                    Text(
                        text = "${(animatedProgress * 100f).roundToInt()}%",
                        color = tierColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(GymManeColors.BgRaised2)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(6.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(tierColor)
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StrengthTierIcon(tier = stat.tier, sizeDp = 24, animated = true)
                Text(
                    text = "Maximum rank reached for ${stat.group.label}!",
                    color = tierColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun FullMuscleBodyCanvas(
    stats: Map<String, MuscleGrowthStat>,
    selectedMuscleId: String?,
    onSelectMuscle: (String) -> Unit
) {
    val overlays = remember(stats) {
        CALLOUT_ANCHORS.associate { callout ->
            val stat = stats[callout.muscleId]
            val pct = stat?.growthPercent
            callout.muscleId to BodyMapCalloutOverlay(
                id = callout.muscleId,
                topLabel = callout.shortName,
                bottomLabel = MuscleGrowthEngine.formatPercentBadge(pct),
                accentColor = badgeAccentColor(pct),
                active = pct != null
            )
        }
    }
    val fills = remember(stats) {
        BodySvgPaths.muscleFills.keys.associateWith { id -> stats[id]?.growthPercent }
    }
    val redFills = remember(stats) {
        BodySvgPaths.muscleFills.keys.associateWith { id ->
            muscleStrengthRedColor(stats[id]?.strengthIntensity ?: 0f)
        }
    }
    AnatomicalBodyMapCanvas(
        fillPercentByMuscle = fills,
        calloutByMuscle = overlays,
        selectedMuscleId = selectedMuscleId,
        onSelectMuscle = onSelectMuscle,
        fillColorOverrides = redFills
    )
}

@Composable
internal fun AnatomicalBodyMapCanvas(
    fillPercentByMuscle: Map<String, Double?>,
    calloutByMuscle: Map<String, BodyMapCalloutOverlay>,
    selectedMuscleId: String?,
    onSelectMuscle: (String) -> Unit,
    fillColorOverrides: Map<String, Color> = emptyMap(),
    selectedMuscleIds: Set<String> = emptySet(),
    calloutWidthDp: Dp = 44.dp
) {
    val parsedPaths by produceState<ParsedBodyPaths?>(initialValue = null) {
        value = BodyPathCache.getOrParse()
    }
    val mapTick = rememberHapticTick()
    val perfMode = LocalPerformanceMode.current
    val highlightIds = remember(selectedMuscleId, selectedMuscleIds) {
        if (selectedMuscleIds.isNotEmpty()) selectedMuscleIds else listOfNotNull(selectedMuscleId).toSet()
    }
    val pulseAlpha = if (perfMode.hasFidelityMotion && highlightIds.isNotEmpty()) {
        val infinite = rememberInfiniteTransition(label = "bodyMapPulse")
        val a by infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
            label = "pulseAlpha"
        )
        a
    } else {
        0.85f
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp)
        ) {
            Text(
                text = "FRONT",
                color = GymManeColors.TextTertiary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "BACK",
                color = GymManeColors.TextTertiary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(VIRTUAL_W / VIRTUAL_H)
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val scale = widthPx / VIRTUAL_W
            val offsetXPx = SVG_OFFSET_X * scale

            val body = parsedPaths
            if (body == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Loading anatomy...", color = GymManeColors.TextTertiary, fontSize = 12.sp)
                }
                return@BoxWithConstraints
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(body) {
                        detectTapGestures { tap ->
                            val svgX = ((tap.x - offsetXPx) / scale).roundToInt()
                            val svgY = (tap.y / scale).roundToInt()
                            val hit = body.hitRegions.entries.firstOrNull { (_, region) ->
                                region.contains(svgX, svgY)
                            }?.key
                            if (hit != null) {
                                mapTick(HapticFeedbackType.TextHandleMove)
                                onSelectMuscle(hit)
                            }
                        }
                    }
            ) {
                val s = size.width / VIRTUAL_W
                withTransform({
                    translate(left = SVG_OFFSET_X * s, top = 0f)
                    scale(scaleX = s, scaleY = s, pivot = Offset.Zero)
                }) {
                    val borderStroke = Stroke(width = 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    for (path in body.baseLite) {
                        drawPath(path = path, color = BASE_SILHOUETTE_COLOR)
                        drawPath(path = path, color = GymManeColors.Border, style = borderStroke)
                    }
                    for (path in body.baseMain) {
                        drawPath(path = path, color = BASE_INNER_COLOR)
                    }

                    val muscleBorder = Stroke(width = 0.7f)
                    for ((muscleId, paths) in body.muscles) {
                        val fill = fillColorOverrides[muscleId] ?: muscleFillColor(fillPercentByMuscle[muscleId])
                        for (path in paths) {
                            drawPath(path = path, color = fill)
                            drawPath(path = path, color = BASE_INNER_COLOR, style = muscleBorder)
                        }
                    }

                    if (highlightIds.isNotEmpty()) {
                        val highlightStroke = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        for (selId in highlightIds) {
                            val selPaths = body.muscles[selId].orEmpty()
                            for (path in selPaths) {
                                drawPath(path = path, color = GymManeColors.Text.copy(alpha = pulseAlpha), style = highlightStroke)
                            }
                        }
                    }

                    for (callout in CALLOUT_ANCHORS) {
                        val overlay = calloutByMuscle[callout.muscleId] ?: continue
                        val isSel = callout.muscleId == selectedMuscleId
                        val lineColor = when {
                            isSel -> GymManeColors.Text
                            overlay.active -> overlay.accentColor.copy(alpha = 0.65f)
                            else -> GymManeColors.Border.copy(alpha = 0.6f)
                        }
                        drawLine(
                            color = lineColor,
                            start = Offset(callout.anchorX, callout.anchorY),
                            end = Offset(callout.pillX, callout.pillY),
                            strokeWidth = if (isSel) 1.6f else 1.0f
                        )
                        drawCircle(
                            color = lineColor,
                            radius = if (isSel) 3.2f else 2.2f,
                            center = Offset(callout.anchorX, callout.anchorY)
                        )
                    }
                }
            }

            val usesTierIcons = remember(calloutByMuscle) { calloutByMuscle.values.any { it.showTierIcon } }
            val pillWidthDp = calloutWidthDp
            val pillHeightDp = if (usesTierIcons) 28.dp else 23.dp
            val halfPillWPx = with(density) { (pillWidthDp / 2).roundToPx() }
            val halfPillHPx = with(density) { (pillHeightDp / 2).roundToPx() }

            CALLOUT_ANCHORS.forEach { callout ->
                val overlay = calloutByMuscle[callout.muscleId] ?: return@forEach
                val isSel = callout.muscleId == selectedMuscleId
                val pillScale by animateFloatAsState(
                    targetValue = if (isSel && perfMode.hasBalancedAnimations) 1.09f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                    label = "pillSelScale"
                )
                val cxPx = ((callout.pillX + SVG_OFFSET_X) * scale).roundToInt()
                val cyPx = (callout.pillY * scale).roundToInt()

                Column(
                    modifier = Modifier
                        .offset { IntOffset(cxPx - halfPillWPx, cyPx - halfPillHPx) }
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .width(pillWidthDp)
                        .height(pillHeightDp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            if (isSel) GymManeColors.BgRaised2
                            else if (overlay.active) GymManeColors.Bg.copy(alpha = 0.94f)
                            else GymManeColors.Bg.copy(alpha = 0.80f)
                        )
                        .border(
                            width = if (isSel) 1.2.dp else 0.8.dp,
                            color = if (isSel) GymManeColors.Text else if (overlay.active) overlay.accentColor.copy(alpha = 0.55f) else GymManeColors.Border,
                            shape = RoundedCornerShape(7.dp)
                        )
                        .clickable {
                            mapTick(HapticFeedbackType.TextHandleMove)
                            onSelectMuscle(callout.muscleId)
                        }
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = overlay.topLabel,
                        color = if (isSel) GymManeColors.Text else GymManeColors.TextSecondary,
                        fontSize = 6.5.sp,
                        lineHeight = 7.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    if (overlay.showTierIcon) {
                        StrengthTierIcon(
                            tier = overlay.tierIcon,
                            sizeDp = 15,
                            animated = isSel
                        )
                    } else {
                        Text(
                            text = overlay.bottomLabel,
                            color = overlay.accentColor,
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LegendSwatch(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, color = GymManeColors.TextTertiary, fontSize = 10.sp)
    }
}

@Composable
private fun SelectedMuscleDetailBox(
    stat: MuscleGrowthStat,
    unit: WeightUnit,
    onLogPrClick: () -> Unit
) {
    val pctColor = badgeAccentColor(stat.growthPercent)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GymManeColors.Bg)
            .border(1.dp, GymManeColors.Border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                SectionLabel("Selected Muscle")
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stat.displayName,
                    color = GymManeColors.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                if (stat.relativeStrengthBw != null && stat.peakStrength1rmKg != null) {
                    val ratioStr = String.format(java.util.Locale.US, "%.2f", stat.relativeStrengthBw)
                    Text(
                        text = "${PrEngine.formatWeight(stat.peakStrength1rmKg, unit)} Est. 1RM · ${ratioStr}× BW (${(stat.strengthIntensity * 100).roundToInt()}% intensity)",
                        color = GymManeColors.Accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
            Text(
                text = stat.shortBadgeText,
                color = pctColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        if (stat.contributors.isEmpty()) {
            GymDivider(0)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "No PR entries for ${stat.displayName} in this window.",
                    color = GymManeColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                GhostPillButton(
                    label = "Log PR",
                    icon = Icons.Default.Add,
                    highlight = true,
                    compact = true,
                    onClick = onLogPrClick
                )
            }
        } else {
            GymDivider(0)
            SectionLabel("Contributing Exercises (${stat.contributors.size})")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stat.contributors.take(4).forEach { lift ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(GymManeColors.BgRaised2)
                            .border(1.dp, GymManeColors.Border.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = lift.exerciseName,
                                color = GymManeColors.Text,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val role = if (lift.isPrimary) "PRIMARY" else "SECONDARY"
                                Text(
                                    text = role,
                                    color = if (lift.isPrimary) GymManeColors.Accent else GymManeColors.TextSecondary,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (lift.isPrimary) GymManeColors.AccentSoft else GymManeColors.Bg)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                                Text(
                                    text = "${PrEngine.formatWeight(lift.baseline1rmKg, unit)} → ${PrEngine.formatWeight(lift.peak1rmKg, unit)} 1RM",
                                    color = GymManeColors.TextSecondary,
                                    fontSize = 11.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        val c = badgeAccentColor(lift.growthPercent)
                        Text(
                            text = MuscleGrowthEngine.formatPercentBadge(lift.growthPercent),
                            color = c,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomDateStepDialog(
    title: String,
    confirmLabel: String,
    initialSelectedMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialSelectedMs)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = GymManeColors.BgRaised),
        confirmButton = {
            TextButton(
                onClick = {
                    val chosen = state.selectedDateMillis ?: initialSelectedMs
                    onConfirm(chosen)
                }
            ) {
                Text(confirmLabel, color = GymManeColors.Accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = GymManeColors.TextSecondary)
            }
        }
    ) {
        DatePicker(
            state = state,
            title = {
                Text(
                    text = title,
                    color = GymManeColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                )
            },
            colors = DatePickerDefaults.colors(
                containerColor = GymManeColors.BgRaised,
                titleContentColor = GymManeColors.TextSecondary,
                headlineContentColor = GymManeColors.Text,
                weekdayContentColor = GymManeColors.TextTertiary,
                subheadContentColor = GymManeColors.TextSecondary,
                yearContentColor = GymManeColors.Text,
                currentYearContentColor = GymManeColors.Accent,
                selectedYearContentColor = GymManeColors.Bg,
                selectedYearContainerColor = GymManeColors.Accent,
                dayContentColor = GymManeColors.Text,
                selectedDayContentColor = GymManeColors.Bg,
                selectedDayContainerColor = GymManeColors.Accent,
                todayContentColor = GymManeColors.Accent,
                todayDateBorderColor = GymManeColors.Accent
            )
        )
    }
}

private fun startOfDayMs(utcPickerMs: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = utcPickerMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

private fun endOfDayMs(utcPickerMs: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = utcPickerMs
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    return cal.timeInMillis
}
