package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateUtil
import com.example.data.local.FoodItem
import com.example.data.local.SeedData
import com.example.ui.AppViewModel
import com.example.ui.glass.ChartPoint
import com.example.ui.glass.GlassBarChart
import com.example.ui.glass.GlassCard
import com.example.ui.glass.GlassChip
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

@Composable
fun NutritionScreen(viewModel: AppViewModel, contentPadding: PaddingValues) {
    val cfg = LocalGlassTheme.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeDate by viewModel.activeDateIso.collectAsStateWithLifecycle()
    val meals by viewModel.activeMeals.collectAsStateWithLifecycle()
    val allMeals by viewModel.allMeals.collectAsStateWithLifecycle()
    val foods by viewModel.foods.collectAsStateWithLifecycle()

    val totals = viewModel.nutritionTotals(meals)
    val calTarget = settings.calorieTarget.coerceAtLeast(500)
    val protTarget = settings.proteinTargetG.coerceAtLeast(20)

    var selectedCategory by remember { mutableStateOf("Breakfast") }
    var searchQuery by remember { mutableStateOf("") }
    var showAddFoodDialog by remember { mutableStateOf(false) }
    var editingFood by remember { mutableStateOf<FoodItem?>(null) }
    var loggingFood by remember { mutableStateOf<FoodItem?>(null) }

    val filteredFoods = remember(foods, searchQuery) {
        if (searchQuery.isBlank()) foods else foods.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    val last7Points = remember(allMeals, activeDate) {
        DateUtil.recentDaysIso(activeDate, 7).map { d ->
            val kcal = allMeals.filter { it.dateIso == d }.sumOf { it.calories }.toFloat()
            ChartPoint(DateUtil.formatDayShort(d).take(2), kcal)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("nutrition_screen"),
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
                title = "Nutrition",
                subtitle = DateUtil.formatDisplayFull(activeDate),
                trailing = {
                    GlassPillButton(
                        text = "New Food",
                        onClick = { showAddFoodDialog = true },
                        leadingEmoji = "➕",
                        testTag = "nutrition_add_food_btn"
                    )
                }
            )
        }

        // Calorie & Protein Rings + Macros
        item {
            GlassCard(highlighted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidProgressRing(
                        progress = (totals.calories.toFloat() / calTarget).coerceIn(0f, 1f),
                        size = 104.dp,
                        strokeWidth = 9.dp,
                        accentColor = StatusCompleted
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${totals.calories}", style = MaterialTheme.typography.titleMedium, color = SilverWhite)
                            Text("/ $calTarget", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        }
                    }
                    LiquidProgressRing(
                        progress = (totals.proteinG.toFloat() / protTarget).coerceIn(0f, 1f),
                        size = 104.dp,
                        strokeWidth = 9.dp,
                        accentColor = cfg.accent
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${totals.proteinG.toInt()}g", style = MaterialTheme.typography.titleMedium, color = SilverWhite)
                            Text("Protein", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                MacroMeter("Carbs", totals.carbsG, settings.carbsTargetG.toDouble(), StatusPartial)
                Spacer(Modifier.height(6.dp))
                MacroMeter("Fat", totals.fatG, settings.fatTargetG.toDouble(), Color(0xFFA78BFA))
                Spacer(Modifier.height(6.dp))
                MacroMeter("Fibre", totals.fibreG, settings.fibreTargetG.toDouble(), StatusCompleted)
            }
        }

        // Meal Category Selector & Logged Meals
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SeedData.mealCategories.forEach { cat ->
                    GlassChip(
                        label = cat.take(6),
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val catMeals = meals.filter { it.mealCategory == selectedCategory }
        item {
            GlassCard {
                GlassSectionHeader(
                    title = selectedCategory,
                    subtitle = "${catMeals.sumOf { it.calories }} kcal • ${catMeals.sumOf { it.proteinG }.toInt()}g protein"
                )
                Spacer(Modifier.height(6.dp))
                if (catMeals.isEmpty()) {
                    Text("No foods logged for $selectedCategory yet. Pick from your food database below.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                } else {
                    catMeals.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.foodName, style = MaterialTheme.typography.bodyMedium, color = SilverWhite)
                                Text(
                                    text = "${entry.servingLabel} • ${entry.calories} kcal • P:${entry.proteinG.toInt()} C:${entry.carbsG.toInt()} F:${entry.fatG.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted
                                )
                            }
                            IconButton(onClick = { viewModel.deleteMeal(entry) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove meal", tint = StatusMissed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // 7-day Nutrition Chart
        item {
            GlassCard {
                GlassSectionHeader("7-Day Calorie History", "Daily intake trend")
                Spacer(Modifier.height(10.dp))
                GlassBarChart(points = last7Points, unitSuffix = "kcal", accentColor = StatusCompleted)
            }
        }

        // Custom Food Database
        item {
            GlassSectionHeader("Food Database", "Tap any food to log to $selectedCategory")
            Spacer(Modifier.height(6.dp))
            GlassTextField(value = searchQuery, onValueChange = { searchQuery = it }, label = "Search foods")
        }

        items(filteredFoods, key = { it.id }) { food ->
            GlassCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(12.dp),
                onClick = { loggingFood = food }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(food.name, style = MaterialTheme.typography.titleSmall, color = SilverWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${food.servingSize} • ${food.calories} kcal • P:${food.proteinG.toInt()}g C:${food.carbsG.toInt()}g F:${food.fatG.toInt()}g Fi:${food.fibreG.toInt()}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted
                        )
                    }
                    Row {
                        IconButton(onClick = { editingFood = food }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit food", tint = MistGray, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.deleteFood(food) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete food", tint = StatusMissed.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.logMeal(selectedCategory, food, 1.0) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Quick log food", tint = cfg.accent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddFoodDialog || editingFood != null) {
        FoodEditorDialog(
            initial = editingFood,
            defaultCategory = selectedCategory,
            onDismiss = { showAddFoodDialog = false; editingFood = null },
            onSave = {
                viewModel.saveFood(it)
                showAddFoodDialog = false
                editingFood = null
            }
        )
    }

    loggingFood?.let { food ->
        var servings by remember(food.id) { mutableStateOf("1") }
        AlertDialog(
            onDismissRequest = { loggingFood = null },
            containerColor = Color(0xFF0A1426),
            title = { Text("Log ${food.name}", color = SilverWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Category: $selectedCategory • ${food.servingSize}", style = MaterialTheme.typography.bodySmall, color = MistGray)
                    GlassTextField(
                        value = servings,
                        onValueChange = { servings = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = "Servings",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val qty = servings.toDoubleOrNull() ?: 1.0
                    viewModel.logMeal(selectedCategory, food, qty)
                    loggingFood = null
                }) { Text("Log", color = cfg.accent) }
            },
            dismissButton = {
                TextButton(onClick = { loggingFood = null }) { Text("Cancel", color = SlateMuted) }
            }
        )
    }
}

@Composable
private fun MacroMeter(label: String, value: Double, target: Double, color: Color) {
    val safeTarget = target.coerceAtLeast(1.0)
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistGray)
            Text("${value.toInt()} / ${target.toInt()} g", style = MaterialTheme.typography.labelSmall, color = color)
        }
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { (value / safeTarget).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = color,
            trackColor = Color.White.copy(alpha = 0.08f)
        )
    }
}

@Composable
private fun FoodEditorDialog(
    initial: FoodItem?,
    defaultCategory: String,
    onDismiss: () -> Unit,
    onSave: (FoodItem) -> Unit
) {
    val cfg = LocalGlassTheme.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var serving by remember { mutableStateOf(initial?.servingSize ?: "100g") }
    var kcal by remember { mutableStateOf(initial?.calories?.toString() ?: "") }
    var protein by remember { mutableStateOf(initial?.proteinG?.toString() ?: "0") }
    var carbs by remember { mutableStateOf(initial?.carbsG?.toString() ?: "0") }
    var fat by remember { mutableStateOf(initial?.fatG?.toString() ?: "0") }
    var fibre by remember { mutableStateOf(initial?.fibreG?.toString() ?: "0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0A1426),
        title = { Text(if (initial == null) "Add Custom Food" else "Edit Food", color = SilverWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassTextField(name, { name = it }, "Food Name")
                GlassTextField(serving, { serving = it }, "Serving Size")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(kcal, { kcal = it.filter { ch -> ch.isDigit() } }, "Calories", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    GlassTextField(protein, { protein = it.filter { ch -> ch.isDigit() || ch == '.' } }, "Protein (g)", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassTextField(carbs, { carbs = it.filter { ch -> ch.isDigit() || ch == '.' } }, "Carbs (g)", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    GlassTextField(fat, { fat = it.filter { ch -> ch.isDigit() || ch == '.' } }, "Fat (g)", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                GlassTextField(fibre, { fibre = it.filter { ch -> ch.isDigit() || ch == '.' } }, "Fibre (g)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    onSave(
                        FoodItem(
                            id = initial?.id ?: 0,
                            name = name.trim(),
                            servingSize = serving.trim().ifEmpty { "1 serving" },
                            calories = kcal.toIntOrNull() ?: 0,
                            proteinG = protein.toDoubleOrNull() ?: 0.0,
                            carbsG = carbs.toDoubleOrNull() ?: 0.0,
                            fatG = fat.toDoubleOrNull() ?: 0.0,
                            fibreG = fibre.toDoubleOrNull() ?: 0.0,
                            defaultMealCategory = initial?.defaultMealCategory ?: defaultCategory
                        )
                    )
                }
            }) { Text("Save", color = cfg.accent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = SlateMuted) }
        }
    )
}
