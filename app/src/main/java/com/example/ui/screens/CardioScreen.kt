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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.CalorieEstimator
import com.example.core.DateUtil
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
import com.example.ui.theme.StatusMissed
import com.example.ui.theme.StatusPartial

@Composable
fun CardioScreen(viewModel: AppViewModel, contentPadding: PaddingValues) {
    val cfg = LocalGlassTheme.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeDate by viewModel.activeDateIso.collectAsStateWithLifecycle()
    val cardioTypes by viewModel.cardioTypes.collectAsStateWithLifecycle()
    val allCardio by viewModel.allCardio.collectAsStateWithLifecycle()

    var selectedType by remember { mutableStateOf("Running") }
    var durationText by remember { mutableStateOf("30") }
    var distanceText by remember { mutableStateOf("4.0") }
    var intensity by remember { mutableStateOf("Moderate") }
    var manualCalText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showAddTypeDialog by remember { mutableStateOf(false) }

    val estCalories = remember(selectedType, durationText, distanceText, intensity, settings.currentWeightKg) {
        CalorieEstimator.estimateCardioCalories(
            cardioTypeName = selectedType,
            bodyWeightKg = settings.currentWeightKg,
            durationMinutes = durationText.toIntOrNull() ?: 0,
            intensity = intensity,
            distanceKm = distanceText.toDoubleOrNull() ?: 0.0
        )
    }

    val last7Points = remember(allCardio, activeDate) {
        DateUtil.recentDaysIso(activeDate, 7).map { d ->
            val mins = allCardio.filter { it.dateIso == d }.sumOf { it.durationMinutes }.toFloat()
            ChartPoint(DateUtil.formatDayShort(d).take(2), mins)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("cardio_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassSectionHeader(
                title = "Cardio Tracker",
                subtitle = DateUtil.formatDisplayFull(activeDate),
                trailing = {
                    GlassPillButton(
                        text = "Custom",
                        onClick = { showAddTypeDialog = true },
                        primary = false,
                        leadingEmoji = "➕"
                    )
                }
            )
        }

        // Logger Card
        item {
            GlassCard(highlighted = true) {
                Text("Activity Type", style = MaterialTheme.typography.labelMedium, color = SlateMuted)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cardioTypes.forEach { t ->
                        GlassChip(
                            label = t.name,
                            emoji = t.emoji,
                            selected = selectedType == t.name,
                            onClick = { selectedType = t.name }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                        label = "Duration",
                        suffix = "min",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    GlassTextField(
                        value = distanceText,
                        onValueChange = { distanceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = "Distance",
                        suffix = "km",
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Low", "Moderate", "High").forEach { lvl ->
                        GlassChip(
                            label = lvl,
                            selected = intensity == lvl,
                            onClick = { intensity = lvl },
                            accentColor = if (lvl == "High") StatusPartial else cfg.accent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                GlassTextField(
                    value = manualCalText,
                    onValueChange = { manualCalText = it.filter { ch -> ch.isDigit() } },
                    label = "Manual calories override (optional)",
                    suffix = "kcal",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Estimated burn (MET formula): ~$estCalories kcal" +
                        if (manualCalText.toIntOrNull() != null) " • Will save manual override: ${manualCalText} kcal" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = cfg.accent
                )
                Spacer(Modifier.height(8.dp))
                GlassTextField(value = notes, onValueChange = { notes = it }, label = "Notes (optional)")
                Spacer(Modifier.height(12.dp))
                GlassPillButton(
                    text = "Log Cardio Session",
                    onClick = {
                        val dur = durationText.toIntOrNull() ?: return@GlassPillButton
                        if (dur <= 0) return@GlassPillButton
                        viewModel.logCardio(
                            type = selectedType,
                            durationMin = dur,
                            distanceKm = distanceText.toDoubleOrNull() ?: 0.0,
                            intensity = intensity,
                            manualCalories = manualCalText.toIntOrNull(),
                            notes = notes
                        )
                        manualCalText = ""
                        notes = ""
                    },
                    leadingEmoji = "🔥",
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "cardio_log_btn"
                )
            }
        }

        // Weekly chart
        item {
            GlassCard {
                GlassSectionHeader("7-Day Cardio Minutes", "Active conditioning")
                Spacer(Modifier.height(10.dp))
                GlassBarChart(points = last7Points, unitSuffix = "min", accentColor = StatusPartial)
            }
        }

        item {
            GlassSectionHeader("History", "${allCardio.size} total sessions")
        }

        if (allCardio.isEmpty()) {
            item {
                GlassCard {
                    Text("No cardio sessions logged yet. Start with a quick walk, run, or cycling session above.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                }
            }
        } else {
            items(allCardio, key = { it.id }) { entry ->
                GlassCard(cornerRadius = 18.dp, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${entry.cardioType} • ${entry.durationMinutes} min",
                                style = MaterialTheme.typography.titleSmall,
                                color = SilverWhite
                            )
                            Text(
                                text = "${DateUtil.formatDisplayShort(entry.dateIso)} • ${entry.intensity}" +
                                    if (entry.distanceKm > 0) " • ${entry.distanceKm} km" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                            Text(
                                text = if (entry.manualCalories != null) "Manual / Measured: ${entry.manualCalories} kcal (Est: ${entry.estimatedCalories})"
                                else "Estimated: ${entry.estimatedCalories} kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusPartial
                            )
                            if (entry.notes.isNotBlank()) {
                                Text(entry.notes, style = MaterialTheme.typography.bodySmall, color = MistGray)
                            }
                        }
                        IconButton(onClick = { viewModel.deleteCardio(entry) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete cardio", tint = StatusMissed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddTypeDialog) {
        var name by remember { mutableStateOf("") }
        var emoji by remember { mutableStateOf("⚡") }
        AlertDialog(
            onDismissRequest = { showAddTypeDialog = false },
            containerColor = Color(0xFF0A1426),
            title = { Text("Add Custom Cardio Type", color = SilverWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(name, { name = it }, "Activity Name (e.g. Jump Rope)")
                    GlassTextField(emoji, { emoji = it }, "Emoji")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.addCardioType(name, emoji)
                        selectedType = name.trim()
                    }
                    showAddTypeDialog = false
                }) { Text("Add", color = cfg.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showAddTypeDialog = false }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }
}
