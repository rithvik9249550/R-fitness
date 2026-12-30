package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateUtil
import com.example.ui.AppViewModel
import com.example.ui.glass.ChartPoint
import com.example.ui.glass.GlassBarChart
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassChip
import com.example.ui.glass.GlassLineChart
import com.example.ui.glass.GlassSectionHeader
import com.example.ui.glass.LiquidProgressRing
import com.example.ui.theme.LocalGlassTheme
import com.example.ui.theme.MistGray
import com.example.ui.theme.SilverWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusPartial

@Composable
fun ProgressScreen(viewModel: AppViewModel, contentPadding: PaddingValues) {
    val subTab by viewModel.progressSubTab.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("progress_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 12.dp,
                    bottom = 6.dp
                )
        ) {
            Text("Progress Hub", style = MaterialTheme.typography.headlineMedium, color = SilverWhite)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassChip("Analytics", selected = subTab == 0, onClick = { viewModel.setProgressSubTab(0) }, emoji = "📈", modifier = Modifier.weight(1f), testTag = "progress_tab_analytics")
                GlassChip("Habits", selected = subTab == 1, onClick = { viewModel.setProgressSubTab(1) }, emoji = "🎯", modifier = Modifier.weight(1f), testTag = "progress_tab_habits")
                GlassChip("Self-Care", selected = subTab == 2, onClick = { viewModel.setProgressSubTab(2) }, emoji = "✨", modifier = Modifier.weight(1f), testTag = "progress_tab_selfcare")
            }
        }

        when (subTab) {
            0 -> AnalyticsSubScreen(viewModel, contentPadding.calculateBottomPadding())
            1 -> HabitsSection(viewModel, contentPadding.calculateBottomPadding())
            else -> SelfCareSection(viewModel, contentPadding.calculateBottomPadding())
        }
    }
}

@Composable
private fun AnalyticsSubScreen(viewModel: AppViewModel, bottomInset: androidx.compose.ui.unit.Dp) {
    val cfg = LocalGlassTheme.current
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val allExercises by viewModel.allWorkoutExercises.collectAsStateWithLifecycle()
    val allSets by viewModel.allWorkoutSets.collectAsStateWithLifecycle()
    val prs by viewModel.personalRecords.collectAsStateWithLifecycle()
    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    val xpEvents by viewModel.xpEvents.collectAsStateWithLifecycle()
    val achievements by viewModel.achievements.collectAsStateWithLifecycle()
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val habitLogs by viewModel.allHabitLogs.collectAsStateWithLifecycle()
    val scActivities by viewModel.selfCareActivities.collectAsStateWithLifecycle()
    val scLogs by viewModel.allSelfCareLogs.collectAsStateWithLifecycle()

    val completedTotal = allSessions.count { it.status == "COMPLETED" }
    val streak = remember(allSessions) { viewModel.workoutStreak() }
    val scStreak = remember(scActivities, scLogs) { viewModel.selfCareStreak() }
    val totalXp = xpEvents.sumOf { it.points }
    val level = (totalXp / 300) + 1
    val xpProgress = (totalXp % 300) / 300f

    val exerciseNames = remember(allExercises) {
        allExercises.filter { !it.isWarmup }.map { it.name }.distinct().sorted()
    }
    var selectedExercise by remember(exerciseNames) {
        mutableStateOf(exerciseNames.firstOrNull() ?: "Lat Pulldown")
    }

    val progressionPoints = remember(selectedExercise, allExercises, allSets) {
        val matchingIds = allExercises.filter { it.name.equals(selectedExercise, ignoreCase = true) }.map { it.id }.toSet()
        allSets.filter { it.exerciseRecordId in matchingIds && it.completed && it.weightKg > 0 }
            .groupBy { it.dateIso }
            .toSortedMap()
            .map { (d, sets) ->
                ChartPoint(DateUtil.formatDisplayShort(d), (sets.maxOfOrNull { it.weightKg } ?: 0.0).toFloat())
            }
    }

    val muscleFreqPoints = remember(allExercises, allSets) {
        val doneExIds = allSets.filter { it.completed }.map { it.exerciseRecordId }.toSet()
        allExercises.filter { it.id in doneExIds }
            .groupBy { it.muscleGroup }
            .entries.sortedByDescending { it.value.size }
            .take(6)
            .map { ChartPoint(it.key.take(5), it.value.size.toFloat()) }
    }

    val weightPoints = remember(measurements) {
        measurements.takeLast(14).map { ChartPoint(DateUtil.formatDisplayShort(it.dateIso), it.weightKg.toFloat()) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Unified XP & Level Card
        item {
            GlassCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("TRANSFORMATION LEVEL", style = MaterialTheme.typography.labelSmall, color = cfg.accent)
                        Text("Level $level", style = MaterialTheme.typography.headlineLarge, color = SilverWhite)
                        Text("$totalXp Total XP • ${totalXp % 300}/300 to next level", style = MaterialTheme.typography.bodySmall, color = MistGray)
                        Spacer(Modifier.height(6.dp))
                        Text("Workout Streak: ${streak}d  •  Self-Care: ${scStreak}d", style = MaterialTheme.typography.labelSmall, color = StatusCompleted)
                    }
                    LiquidProgressRing(progress = xpProgress, size = 84.dp, strokeWidth = 8.dp) {
                        Text("LV $level", style = MaterialTheme.typography.labelLarge, color = SilverWhite)
                    }
                }
            }
        }

        // Key Totals
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    Text("Total Sessions", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    Text("$completedTotal", style = MaterialTheme.typography.headlineMedium, color = SilverWhite)
                }
                GlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    Text("PRs Tracked", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    Text("${prs.size}", style = MaterialTheme.typography.headlineMedium, color = StatusPartial)
                }
                val hDone = habitLogs.count { it.completed }
                GlassCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                    Text("Habit Wins", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    Text("$hDone", style = MaterialTheme.typography.headlineMedium, color = StatusCompleted)
                }
            }
        }

        // Exercise Progression Line Chart
        item {
            GlassCard {
                GlassSectionHeader("Exercise Progression", "Max weight per session")
                if (exerciseNames.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        exerciseNames.take(12).forEach { name ->
                            GlassChip(label = name, selected = selectedExercise == name, onClick = { selectedExercise = name })
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                GlassLineChart(points = progressionPoints, unitSuffix = "kg", accentColor = cfg.accent)
            }
        }

        // Muscle Group Frequency
        item {
            GlassCard {
                GlassSectionHeader("Muscle-Group Frequency", "Completed exercises distribution")
                Spacer(Modifier.height(10.dp))
                GlassBarChart(points = muscleFreqPoints, unitSuffix = "sets", accentColor = Color(0xFFA78BFA))
            }
        }

        // Weight Progression
        item {
            GlassCard {
                GlassSectionHeader("Body Weight Trend", "Update anytime in Profile")
                Spacer(Modifier.height(10.dp))
                GlassLineChart(points = weightPoints, unitSuffix = "kg", accentColor = StatusCompleted, emptyHint = "Log your weight in Profile to plot trend.")
            }
        }

        // Personal Records Board
        item {
            GlassCard {
                GlassSectionHeader("Personal Records", "Automatic best weight & e1RM")
                Spacer(Modifier.height(8.dp))
                if (prs.isEmpty()) {
                    Text("Complete weighted sets in Workout to unlock PR badges!", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                } else {
                    prs.take(10).forEach { pr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("🏆 ${pr.exerciseName}", style = MaterialTheme.typography.bodyMedium, color = SilverWhite)
                            Text("${pr.maxWeightKg}kg × ${pr.repsAtMaxWeight} (e1RM ${String.format("%.1f", pr.bestE1rmKg)})", style = MaterialTheme.typography.labelSmall, color = StatusPartial)
                        }
                    }
                }
            }
        }

        // Achievement Badges
        item {
            GlassCard {
                GlassSectionHeader("Achievements", "${achievements.size} unlocked")
                Spacer(Modifier.height(8.dp))
                if (achievements.isEmpty()) {
                    Text("Keep logging workouts, water, cardio, and self-care to unlock milestone badges.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                } else {
                    achievements.forEach { badge ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(badge.emoji, fontSize = 24.sp)
                            Column(modifier = Modifier.padding(start = 10.dp)) {
                                Text(badge.title, style = MaterialTheme.typography.titleSmall, color = SilverWhite)
                                Text("Unlocked ${DateUtil.formatDisplayShort(badge.unlockedDateIso)}", style = MaterialTheme.typography.labelSmall, color = cfg.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}
