package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.DateUtil
import com.example.data.local.SeedData
import com.example.ui.AppViewModel
import com.example.ui.glass.AppDestination
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassPillButton
import com.example.ui.glass.GlassSectionHeader
import com.example.ui.glass.GlassTextField
import com.example.ui.glass.LiquidProgressRing
import com.example.ui.theme.LocalGlassTheme
import com.example.ui.theme.MistGray
import com.example.ui.theme.SilverWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusMissed
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusRest

@Composable
fun HomeScreen(viewModel: AppViewModel, contentPadding: PaddingValues) {
    val cfg = LocalGlassTheme.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val todayWorkout by viewModel.todayWorkout.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val todayMeals by viewModel.todayMeals.collectAsStateWithLifecycle()
    val todayWater by viewModel.todayWater.collectAsStateWithLifecycle()
    val todayCardio by viewModel.todayCardio.collectAsStateWithLifecycle()
    val xpEvents by viewModel.xpEvents.collectAsStateWithLifecycle()
    val scActivities by viewModel.selfCareActivities.collectAsStateWithLifecycle()
    val scLogs by viewModel.allSelfCareLogs.collectAsStateWithLifecycle()

    val todayIso = viewModel.todayIso
    val totalWaterMl = todayWater.sumOf { it.amountMl }
    val waterTarget = settings.waterTargetMl.coerceAtLeast(500)
    val waterProgress = (totalWaterMl.toFloat() / waterTarget).coerceIn(0f, 1f)

    val nutrition = viewModel.nutritionTotals(todayMeals)
    val workoutEstBurn = todayWorkout?.session?.estimatedCalories ?: 0
    val cardioEstBurn = todayCardio.filter { it.manualCalories == null }.sumOf { it.estimatedCalories }
    val cardioManualBurn = todayCardio.mapNotNull { it.manualCalories }.sum()
    val cardioDuration = todayCardio.sumOf { it.durationMinutes }

    val totalXp = xpEvents.sumOf { it.points }
    val level = (totalXp / 300) + 1
    val xpIntoLevel = totalXp % 300

    val streak = remember(allSessions, todayIso) { viewModel.workoutStreak() }
    val splitDay = todayWorkout?.session?.splitDay ?: DateUtil.splitDayForDate(todayIso, settings.startingWeekday)
    val workoutPct = todayWorkout?.completionPercent ?: 0
    val isRest = todayWorkout?.session?.isRestDay ?: (splitDay == 7)

    val scDoneToday = scLogs.count { it.dateIso == todayIso && it.completed }
    val scTotal = scActivities.size.coerceAtLeast(1)

    val weekDates = remember(todayIso, settings.startingWeekday) {
        DateUtil.weekDatesIso(todayIso, settings.startingWeekday)
    }
    val sessionByDate = remember(allSessions) { allSessions.associateBy { it.dateIso } }

    val dailyQuote = remember(todayIso) {
        val idx = kotlin.math.abs(todayIso.hashCode()) % SeedData.motivationalMessages.size
        SeedData.motivationalMessages[idx]
    }

    var showCustomWaterDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header: Brand + Date + Level Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_goku_foreground),
                        contentDescription = stringResource(id = R.string.content_desc_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, cfg.accent.copy(alpha = 0.7f), CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "R fitness",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SilverWhite
                        )
                        Text(
                            text = DateUtil.formatDisplayFull(todayIso),
                            style = MaterialTheme.typography.labelMedium,
                            color = SlateMuted
                        )
                    }
                }
                // Level & Streak badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(cfg.accent.copy(alpha = 0.16f))
                        .border(1.dp, cfg.accent.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                        .clickable { viewModel.navigateTo(AppDestination.PROGRESS, progressTab = 0) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Current streak",
                        tint = StatusPartial,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "$streak • LV $level",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = SilverWhite
                    )
                }
            }
        }

        // Hero Today's Workout Card with Liquid Progress Ring
        item {
            GlassCard(
                highlighted = true,
                onClick = {
                    viewModel.selectDate(todayIso)
                    viewModel.navigateTo(AppDestination.WORKOUT)
                },
                testTag = "home_today_workout_card"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DAY $splitDay • TODAY",
                            style = MaterialTheme.typography.labelMedium,
                            color = cfg.accent
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isRest) "REST & RECOVERY" else SeedData.splitTitle(splitDay),
                            style = MaterialTheme.typography.headlineMedium,
                            color = SilverWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isRest) {
                                "Recharge, hydrate, and review your week"
                            } else {
                                "${todayWorkout?.completedSetCount ?: 0} / ${todayWorkout?.totalSetCount ?: 0} sets • Est. $workoutEstBurn kcal"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MistGray
                        )
                        Spacer(Modifier.height(12.dp))
                        GlassPillButton(
                            text = when {
                                isRest -> "Open Recovery"
                                workoutPct >= 100 -> "Review Workout"
                                workoutPct > 0 -> "Continue Workout"
                                else -> "Start Workout"
                            },
                            onClick = {
                                viewModel.selectDate(todayIso)
                                viewModel.navigateTo(AppDestination.WORKOUT)
                            },
                            leadingEmoji = if (isRest) "🌊" else "🏋️",
                            testTag = "home_start_workout_btn"
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    LiquidProgressRing(
                        progress = if (isRest) 1f else workoutPct / 100f,
                        size = 112.dp,
                        strokeWidth = 10.dp,
                        accentColor = if (workoutPct >= 100 && !isRest) StatusCompleted else cfg.accent
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isRest) "REST" else "$workoutPct%",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = SilverWhite
                            )
                            Text(
                                text = "XP $xpIntoLevel/300",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                    }
                }
            }
        }

        // Weekly Activity Strip
        item {
            GlassCard {
                GlassSectionHeader(
                    title = "Weekly Rhythm",
                    subtitle = "Tap any day to inspect or log",
                    trailing = {
                        Text(
                            text = "Streak: ${streak}d",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusCompleted
                        )
                    }
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekDates.forEachIndexed { idx, dIso ->
                        val s = sessionByDate[dIso]
                        val dotColor = when {
                            s?.isRestDay == true || idx == 6 -> StatusRest
                            s?.status == "COMPLETED" -> StatusCompleted
                            s?.status == "PARTIAL" -> StatusPartial
                            s?.status == "SKIPPED" || (dIso < todayIso && s?.status == "PENDING") -> StatusMissed
                            else -> Color.White.copy(alpha = 0.22f)
                        }
                        val isToday = dIso == todayIso
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isToday) cfg.accent.copy(alpha = 0.18f) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (isToday) cfg.accent.copy(alpha = 0.7f) else Color.Transparent,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    viewModel.selectDate(dIso)
                                    viewModel.navigateTo(AppDestination.CALENDAR)
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = DateUtil.formatDayShort(dIso).take(1),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToday) SilverWhite else SlateMuted
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = dIso.takeLast(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isToday) cfg.accent else MistGray
                            )
                        }
                    }
                }
            }
        }

        // Daily Water Tracker Card
        item {
            GlassCard(testTag = "home_water_card") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidProgressRing(
                        progress = waterProgress,
                        size = 86.dp,
                        strokeWidth = 8.dp,
                        accentColor = Color(0xFF22D3EE)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = "Water intake",
                                tint = Color(0xFF22D3EE),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${(waterProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                color = SilverWhite
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hydration",
                            style = MaterialTheme.typography.titleMedium,
                            color = SilverWhite
                        )
                        Text(
                            text = "$totalWaterMl / $waterTarget ml",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF22D3EE)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(250, 500).forEach { ml ->
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF22D3EE).copy(alpha = 0.16f))
                                        .border(1.dp, Color(0xFF22D3EE).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        .clickable { viewModel.addWater(ml, todayIso) }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+${ml}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SilverWhite
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                                    .clickable { showCustomWaterDialog = true }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Custom water", tint = SilverWhite, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Daily Energy & Macro Summaries
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.navigateTo(AppDestination.NUTRITION) }
                ) {
                    Text("Nutrition", style = MaterialTheme.typography.labelMedium, color = cfg.accent)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${nutrition.calories}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SilverWhite
                    )
                    Text(
                        text = "/ ${settings.calorieTarget} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (nutrition.calories.toFloat() / settings.calorieTarget.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = StatusCompleted,
                        trackColor = Color.White.copy(alpha = 0.10f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "P: ${nutrition.proteinG.toInt()}g / ${settings.proteinTargetG}g",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGray
                    )
                }

                GlassCard(
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.navigateTo(AppDestination.CARDIO) }
                ) {
                    Text("Burn & Cardio", style = MaterialTheme.typography.labelMedium, color = StatusPartial)
                    Spacer(Modifier.height(4.dp))
                    val totalEst = workoutEstBurn + cardioEstBurn
                    Text(
                        text = "${totalEst + cardioManualBurn}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SilverWhite
                    )
                    Text(
                        text = "Est: $totalEst • Manual: $cardioManualBurn",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (cardioDuration / 45f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = StatusPartial,
                        trackColor = Color.White.copy(alpha = 0.10f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Cardio: $cardioDuration min",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistGray
                    )
                }
            }
        }

        // Self-Care Snapshot + Quick Actions
        item {
            GlassCard(
                onClick = { viewModel.navigateTo(AppDestination.PROGRESS, progressTab = 2) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Self-Care Score", style = MaterialTheme.typography.titleMedium, color = SilverWhite)
                        Text(
                            text = "$scDoneToday of $scTotal daily rituals complete",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted
                        )
                    }
                    Text(
                        text = "${((scDoneToday * 100f) / scTotal).toInt()}%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cfg.accent
                    )
                }
            }
        }

        // Quick Access Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickTile("🥗", "Meal", Modifier.weight(1f)) { viewModel.navigateTo(AppDestination.NUTRITION) }
                QuickTile("🏃", "Cardio", Modifier.weight(1f)) { viewModel.navigateTo(AppDestination.CARDIO) }
                QuickTile("✨", "Care", Modifier.weight(1f)) { viewModel.navigateTo(AppDestination.PROGRESS, progressTab = 2) }
                QuickTile("🎯", "Habits", Modifier.weight(1f)) { viewModel.navigateTo(AppDestination.PROGRESS, progressTab = 1) }
            }
        }

        // Daily Motivational Message
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "EVOLVE EVERY DAY",
                    style = MaterialTheme.typography.labelSmall,
                    color = cfg.accent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "\"$dailyQuote\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MistGray
                )
            }
        }
    }

    if (showCustomWaterDialog) {
        var amountText by remember { mutableStateOf("350") }
        AlertDialog(
            onDismissRequest = { showCustomWaterDialog = false },
            containerColor = Color(0xFF0A1426),
            title = { Text("Add Custom Water", color = SilverWhite) },
            text = {
                GlassTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = "Amount (ml)",
                    suffix = "ml",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    amountText.toIntOrNull()?.takeIf { it > 0 }?.let { viewModel.addWater(it, todayIso) }
                    showCustomWaterDialog = false
                }) { Text("Add", color = cfg.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomWaterDialog = false }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }
}

@Composable
private fun QuickTile(emoji: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlassCard(
        modifier = modifier.heightIn(min = 68.dp),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, fontSize = 20.sp)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistGray, maxLines = 1)
        }
    }
}
