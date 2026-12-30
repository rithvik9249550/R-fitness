package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateUtil
import com.example.data.local.SeedData
import com.example.ui.AppViewModel
import com.example.ui.glass.AppDestination
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassPillButton
import com.example.ui.glass.GlassSectionHeader
import com.example.ui.theme.LocalGlassTheme
import com.example.ui.theme.MistGray
import com.example.ui.theme.SilverWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusMissed
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusRest

@Composable
fun CalendarScreen(viewModel: AppViewModel, contentPadding: PaddingValues) {
    val cfg = LocalGlassTheme.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeDate by viewModel.activeDateIso.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val allExercises by viewModel.allWorkoutExercises.collectAsStateWithLifecycle()
    val allSets by viewModel.allWorkoutSets.collectAsStateWithLifecycle()
    val allMeals by viewModel.allMeals.collectAsStateWithLifecycle()
    val allWater by viewModel.allWater.collectAsStateWithLifecycle()
    val allCardio by viewModel.allCardio.collectAsStateWithLifecycle()
    val allHabits by viewModel.habits.collectAsStateWithLifecycle()
    val allHabitLogs by viewModel.allHabitLogs.collectAsStateWithLifecycle()
    val scActivities by viewModel.selfCareActivities.collectAsStateWithLifecycle()
    val allScLogs by viewModel.allSelfCareLogs.collectAsStateWithLifecycle()

    val initialYm = remember { DateUtil.currentYearMonth() }
    var viewYear by remember { mutableIntStateOf(initialYm.first) }
    var viewMonth by remember { mutableIntStateOf(initialYm.second) }

    val sessionByDate = remember(allSessions) { allSessions.associateBy { it.dateIso } }
    val monthDays = remember(viewYear, viewMonth) { DateUtil.daysInMonth(viewYear, viewMonth) }
    val leadingOffset = remember(viewYear, viewMonth, settings.startingWeekday) {
        DateUtil.firstDayOffsetInMonth(viewYear, viewMonth, settings.startingWeekday)
    }
    val headers = remember(settings.startingWeekday) { DateUtil.weekdayHeaders(settings.startingWeekday) }

    val selSession = sessionByDate[activeDate]
    val selExercises = remember(allExercises, activeDate) { allExercises.filter { it.dateIso == activeDate } }
    val selSets = remember(allSets, activeDate) { allSets.filter { it.dateIso == activeDate } }
    val selMeals = remember(allMeals, activeDate) { allMeals.filter { it.dateIso == activeDate } }
    val selWater = remember(allWater, activeDate) { allWater.filter { it.dateIso == activeDate }.sumOf { it.amountMl } }
    val selCardio = remember(allCardio, activeDate) { allCardio.filter { it.dateIso == activeDate } }
    val selHabitLogs = remember(allHabitLogs, activeDate) { allHabitLogs.filter { it.dateIso == activeDate } }
    val selScDone = remember(allScLogs, activeDate) { allScLogs.count { it.dateIso == activeDate && it.completed } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = {
                        if (viewMonth == 0) {
                            viewMonth = 11; viewYear -= 1
                        } else viewMonth -= 1
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = SilverWhite)
                    }
                    Text(
                        text = DateUtil.formatMonthYear(viewYear, viewMonth),
                        style = MaterialTheme.typography.titleLarge,
                        color = SilverWhite
                    )
                    IconButton(onClick = {
                        if (viewMonth == 11) {
                            viewMonth = 0; viewYear += 1
                        } else viewMonth += 1
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = SilverWhite)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    headers.forEach { h ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(h, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                val cells = List(leadingOffset) { null } + monthDays
                val rows = cells.chunked(7)
                rows.forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (i in 0 until 7) {
                            val dateIso = week.getOrNull(i)
                            if (dateIso == null) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val s = sessionByDate[dateIso]
                                val splitDay = DateUtil.splitDayForDate(dateIso, settings.startingWeekday)
                                val dotColor = when {
                                    s?.isRestDay == true || splitDay == 7 -> StatusRest
                                    s?.status == "COMPLETED" -> StatusCompleted
                                    s?.status == "PARTIAL" -> StatusPartial
                                    s?.status == "SKIPPED" || (dateIso < viewModel.todayIso && s?.status == "PENDING") -> StatusMissed
                                    else -> Color.Transparent
                                }
                                val selected = dateIso == activeDate
                                val isToday = dateIso == viewModel.todayIso
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) cfg.accent.copy(alpha = 0.25f) else if (isToday) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (selected) cfg.accent else if (isToday) Color.White.copy(alpha = 0.24f) else Color.Transparent,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { viewModel.selectDate(dateIso) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = dateIso.takeLast(2).trimStart('0').ifEmpty { "0" },
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (selected) SilverWhite else MistGray
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LegendDot("Done", StatusCompleted)
                    LegendDot("Partial", StatusPartial)
                    LegendDot("Missed", StatusMissed)
                    LegendDot("Rest", StatusRest)
                }
            }
        }

        // Selected Date Snapshot Details
        item {
            GlassCard(highlighted = true) {
                val splitDay = selSession?.splitDay ?: DateUtil.splitDayForDate(activeDate, settings.startingWeekday)
                GlassSectionHeader(
                    title = DateUtil.formatDisplayFull(activeDate),
                    subtitle = "Day $splitDay • ${SeedData.splitTitle(splitDay)} (${selSession?.status ?: "Scheduled"})"
                )
                Spacer(Modifier.height(10.dp))

                if (selExercises.isEmpty()) {
                    Text(
                        text = if (splitDay == 7) "Rest & Recovery Day." else "No completed sets logged for this date yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                } else {
                    selExercises.forEach { ex ->
                        val exSets = selSets.filter { it.exerciseRecordId == ex.id }
                        val done = if (ex.isWarmup) ex.warmupCompleted else exSets.any { it.completed }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${if (done) "✅" else "○"} ${ex.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (done) SilverWhite else SlateMuted
                            )
                            Text(
                                text = if (ex.isWarmup) (if (ex.warmupCompleted) "Done" else "Warm-up")
                                else "${exSets.count { it.completed }}/${exSets.size} sets",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done) StatusCompleted else SlateMuted
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                GlassPillButton(
                    text = "Open Date in Workout",
                    onClick = { viewModel.navigateTo(AppDestination.WORKOUT) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Snapshot: Nutrition, Water, Cardio, Habits, Self-Care
        item {
            val macros = viewModel.nutritionTotals(selMeals)
            GlassCard {
                GlassSectionHeader("Daily Wellness Snapshot")
                Spacer(Modifier.height(8.dp))
                SnapshotRow("🥗 Nutrition", "${macros.calories} kcal • ${macros.proteinG.toInt()}g protein (${selMeals.size} items)")
                SnapshotRow("💧 Water", "$selWater ml")
                SnapshotRow("🏃 Cardio", "${selCardio.size} sessions • ${selCardio.sumOf { it.durationMinutes }} min")
                SnapshotRow("✨ Self-Care", "$selScDone / ${scActivities.size} rituals completed")
                if (selHabitLogs.isNotEmpty()) {
                    val hMap = allHabits.associateBy { it.id }
                    selHabitLogs.forEach { hl ->
                        val h = hMap[hl.habitId] ?: return@forEach
                        SnapshotRow("${h.emoji} ${h.name}", "${if (hl.value % 1.0 == 0.0) hl.value.toInt() else hl.value} ${h.unit}")
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MistGray)
    }
}

@Composable
private fun SnapshotRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MistGray)
        Text(value, style = MaterialTheme.typography.labelMedium, color = SilverWhite)
    }
}
