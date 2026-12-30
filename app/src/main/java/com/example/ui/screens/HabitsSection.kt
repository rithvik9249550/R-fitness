package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateUtil
import com.example.data.local.HabitDefinition
import com.example.ui.AppViewModel
import com.example.ui.glass.ChartPoint
import com.example.ui.glass.GlassBarChart
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassChip
import com.example.ui.glass.GlassPillButton
import com.example.ui.glass.GlassSectionHeader
import com.example.ui.glass.GlassTextField
import com.example.ui.theme.LocalGlassTheme
import com.example.ui.theme.MistGray
import com.example.ui.theme.SilverWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusMissed
import com.example.ui.theme.StatusPartial

@Composable
fun HabitsSection(viewModel: AppViewModel, bottomInset: Dp) {
    val cfg = LocalGlassTheme.current
    val activeDate by viewModel.activeDateIso.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val allLogs by viewModel.allHabitLogs.collectAsStateWithLifecycle()

    var showAddHabit by remember { mutableStateOf(false) }

    val specialHabits = remember(habits) { habits.filter { it.specialType != "GENERAL" } }
    val customHabits = remember(habits) { habits.filter { it.specialType == "GENERAL" } }
    val todayLogs = remember(allLogs, activeDate) {
        allLogs.filter { it.dateIso == activeDate }.associateBy { it.habitId }
    }

    val last7Dates = remember(activeDate) { DateUtil.recentDaysIso(activeDate, 7) }
    val cigHabit = specialHabits.firstOrNull { it.specialType == "CIGARETTE" }
    val cigPoints = remember(allLogs, cigHabit, last7Dates) {
        last7Dates.map { d ->
            val v = cigHabit?.let { ch -> allLogs.firstOrNull { it.habitId == ch.id && it.dateIso == d }?.value } ?: 0.0
            ChartPoint(DateUtil.formatDayShort(d).take(2), v.toFloat())
        }
    }
    val studyHabit = specialHabits.firstOrNull { it.specialType == "STUDY" }
    val studyPoints = remember(allLogs, studyHabit, last7Dates) {
        last7Dates.map { d ->
            val v = studyHabit?.let { sh -> allLogs.firstOrNull { it.habitId == sh.id && it.dateIso == d }?.value } ?: 0.0
            ChartPoint(DateUtil.formatDayShort(d).take(2), v.toFloat())
        }
    }
    val alcoholHabit = specialHabits.firstOrNull { it.specialType == "ALCOHOL" }
    val alcoholFreeDays30 = remember(allLogs, alcoholHabit) {
        val last30 = DateUtil.recentDaysIso(activeDate, 30).toSet()
        last30.count { d ->
            val log = alcoholHabit?.let { ah -> allLogs.firstOrNull { it.habitId == ah.id && it.dateIso == d } }
            log == null || log.value <= 0.0
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassSectionHeader(
                title = "Habits & Special Trackers",
                subtitle = DateUtil.formatDisplayFull(activeDate),
                trailing = {
                    GlassPillButton(text = "New", onClick = { showAddHabit = true }, leadingEmoji = "➕", testTag = "habit_add_btn")
                }
            )
        }

        // Special Habits Cards
        items(specialHabits, key = { it.id }) { habit ->
            val log = todayLogs[habit.id]
            val currentVal = log?.value ?: 0.0
            val goal = when (habit.specialType) {
                "CIGARETTE" -> settings.cigaretteMaxPerDay.toDouble()
                "SCREEN_TIME" -> settings.screenTimeLimitMin.toDouble()
                "STUDY" -> settings.studyTargetMin.toDouble()
                else -> habit.goalValue
            }
            val isGoalMet = when (habit.specialType) {
                "CIGARETTE" -> log != null && currentVal < goal
                "ALCOHOL" -> log != null && currentVal <= 0.0
                "SCREEN_TIME" -> log != null && currentVal <= goal
                else -> currentVal >= goal
            }
            val step = when (habit.specialType) {
                "SCREEN_TIME", "STUDY" -> 15.0
                else -> 1.0
            }

            GlassCard(
                highlighted = isGoalMet,
                accentColor = if (isGoalMet) StatusCompleted else cfg.accent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${habit.emoji}  ${habit.name}", style = MaterialTheme.typography.titleMedium, color = SilverWhite)
                        val subtitle = when (habit.specialType) {
                            "CIGARETTE" -> "Goal: fewer than ${goal.toInt()} / day • Supportive milestone active"
                            "ALCOHOL" -> "Alcohol-free days (30d): $alcoholFreeDays30"
                            "SCREEN_TIME" -> "Limit: ${DateUtil.formatMinutesAsHours(goal.toInt())} / day"
                            "STUDY" -> "Target: ${DateUtil.formatMinutesAsHours(goal.toInt())} / day"
                            else -> "Goal: ${goal.toInt()} ${habit.unit}"
                        }
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MistGray)
                    }
                    Text(
                        text = when (habit.specialType) {
                            "SCREEN_TIME", "STUDY" -> DateUtil.formatMinutesAsHours(currentVal.toInt())
                            else -> "${currentVal.toInt()} ${habit.unit}"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = if (isGoalMet) StatusCompleted else StatusPartial
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            val next = (currentVal - step).coerceAtLeast(0.0)
                            val met = when (habit.specialType) {
                                "CIGARETTE" -> next < goal
                                "ALCOHOL" -> next <= 0.0
                                "SCREEN_TIME" -> next <= goal
                                else -> next >= goal
                            }
                            viewModel.updateHabitLog(habit, next, met)
                        }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = SilverWhite)
                        }
                        Text(
                            text = if (isGoalMet) "On Track ✓" else if (habit.specialType == "CIGARETTE") "Log count" else "Adjust",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isGoalMet) StatusCompleted else SlateMuted
                        )
                        IconButton(onClick = {
                            val next = currentVal + step
                            val met = when (habit.specialType) {
                                "CIGARETTE" -> next < goal
                                "ALCOHOL" -> next <= 0.0
                                "SCREEN_TIME" -> next <= goal
                                else -> next >= goal
                            }
                            viewModel.updateHabitLog(habit, next, met)
                        }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = cfg.accent)
                        }
                    }
                    GlassChip(
                        label = if (habit.specialType == "STUDY") "+30m Session" else if (habit.specialType == "CIGARETTE") "Log <2 Win" else "Log Clear Day",
                        selected = isGoalMet,
                        accentColor = StatusCompleted,
                        onClick = {
                            when (habit.specialType) {
                                "STUDY" -> {
                                    val next = currentVal + 30.0
                                    viewModel.updateHabitLog(habit, next, next >= goal)
                                }
                                "CIGARETTE" -> viewModel.updateHabitLog(habit, currentVal, currentVal < goal)
                                else -> viewModel.updateHabitLog(habit, 0.0, true)
                            }
                        }
                    )
                }
            }
        }

        // Special Charts: Study & Cigarette Trend
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                    Text("Study (7d min)", style = MaterialTheme.typography.labelSmall, color = cfg.accent)
                    Spacer(Modifier.height(6.dp))
                    GlassBarChart(points = studyPoints, height = 110.dp, emptyHint = "Log study")
                }
                GlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(12.dp)) {
                    Text("Cigarettes (7d)", style = MaterialTheme.typography.labelSmall, color = StatusCompleted)
                    Spacer(Modifier.height(6.dp))
                    GlassBarChart(points = cigPoints, height = 110.dp, accentColor = StatusCompleted, emptyHint = "No logs")
                }
            }
        }

        // Custom Habits
        item {
            GlassSectionHeader("Custom Habits", "${customHabits.size} tracked")
        }
        if (customHabits.isEmpty()) {
            item {
                GlassCard {
                    Text("Create unlimited daily, weekly, or monthly habits with custom goals and streaks.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
            }
        } else {
            items(customHabits, key = { it.id }) { habit ->
                val done = todayLogs[habit.id]?.completed == true
                GlassCard(
                    cornerRadius = 18.dp,
                    highlighted = done,
                    accentColor = if (done) StatusCompleted else cfg.accent,
                    onClick = { viewModel.updateHabitLog(habit, if (done) 0.0 else habit.goalValue, !done) },
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = "Toggle habit",
                                tint = if (done) StatusCompleted else SlateMuted,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(habit.emoji, fontSize = 18.sp)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(habit.name, style = MaterialTheme.typography.titleSmall, color = SilverWhite)
                                Text("${habit.frequency} • Goal: ${habit.goalValue.toInt()} ${habit.unit}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            }
                        }
                        IconButton(onClick = { viewModel.deleteHabit(habit) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete habit", tint = StatusMissed.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddHabit) {
        var name by remember { mutableStateOf("") }
        var emoji by remember { mutableStateOf("🔥") }
        var freq by remember { mutableStateOf("Daily") }
        var goal by remember { mutableStateOf("1") }
        var unit by remember { mutableStateOf("times") }

        AlertDialog(
            onDismissRequest = { showAddHabit = false },
            containerColor = Color(0xFF0A1426),
            title = { Text("Create Custom Habit", color = SilverWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(name, { name = it }, "Habit Name")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassTextField(emoji, { emoji = it }, "Emoji", Modifier.weight(0.5f))
                        GlassTextField(goal, { goal = it.filter { c -> c.isDigit() || c == '.' } }, "Goal", Modifier.weight(0.7f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                        GlassTextField(unit, { unit = it }, "Unit", Modifier.weight(0.8f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Daily", "Weekly", "Monthly").forEach { f ->
                            GlassChip(f, selected = freq == f, onClick = { freq = f }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveHabit(
                            HabitDefinition(
                                name = name.trim(),
                                emoji = emoji.ifBlank { "🔥" },
                                frequency = freq,
                                goalValue = goal.toDoubleOrNull() ?: 1.0,
                                unit = unit.ifBlank { "check" },
                                specialType = "GENERAL"
                            )
                        )
                    }
                    showAddHabit = false
                }) { Text("Create", color = cfg.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showAddHabit = false }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }
}
