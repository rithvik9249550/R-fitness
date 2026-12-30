package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateUtil
import com.example.data.repository.ExportRange
import com.example.ui.AppViewModel
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassChip
import com.example.ui.glass.GlassPillButton
import com.example.ui.glass.GlassSectionHeader
import com.example.ui.glass.GlassSliderRow
import com.example.ui.glass.GlassTextField
import com.example.ui.theme.AccentPresets
import com.example.ui.theme.GradientPresets
import com.example.ui.theme.LocalGlassTheme
import com.example.ui.theme.MistGray
import com.example.ui.theme.SilverWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusMissed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@Composable
fun ProfileScreen(viewModel: AppViewModel, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg = LocalGlassTheme.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val exportPayload by viewModel.exportPayload.collectAsStateWithLifecycle()
    val exportMessage by viewModel.exportMessage.collectAsStateWithLifecycle()

    var selectedRange by remember { mutableStateOf(ExportRange.WEEK) }
    var customStart by remember { mutableStateOf(DateUtil.addDays(viewModel.todayIso, -14)) }
    var customEnd by remember { mutableStateOf(viewModel.todayIso) }
    var showMarkdownPreview by remember { mutableStateOf(false) }
    var showResetConfirm1 by remember { mutableStateOf(false) }
    var showResetConfirm2 by remember { mutableStateOf(false) }

    // Editable Profile Draft
    var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }
    var ageDraft by remember(settings.age) { mutableStateOf(settings.age.toString()) }
    var heightDraft by remember(settings.heightCm) { mutableStateOf(settings.heightCm.toString()) }
    var weightDraft by remember(settings.currentWeightKg) { mutableStateOf(settings.currentWeightKg.toString()) }
    var targetWeightDraft by remember(settings.targetWeightKg) { mutableStateOf(settings.targetWeightKg.toString()) }
    var goalDraft by remember(settings.fitnessGoal) { mutableStateOf(settings.fitnessGoal) }

    // Editable Targets Draft
    var waterDraft by remember(settings.waterTargetMl) { mutableStateOf(settings.waterTargetMl.toString()) }
    var kcalDraft by remember(settings.calorieTarget) { mutableStateOf(settings.calorieTarget.toString()) }
    var protDraft by remember(settings.proteinTargetG) { mutableStateOf(settings.proteinTargetG.toString()) }
    var restDraft by remember(settings.defaultRestSeconds) { mutableStateOf(settings.defaultRestSeconds.toString()) }
    var cigDraft by remember(settings.cigaretteMaxPerDay) { mutableStateOf(settings.cigaretteMaxPerDay.toString()) }
    var studyDraft by remember(settings.studyTargetMin) { mutableStateOf(settings.studyTargetMin.toString()) }
    var screenDraft by remember(settings.screenTimeLimitMin) { mutableStateOf(settings.screenTimeLimitMin.toString()) }

    // Zero-permission Android Photo Picker for custom gallery background
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.updateSettings { it.copy(backgroundImageUri = uri.toString()) }
        }
    }

    // SAF Backup Export & Import
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val payload = (context.applicationContext as com.example.RFitnessApp)
                    .container.exportImportEngine.generateExport(ExportRange.ALL)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(payload.jsonString.toByteArray()) }
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (!json.isNullOrBlank()) {
                    viewModel.importBackupJson(json)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_screen"),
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
                title = "Profile & Studio",
                subtitle = "100% offline • Private local storage"
            )
        }

        // Export for ChatGPT Card
        item {
            GlassCard(highlighted = true, testTag = "chatgpt_export_card") {
                GlassSectionHeader("Export for ChatGPT", "Structured JSON + readable Markdown summary")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExportRange.entries.forEach { range ->
                        GlassChip(range.label, selected = selectedRange == range, onClick = { selectedRange = range })
                    }
                }
                if (selectedRange == ExportRange.CUSTOM) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassTextField(customStart, { customStart = it }, "Start (YYYY-MM-DD)", Modifier.weight(1f))
                        GlassTextField(customEnd, { customEnd = it }, "End (YYYY-MM-DD)", Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillButton(
                        text = "Share JSON",
                        onClick = { viewModel.shareExportJson(selectedRange, customStart, customEnd) },
                        leadingEmoji = "🤖",
                        modifier = Modifier.weight(1f),
                        testTag = "export_chatgpt_json_btn"
                    )
                    GlassPillButton(
                        text = "Markdown",
                        onClick = {
                            viewModel.buildExport(selectedRange, customStart, customEnd)
                            showMarkdownPreview = true
                        },
                        primary = false,
                        leadingEmoji = "📝",
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Never uploads automatically — you choose where to share via Android.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted
                )
            }
        }

        // Liquid Glass Studio Customization
        item {
            GlassCard {
                GlassSectionHeader("Liquid Glass Studio", "Customize theme, blur, glow & motion")
                Spacer(Modifier.height(10.dp))
                Text("Background Gradient", style = MaterialTheme.typography.labelSmall, color = MistGray)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GradientPresets.forEach { preset ->
                        val selected = settings.gradientId == preset.id
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.verticalGradient(listOf(preset.topColor, preset.midColor, preset.auraColor.copy(alpha = 0.7f))))
                                    .border(if (selected) 2.dp else 1.dp, if (selected) cfg.accent else Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                                    .clickable { viewModel.updateSettings { it.copy(gradientId = preset.id) } }
                            )
                            Text(preset.label.split(" ").first(), style = MaterialTheme.typography.labelSmall, color = if (selected) SilverWhite else SlateMuted)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillButton(
                        text = "Gallery Wallpaper",
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        primary = false,
                        leadingEmoji = "🖼️",
                        modifier = Modifier.weight(1f)
                    )
                    if (settings.backgroundImageUri.isNotBlank()) {
                        GlassPillButton(
                            text = "Clear",
                            onClick = { viewModel.updateSettings { it.copy(backgroundImageUri = "") } },
                            primary = false
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Accent Color", style = MaterialTheme.typography.labelSmall, color = MistGray)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPresets.forEach { preset ->
                        val selected = settings.accentId == preset.id
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.updateSettings { it.copy(accentId = preset.id) } },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(preset.primary)
                                    .border(if (selected) 2.dp else 0.dp, SilverWhite, CircleShape)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                GlassSliderRow("Background Blur", "${settings.backgroundBlur.toInt()} dp", settings.backgroundBlur, 0f..40f, { v ->
                    viewModel.updateSettings { it.copy(backgroundBlur = v) }
                })
                GlassSliderRow("Background Darkness", "${(settings.backgroundDarkness * 100).toInt()}%", settings.backgroundDarkness, 0.1f..0.9f, { v ->
                    viewModel.updateSettings { it.copy(backgroundDarkness = v) }
                })
                GlassSliderRow("Glass Transparency", "${(settings.glassTransparency * 100).toInt()}%", settings.glassTransparency, 0.04f..0.28f, { v ->
                    viewModel.updateSettings { it.copy(glassTransparency = v) }
                })
                GlassSliderRow("Glow Intensity", "${(settings.glowIntensity * 100).toInt()}%", settings.glowIntensity, 0f..1f, { v ->
                    viewModel.updateSettings { it.copy(glowIntensity = v) }
                })
                Spacer(Modifier.height(6.dp))
                ToggleRow("Animations Enabled", "Smooth 60–120 Hz transitions & particle aura", settings.animationsEnabled) { on ->
                    viewModel.updateSettings { it.copy(animationsEnabled = on) }
                }
                ToggleRow("Gyroscope Parallax", "Tilt-reactive glow & reflections with fallback", settings.gyroscopeEnabled) { on ->
                    viewModel.updateSettings { it.copy(gyroscopeEnabled = on) }
                }
            }
        }

        // Personal Profile Metrics
        item {
            GlassCard {
                GlassSectionHeader("Personal Metrics")
                Spacer(Modifier.height(8.dp))
                GlassTextField(nameDraft, { nameDraft = it }, "Name")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(ageDraft, { ageDraft = it.filter { c -> c.isDigit() } }, "Age", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    GlassTextField(heightDraft, { heightDraft = it.filter { c -> c.isDigit() || c == '.' } }, "Height", Modifier.weight(1f), suffix = "cm", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(weightDraft, { weightDraft = it.filter { c -> c.isDigit() || c == '.' } }, "Weight", Modifier.weight(1f), suffix = "kg", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    GlassTextField(targetWeightDraft, { targetWeightDraft = it.filter { c -> c.isDigit() || c == '.' } }, "Target", Modifier.weight(1f), suffix = "kg", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Spacer(Modifier.height(8.dp))
                GlassTextField(goalDraft, { goalDraft = it }, "Fitness Goal")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillButton(
                        text = "Save Profile",
                        onClick = {
                            val w = weightDraft.toDoubleOrNull() ?: settings.currentWeightKg
                            viewModel.updateSettings {
                                it.copy(
                                    userName = nameDraft.ifBlank { "Athlete" },
                                    age = ageDraft.toIntOrNull() ?: it.age,
                                    heightCm = heightDraft.toDoubleOrNull() ?: it.heightCm,
                                    currentWeightKg = w,
                                    targetWeightKg = targetWeightDraft.toDoubleOrNull() ?: it.targetWeightKg,
                                    fitnessGoal = goalDraft
                                )
                            }
                            viewModel.logBodyWeight(w)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Split Start Day & Editable Daily Targets
        item {
            GlassCard {
                GlassSectionHeader("Schedule & Daily Targets", "Day 1 starting weekday: ${DateUtil.weekdayName(settings.startingWeekday)}")
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        Calendar.MONDAY to "Mon",
                        Calendar.SUNDAY to "Sun",
                        Calendar.TUESDAY to "Tue",
                        Calendar.WEDNESDAY to "Wed",
                        Calendar.THURSDAY to "Thu",
                        Calendar.FRIDAY to "Fri",
                        Calendar.SATURDAY to "Sat"
                    ).forEach { (dayConst, label) ->
                        GlassChip(
                            label = label,
                            selected = settings.startingWeekday == dayConst,
                            onClick = { viewModel.updateSettings { it.copy(startingWeekday = dayConst) } }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(waterDraft, { waterDraft = it.filter { c -> c.isDigit() } }, "Water", Modifier.weight(1f), suffix = "ml", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    GlassTextField(kcalDraft, { kcalDraft = it.filter { c -> c.isDigit() } }, "Calories", Modifier.weight(1f), suffix = "kcal", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(protDraft, { protDraft = it.filter { c -> c.isDigit() } }, "Protein", Modifier.weight(1f), suffix = "g", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    GlassTextField(restDraft, { restDraft = it.filter { c -> c.isDigit() } }, "Rest Timer", Modifier.weight(1f), suffix = "s", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(cigDraft, { cigDraft = it.filter { c -> c.isDigit() } }, "Cig <", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    GlassTextField(studyDraft, { studyDraft = it.filter { c -> c.isDigit() } }, "Study", Modifier.weight(1f), suffix = "m", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    GlassTextField(screenDraft, { screenDraft = it.filter { c -> c.isDigit() } }, "Screen", Modifier.weight(1f), suffix = "m", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Spacer(Modifier.height(10.dp))
                GlassPillButton(
                    text = "Save Targets",
                    onClick = {
                        viewModel.updateSettings {
                            it.copy(
                                waterTargetMl = waterDraft.toIntOrNull()?.coerceAtLeast(500) ?: it.waterTargetMl,
                                calorieTarget = kcalDraft.toIntOrNull()?.coerceAtLeast(800) ?: it.calorieTarget,
                                proteinTargetG = protDraft.toIntOrNull()?.coerceAtLeast(20) ?: it.proteinTargetG,
                                defaultRestSeconds = restDraft.toIntOrNull()?.coerceIn(15, 300) ?: it.defaultRestSeconds,
                                cigaretteMaxPerDay = cigDraft.toIntOrNull()?.coerceAtLeast(1) ?: it.cigaretteMaxPerDay,
                                studyTargetMin = studyDraft.toIntOrNull()?.coerceAtLeast(15) ?: it.studyTargetMin,
                                screenTimeLimitMin = screenDraft.toIntOrNull()?.coerceAtLeast(30) ?: it.screenTimeLimitMin
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Backup, Restore & Reset
        item {
            GlassCard {
                GlassSectionHeader("Backup, Restore & Safety", "Local JSON storage • No cloud account")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillButton(
                        text = "Backup JSON",
                        onClick = { exportBackupLauncher.launch("r_fitness_backup_${viewModel.todayIso}.json") },
                        primary = false,
                        modifier = Modifier.weight(1f)
                    )
                    GlassPillButton(
                        text = "Restore JSON",
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                        primary = false,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { showResetConfirm1 = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset All Local Data", color = StatusMissed)
                }
            }
        }
    }

    if (showMarkdownPreview) {
        AlertDialog(
            onDismissRequest = { showMarkdownPreview = false },
            containerColor = Color(0xFF0A1426),
            title = { Text("Markdown Summary Preview", color = SilverWhite) },
            text = {
                Text(
                    text = exportPayload?.markdownSummary ?: "Generating summary...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistGray
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.shareExportMarkdown(selectedRange, customStart, customEnd)
                    showMarkdownPreview = false
                }) { Text("Share .md", color = cfg.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showMarkdownPreview = false }) { Text("Close", color = SlateMuted) }
            }
        )
    }

    exportMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.clearExportMessage() },
            containerColor = Color(0xFF0A1426),
            title = { Text("Status", color = SilverWhite) },
            text = { Text(msg, color = StatusCompleted) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearExportMessage() }) { Text("OK", color = cfg.accent) }
            }
        )
    }

    if (showResetConfirm1) {
        AlertDialog(
            onDismissRequest = { showResetConfirm1 = false },
            containerColor = Color(0xFF0A1426),
            title = { Text("Reset All Data?", color = SilverWhite) },
            text = { Text("This clears all workouts, meals, water logs, cardio, habits, self-care logs, and custom settings from this device.", color = MistGray) },
            confirmButton = {
                TextButton(onClick = { showResetConfirm1 = false; showResetConfirm2 = true }) {
                    Text("Continue", color = StatusMissed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm1 = false }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }

    if (showResetConfirm2) {
        AlertDialog(
            onDismissRequest = { showResetConfirm2 = false },
            containerColor = Color(0xFF0A1426),
            title = { Text("Final Confirmation", color = StatusMissed) },
            text = { Text("Are you sure? Consider exporting a JSON backup first. This cannot be undone.", color = MistGray) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetAllData()
                    showResetConfirm2 = false
                }) { Text("Yes, Reset Everything", color = StatusMissed) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm2 = false }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val cfg = LocalGlassTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = SilverWhite)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SilverWhite,
                checkedTrackColor = cfg.accent
            )
        )
    }
}
