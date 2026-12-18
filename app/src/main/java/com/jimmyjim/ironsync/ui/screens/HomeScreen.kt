package com.jimmyjim.ironsync.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import com.jimmyjim.ironsync.data.remote.SyncState
import com.jimmyjim.ironsync.domain.MeasurementCodec
import com.jimmyjim.ironsync.domain.MuscleGrowthEngine
import com.jimmyjim.ironsync.domain.PrEngine
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import com.jimmyjim.ironsync.ui.components.AvatarBadge
import com.jimmyjim.ironsync.ui.components.BicepThemeLogo
import com.jimmyjim.ironsync.ui.components.CopperPrimaryButton
import com.jimmyjim.ironsync.ui.components.ExerciseArtGraphic
import com.jimmyjim.ironsync.ui.components.ExercisePickerBottomSheet
import com.jimmyjim.ironsync.ui.components.GhostPillButton
import com.jimmyjim.ironsync.ui.components.GoalWeightDialog
import com.jimmyjim.ironsync.ui.components.GymDivider
import com.jimmyjim.ironsync.ui.components.GymManeLineChart
import com.jimmyjim.ironsync.ui.components.GymManeSegmented
import com.jimmyjim.ironsync.ui.components.OptionGroup
import com.jimmyjim.ironsync.ui.components.SectionLabel
import com.jimmyjim.ironsync.ui.components.SoftCard
import com.jimmyjim.ironsync.ui.components.StrengthTierBadge
import com.jimmyjim.ironsync.ui.components.SyncRefreshIconButton
import com.jimmyjim.ironsync.ui.components.animateEntrance
import com.jimmyjim.ironsync.ui.components.formatShortDate
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import com.jimmyjim.ironsync.ui.viewmodel.MainViewModel

private val DEFAULT_SHORT_NAMES = mapOf(
    "0025" to "Bench Press",
    "3593" to "Squat",
    "0032" to "Deadlift",
    "1162" to "Overhead Press"
)

private val BW_RANGES = listOf(30 to "1M", 90 to "3M", 365 to "1Y", 0 to "All")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    listState: LazyListState = rememberLazyListState(),
    onOpenLogPr: (ExerciseSummary?) -> Unit,
    onOpenKeyLiftGraph: (ExerciseSummary) -> Unit,
    onOpenLogWeight: () -> Unit,
    onOpenLogMeasurement: () -> Unit = {},
    onOpenMeasurementsMap: () -> Unit = {},
    onOpenTierMap: () -> Unit = onOpenMeasurementsMap,
    onOpenAccount: () -> Unit
) {
    val unit by viewModel.unit.collectAsState()
    val measurementUnit by viewModel.measurementUnit.collectAsState()
    val measurementReport by viewModel.measurementReport.collectAsState()
    val profile by viewModel.currentProfile.collectAsState()
    val bodyWeights by viewModel.bodyWeights.collectAsState()
    val userRecords by viewModel.userRecords.collectAsState()
    val recentPrEntries by viewModel.userPrHistoryWithExercise.collectAsState()
    val keyLifts by viewModel.keyLiftSummaries.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val isManualRefreshing by viewModel.isManualRefreshing.collectAsState()
    val tierReport by viewModel.muscleTierReport.collectAsState()
    val pendingCount by viewModel.pendingSyncCount.collectAsState()
    val isSignedIn by viewModel.isSignedIn.collectAsState()
    val keyLiftIds by viewModel.keyLiftIds.collectAsState()
    val showKeyLiftIcons by viewModel.showKeyLiftIcons.collectAsState()
    val defaultBwRangeIdx by viewModel.defaultBwRangeIdx.collectAsState()
    val showHomeGreeting by viewModel.showHomeGreeting.collectAsState()
    val showHomeMeasurementsCard by viewModel.showHomeMeasurementsCard.collectAsState()
    val recentPrsLimit by viewModel.recentPrsLimit.collectAsState()

    var rangeIdx by remember(defaultBwRangeIdx) { mutableIntStateOf(defaultBwRangeIdx) }
    var showWeighInsList by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showCustomizeKeyLifts by remember { mutableStateOf(false) }

    val rangeDays = BW_RANGES[rangeIdx].first
    val filteredBw = remember(bodyWeights, rangeDays) {
        val sortedAsc = bodyWeights.sortedBy { it.measuredAt }
        if (rangeDays == 0) sortedAsc
        else {
            val cutoff = System.currentTimeMillis() - rangeDays * 86_400_000L
            sortedAsc.filter { it.measuredAt >= cutoff }
        }
    }

    val latestBw = bodyWeights.firstOrNull()
    val prevBw = bodyWeights.getOrNull(1)
    val bwDeltaKg = if (latestBw != null && prevBw != null) latestBw.weightKg - prevBw.weightKg else null
    val goalKg = profile?.goalWeightKg
    val recordsByExId = remember(userRecords) { userRecords.associateBy { it.exerciseId } }

    PullToRefreshBox(
        isRefreshing = isManualRefreshing,
        onRefresh = { viewModel.syncNow(showFeedback = true) },
        modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // GymMane top bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    BicepThemeLogo(sizeDp = 36)
                    Column {
                        SectionLabel("One more rep")
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (showHomeGreeting) {
                                    profile?.displayName?.takeIf { it != "You" }?.let { "Hi, $it" } ?: "Today"
                                } else {
                                    "Today"
                                },
                                style = MaterialTheme.typography.headlineLarge
                            )
                            StrengthTierBadge(
                                tier = tierReport.fullBodyTier,
                                compact = true,
                                showLabel = false,
                                onClick = onOpenTierMap
                            )
                        }
                    }
                }

                // Explicit Refresh button kept solely on Home screen
                SyncRefreshIconButton(
                    syncState = syncState,
                    isManualRefreshing = isManualRefreshing,
                    pendingCount = pendingCount,
                    isSignedIn = isSignedIn,
                    isSupabaseConfigured = viewModel.isSupabaseConfigured,
                    onRefresh = { viewModel.syncNow(showFeedback = true) },
                    onOpenAccount = onOpenAccount
                )

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GymManeColors.BgRaised)
                        .border(1.dp, GymManeColors.Border, CircleShape)
                        .clickable { onOpenAccount() },
                    contentAlignment = Alignment.Center
                ) {
                    if (!profile?.avatarPhoto.isNullOrBlank()) {
                        AvatarBadge(
                            name = profile?.displayName ?: "You",
                            colorHex = profile?.avatarColor ?: 0xFFA3E635L,
                            sizeDp = 38,
                            avatarPhoto = profile?.avatarPhoto
                        )
                    } else {
                        Icon(Icons.Default.Person, contentDescription = "Profile & Settings", tint = GymManeColors.Text, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Body Weight SoftCard
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("Body weight")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GhostPillButton(
                            label = "Goal",
                            icon = Icons.Default.Flag,
                            compact = true,
                            onClick = { showGoalDialog = true }
                        )
                        GhostPillButton(
                            label = "Log",
                            icon = Icons.Default.Add,
                            highlight = true,
                            compact = true,
                            onClick = onOpenLogWeight
                        )
                    }
                }

                SoftCard(modifier = Modifier.animateContentSize()) {
                    if (latestBw != null) {
                        val animatedBwKg by animateFloatAsState(
                            targetValue = latestBw.weightKg.toFloat(),
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                            label = "homeBwCount"
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = PrEngine.formatWeight(animatedBwKg.toDouble(), unit),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = GymManeColors.Text,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            if (bwDeltaKg != null) {
                                val sign = if (bwDeltaKg > 0.0) "+" else ""
                                val deltaColor = when {
                                    bwDeltaKg == 0.0 -> GymManeColors.TextSecondary
                                    goalKg != null && kotlin.math.abs(latestBw.weightKg - goalKg) < kotlin.math.abs(prevBw!!.weightKg - goalKg) -> GymManeColors.Sage
                                    else -> GymManeColors.Accent
                                }
                                Text(
                                    text = "$sign${PrEngine.formatWeight(bwDeltaKg, unit)}",
                                    color = deltaColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 5.dp),
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        }
                        val meta = buildString {
                            append("Logged ${formatShortDate(latestBw.measuredAt)}")
                            if (goalKg != null) append(" · Goal ${PrEngine.formatWeight(goalKg, unit)}")
                            if (latestBw.note.isNotBlank()) append(" · ${latestBw.note}")
                        }
                        Text(meta, color = GymManeColors.TextSecondary, fontSize = 13.sp)
                    } else {
                        Text("No weigh-ins yet", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = GymManeColors.Text)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = goalKg?.let { "Goal ${PrEngine.formatWeight(it, unit)} · Tap Log to add today's weight" }
                                ?: "Tap Log to record your body weight",
                            color = GymManeColors.TextSecondary,
                            fontSize = 13.5.sp
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    GymManeLineChart(
                        values = filteredBw.map { PrEngine.kgToDisplay(it.weightKg, unit) },
                        lineColor = GymManeColors.Info,
                        goalValue = goalKg?.let { PrEngine.kgToDisplay(it, unit) },
                        goalLabel = goalKg?.let { "Goal ${PrEngine.formatWeight(it, unit)}" },
                        pointLabels = filteredBw.map { bw ->
                            PrEngine.formatWeight(bw.weightKg, unit) to formatShortDate(bw.measuredAt)
                        }
                    )

                    Spacer(Modifier.height(10.dp))

                    GymManeSegmented(
                        options = BW_RANGES.map { it.second },
                        selectedIndex = rangeIdx,
                        onSelect = { rangeIdx = it }
                    )

                    if (bodyWeights.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (showWeighInsList) "Hide weigh-in log" else "View weigh-in log (${bodyWeights.size})",
                            color = GymManeColors.Accent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { showWeighInsList = !showWeighInsList }
                                .padding(vertical = 2.dp)
                        )
                    }

                    if (showWeighInsList && bodyWeights.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        OptionGroup(containerColor = GymManeColors.BgRaised2) {
                            bodyWeights.take(10).forEachIndexed { idx, bw ->
                                if (idx > 0) GymDivider(14)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = PrEngine.formatWeight(bw.weightKg, unit),
                                            color = GymManeColors.Text,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                        val sub = listOfNotNull(
                                            formatShortDate(bw.measuredAt),
                                            bw.note.takeIf { it.isNotBlank() }
                                        ).joinToString(" · ")
                                        Text(sub, color = GymManeColors.TextSecondary, fontSize = 12.sp)
                                    }
                                    IconButton(onClick = { viewModel.deleteBodyWeight(bw.id) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = GymManeColors.TextTertiary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Key Lifts 2x2 grid (customizable)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("Key lifts")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GhostPillButton(
                            label = "Edit",
                            icon = Icons.Default.Edit,
                            compact = true,
                            onClick = { showCustomizeKeyLifts = true }
                        )
                        GhostPillButton(
                            label = "Log PR",
                            icon = Icons.Default.Add,
                            highlight = true,
                            compact = true,
                            onClick = { onOpenLogPr(null) }
                        )
                    }
                }

                keyLiftIds.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { exId ->
                            val ex = keyLifts[exId]
                            val rec = recordsByExId[exId]
                            val shortName = DEFAULT_SHORT_NAMES[exId] ?: ex?.name ?: "Lift"
                            val liftSummary = ex ?: ExerciseSummary(
                                id = exId,
                                name = rec?.exerciseName ?: shortName,
                                bodyPart = "",
                                equipment = "",
                                target = "",
                                category = "strength",
                                isCustom = false
                            )
                            SoftCard(
                                modifier = Modifier.weight(1f),
                                padding = 16.dp,
                                onClick = { onOpenKeyLiftGraph(liftSummary) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (showKeyLiftIcons) {
                                        ExerciseArtGraphic(
                                            exerciseId = exId,
                                            target = ex?.target.orEmpty(),
                                            bodyPart = ex?.bodyPart.orEmpty(),
                                            size = 26.dp,
                                            cornerRadius = 7.dp
                                        )
                                    }
                                    SectionLabel(shortName, color = GymManeColors.TextSecondary, modifier = Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(8.dp))
                                if (rec != null) {
                                    Text(
                                        text = if (rec.maxWeightKg > 0.0) PrEngine.formatWeight(rec.maxWeightKg, unit) else "${rec.maxReps} reps",
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GymManeColors.Text,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (rec.maxWeightKg > 0.0) {
                                            "${rec.maxWeightReps} reps · 1RM ${PrEngine.formatWeight(rec.best1rmKg, unit)}"
                                        } else {
                                            "Bodyweight · Max Reps"
                                        },
                                        color = GymManeColors.Accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Text("—", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = GymManeColors.TextTertiary)
                                    Spacer(Modifier.height(2.dp))
                                    Text("Tap for PR graph", color = GymManeColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Body Measurements quick card beneath Key Lifts
        if (showHomeMeasurementsCard) {
            item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("Body measurements")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GhostPillButton(
                            label = "Body Map",
                            icon = Icons.Default.Straighten,
                            compact = true,
                            onClick = onOpenMeasurementsMap
                        )
                        GhostPillButton(
                            label = "Log",
                            icon = Icons.Default.Add,
                            highlight = true,
                            compact = true,
                            onClick = onOpenLogMeasurement
                        )
                    }
                }

                SoftCard(onClick = onOpenMeasurementsMap) {
                    val latestSite = remember(measurementReport) {
                        measurementReport.statsBySite.values
                            .filter { it.latestCm != null }
                            .maxByOrNull { it.latestAtMs ?: 0L }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (latestSite?.latestCm != null) {
                                Text(
                                    text = "${latestSite.site.label} · ${MeasurementCodec.formatValue(latestSite.latestCm, measurementUnit)}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GymManeColors.Text,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                val subText = buildString {
                                    append("${measurementReport.trackedSitesCount} sites tracked")
                                    measurementReport.overallGrowthPercent?.let { pct ->
                                        append(" · Avg ${MuscleGrowthEngine.formatPercentBadge(pct)}")
                                    }
                                }
                                Text(subText, color = GymManeColors.TextSecondary, fontSize = 13.sp)
                            } else {
                                Text("No measurements logged", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = GymManeColors.Text)
                                Text("Track arms, chest, waist & view growth on the Body Map", color = GymManeColors.TextSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
        }

        // Recent PRs OptionGroup
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Recent PRs")
                OptionGroup {
                    if (recentPrEntries.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenLogPr(null) }
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(GymManeColors.AccentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GymManeColors.Accent, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("No PRs logged yet", color = GymManeColors.Text, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                                Text("Tap the + button below to enter your first PR", color = GymManeColors.TextSecondary, fontSize = 13.sp)
                            }
                        }
                    } else {
                        recentPrEntries.take(recentPrsLimit).forEachIndexed { idx, entry ->
                            if (idx > 0) GymDivider(16)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenKeyLiftGraph(
                                            ExerciseSummary(
                                                id = entry.exerciseId,
                                                name = entry.exerciseName,
                                                bodyPart = entry.bodyPart,
                                                equipment = "",
                                                target = entry.target,
                                                category = "strength",
                                                isCustom = false
                                            )
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExerciseArtGraphic(
                                    exerciseId = entry.exerciseId,
                                    target = entry.target,
                                    bodyPart = entry.bodyPart,
                                    size = 40.dp,
                                    cornerRadius = 10.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.exerciseName,
                                        color = GymManeColors.Text,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = listOfNotNull(
                                        formatShortDate(entry.achievedAt),
                                        entry.note.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    Text(sub, color = GymManeColors.TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (entry.weightKg > 0.0) {
                                            "${PrEngine.formatWeight(entry.weightKg, unit)} × ${entry.reps}"
                                        } else {
                                            "Bodyweight × ${entry.reps}"
                                        },
                                        color = GymManeColors.Text,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    if (entry.estimated1rmKg > 0.0) {
                                        Text(
                                            text = "1RM ${PrEngine.formatWeight(entry.estimated1rmKg, unit)}",
                                            color = GymManeColors.Accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showGoalDialog) {
        GoalWeightDialog(
            currentGoalKg = goalKg,
            unit = unit,
            onSave = viewModel::setGoalWeight,
            onDismiss = { showGoalDialog = false }
        )
    }

    if (showCustomizeKeyLifts) {
        CustomizeKeyLiftsSheet(
            viewModel = viewModel,
            currentIds = keyLiftIds,
            summaryMap = keyLifts,
            onDismiss = { showCustomizeKeyLifts = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizeKeyLiftsSheet(
    viewModel: MainViewModel,
    currentIds: List<String>,
    summaryMap: Map<String, ExerciseSummary>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftIds by remember(currentIds) { mutableStateOf(currentIds) }
    var showAddPicker by remember { mutableStateOf(false) }

    val exercises by viewModel.exercises.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val bodyPart by viewModel.bodyPartFilter.collectAsState()
    val equipment by viewModel.equipmentFilter.collectAsState()
    val allKnownMap by viewModel.orderedKeyLifts.collectAsState()
    val extraNames = remember(summaryMap, allKnownMap, exercises) {
        buildMap {
            summaryMap.forEach { (k, v) -> put(k, v) }
            allKnownMap.forEach { put(it.id, it) }
            exercises.forEach { put(it.id, it) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = GymManeColors.BgRaised,
        contentColor = GymManeColors.Text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    SectionLabel("${draftIds.size}/6 pinned")
                    Spacer(Modifier.height(2.dp))
                    Text("Customize Key Lifts", style = MaterialTheme.typography.titleLarge)
                }
                TextButton(
                    onClick = { draftIds = WorkoutSplitCodec.DEFAULT_KEY_LIFT_IDS }
                ) {
                    Text("Reset", color = GymManeColors.TextSecondary)
                }
            }

            OptionGroup(containerColor = GymManeColors.BgRaised2) {
                draftIds.forEachIndexed { idx, id ->
                    if (idx > 0) GymDivider(14)
                    val summary = extraNames[id]
                    val title = DEFAULT_SHORT_NAMES[id]?.let { "$it · ${summary?.name ?: ""}".trimEnd(' ', '·') }
                        ?: summary?.name
                        ?: "Exercise #$id"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExerciseArtGraphic(
                            exerciseId = id,
                            target = summary?.target.orEmpty(),
                            bodyPart = summary?.bodyPart.orEmpty(),
                            size = 38.dp,
                            cornerRadius = 9.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = title,
                            color = GymManeColors.Text,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (idx > 0) {
                            IconButton(
                                onClick = {
                                    val copy = draftIds.toMutableList()
                                    val prev = copy[idx - 1]
                                    copy[idx - 1] = copy[idx]
                                    copy[idx] = prev
                                    draftIds = copy
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = GymManeColors.TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (draftIds.size > 1) {
                            IconButton(
                                onClick = { draftIds = draftIds.filterNot { it == id } },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove", tint = GymManeColors.TextTertiary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            if (draftIds.size < 6) {
                GhostPillButton(
                    label = "Add Key Lift",
                    icon = Icons.Default.Add,
                    highlight = true,
                    onClick = { showAddPicker = true }
                )
            }

            CopperPrimaryButton(
                label = "Save Key Lifts",
                onClick = {
                    viewModel.setKeyLifts(draftIds)
                    onDismiss()
                }
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showAddPicker) {
        ExercisePickerBottomSheet(
            title = "Add Key Lift",
            exercises = exercises.filterNot { it.id in draftIds },
            query = query,
            onQueryChange = viewModel::setSearchQuery,
            bodyPartFilter = bodyPart,
            onBodyPartToggle = viewModel::setBodyPartFilter,
            equipmentFilter = equipment,
            onEquipmentToggle = viewModel::setEquipmentFilter,
            onSelect = { ex ->
                if (ex.id !in draftIds && draftIds.size < 6) {
                    draftIds = draftIds + ex.id
                }
                showAddPicker = false
            },
            onDismiss = { showAddPicker = false }
        )
    }
}
