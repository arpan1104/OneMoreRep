package com.jimmyjim.ironsync.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import com.jimmyjim.ironsync.data.local.entity.ExerciseEntity
import com.jimmyjim.ironsync.domain.PrEngine
import com.jimmyjim.ironsync.domain.SplitDay
import com.jimmyjim.ironsync.domain.SplitMuscleGroup
import com.jimmyjim.ironsync.domain.WeightUnit
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import com.jimmyjim.ironsync.ui.components.AvatarBadge
import com.jimmyjim.ironsync.ui.components.CopperPrimaryButton
import com.jimmyjim.ironsync.ui.components.ExerciseArtGraphic
import com.jimmyjim.ironsync.ui.components.ExerciseDetailsBlock
import com.jimmyjim.ironsync.ui.components.ExerciseSearchFilters
import com.jimmyjim.ironsync.ui.components.GhostPillButton
import com.jimmyjim.ironsync.ui.components.GymDivider
import com.jimmyjim.ironsync.ui.components.GymManeLineChart
import com.jimmyjim.ironsync.ui.components.GymManeSegmented
import com.jimmyjim.ironsync.ui.components.OptionGroup
import com.jimmyjim.ironsync.ui.components.SectionLabel
import com.jimmyjim.ironsync.ui.components.SoftCard
import com.jimmyjim.ironsync.ui.components.animateEntrance
import com.jimmyjim.ironsync.ui.components.rememberEasyPagerFlingBehavior
import com.jimmyjim.ironsync.ui.components.slidePageTransition
import com.jimmyjim.ironsync.ui.components.squashStretchTap
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import com.jimmyjim.ironsync.ui.theme.LocalPerformanceMode
import com.jimmyjim.ironsync.ui.viewmodel.MainViewModel

@Composable
fun ExercisesScreen(
    viewModel: MainViewModel,
    listState: LazyListState = rememberLazyListState(),
    showCreateDialog: Boolean,
    onSetShowCreateDialog: (Boolean) -> Unit,
    onLogPrForExercise: (ExerciseSummary) -> Unit
) {
    val exercises by viewModel.exercises.collectAsState()
    val totalCount by viewModel.exerciseCount.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val bodyPart by viewModel.bodyPartFilter.collectAsState()
    val equipment by viewModel.equipmentFilter.collectAsState()
    val unit by viewModel.unit.collectAsState()
    val workoutSplit by viewModel.workoutSplit.collectAsState()

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    var selectedSummary by remember { mutableStateOf<ExerciseSummary?>(null) }

    LaunchedEffect(Unit) {
        listState.scrollToItem(0)
    }

    var lastFilterKey by remember { mutableStateOf(Triple(query, bodyPart, equipment)) }
    LaunchedEffect(query, bodyPart, equipment) {
        val currentKey = Triple(query, bodyPart, equipment)
        if (currentKey != lastFilterKey) {
            lastFilterKey = currentKey
            listState.scrollToItem(0)
        }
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
                .padding(top = 14.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                SectionLabel(if (totalCount > 0) "$totalCount offline exercises" else "Loading...")
                Spacer(Modifier.height(4.dp))
                Text("Exercises", style = MaterialTheme.typography.headlineLarge)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pagerState.currentPage == 0) {
                    GhostPillButton(
                        label = "Custom",
                        icon = Icons.Default.Add,
                        highlight = true,
                        compact = true,
                        onClick = { onSetShowCreateDialog(true) }
                    )
                }
            }
        }

        GymManeSegmented(
            options = listOf("Exercises", "Workout Split"),
            selectedIndex = pagerState.currentPage,
            onSelect = { target -> scope.launch { pagerState.animateScrollToPage(target) } }
        )

        Spacer(Modifier.height(14.dp))

        val perfMode = LocalPerformanceMode.current

        @Composable
        fun RenderExercisesTab(tab: Int) {
            if (tab == 0) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ExerciseSearchFilters(
                        query = query,
                        onQueryChange = viewModel::setSearchQuery,
                        bodyPartFilter = bodyPart,
                        onBodyPartToggle = viewModel::setBodyPartFilter,
                        equipmentFilter = equipment,
                        onEquipmentToggle = viewModel::setEquipmentFilter
                    )

                    Spacer(Modifier.height(12.dp))

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 116.dp)
                    ) {
            items(exercises, key = { it.id }, contentType = { "exercise" }) { ex ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .animateEntrance(slideYDp = 8f)
                        .background(GymManeColors.BgRaised, RoundedCornerShape(16.dp))
                        .border(1.dp, GymManeColors.Border, RoundedCornerShape(16.dp))
                        .clickable { selectedSummary = ex }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExerciseArtGraphic(
                        exerciseId = ex.id,
                        target = ex.target,
                        bodyPart = ex.bodyPart,
                        size = 48.dp,
                        cornerRadius = 11.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ex.name,
                                color = GymManeColors.Text,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (ex.isCustom) {
                                Surface(color = GymManeColors.AccentSoft, shape = RoundedCornerShape(100.dp)) {
                                    Text(
                                        text = "CUSTOM",
                                        color = GymManeColors.Accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        val meta = listOfNotNull(
                            ex.target.takeIf { it.isNotBlank() },
                            ex.equipment.takeIf { it.isNotBlank() },
                            ex.category.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(meta, color = GymManeColors.TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = GymManeColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
                }
            } else {
                WorkoutSplitEditorList(
                    split = workoutSplit,
                    onUpdateDay = viewModel::setDaySplit,
                    onApplyPreset = { presetMap ->
                        SplitDay.TRAINABLE_DAYS.forEach { d ->
                            viewModel.setDaySplit(d, presetMap[d].orEmpty())
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            verticalAlignment = Alignment.Top,
            flingBehavior = rememberEasyPagerFlingBehavior(pagerState),
            modifier = Modifier.weight(1f)
        ) { tab ->
            RenderExercisesTab(tab)
        }
    }

    selectedSummary?.let { summary ->
        val fullExercise by viewModel.observeExercise(summary.id).collectAsState(initial = null)
        ExerciseDetailSheet(
            summary = summary,
            fullExercise = fullExercise,
            viewModel = viewModel,
            unit = unit,
            onLogPr = {
                selectedSummary = null
                onLogPrForExercise(summary)
            },
            onDismiss = { selectedSummary = null }
        )
    }

    if (showCreateDialog) {
        CreateCustomExerciseDialog(
            onCreate = { name, bodyPartIn, targetIn, eq, instr ->
                viewModel.createCustomExercise(name, bodyPartIn, targetIn, eq, "strength", instr)
                onSetShowCreateDialog(false)
            },
            onDismiss = { onSetShowCreateDialog(false) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutSplitEditorList(
    split: Map<SplitDay, List<SplitMuscleGroup>>,
    onUpdateDay: (SplitDay, List<SplitMuscleGroup>) -> Unit,
    onApplyPreset: (Map<SplitDay, List<SplitMuscleGroup>>) -> Unit,
    modifier: Modifier = Modifier
) {
    val todayDay = remember { WorkoutSplitCodec.todayMuscleGroups(split).first }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 116.dp)
    ) {
        item {
            SoftCard(padding = 16.dp) {
                SectionLabel("Weekly Muscle Split")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Pick the muscle groups trained each day (Mon–Sat). Daily PR check-in prompts trigger automatically except on Sunday.",
                    color = GymManeColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SplitPresetChip("Push / Pull / Legs") {
                        onApplyPreset(
                            mapOf(
                                SplitDay.MONDAY to listOf(SplitMuscleGroup.CHEST, SplitMuscleGroup.SHOULDERS, SplitMuscleGroup.TRICEPS),
                                SplitDay.TUESDAY to listOf(SplitMuscleGroup.BACK, SplitMuscleGroup.BICEPS),
                                SplitDay.WEDNESDAY to listOf(SplitMuscleGroup.LEGS, SplitMuscleGroup.CORE),
                                SplitDay.THURSDAY to listOf(SplitMuscleGroup.CHEST, SplitMuscleGroup.SHOULDERS, SplitMuscleGroup.TRICEPS),
                                SplitDay.FRIDAY to listOf(SplitMuscleGroup.BACK, SplitMuscleGroup.BICEPS),
                                SplitDay.SATURDAY to listOf(SplitMuscleGroup.LEGS, SplitMuscleGroup.GLUTES)
                            )
                        )
                    }
                    SplitPresetChip("Upper / Lower") {
                        onApplyPreset(
                            mapOf(
                                SplitDay.MONDAY to listOf(SplitMuscleGroup.CHEST, SplitMuscleGroup.BACK, SplitMuscleGroup.SHOULDERS),
                                SplitDay.TUESDAY to listOf(SplitMuscleGroup.LEGS, SplitMuscleGroup.CORE),
                                SplitDay.THURSDAY to listOf(SplitMuscleGroup.CHEST, SplitMuscleGroup.BACK, SplitMuscleGroup.ARMS),
                                SplitDay.FRIDAY to listOf(SplitMuscleGroup.LEGS, SplitMuscleGroup.GLUTES)
                            )
                        )
                    }
                    SplitPresetChip("Bro Split") {
                        onApplyPreset(
                            mapOf(
                                SplitDay.MONDAY to listOf(SplitMuscleGroup.CHEST),
                                SplitDay.TUESDAY to listOf(SplitMuscleGroup.BACK),
                                SplitDay.WEDNESDAY to listOf(SplitMuscleGroup.SHOULDERS),
                                SplitDay.THURSDAY to listOf(SplitMuscleGroup.ARMS),
                                SplitDay.FRIDAY to listOf(SplitMuscleGroup.LEGS),
                                SplitDay.SATURDAY to listOf(SplitMuscleGroup.CORE)
                            )
                        )
                    }
                    SplitPresetChip("Clear") { onApplyPreset(emptyMap()) }
                }
            }
        }

        SplitDay.TRAINABLE_DAYS.forEach { day ->
            item(key = day.name) {
                val activeGroups = split[day].orEmpty()
                val isToday = day == todayDay
                SoftCard(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = day.fullLabel,
                                color = GymManeColors.Text,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (isToday) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(GymManeColors.AccentSoft)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("TODAY", color = GymManeColors.Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text(
                            text = if (activeGroups.isEmpty()) "Rest day" else WorkoutSplitCodec.formatMuscleGroupsHeadline(activeGroups),
                            color = if (activeGroups.isEmpty()) GymManeColors.TextTertiary else GymManeColors.Sage,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SplitMuscleGroup.entries.forEach { group ->
                            val selected = group in activeGroups
                            Box(
                                modifier = Modifier
                                    .squashStretchTap()
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (selected) GymManeColors.AccentSoft else GymManeColors.BgRaised2)
                                    .border(
                                        1.dp,
                                        if (selected) GymManeColors.Accent else GymManeColors.Border,
                                        RoundedCornerShape(100.dp)
                                    )
                                    .clickable {
                                        val updated = if (selected) activeGroups - group else activeGroups + group
                                        onUpdateDay(day, updated)
                                    }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = group.label,
                                    color = if (selected) GymManeColors.Accent else GymManeColors.TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SoftCard(padding = 14.dp, containerColor = GymManeColors.Bg) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sunday", color = GymManeColors.TextSecondary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Rest Day · No daily pop-up", color = GymManeColors.TextTertiary, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SplitPresetChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(GymManeColors.BgRaised2)
            .border(1.dp, GymManeColors.Border, RoundedCornerShape(100.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, color = GymManeColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailSheet(
    summary: ExerciseSummary,
    fullExercise: ExerciseEntity?,
    viewModel: MainViewModel,
    unit: WeightUnit,
    actionLabel: String = "Log PR for This Lift",
    actionIcon: ImageVector = Icons.Default.EmojiEvents,
    onLogPr: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val myRecord by viewModel.observeExerciseRecord(summary.id).collectAsState(initial = null)
    val myEntries by viewModel.observeExerciseEntries(summary.id).collectAsState(initial = emptyList())
    val leaderboard by viewModel.observeExerciseLeaderboard(summary.id).collectAsState(initial = emptyList())
    val exercise = fullExercise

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
                .fillMaxHeight(0.88f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = summary.name,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                GhostPillButton(
                    label = if (actionLabel.length <= 8) actionLabel else "Log PR",
                    icon = actionIcon,
                    highlight = true,
                    compact = true,
                    onClick = onLogPr
                )
            }

            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ExerciseArtGraphic(
                    exerciseId = summary.id,
                    target = summary.target,
                    bodyPart = summary.bodyPart,
                    size = null,
                    cornerRadius = 18.dp,
                    animated = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                )

                SoftCard(containerColor = GymManeColors.BgRaised2) {
                    SectionLabel("Your Personal Record", color = GymManeColors.Accent)
                    Spacer(Modifier.height(8.dp))
                    if (myRecord == null) {
                        Text("No PR logged for this exercise yet.", color = GymManeColors.TextSecondary, fontSize = 14.sp)
                    } else {
                        val rec = myRecord!!
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MetricCol("Max Weight", "${PrEngine.formatWeight(rec.maxWeightKg, unit)} × ${rec.maxWeightReps}")
                            MetricCol("Est. 1RM", PrEngine.formatWeight(rec.best1rmKg, unit))
                            MetricCol("Max Reps", "${rec.maxReps}")
                        }
                        if (myEntries.size >= 2) {
                            Spacer(Modifier.height(10.dp))
                            GymManeLineChart(values = myEntries.map { PrEngine.kgToDisplay(it.estimated1rmKg, unit) })
                        }
                    }
                }

                ExerciseDetailsBlock(
                    summary = summary,
                    fullExercise = exercise,
                    showArt = false
                )

                if (leaderboard.isNotEmpty()) {
                    SectionLabel("Crew Leaderboard")
                    OptionGroup(containerColor = GymManeColors.BgRaised2) {
                        leaderboard.take(10).forEachIndexed { idx, row ->
                            if (idx > 0) GymDivider(14)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#${idx + 1}", color = if (idx == 0) GymManeColors.Accent else GymManeColors.TextSecondary, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                                AvatarBadge(row.displayName ?: "Lifter", row.avatarColor ?: 0xFFD9A184L, sizeDp = 28)
                                Spacer(Modifier.width(8.dp))
                                Text(row.displayName ?: "Lifter", color = GymManeColors.Text, fontSize = 14.5.sp, modifier = Modifier.weight(1f))
                                Text(
                                    text = "${PrEngine.formatWeight(row.best1rmKg, unit)} (${PrEngine.formatWeight(row.maxWeightKg, unit)}×${row.maxWeightReps})",
                                    color = GymManeColors.Accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GymManeColors.BgRaised)
                    .border(1.dp, GymManeColors.Border.copy(alpha = 0.45f))
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                CopperPrimaryButton(
                    label = actionLabel,
                    icon = actionIcon,
                    onClick = onLogPr
                )
            }
        }
    }
}

@Composable
private fun MetricCol(label: String, value: String) {
    Column {
        Text(label, color = GymManeColors.TextSecondary, fontSize = 12.sp)
        Text(value, color = GymManeColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
private fun CreateCustomExerciseDialog(
    onCreate: (String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var bodyPart by remember { mutableStateOf("chest") }
    var target by remember { mutableStateOf("pectorals") }
    var equipment by remember { mutableStateOf("barbell") }
    var instructions by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymManeColors.BgRaised,
        title = { Text("New Custom Exercise", color = GymManeColors.Text, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exercise Name") }, singleLine = true)
                OutlinedTextField(value = bodyPart, onValueChange = { bodyPart = it }, label = { Text("Body Part (e.g. chest, back)") }, singleLine = true)
                OutlinedTextField(value = target, onValueChange = { target = it }, label = { Text("Target Muscle (e.g. pectorals)") }, singleLine = true)
                OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Equipment (e.g. barbell)") }, singleLine = true)
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Notes / Form Cues") }, maxLines = 3)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onCreate(name, bodyPart, target, equipment, instructions) }
            ) {
                Text("Create", color = GymManeColors.Accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = GymManeColors.TextSecondary) }
        }
    )
}
