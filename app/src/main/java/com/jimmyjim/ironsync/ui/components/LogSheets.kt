package com.jimmyjim.ironsync.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import com.jimmyjim.ironsync.domain.BodyMeasurementSite
import com.jimmyjim.ironsync.domain.MeasurementCodec
import com.jimmyjim.ironsync.domain.PrEngine
import com.jimmyjim.ironsync.domain.SplitMuscleGroup
import com.jimmyjim.ironsync.domain.WeightUnit
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import com.jimmyjim.ironsync.ui.screens.ExerciseDetailSheet
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import com.jimmyjim.ironsync.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogSheet(
    viewModel: MainViewModel,
    initialMode: Int, // 0 = Manual PR, 1 = Body Weight, 2 = Body Measurement
    initialExercise: ExerciseSummary?,
    initialSplitMuscles: List<SplitMuscleGroup> = emptyList(),
    initialMeasurementSite: BodyMeasurementSite? = null,
    onRequestCustomExercise: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember(initialMode) { mutableIntStateOf(initialMode.coerceIn(0, 2)) }

    val unit by viewModel.unit.collectAsState()
    val measurementUnit by viewModel.measurementUnit.collectAsState()
    val defaultAutoBw by viewModel.autoIncludeBodyweight.collectAsState()
    val defaultPrReps by viewModel.defaultPrReps.collectAsState()
    val bodyWeights by viewModel.bodyWeights.collectAsState()
    val latestBodyWeightKg = bodyWeights.firstOrNull()?.weightKg
    val exercises by viewModel.exercises.collectAsState()
    val splitExercises by viewModel.splitExercisesForToday.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val bodyPart by viewModel.bodyPartFilter.collectAsState()
    val equipment by viewModel.equipmentFilter.collectAsState()

    var useSplitPicker by remember(initialSplitMuscles) { mutableStateOf(initialSplitMuscles.isNotEmpty()) }
    var pickedExercise by remember(initialExercise) { mutableStateOf(initialExercise) }
    var showExercisePicker by remember { mutableStateOf(false) }
    var previewingExercise by remember { mutableStateOf<ExerciseSummary?>(null) }

    LaunchedEffect(splitExercises, initialSplitMuscles) {
        if (pickedExercise == null && initialSplitMuscles.isNotEmpty() && splitExercises.isNotEmpty()) {
            pickedExercise = splitExercises.first()
        }
    }

    var weightText by remember { mutableStateOf("") }
    var repsText by remember { mutableStateOf("0") }
    var prNote by remember { mutableStateOf("") }
    var prDateMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var bwText by remember { mutableStateOf("") }
    var bwNote by remember { mutableStateOf("") }
    var bwDateMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var measureSite by remember(initialMeasurementSite) {
        mutableStateOf(initialMeasurementSite ?: BodyMeasurementSite.BICEPS)
    }
    var measureText by remember { mutableStateOf("") }
    var measureNote by remember { mutableStateOf("") }
    var measureDateMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var pickingDateFor by remember { mutableStateOf<Int?>(null) }

    val tick = rememberHapticTick()
    val unitSuffix = if (unit == WeightUnit.KG) "kg" else "lb"
    val measureSuffix = measurementUnit.label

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GymManeSegmented(
                options = listOf("Log PR", "Log Weight", "Measure"),
                selectedIndex = mode,
                onSelect = { mode = it }
            )

            if (mode == 0) {
                Text(
                    text = "Enter Personal Record",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GymManeColors.Text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                if (initialSplitMuscles.isNotEmpty()) {
                    val headline = WorkoutSplitCodec.formatMuscleGroupsHeadline(initialSplitMuscles)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(100.dp))
                            .background(GymManeColors.AccentSoft)
                            .border(1.dp, GymManeColors.Accent.copy(alpha = 0.5f), RoundedCornerShape(100.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Split: $headline",
                            color = GymManeColors.Accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                OptionGroup(containerColor = GymManeColors.BgRaised2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showExercisePicker = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pickedExercise?.let { ex ->
                            ExerciseArtGraphic(
                                exerciseId = ex.id,
                                target = ex.target,
                                bodyPart = ex.bodyPart,
                                size = 40.dp,
                                cornerRadius = 9.dp
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            SectionLabel("Exercise")
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = pickedExercise?.name ?: "Tap to choose from 5,632 exercises",
                                color = if (pickedExercise != null) GymManeColors.Text else GymManeColors.Accent,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = GymManeColors.TextSecondary)
                    }
                    GymDivider(16)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickingDateFor = 0 }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Date", color = GymManeColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(formatShortDate(prDateMs), color = GymManeColors.Accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }

                val isBodyweightEx = pickedExercise?.let {
                    it.equipment.equals("body weight", ignoreCase = true) ||
                        it.equipment.equals("assisted", ignoreCase = true)
                } == true
                var includeBodyWeight by remember(pickedExercise?.id, latestBodyWeightKg, defaultAutoBw) {
                    mutableStateOf(isBodyweightEx && defaultAutoBw && latestBodyWeightKg != null)
                }

                if (isBodyweightEx) {
                    SoftCard(radius = 18.dp, padding = 14.dp, containerColor = GymManeColors.BgRaised2) {
                        if (latestBodyWeightKg != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { includeBodyWeight = !includeBodyWeight },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    SectionLabel("Bodyweight Exercise")
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Include body weight (${PrEngine.formatWeight(latestBodyWeightKg, unit)})",
                                        color = GymManeColors.Text,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (includeBodyWeight) "Enter extra added weight below (or 0 for BW only)"
                                        else "Enter total or added weight manually below",
                                        color = GymManeColors.TextSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                GymManeSwitch(
                                    checked = includeBodyWeight,
                                    onCheckedChange = { includeBodyWeight = it },
                                    checkedTrackColor = GymManeColors.Accent
                                )
                            }
                        } else {
                            SectionLabel("Bodyweight Exercise")
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Leave Weight at 0 for reps-only, enter added weight, or log Body Weight on Home to auto-include it.",
                                color = GymManeColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                val enteredWeightKg = PrEngine.displayToKg(weightText.toDoubleOrNull() ?: 0.0, unit)
                val effectiveWeightKg = if (isBodyweightEx && includeBodyWeight && latestBodyWeightKg != null) {
                    (latestBodyWeightKg + enteredWeightKg).coerceAtLeast(0.0)
                } else {
                    enteredWeightKg
                }

                pickedExercise?.let { ex ->
                    val currentRecord by viewModel.observeExerciseRecord(ex.id).collectAsState(initial = null)
                    val parsedReps = repsText.toIntOrNull() ?: 0
                    val preview1rmKg = PrEngine.estimate1RmKg(effectiveWeightKg, parsedReps)

                    SoftCard(radius = 18.dp, padding = 14.dp, containerColor = GymManeColors.BgRaised2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                SectionLabel("Current Best")
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = currentRecord?.let { rec ->
                                        if (rec.maxWeightKg > 0.0) {
                                            "${PrEngine.formatWeight(rec.maxWeightKg, unit)} × ${rec.maxWeightReps} (1RM ${PrEngine.formatWeight(rec.best1rmKg, unit)})"
                                        } else {
                                            "Bodyweight × ${rec.maxReps} reps"
                                        }
                                    } ?: "No PR logged yet",
                                    color = GymManeColors.Text,
                                    fontSize = 13.5.sp
                                )
                            }
                            if (preview1rmKg > 0.0) {
                                val beats = preview1rmKg > (currentRecord?.best1rmKg ?: 0.0)
                                Column(horizontalAlignment = Alignment.End) {
                                    SectionLabel(
                                        text = if (beats) "New 1RM PR" else "Est. 1RM",
                                        color = if (beats) GymManeColors.Accent else GymManeColors.TextTertiary
                                    )
                                    Text(
                                        text = PrEngine.formatWeight(preview1rmKg, unit),
                                        color = if (beats) GymManeColors.Accent else GymManeColors.Text,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (isBodyweightEx && includeBodyWeight && latestBodyWeightKg != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Total load logged: ${PrEngine.formatWeight(effectiveWeightKg, unit)} (${PrEngine.formatWeight(latestBodyWeightKg, unit)} BW + ${PrEngine.formatWeight(enteredWeightKg, unit)})",
                                color = GymManeColors.Accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { raw ->
                            val clean = raw.filter { it.isDigit() || it == '.' }
                            if (clean.count { it == '.' } <= 1) weightText = clean
                        },
                        label = {
                            Text(
                                if (isBodyweightEx && includeBodyWeight && latestBodyWeightKg != null) "Added ($unitSuffix)"
                                else "Weight ($unitSuffix)"
                            )
                        },
                        placeholder = { Text("0") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(0.95f)
                    )
                    val currentReps = repsText.toIntOrNull() ?: 0
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(4)
                            repsText = if (digits.length > 1 && digits.startsWith("0")) {
                                digits.trimStart('0').ifEmpty { "0" }
                            } else {
                                digits
                            }
                        },
                        label = { Text("Reps") },
                        placeholder = { Text("0") },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold
                        ),
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (currentReps > 0) GymManeColors.BgRaised2 else GymManeColors.BgRaised2.copy(alpha = 0.5f))
                                    .clickable(enabled = currentReps > 0) {
                                        tick(HapticFeedbackType.TextHandleMove)
                                        repsText = (currentReps - 1).coerceAtLeast(0).toString()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease reps",
                                    tint = if (currentReps > 0) GymManeColors.Text else GymManeColors.TextTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        trailingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(GymManeColors.AccentSoft)
                                    .clickable {
                                        tick(HapticFeedbackType.TextHandleMove)
                                        repsText = (currentReps + 1).toString()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase reps",
                                    tint = GymManeColors.Accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.05f)
                    )
                }

                OutlinedTextField(
                    value = prNote,
                    onValueChange = { prNote = it },
                    label = { Text("Note (optional, e.g. paused, beltless)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val validPr = pickedExercise != null && (repsText.toIntOrNull() ?: 0) > 0

                CopperPrimaryButton(
                    label = "Save PR",
                    icon = Icons.Default.EmojiEvents,
                    enabled = validPr,
                    onClick = {
                        val ex = pickedExercise ?: return@CopperPrimaryButton
                        val reps = (repsText.toIntOrNull() ?: 1).coerceAtLeast(1)
                        viewModel.logManualPr(ex.id, ex.name, effectiveWeightKg, reps, prNote, prDateMs)
                        onDismiss()
                    }
                )
            } else if (mode == 1) {
                Text(
                    text = "Log Body Weight",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GymManeColors.Text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                OptionGroup(containerColor = GymManeColors.BgRaised2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickingDateFor = 1 }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Date", color = GymManeColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(formatShortDate(bwDateMs), color = GymManeColors.Info, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = bwText,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() || it == '.' }
                        if (clean.count { it == '.' } <= 1) bwText = clean
                    },
                    label = { Text("Weight ($unitSuffix)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bwNote,
                    onValueChange = { bwNote = it },
                    label = { Text("Note (optional, e.g. morning fasted)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val parsedBw = bwText.toDoubleOrNull() ?: 0.0
                CopperPrimaryButton(
                    label = "Save Weight",
                    enabled = parsedBw > 0.0,
                    onClick = {
                        val kg = PrEngine.displayToKg(parsedBw, unit)
                        viewModel.logBodyWeight(kg, bwNote, bwDateMs)
                        onDismiss()
                    }
                )
            } else {
                Text(
                    text = "Log Body Measurement",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GymManeColors.Text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BodyMeasurementSite.entries.forEach { site ->
                        val active = site == measureSite
                        val shape = RoundedCornerShape(100.dp)
                        Text(
                            text = site.shortLabel,
                            color = if (active) GymManeColors.Accent else GymManeColors.TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(shape)
                                .background(if (active) GymManeColors.AccentSoft else GymManeColors.BgRaised2)
                                .border(
                                    1.dp,
                                    if (active) GymManeColors.Accent.copy(alpha = 0.65f) else GymManeColors.Border,
                                    shape
                                )
                                .clickable { measureSite = site }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }

                OptionGroup(containerColor = GymManeColors.BgRaised2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickingDateFor = 2 }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Date", color = GymManeColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(formatShortDate(measureDateMs), color = GymManeColors.Info, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = measureText,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() || it == '.' }
                        if (clean.count { it == '.' } <= 1) measureText = clean
                    },
                    label = { Text("${measureSite.label} ($measureSuffix)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = measureNote,
                    onValueChange = { measureNote = it },
                    label = { Text("Note (optional, e.g. flexed, morning)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val parsedMeasure = measureText.toDoubleOrNull() ?: 0.0
                CopperPrimaryButton(
                    label = "Save Measurement",
                    enabled = parsedMeasure > 0.0,
                    onClick = {
                        val cm = MeasurementCodec.displayToCm(parsedMeasure, measurementUnit)
                        viewModel.logBodyMeasurement(measureSite, cm, measureNote, measureDateMs)
                        onDismiss()
                    }
                )
            }

            Spacer(Modifier.height(18.dp))
        }
    }

    if (showExercisePicker) {
        val useSplitList = useSplitPicker &&
            initialSplitMuscles.isNotEmpty() &&
            query.isBlank() &&
            bodyPart.isBlank() &&
            equipment.isBlank()
        val pickerTitle = if (useSplitList) {
            "Today: ${WorkoutSplitCodec.formatMuscleGroupsHeadline(initialSplitMuscles)}"
        } else {
            "Choose Exercise"
        }
        ExercisePickerBottomSheet(
            title = pickerTitle,
            exercises = if (useSplitList) splitExercises else exercises,
            query = query,
            onQueryChange = {
                useSplitPicker = false
                viewModel.setSearchQuery(it)
            },
            bodyPartFilter = bodyPart,
            onBodyPartToggle = {
                useSplitPicker = false
                viewModel.setBodyPartFilter(it)
            },
            equipmentFilter = equipment,
            onEquipmentToggle = {
                useSplitPicker = false
                viewModel.setEquipmentFilter(it)
            },
            onSelect = { ex ->
                previewingExercise = ex
            },
            onCreateCustomClick = {
                showExercisePicker = false
                onRequestCustomExercise()
            },
            onDismiss = { showExercisePicker = false }
        )
    }

    previewingExercise?.let { previewEx ->
        val fullExercise by viewModel.observeExercise(previewEx.id).collectAsState(initial = null)
        ExerciseDetailSheet(
            summary = previewEx,
            fullExercise = fullExercise,
            viewModel = viewModel,
            unit = unit,
            actionLabel = "Add",
            actionIcon = Icons.Default.Add,
            onLogPr = {
                pickedExercise = previewEx
                previewingExercise = null
                showExercisePicker = false
            },
            onDismiss = { previewingExercise = null }
        )
    }

    pickingDateFor?.let { target ->
        val initial = when (target) {
            0 -> prDateMs
            1 -> bwDateMs
            else -> measureDateMs
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { pickingDateFor = null },
            confirmButton = {
                TextButton(onClick = {
                    val chosen = pickerState.selectedDateMillis ?: initial
                    when (target) {
                        0 -> prDateMs = chosen
                        1 -> bwDateMs = chosen
                        else -> measureDateMs = chosen
                    }
                    pickingDateFor = null
                }) { Text("OK", color = GymManeColors.Accent) }
            },
            dismissButton = {
                TextButton(onClick = { pickingDateFor = null }) { Text("Cancel", color = GymManeColors.TextSecondary) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun GoalWeightDialog(
    currentGoalKg: Double?,
    unit: WeightUnit,
    onSave: (Double?) -> Unit,
    onDismiss: () -> Unit
) {
    val suffix = if (unit == WeightUnit.KG) "kg" else "lb"
    var text by remember(currentGoalKg, unit) {
        mutableStateOf(
            currentGoalKg?.let { PrEngine.formatNumber(PrEngine.kgToDisplay(it, unit)) } ?: ""
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymManeColors.BgRaised,
        title = { Text("Goal Weight", color = GymManeColors.Text, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { raw ->
                    val clean = raw.filter { it.isDigit() || it == '.' }
                    if (clean.count { it == '.' } <= 1) text = clean
                },
                label = { Text("Target ($suffix)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val v = text.toDoubleOrNull()
                onSave(if (v == null || v <= 0.0) null else PrEngine.displayToKg(v, unit))
                onDismiss()
            }) {
                Text("Save", color = GymManeColors.Accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = GymManeColors.TextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPrEntryDialog(
    exerciseName: String,
    initialWeightKg: Double,
    initialReps: Int,
    initialNote: String,
    initialAchievedAt: Long,
    unit: WeightUnit,
    onSave: (weightKg: Double, reps: Int, note: String, achievedAt: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val tick = rememberHapticTick()
    val suffix = if (unit == WeightUnit.KG) "kg" else "lb"
    var weightText by remember(initialWeightKg, unit) {
        mutableStateOf(
            if (initialWeightKg > 0.0) PrEngine.formatNumber(PrEngine.kgToDisplay(initialWeightKg, unit)) else ""
        )
    }
    var repsText by remember(initialReps) { mutableStateOf(initialReps.toString()) }
    var noteText by remember(initialNote) { mutableStateOf(initialNote) }
    var achievedAt by remember(initialAchievedAt) { mutableLongStateOf(initialAchievedAt) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedReps = repsText.toIntOrNull() ?: 0
    val parsedWeightKg = (weightText.toDoubleOrNull() ?: 0.0).let {
        if (it > 0.0) PrEngine.displayToKg(it, unit) else 0.0
    }
    val canSave = parsedReps > 0 && (parsedWeightKg > 0.0 || initialWeightKg <= 0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymManeColors.BgRaised,
        title = {
            Column {
                SectionLabel("Edit PR Entry")
                Spacer(Modifier.height(2.dp))
                Text(exerciseName, color = GymManeColors.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() || it == '.' }
                        if (clean.count { it == '.' } <= 1) weightText = clean
                    },
                    label = { Text(if (initialWeightKg <= 0.0) "Added weight ($suffix, optional)" else "Weight ($suffix)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Reps", color = GymManeColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(GymManeColors.BgRaised2)
                                .border(1.dp, GymManeColors.Border, RoundedCornerShape(10.dp))
                                .clickable {
                                    tick(HapticFeedbackType.TextHandleMove)
                                    val cur = (repsText.toIntOrNull() ?: 1) - 1
                                    repsText = cur.coerceAtLeast(1).toString()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease reps", tint = GymManeColors.Text, modifier = Modifier.size(18.dp))
                        }

                        OutlinedTextField(
                            value = repsText,
                            onValueChange = { raw -> repsText = raw.filter { it.isDigit() }.take(3) },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(GymManeColors.BgRaised2)
                                .border(1.dp, GymManeColors.Border, RoundedCornerShape(10.dp))
                                .clickable {
                                    tick(HapticFeedbackType.TextHandleMove)
                                    val cur = (repsText.toIntOrNull() ?: 0) + 1
                                    repsText = cur.coerceAtMost(999).toString()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase reps", tint = GymManeColors.Text, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GymManeColors.BgRaised2)
                        .border(1.dp, GymManeColors.Border, RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Date", color = GymManeColors.TextSecondary, fontSize = 13.sp)
                    Text(formatShortDate(achievedAt), color = GymManeColors.Accent, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(parsedWeightKg, parsedReps, noteText.trim(), achievedAt)
                    onDismiss()
                }
            ) {
                Text("Save", color = if (canSave) GymManeColors.Accent else GymManeColors.TextTertiary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = GymManeColors.TextSecondary) }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = achievedAt)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { achievedAt = it }
                    showDatePicker = false
                }) { Text("OK", color = GymManeColors.Accent) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = GymManeColors.TextSecondary) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
