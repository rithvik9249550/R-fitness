package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateUtil
import com.example.data.local.SeedData
import com.example.data.local.SelfCareActivity
import com.example.data.local.SelfCareWindow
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

@Composable
fun SelfCareSection(viewModel: AppViewModel, bottomInset: Dp) {
    val cfg = LocalGlassTheme.current
    val activeDate by viewModel.activeDateIso.collectAsStateWithLifecycle()
    val windows by viewModel.selfCareWindows.collectAsStateWithLifecycle()
    val activities by viewModel.selfCareActivities.collectAsStateWithLifecycle()
    val allLogs by viewModel.allSelfCareLogs.collectAsStateWithLifecycle()

    var showWindowDialog by remember { mutableStateOf(false) }
    var editingWindow by remember { mutableStateOf<SelfCareWindow?>(null) }
    var showActivityDialog by remember { mutableStateOf(false) }
    var targetWindowIdForNewActivity by remember { mutableStateOf<Long?>(null) }

    val todayDoneIds = remember(allLogs, activeDate) {
        allLogs.filter { it.dateIso == activeDate && it.completed }.map { it.activityId }.toSet()
    }
    val totalCount = activities.size.coerceAtLeast(1)
    val doneCount = activities.count { it.id in todayDoneIds }
    val scorePct = ((doneCount * 100f) / totalCount).toInt()
    val scStreak = remember(activities, allLogs, activeDate) { viewModel.selfCareStreak() }

    val mostConsistent = remember(activities, allLogs) {
        val counts = allLogs.filter { it.completed }.groupBy { it.activityId }.mapValues { it.value.size }
        activities.maxByOrNull { counts[it.id] ?: 0 }?.title ?: "Start today"
    }

    val weekSet = remember(activeDate) { DateUtil.recentDaysIso(activeDate, 7).toSet() }
    val monthSet = remember(activeDate) { DateUtil.recentDaysIso(activeDate, 30).toSet() }
    val weekPct = ((allLogs.count { it.dateIso in weekSet && it.completed } * 100f) / (totalCount * 7)).toInt().coerceIn(0, 100)
    val monthPct = ((allLogs.count { it.dateIso in monthSet && it.completed } * 100f) / (totalCount * 30)).toInt().coerceIn(0, 100)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomInset + 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Score Hero
        item {
            GlassCard(highlighted = scorePct == 100, accentColor = if (scorePct == 100) StatusCompleted else cfg.accent) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SELF-CARE SCORE", style = MaterialTheme.typography.labelSmall, color = cfg.accent)
                        Text("$doneCount / ${activities.size} Done", style = MaterialTheme.typography.headlineMedium, color = SilverWhite)
                        Text("Streak: ${scStreak}d • Week: $weekPct% • Month: $monthPct%", style = MaterialTheme.typography.bodySmall, color = MistGray)
                        Text("Most consistent: $mostConsistent", style = MaterialTheme.typography.labelSmall, color = StatusCompleted)
                    }
                    LiquidProgressRing(progress = doneCount.toFloat() / totalCount, size = 86.dp, strokeWidth = 8.dp) {
                        Text("$scorePct%", style = MaterialTheme.typography.titleMedium, color = SilverWhite)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillButton(
                        text = "New Window",
                        onClick = { editingWindow = null; showWindowDialog = true },
                        primary = false,
                        modifier = Modifier.weight(1f)
                    )
                    GlassPillButton(
                        text = "Add Activity",
                        onClick = {
                            targetWindowIdForNewActivity = windows.firstOrNull()?.id
                            showActivityDialog = true
                        },
                        leadingEmoji = "✨",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Custom Time Windows + Activities
        items(windows, key = { it.id }) { window ->
            val winActivities = activities.filter { it.windowId == window.id }.sortedBy { it.sortOrder }
            val winDone = winActivities.count { it.id in todayDoneIds }
            val winAllDone = winActivities.isNotEmpty() && winDone == winActivities.size

            GlassCard(
                highlighted = winAllDone,
                accentColor = if (winAllDone) StatusCompleted else cfg.accent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(window.name, style = MaterialTheme.typography.titleMedium, color = SilverWhite)
                        Text(
                            text = "${DateUtil.formatClockWindow(window.startHour, window.startMinute, window.endHour, window.endMinute)} • $winDone/${winActivities.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (winAllDone) StatusCompleted else cfg.accent
                        )
                    }
                    Row {
                        IconButton(onClick = { editingWindow = window; showWindowDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit window", tint = MistGray, modifier = Modifier.size(18.dp))
                        }
                        if (windows.size > 1) {
                            IconButton(onClick = { viewModel.deleteSelfCareWindow(window) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete window", tint = StatusMissed.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (winActivities.isEmpty()) {
                    Text("No activities assigned yet.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                } else {
                    winActivities.forEachIndexed { idx, act ->
                        val done = act.id in todayDoneIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { viewModel.toggleSelfCareActivity(act) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (done) StatusCompleted else Color.White.copy(alpha = 0.08f))
                                        .border(1.5.dp, if (done) Color.White else cfg.accent.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) Icon(Icons.Rounded.Check, contentDescription = "Done", tint = ObsidianBlack, modifier = Modifier.size(16.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(act.title, style = MaterialTheme.typography.bodyMedium, color = if (done) StatusCompleted else SilverWhite)
                                Text(act.category, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            }
                            IconButton(onClick = { viewModel.moveSelfCareActivity(act, -1) }, enabled = idx > 0) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) MistGray else SlateMuted.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { viewModel.moveSelfCareActivity(act, 1) }, enabled = idx < winActivities.lastIndex) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = if (idx < winActivities.lastIndex) MistGray else SlateMuted.copy(alpha = 0.3f), modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { viewModel.deleteSelfCareActivity(act) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete activity", tint = StatusMissed.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWindowDialog) {
        val w = editingWindow
        var name by remember(w) { mutableStateOf(w?.name ?: "") }
        var startH by remember(w) { mutableStateOf((w?.startHour ?: 7).toString()) }
        var endH by remember(w) { mutableStateOf((w?.endHour ?: 10).toString()) }
        AlertDialog(
            onDismissRequest = { showWindowDialog = false },
            containerColor = Color(0xFF0A1426),
            title = { Text(if (w == null) "New Time Window" else "Edit Time Window", color = SilverWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(name, { name = it }, "Window Name (e.g. Pre-Bed)")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassTextField(startH, { startH = it.filter { c -> c.isDigit() } }, "Start Hr (0-23)", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                        GlassTextField(endH, { endH = it.filter { c -> c.isDigit() } }, "End Hr (1-24)", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveSelfCareWindow(
                            SelfCareWindow(
                                id = w?.id ?: 0,
                                name = name.trim(),
                                startHour = (startH.toIntOrNull() ?: 7).coerceIn(0, 23),
                                endHour = (endH.toIntOrNull() ?: 10).coerceIn(1, 24),
                                sortOrder = w?.sortOrder ?: windows.size
                            )
                        )
                    }
                    showWindowDialog = false
                }) { Text("Save", color = cfg.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showWindowDialog = false }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }

    if (showActivityDialog && windows.isNotEmpty()) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(SeedData.selfCareCategories.first()) }
        var chosenWinId by remember(targetWindowIdForNewActivity) {
            mutableStateOf(targetWindowIdForNewActivity ?: windows.first().id)
        }
        AlertDialog(
            onDismissRequest = { showActivityDialog = false },
            containerColor = Color(0xFF0A1426),
            title = { Text("Add Self-Care Activity", color = SilverWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(title, { title = it }, "Activity Name")
                    Text("Category", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SeedData.selfCareCategories.forEach { cat ->
                            GlassChip(cat, selected = category == cat, onClick = { category = cat })
                        }
                    }
                    Text("Assign to Window", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        windows.forEach { win ->
                            GlassChip(win.name, selected = chosenWinId == win.id, onClick = { chosenWinId = win.id })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.saveSelfCareActivity(
                            SelfCareActivity(
                                title = title.trim(),
                                category = category,
                                windowId = chosenWinId,
                                sortOrder = activities.size
                            )
                        )
                    }
                    showActivityDialog = false
                }) { Text("Add", color = cfg.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showActivityDialog = false }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }
}
