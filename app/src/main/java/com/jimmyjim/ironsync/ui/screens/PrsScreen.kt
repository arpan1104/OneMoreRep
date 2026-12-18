package com.jimmyjim.ironsync.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import com.jimmyjim.ironsync.data.local.dao.PersonalRecordWithExercise
import com.jimmyjim.ironsync.data.local.dao.PrEntryHistoryWithExercise
import com.jimmyjim.ironsync.domain.BodyMeasurementSite
import com.jimmyjim.ironsync.domain.MuscleGrowthEngine
import com.jimmyjim.ironsync.domain.PrEngine
import com.jimmyjim.ironsync.domain.WeightUnit
import com.jimmyjim.ironsync.ui.components.AvatarBadge
import com.jimmyjim.ironsync.ui.components.BodyMeasurementSection
import com.jimmyjim.ironsync.ui.components.CopperPrimaryButton
import com.jimmyjim.ironsync.ui.components.EditPrEntryDialog
import com.jimmyjim.ironsync.ui.components.ExerciseArtGraphic
import com.jimmyjim.ironsync.ui.components.ExerciseDetailsBlock
import com.jimmyjim.ironsync.ui.components.ExercisePickerBottomSheet
import com.jimmyjim.ironsync.ui.components.GhostPillButton
import com.jimmyjim.ironsync.ui.components.GymDivider
import com.jimmyjim.ironsync.ui.components.GymManeLineChart
import com.jimmyjim.ironsync.ui.components.GymManeSegmented
import com.jimmyjim.ironsync.ui.components.MuscleGrowthSection
import com.jimmyjim.ironsync.ui.components.OptionGroup
import com.jimmyjim.ironsync.ui.components.SectionLabel
import com.jimmyjim.ironsync.ui.components.SoftCard
import com.jimmyjim.ironsync.ui.components.animateEntrance
import com.jimmyjim.ironsync.ui.components.rememberEasyPagerFlingBehavior
import com.jimmyjim.ironsync.ui.components.SyncRefreshIconButton
import com.jimmyjim.ironsync.ui.components.formatShortDate
import com.jimmyjim.ironsync.ui.components.rememberHapticTick
import com.jimmyjim.ironsync.ui.components.slidePageTransition
import com.jimmyjim.ironsync.ui.components.squashStretchTap
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import com.jimmyjim.ironsync.ui.theme.LocalPerformanceMode
import com.jimmyjim.ironsync.ui.viewmodel.MainViewModel

private val QUICK_LIFTS = listOf(
    "0025" to "Bench Press",
    "3593" to "Squat",
    "0032" to "Deadlift",
    "1162" to "OHP"
)

private val MUSCLE_GROUP_ORDER = listOf(
    "Chest",
    "Back",
    "Shoulders",
    "Arms",
    "Legs",
    "Core",
    "Other"
)

private fun resolvePrMuscleGroup(target: String, bodyPart: String): String {
    return when (MuscleGrowthEngine.mapTokenToMuscleId(target) ?: MuscleGrowthEngine.mapTokenToMuscleId(bodyPart)) {
        "chest" -> "Chest"
        "back", "trapezius", "lowerback" -> "Back"
        "shoulders" -> "Shoulders"
        "biceps", "triceps", "forearm" -> "Arms"
        "quads", "hamstrings", "glutes", "calves" -> "Legs"
        "abdomen", "obliques" -> "Core"
        else -> "Other"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrsScreen(
    viewModel: MainViewModel,
    initialBodyMapMode: Int? = null,
    onConsumeBodyMapMode: () -> Unit = {},
    onOpenLogPr: (ExerciseSummary?) -> Unit,
    onOpenLogMeasurement: (BodyMeasurementSite) -> Unit = {}
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var bodyMapSubTab by remember { mutableIntStateOf(0) } // 0 = Strength Growth, 1 = Body Measurements
    var openTierView by remember { mutableStateOf(false) }
    val perfMode = LocalPerformanceMode.current
    val unit by viewModel.unit.collectAsState()
    val measurementUnit by viewModel.measurementUnit.collectAsState()
    val myRecordsWithEx by viewModel.userRecordsWithExercise.collectAsState()
    val prHistoryWithEx by viewModel.userPrHistoryWithExercise.collectAsState()
    val growthPreset by viewModel.growthPreset.collectAsState()
    val muscleGrowthReport by viewModel.muscleGrowthReport.collectAsState()
    val muscleTierReport by viewModel.muscleTierReport.collectAsState()
    val measurementPreset by viewModel.measurementPreset.collectAsState()
    val measurementReport by viewModel.measurementReport.collectAsState()
    val bodyMeasurements by viewModel.bodyMeasurements.collectAsState()
    val isManualRefreshing by viewModel.isManualRefreshing.collectAsState()

    var inspectedExercise by remember { mutableStateOf<ExerciseSummary?>(null) }
    var editingHistoryEntry by remember { mutableStateOf<PrEntryHistoryWithExercise?>(null) }
    var selectedMuscleFilter by remember { mutableStateOf("All") }

    LaunchedEffect(initialBodyMapMode) {
        if (initialBodyMapMode != null) {
            if (initialBodyMapMode == 2) {
                bodyMapSubTab = 0
                openTierView = true
            } else {
                bodyMapSubTab = initialBodyMapMode.coerceIn(0, 1)
                openTierView = false
            }
            pagerState.animateScrollToPage(1)
            onConsumeBodyMapMode()
        }
    }

    val groupedRecords = remember(myRecordsWithEx) {
        val buckets = myRecordsWithEx.groupBy { resolvePrMuscleGroup(it.target, it.bodyPart) }
        MUSCLE_GROUP_ORDER.mapNotNull { group ->
            val items = buckets[group].orEmpty()
            if (items.isEmpty()) null else group to items
        }
    }

    val visibleGroups = remember(groupedRecords, selectedMuscleFilter) {
        if (selectedMuscleFilter == "All") groupedRecords
        else groupedRecords.filter { it.first == selectedMuscleFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                SectionLabel("${myRecordsWithEx.size} lifts tracked")
                Spacer(Modifier.height(4.dp))
                Text("Personal Records", style = MaterialTheme.typography.headlineLarge)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GhostPillButton(
                    label = "Log PR",
                    icon = Icons.Default.Add,
                    highlight = true,
                    compact = true,
                    onClick = { onOpenLogPr(null) }
                )
            }
        }

        GymManeSegmented(
            options = listOf("My PRs", "Body Map", "History"),
            selectedIndex = pagerState.currentPage,
            onSelect = { target -> scope.launch { pagerState.animateScrollToPage(target) } }
        )

        Spacer(Modifier.height(16.dp))

        @Composable
        fun RenderPrTab(tab: Int) {
            when (tab) {
                0 -> {
                if (myRecordsWithEx.isEmpty()) {
                    EmptyPrCard(onClick = { onOpenLogPr(null) })
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                    if (groupedRecords.size > 1) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val tick = rememberHapticTick()
                            val chips = listOf("All") + groupedRecords.map { it.first }
                            chips.forEach { groupName ->
                                val active = selectedMuscleFilter == groupName
                                val shape = RoundedCornerShape(100.dp)
                                Surface(
                                    color = if (active) GymManeColors.AccentSoft else GymManeColors.BgRaised,
                                    shape = shape,
                                    modifier = Modifier
                                        .squashStretchTap()
                                        .border(
                                            1.dp,
                                            if (active) GymManeColors.Accent.copy(alpha = 0.6f) else GymManeColors.Border,
                                            shape
                                        )
                                        .clickable {
                                            tick(HapticFeedbackType.TextHandleMove)
                                            selectedMuscleFilter = groupName
                                        }
                                ) {
                                    Text(
                                        text = groupName,
                                        color = if (active) GymManeColors.Accent else GymManeColors.TextSecondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 116.dp)
                    ) {
                        items(visibleGroups, key = { it.first }) { (groupName, groupRecords) ->
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.animateItem().animateEntrance()
                            ) {
                                SectionLabel("$groupName · ${groupRecords.size}")
                                OptionGroup {
                                    groupRecords.forEachIndexed { idx, rec ->
                                        if (idx > 0) GymDivider(16)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { inspectedExercise = rec.toExerciseSummary() }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ExerciseArtGraphic(
                                                exerciseId = rec.exerciseId,
                                                target = rec.target,
                                                bodyPart = rec.bodyPart,
                                                size = 44.dp,
                                                cornerRadius = 11.dp
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = rec.exerciseName,
                                                    color = GymManeColors.Text,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (rec.maxWeightKg > 0.0) {
                                                        "Max: ${PrEngine.formatWeight(rec.maxWeightKg, unit)} × ${rec.maxWeightReps} · ${formatShortDate(rec.updatedAt)}"
                                                    } else {
                                                        "Bodyweight × ${rec.maxReps} reps · ${formatShortDate(rec.updatedAt)}"
                                                    },
                                                    color = GymManeColors.TextSecondary,
                                                    fontSize = 12.5.sp
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = if (rec.best1rmKg > 0.0) {
                                                        PrEngine.formatWeight(rec.best1rmKg, unit)
                                                    } else {
                                                        "${rec.maxReps} reps"
                                                    },
                                                    color = GymManeColors.Accent,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    style = TextStyle(fontFeatureSettings = "tnum")
                                                )
                                                Text(
                                                    text = if (rec.best1rmKg > 0.0) "Est. 1RM" else "Max Reps",
                                                    color = GymManeColors.TextTertiary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = GymManeColors.TextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 116.dp)
                ) {
                    item {
                        GymManeSegmented(
                            options = listOf("Strength Growth", "Body Measurements"),
                            selectedIndex = bodyMapSubTab,
                            onSelect = { bodyMapSubTab = it }
                        )
                    }
                    item {
                        if (bodyMapSubTab == 0) {
                            MuscleGrowthSection(
                                report = muscleGrowthReport,
                                selectedPreset = growthPreset,
                                unit = unit,
                                onSelectPreset = viewModel::selectGrowthPreset,
                                onSetCustomRange = viewModel::setCustomGrowthRange,
                                onLogPrClick = { onOpenLogPr(null) },
                                tierReport = muscleTierReport,
                                initialShowTierView = openTierView
                            )
                        } else {
                            BodyMeasurementSection(
                                report = measurementReport,
                                entries = bodyMeasurements,
                                selectedPreset = measurementPreset,
                                unit = measurementUnit,
                                onSelectPreset = viewModel::selectMeasurementPreset,
                                onSetCustomRange = viewModel::setCustomMeasurementRange,
                                onLogMeasurement = onOpenLogMeasurement,
                                onDeleteMeasurement = viewModel::deleteBodyMeasurement
                            )
                        }
                    }
                }
            }

            2 -> {
                if (prHistoryWithEx.isEmpty()) {
                    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
                        EmptyPrCard(onClick = { onOpenLogPr(null) })
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 116.dp)
                    ) {
                        items(prHistoryWithEx, key = { it.id }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .animateEntrance()
                                    .background(GymManeColors.BgRaised, RoundedCornerShape(16.dp))
                                    .border(1.dp, GymManeColors.Border, RoundedCornerShape(16.dp))
                                    .clickable {
                                        inspectedExercise = ExerciseSummary(
                                            id = entry.exerciseId,
                                            name = entry.exerciseName,
                                            bodyPart = entry.bodyPart,
                                            equipment = "",
                                            target = entry.target,
                                            category = "strength",
                                            isCustom = false
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExerciseArtGraphic(
                                    exerciseId = entry.exerciseId,
                                    target = entry.target,
                                    bodyPart = entry.bodyPart,
                                    size = 42.dp,
                                    cornerRadius = 11.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.exerciseName, color = GymManeColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val sub = listOfNotNull(
                                        formatShortDate(entry.achievedAt),
                                        entry.note.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    Text(sub, color = GymManeColors.TextSecondary, fontSize = 12.5.sp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (entry.weightKg > 0.0) {
                                            "${PrEngine.formatWeight(entry.weightKg, unit)} × ${entry.reps}"
                                        } else {
                                            "${entry.reps} reps"
                                        },
                                        color = GymManeColors.Text,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    if (entry.estimated1rmKg > 0.0) {
                                        Text("1RM ${PrEngine.formatWeight(entry.estimated1rmKg, unit)}", color = GymManeColors.Accent, fontSize = 12.sp)
                                    }
                                }
                                IconButton(onClick = { editingHistoryEntry = entry }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit PR", tint = GymManeColors.TextSecondary, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { viewModel.deletePrEntry(entry.id) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = GymManeColors.TextTertiary, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        PullToRefreshBox(
            isRefreshing = isManualRefreshing,
            onRefresh = { viewModel.syncNow(showFeedback = true) },
            modifier = Modifier.weight(1f)
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
                flingBehavior = rememberEasyPagerFlingBehavior(pagerState),
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                RenderPrTab(tab)
            }
        }
    }

    inspectedExercise?.let { exercise ->
        ExercisePrProgressionSheet(
            exercise = exercise,
            viewModel = viewModel,
            unit = unit,
            onLogNew = { ex ->
                inspectedExercise = null
                onOpenLogPr(ex)
            },
            onDismiss = { inspectedExercise = null }
        )
    }

    editingHistoryEntry?.let { entry ->
        EditPrEntryDialog(
            exerciseName = entry.exerciseName,
            initialWeightKg = entry.weightKg,
            initialReps = entry.reps,
            initialNote = entry.note,
            initialAchievedAt = entry.achievedAt,
            unit = unit,
            onSave = { wKg, reps, note, achievedAt ->
                viewModel.updatePrEntry(entry.id, wKg, reps, note, achievedAt)
            },
            onDismiss = { editingHistoryEntry = null }
        )
    }
}

private fun PersonalRecordWithExercise.toExerciseSummary() = ExerciseSummary(
    id = exerciseId,
    name = exerciseName,
    bodyPart = bodyPart,
    equipment = equipment,
    target = target,
    category = "strength",
    isCustom = false
)

@Composable
private fun EmptyPrCard(
    subtitle: String = "Tap Log PR to enter your personal records manually.",
    onClick: () -> Unit
) {
    SoftCard(onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GymManeColors.Accent, modifier = Modifier.size(34.dp))
            Text("Nothing logged yet", color = GymManeColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = GymManeColors.TextSecondary, fontSize = 13.5.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePrProgressionSheet(
    exercise: ExerciseSummary,
    viewModel: MainViewModel,
    unit: WeightUnit,
    onLogNew: (ExerciseSummary?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val entries by viewModel.observeExerciseEntries(exercise.id).collectAsState(initial = emptyList())
    val exerciseMeta by viewModel.observeExercise(exercise.id).collectAsState(initial = null)
    var editingEntry by remember { mutableStateOf<com.jimmyjim.ironsync.data.local.entity.PrEntryEntity?>(null) }
    val target = exercise.target.ifBlank { exerciseMeta?.target.orEmpty() }
    val bodyPart = exercise.bodyPart.ifBlank { exerciseMeta?.bodyPart.orEmpty() }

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
                .fillMaxHeight(0.84f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExerciseArtGraphic(
                    exerciseId = exercise.id,
                    target = target,
                    bodyPart = bodyPart,
                    size = 48.dp,
                    cornerRadius = 12.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    val muscleLabel = resolvePrMuscleGroup(target, bodyPart)
                    SectionLabel(muscleLabel)
                    Text(exercise.name, style = MaterialTheme.typography.titleLarge)
                }
            }

            val hasWeightEntries = entries.any { it.estimated1rmKg > 0.0 }
            SoftCard(containerColor = GymManeColors.BgRaised2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel(if (entries.isEmpty() || hasWeightEntries) "1RM Progression" else "Rep Progression")
                    if (entries.isNotEmpty()) {
                        Text(
                            text = "Tap dot for PR & date",
                            color = GymManeColors.TextTertiary,
                            fontSize = 11.5.sp
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                GymManeLineChart(
                    values = if (hasWeightEntries) {
                        entries.map { PrEngine.kgToDisplay(it.estimated1rmKg, unit) }
                    } else {
                        entries.map { it.reps.toDouble() }
                    },
                    lineColor = GymManeColors.Accent,
                    pointLabels = entries.map { e ->
                        val label = if (e.weightKg > 0.0) {
                            "${PrEngine.formatWeight(e.weightKg, unit)} × ${e.reps}"
                        } else {
                            "${e.reps} reps"
                        }
                        label to formatShortDate(e.achievedAt)
                    }
                )
            }

            if (entries.isNotEmpty()) {
                SectionLabel("Logged entries (${entries.size})")
                OptionGroup(containerColor = GymManeColors.BgRaised2) {
                    entries.reversed().forEachIndexed { idx, e ->
                        if (idx > 0) GymDivider(14)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (e.weightKg > 0.0) {
                                        "${PrEngine.formatWeight(e.weightKg, unit)} × ${e.reps}"
                                    } else {
                                        "Bodyweight × ${e.reps} reps"
                                    },
                                    color = GymManeColors.Text,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                val sub = listOfNotNull(
                                    formatShortDate(e.achievedAt),
                                    e.note.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                Text(sub, color = GymManeColors.TextSecondary, fontSize = 12.5.sp)
                            }
                            if (e.estimated1rmKg > 0.0) {
                                Text(
                                    text = "1RM ${PrEngine.formatWeight(e.estimated1rmKg, unit)}",
                                    color = GymManeColors.Accent,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            } else {
                                Text(
                                    text = "${e.reps} reps",
                                    color = GymManeColors.Accent,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                            IconButton(onClick = { editingEntry = e }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit PR", tint = GymManeColors.TextSecondary, modifier = Modifier.size(15.dp))
                            }
                            IconButton(onClick = { viewModel.deletePrEntry(e.id) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = GymManeColors.TextTertiary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            } else {
                SoftCard(containerColor = GymManeColors.BgRaised2) {
                    Text(
                        text = "No PRs logged for ${exercise.name} yet. Log your first lift to track progression on the graph.",
                        color = GymManeColors.TextSecondary,
                        fontSize = 13.5.sp
                    )
                }
            }

            CopperPrimaryButton(
                label = if (entries.isEmpty()) "Log First PR" else "Log New PR",
                icon = Icons.Default.Add,
                onClick = { onLogNew(exercise) }
            )

            SectionLabel("Exercise Details")
            ExerciseDetailsBlock(
                summary = exercise,
                fullExercise = exerciseMeta,
                showArt = true
            )
            Spacer(Modifier.height(18.dp))
        }
    }

    editingEntry?.let { entry ->
        EditPrEntryDialog(
            exerciseName = exercise.name,
            initialWeightKg = entry.weightKg,
            initialReps = entry.reps,
            initialNote = entry.note,
            initialAchievedAt = entry.achievedAt,
            unit = unit,
            onSave = { wKg, reps, note, achievedAt ->
                viewModel.updatePrEntry(entry.id, wKg, reps, note, achievedAt)
            },
            onDismiss = { editingEntry = null }
        )
    }
}
