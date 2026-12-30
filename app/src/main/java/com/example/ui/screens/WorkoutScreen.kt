package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateUtil
import com.example.data.local.SeedData
import com.example.data.local.WorkoutExerciseRecord
import com.example.data.local.WorkoutSetRecord
import com.example.data.repository.ExerciseWithSets
import com.example.ui.AppViewModel
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassChip
import com.example.ui.glass.GlassPillButton
import com.example.ui.glass.GlassSectionHeader
import com.example.ui.glass.GlassTextField
import com.example.ui.glass.LiquidProgressRing
import com.example.ui.theme.LocalGlassTheme
import com.example.ui.theme.MistGray
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SilverWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusMissed
import com.example.ui.theme.StatusPartial

@Composable
fun WorkoutScreen(viewModel: AppViewModel, contentPadding: PaddingValues) {
    val cfg = LocalGlassTheme.current
    val activeDate by viewModel.activeDateIso.collectAsStateWithLifecycle()
    val workout by viewModel.activeWorkout.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val allSets by viewModel.allWorkoutSets.collectAsStateWithLifecycle()
    val allMeals by viewModel.allMeals.collectAsStateWithLifecycle()
    val allWater by viewModel.allWater.collectAsStateWithLifecycle()
    val scActivities by viewModel.selfCareActivities.collectAsStateWithLifecycle()
    val scLogs by viewModel.allSelfCareLogs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val stopwatchRunning by viewModel.stopwatchRunning.collectAsStateWithLifecycle()
    val stopwatchSeconds by viewModel.stopwatchSeconds.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()

    var showAddExercise by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<WorkoutExerciseRecord?>(null) }
    var showSessionMeta by remember { mutableStateOf(false) }

    val session = workout?.session
    val splitDay = session?.splitDay ?: DateUtil.splitDayForDate(activeDate, settings.startingWeekday)
    val isRestDay = session?.isRestDay == true || splitDay == 7

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("workout_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 110.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Split Day Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeDate == viewModel.todayIso) "TODAY • ${DateUtil.formatDisplayShort(activeDate)}" else DateUtil.formatDisplayFull(activeDate),
                        style = MaterialTheme.typography.labelMedium,
                        color = cfg.accent
                    )
                    Text(
                        text = "Day $splitDay – ${SeedData.splitTitle(splitDay)}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SilverWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isRestDay && session != null) {
                    GlassChip(
                        label = "${workout?.completionPercent ?: 0}%",
                        selected = (workout?.completionPercent ?: 0) >= 100,
                        onClick = { showSessionMeta = true },
                        accentColor = if ((workout?.completionPercent ?: 0) >= 100) StatusCompleted else cfg.accent
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..7).forEach { day ->
                    GlassChip(
                        label = "D$day",
                        emoji = SeedData.splitEmoji(day),
                        selected = splitDay == day,
                        onClick = { viewModel.switchSplitDayForActiveDate(day) },
                        testTag = "split_day_$day"
                    )
                }
            }
        }

        if (isRestDay) {
            item {
                RecoveryDashboard(
                    activeDate = activeDate,
                    startWeekday = settings.startingWeekday,
                    allSessions = allSessions,
                    allSets = allSets,
                    allMeals = allMeals,
                    allWater = allWater,
                    scTotal = scActivities.size,
                    scLogs = scLogs,
                    onOpenDate = { viewModel.selectDate(it) }
                )
            }
        } else if (session != null) {
            // Stopwatch + Estimated MET Calorie Summary + Rest Timer Controls
            item {
                GlassCard(highlighted = stopwatchRunning || restTimer.isRunning) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Session Timer", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            val mm = stopwatchSeconds / 60
                            val ss = stopwatchSeconds % 60
                            Text(
                                text = "%02d:%02d".format(mm, ss),
                                style = MaterialTheme.typography.headlineMedium,
                                color = SilverWhite
                            )
                            Text(
                                text = "Vol: ${(workout?.totalVolumeKg ?: 0.0).toInt()} kg • Est. ${session.estimatedCalories} kcal (Estimated)",
                                style = MaterialTheme.typography.labelSmall,
                                color = cfg.accent
                            )
                        }
                        Row {
                            IconButton(onClick = { viewModel.toggleStopwatch() }, modifier = Modifier.testTag("workout_stopwatch_toggle")) {
                                Icon(
                                    imageVector = if (stopwatchRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Start or pause workout timer",
                                    tint = cfg.accent
                                )
                            }
                            IconButton(onClick = { viewModel.resetStopwatch() }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = SlateMuted)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    // Built-in Rest Timer Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Timer, contentDescription = "Rest timer", tint = StatusPartial, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (restTimer.isRunning) "Rest: ${restTimer.remainingSeconds}s" else "Rest Timer",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (restTimer.isRunning) StatusPartial else MistGray
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(30, 60, 90, 120).forEach { sec ->
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.startRestTimer(sec) }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${sec}s",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (restTimer.isRunning && restTimer.totalSeconds == sec) StatusPartial else cfg.accent
                                    )
                                }
                            }
                            if (restTimer.isRunning) {
                                TextButton(onClick = { viewModel.stopRestTimer() }) {
                                    Text("Stop", color = StatusMissed, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = restTimer.isRunning && restTimer.totalSeconds > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                        ) {
                            val frac = (restTimer.remainingSeconds.toFloat() / restTimer.totalSeconds).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(StatusPartial)
                            )
                        }
                    }
                }
            }

            // Exercise Cards
            items(workout?.exercises ?: emptyList(), key = { it.exercise.id }) { exWithSets ->
                ExerciseCard(
                    item = exWithSets,
                    onToggleWarmup = { viewModel.toggleWarmup(exWithSets.exercise) },
                    onUpdateSet = { set -> viewModel.updateSet(set, exWithSets.exercise.name, autoStartRestOnComplete = true) },
                    onAddSet = { viewModel.addSet(exWithSets.exercise) },
                    onRemoveSet = { set -> viewModel.removeSet(set) },
                    onEdit = { editingExercise = exWithSets.exercise },
                    onDelete = { viewModel.deleteExercise(exWithSets.exercise) }
                )
            }

            // Add custom exercise + Session Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassPillButton(
                        text = "Add Exercise",
                        onClick = { showAddExercise = true },
                        leadingEmoji = "➕",
                        modifier = Modifier.weight(1f),
                        testTag = "workout_add_exercise_btn"
                    )
                    GlassPillButton(
                        text = "Notes / Duration",
                        onClick = { showSessionMeta = true },
                        primary = false,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = { viewModel.markActiveSkipped() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Mark today as skipped", color = StatusMissed.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }

    if (showAddExercise && session != null) {
        var name by remember { mutableStateOf("") }
        var group by remember { mutableStateOf("Chest") }
        var setsText by remember { mutableStateOf("3") }
        AlertDialog(
            onDismissRequest = { showAddExercise = false },
            containerColor = Color(0xFF0A1426),
            title = { Text("Add Custom Exercise", color = SilverWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassTextField(value = name, onValueChange = { name = it }, label = "Exercise Name")
                    GlassTextField(value = group, onValueChange = { group = it }, label = "Muscle Group")
                    GlassTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter { ch -> ch.isDigit() } },
                        label = "Sets",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.addCustomExercise(session.id, name, group, setsText.toIntOrNull() ?: 3)
                    showAddExercise = false
                }) { Text("Add", color = cfg.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showAddExercise = false }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }

    editingExercise?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.name) }
        var notes by remember(target.id) { mutableStateOf(target.notes) }
        AlertDialog(
            onDismissRequest = { editingExercise = null },
            containerColor = Color(0xFF0A1426),
            title = { Text("Edit Exercise & Notes", color = SilverWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassTextField(value = name, onValueChange = { name = it }, label = "Exercise Name")
                    GlassTextField(value = notes, onValueChange = { notes = it }, label = "Form cues / quick notes", singleLine = false)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateExercise(target, name, notes)
                    editingExercise = null
                }) { Text("Save", color = cfg.accent) }
            },
            dismissButton = {
                TextButton(onClick = { editingExercise = null }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }

    if (showSessionMeta && session != null) {
        var dur by remember(session.id) { mutableStateOf(session.durationMinutes.toString()) }
        var rest by remember(session.id) { mutableStateOf(session.restMinutes.toString()) }
        var notes by remember(session.id) { mutableStateOf(session.notes) }
        AlertDialog(
            onDismissRequest = { showSessionMeta = false },
            containerColor = Color(0xFF0A1426),
            title = { Text("Workout Duration & Notes", color = SilverWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassTextField(
                        value = dur,
                        onValueChange = { dur = it.filter { ch -> ch.isDigit() } },
                        label = "Total Duration (min)",
                        suffix = "min",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    GlassTextField(
                        value = rest,
                        onValueChange = { rest = it.filter { ch -> ch.isDigit() } },
                        label = "Total Rest Time (min)",
                        suffix = "min",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    GlassTextField(value = notes, onValueChange = { notes = it }, label = "Session Notes", singleLine = false)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveSessionDurationAndNotes(dur.toIntOrNull() ?: 0, rest.toIntOrNull() ?: 0, notes)
                    showSessionMeta = false
                }) { Text("Save", color = cfg.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showSessionMeta = false }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }
}

@Composable
private fun ExerciseCard(
    item: ExerciseWithSets,
    onToggleWarmup: () -> Unit,
    onUpdateSet: (WorkoutSetRecord) -> Unit,
    onAddSet: () -> Unit,
    onRemoveSet: (WorkoutSetRecord) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cfg = LocalGlassTheme.current
    val ex = item.exercise

    GlassCard(
        highlighted = item.isDone,
        accentColor = if (item.isDone) StatusCompleted else cfg.accent,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ex.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = SilverWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (ex.isWarmup) {
                        Spacer(Modifier.width(6.dp))
                        Text("WARM-UP", style = MaterialTheme.typography.labelSmall, color = StatusPartial)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ex.muscleGroup,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )
                    item.personalRecord?.let { pr ->
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Personal record", tint = StatusPartial, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "PR ${pr.maxWeightKg}kg × ${pr.repsAtMaxWeight}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusPartial
                        )
                    }
                }
                if (ex.notes.isNotBlank()) {
                    Text(
                        text = "📝 ${ex.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray,
                        maxLines = 2
                    )
                }
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit exercise", tint = MistGray, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete exercise", tint = StatusMissed.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (ex.isWarmup) {
            GlassPillButton(
                text = if (ex.warmupCompleted) "Warm-up Complete" else "Complete Warm-up",
                onClick = onToggleWarmup,
                primary = ex.warmupCompleted,
                accentColor = if (ex.warmupCompleted) StatusCompleted else StatusPartial,
                leadingEmoji = if (ex.warmupCompleted) "✅" else "🔥",
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            item.sets.forEach { set ->
                SetTrackingRow(
                    set = set,
                    onUpdate = onUpdateSet,
                    onRemove = if (item.sets.size > 1) ({ onRemoveSet(set) }) else null
                )
                Spacer(Modifier.height(6.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Volume: ${item.volumeKg.toInt()} kg",
                    style = MaterialTheme.typography.labelSmall,
                    color = cfg.accent.copy(alpha = 0.85f)
                )
                TextButton(onClick = onAddSet) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add set", tint = cfg.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Set", color = cfg.accent, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun SetTrackingRow(
    set: WorkoutSetRecord,
    onUpdate: (WorkoutSetRecord) -> Unit,
    onRemove: (() -> Unit)?
) {
    val cfg = LocalGlassTheme.current
    var weightText by remember(set.id, set.weightKg) {
        mutableStateOf(if (set.weightKg == 0.0) "" else if (set.weightKg % 1.0 == 0.0) set.weightKg.toInt().toString() else set.weightKg.toString())
    }
    var repsText by remember(set.id, set.reps) {
        mutableStateOf(if (set.reps == 0) "" else set.reps.toString())
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (set.completed) StatusCompleted.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
            .border(
                1.dp,
                if (set.completed) StatusCompleted.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.09f),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(modifier = Modifier.width(44.dp)) {
            Text("SET ${set.setIndex}", style = MaterialTheme.typography.labelSmall, color = SilverWhite)
            if (set.prevWeightKg != null && set.prevWeightKg > 0) {
                Text(
                    text = "${set.prevWeightKg.toInt()}×${set.prevReps ?: 0}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = SlateMuted
                )
            }
        }
        androidx.compose.foundation.text.BasicTextField(
            value = weightText,
            onValueChange = { raw ->
                val cleaned = raw.filter { it.isDigit() || it == '.' }
                weightText = cleaned
                onUpdate(set.copy(weightKg = cleaned.toDoubleOrNull() ?: 0.0))
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.labelLarge.copy(color = SilverWhite),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (weightText.isEmpty()) Text("kg", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    inner()
                }
            },
            modifier = Modifier.weight(1f)
        )
        androidx.compose.foundation.text.BasicTextField(
            value = repsText,
            onValueChange = { raw ->
                val cleaned = raw.filter { it.isDigit() }
                repsText = cleaned
                onUpdate(set.copy(reps = cleaned.toIntOrNull() ?: 0))
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.labelLarge.copy(color = SilverWhite),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (repsText.isEmpty()) Text("reps", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    inner()
                }
            },
            modifier = Modifier.weight(0.85f)
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable {
                    val w = weightText.toDoubleOrNull() ?: set.weightKg
                    val r = repsText.toIntOrNull() ?: set.reps
                    onUpdate(set.copy(weightKg = w, reps = r, completed = !set.completed))
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (set.completed) StatusCompleted else Color.White.copy(alpha = 0.12f))
                    .border(1.dp, if (set.completed) Color.White else cfg.accent.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (set.completed) {
                    Icon(Icons.Rounded.Check, contentDescription = "Set done", tint = ObsidianBlack, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Remove set", tint = SlateMuted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun RecoveryDashboard(
    activeDate: String,
    startWeekday: Int,
    allSessions: List<com.example.data.local.DailyWorkoutSession>,
    allSets: List<WorkoutSetRecord>,
    allMeals: List<com.example.data.local.MealLogEntry>,
    allWater: List<com.example.data.local.WaterLogEntry>,
    scTotal: Int,
    scLogs: List<com.example.data.local.SelfCareLogEntry>,
    onOpenDate: (String) -> Unit
) {
    val cfg = LocalGlassTheme.current
    val weekDates = DateUtil.weekDatesIso(activeDate, startWeekday)
    val weekSet = weekDates.toSet()
    val weekSessions = allSessions.filter { it.dateIso in weekSet && !it.isRestDay }
    val completedSessions = weekSessions.count { it.status == "COMPLETED" }
    val weekPct = ((completedSessions * 100f) / 6f).toInt().coerceIn(0, 100)
    val weekVolume = allSets.filter { it.dateIso in weekSet && it.completed }.sumOf { it.weightKg * it.reps }.toInt()
    val weekDuration = weekSessions.sumOf { it.durationMinutes }
    val avgWater = (allWater.filter { it.dateIso in weekSet }.sumOf { it.amountMl } / 7f).toInt()
    val avgKcal = (allMeals.filter { it.dateIso in weekSet }.sumOf { it.calories } / 7f).toInt()
    val scWeekDone = scLogs.count { it.dateIso in weekSet && it.completed }
    val scPossible = (scTotal * 7).coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(highlighted = true, accentColor = Color(0xFF38BDF8)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("RECOVERY STATUS", style = MaterialTheme.typography.labelSmall, color = cfg.accent)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (weekPct >= 80) "Peak Adaptation" else if (weekPct >= 40) "Steady Recovery" else "Recharge & Reset",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SilverWhite
                    )
                    Text(
                        text = "Rest grows muscle. Hydrate, stretch, sleep deep.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistGray
                    )
                }
                LiquidProgressRing(progress = weekPct / 100f, size = 92.dp, strokeWidth = 9.dp) {
                    Text("$weekPct%", style = MaterialTheme.typography.titleMedium, color = SilverWhite)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMiniCard("Weekly Volume", "$weekVolume kg", Modifier.weight(1f))
            StatMiniCard("Duration", "${weekDuration} min", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMiniCard("Avg Water", "$avgWater ml", Modifier.weight(1f))
            StatMiniCard("Avg Calories", "$avgKcal kcal", Modifier.weight(1f))
        }
        GlassCard {
            GlassSectionHeader("Self-Care & Sleep Recovery", "This week's consistency")
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$scWeekDone / $scPossible rituals completed (${((scWeekDone * 100f) / scPossible).toInt()}%)",
                style = MaterialTheme.typography.titleMedium,
                color = cfg.accent
            )
        }
        GlassCard {
            GlassSectionHeader("Previous Sessions & Next Week Preview")
            Spacer(Modifier.height(8.dp))
            weekSessions.sortedByDescending { it.dateIso }.take(4).forEach { s ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDate(s.dateIso) }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${DateUtil.formatDisplayShort(s.dateIso)} • ${s.title}", style = MaterialTheme.typography.bodyMedium, color = SilverWhite)
                    Text(s.status, style = MaterialTheme.typography.labelSmall, color = if (s.status == "COMPLETED") StatusCompleted else StatusPartial)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Next Up: Day 1 – BACK & BICEPS (11 exercises, 3 sets each)",
                style = MaterialTheme.typography.bodySmall,
                color = MistGray
            )
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = SilverWhite)
    }
}
