package com.example.data.repository

import com.example.core.CalorieEstimator
import com.example.core.DateUtil
import com.example.data.local.AchievementUnlock
import com.example.data.local.BodyMeasurement
import com.example.data.local.CardioDao
import com.example.data.local.CardioLogEntry
import com.example.data.local.CardioTypeEntity
import com.example.data.local.FoodItem
import com.example.data.local.HabitDefinition
import com.example.data.local.HabitLogEntry
import com.example.data.local.HabitSelfCareDao
import com.example.data.local.MealLogEntry
import com.example.data.local.NutritionDao
import com.example.data.local.SelfCareActivity
import com.example.data.local.SelfCareLogEntry
import com.example.data.local.SelfCareWindow
import com.example.data.local.WaterLogEntry
import com.example.data.local.XpEvent
import kotlinx.coroutines.flow.Flow

data class DailyNutritionTotals(
    val calories: Int = 0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fibreG: Double = 0.0
)

class WellnessRepository(
    private val nutritionDao: NutritionDao,
    private val cardioDao: CardioDao,
    private val hscDao: HabitSelfCareDao
) {
    // Nutrition & Water
    fun observeFoods(): Flow<List<FoodItem>> = nutritionDao.observeFoods()
    fun observeMealsByDate(dateIso: String): Flow<List<MealLogEntry>> = nutritionDao.observeMealsByDate(dateIso)
    fun observeAllMeals(): Flow<List<MealLogEntry>> = nutritionDao.observeAllMeals()
    fun observeWaterByDate(dateIso: String): Flow<List<WaterLogEntry>> = nutritionDao.observeWaterByDate(dateIso)
    fun observeAllWater(): Flow<List<WaterLogEntry>> = nutritionDao.observeAllWater()

    suspend fun saveFood(item: FoodItem) = nutritionDao.upsertFood(item)
    suspend fun deleteFood(item: FoodItem) = nutritionDao.deleteFood(item)

    suspend fun logMeal(
        dateIso: String,
        category: String,
        food: FoodItem,
        servings: Double
    ) {
        val factor = servings.coerceAtLeast(0.1)
        nutritionDao.insertMeal(
            MealLogEntry(
                dateIso = dateIso,
                mealCategory = category,
                foodName = food.name,
                servingLabel = "${if (factor % 1.0 == 0.0) factor.toInt() else String.format("%.1f", factor)} × ${food.servingSize}",
                servings = factor,
                calories = (food.calories * factor).toInt(),
                proteinG = food.proteinG * factor,
                carbsG = food.carbsG * factor,
                fatG = food.fatG * factor,
                fibreG = food.fibreG * factor
            )
        )
        awardXpOnce("meal_log_$dateIso", dateIso, "NUTRITION", 20, "Logged daily nutrition")
    }

    suspend fun logCustomMeal(entry: MealLogEntry) {
        nutritionDao.insertMeal(entry)
        awardXpOnce("meal_log_${entry.dateIso}", entry.dateIso, "NUTRITION", 20, "Logged daily nutrition")
    }

    suspend fun deleteMeal(entry: MealLogEntry) = nutritionDao.deleteMeal(entry)

    suspend fun addWater(dateIso: String, amountMl: Int, targetMl: Int) {
        if (amountMl <= 0) return
        nutritionDao.insertWater(WaterLogEntry(dateIso = dateIso, amountMl = amountMl))
        val total = nutritionDao.getWaterInRange(dateIso, dateIso).sumOf { it.amountMl }
        if (total >= targetMl && targetMl > 0) {
            awardXpOnce("water_goal_$dateIso", dateIso, "WATER", 35, "Hit daily water target")
            checkAndUnlockAchievements(dateIso)
        }
    }

    suspend fun deleteWater(entry: WaterLogEntry) = nutritionDao.deleteWater(entry)

    // Cardio
    fun observeCardioTypes(): Flow<List<CardioTypeEntity>> = cardioDao.observeCardioTypes()
    fun observeCardioByDate(dateIso: String): Flow<List<CardioLogEntry>> = cardioDao.observeCardioByDate(dateIso)
    fun observeAllCardio(): Flow<List<CardioLogEntry>> = cardioDao.observeAllCardio()

    suspend fun addCardioType(name: String, emoji: String) {
        cardioDao.insertCardioType(CardioTypeEntity(name = name.trim(), emoji = emoji.ifBlank { "🔥" }, isCustom = true))
    }

    suspend fun logCardio(
        dateIso: String,
        type: String,
        durationMin: Int,
        distanceKm: Double,
        intensity: String,
        bodyWeightKg: Double,
        manualCalories: Int?,
        notes: String
    ) {
        val est = CalorieEstimator.estimateCardioCalories(type, bodyWeightKg, durationMin, intensity, distanceKm)
        cardioDao.insertCardioLog(
            CardioLogEntry(
                dateIso = dateIso,
                cardioType = type,
                durationMinutes = durationMin.coerceAtLeast(1),
                distanceKm = distanceKm.coerceAtLeast(0.0),
                intensity = intensity,
                estimatedCalories = est,
                manualCalories = manualCalories?.takeIf { it > 0 },
                notes = notes.trim()
            )
        )
        awardXpOnce("cardio_$dateIso", dateIso, "CARDIO", 60, "Completed $type cardio")
        checkAndUnlockAchievements(dateIso)
    }

    suspend fun deleteCardio(entry: CardioLogEntry) = cardioDao.deleteCardioLog(entry)

    // Habits
    fun observeHabits(): Flow<List<HabitDefinition>> = hscDao.observeHabits()
    fun observeHabitLogsByDate(dateIso: String): Flow<List<HabitLogEntry>> = hscDao.observeHabitLogsByDate(dateIso)
    fun observeAllHabitLogs(): Flow<List<HabitLogEntry>> = hscDao.observeAllHabitLogs()

    suspend fun saveHabit(habit: HabitDefinition) = hscDao.upsertHabit(habit)
    suspend fun deleteHabit(habit: HabitDefinition) = hscDao.deleteHabit(habit)

    /**
     * Logs a habit value and returns a celebratory message tag if a supportive milestone was hit.
     */
    suspend fun updateHabitLog(
        habit: HabitDefinition,
        dateIso: String,
        value: Double,
        completed: Boolean,
        notes: String = ""
    ): String? {
        val existing = hscDao.getHabitLog(habit.id, dateIso)
        hscDao.upsertHabitLog(
            HabitLogEntry(
                id = existing?.id ?: 0,
                habitId = habit.id,
                dateIso = dateIso,
                value = value.coerceAtLeast(0.0),
                completed = completed,
                notes = notes
            )
        )
        if (completed) {
            val isStudy = habit.specialType == "STUDY"
            val isCig = habit.specialType == "CIGARETTE"
            val isAlcohol = habit.specialType == "ALCOHOL"
            awardXpOnce(
                key = "habit_${habit.id}_$dateIso",
                dateIso = dateIso,
                source = if (isStudy) "STUDY" else "HABIT",
                points = if (isStudy) 45 else 25,
                description = "Achieved ${habit.name} goal"
            )
            return when {
                isCig -> "CIG_MILESTONE"
                isStudy -> "STUDY_BURST"
                isAlcohol -> "ALCOHOL_FREE"
                else -> null
            }
        }
        return null
    }

    // Self-Care
    fun observeWindows(): Flow<List<SelfCareWindow>> = hscDao.observeWindows()
    fun observeActivities(): Flow<List<SelfCareActivity>> = hscDao.observeActivities()
    fun observeSelfCareLogsByDate(dateIso: String): Flow<List<SelfCareLogEntry>> = hscDao.observeSelfCareLogsByDate(dateIso)
    fun observeAllSelfCareLogs(): Flow<List<SelfCareLogEntry>> = hscDao.observeAllSelfCareLogs()

    suspend fun saveWindow(window: SelfCareWindow) = hscDao.upsertWindow(window)
    suspend fun deleteWindow(window: SelfCareWindow) = hscDao.deleteWindow(window)

    suspend fun saveActivity(activity: SelfCareActivity) = hscDao.upsertActivity(activity)
    suspend fun deleteActivity(activity: SelfCareActivity) = hscDao.deleteActivity(activity)

    suspend fun moveActivityOrder(activity: SelfCareActivity, delta: Int, all: List<SelfCareActivity>) {
        val sameWindow = all.filter { it.windowId == activity.windowId }.sortedBy { it.sortOrder }.toMutableList()
        val idx = sameWindow.indexOfFirst { it.id == activity.id }
        val target = (idx + delta).coerceIn(0, sameWindow.lastIndex)
        if (idx == -1 || idx == target) return
        val item = sameWindow.removeAt(idx)
        sameWindow.add(target, item)
        sameWindow.forEachIndexed { i, act ->
            hscDao.upsertActivity(act.copy(sortOrder = i))
        }
    }

    /**
     * Toggles a self-care activity completion and returns a celebration event token when hitting milestones.
     */
    suspend fun toggleSelfCareActivity(
        activity: SelfCareActivity,
        dateIso: String
    ): String? {
        val existing = hscDao.getSelfCareLog(activity.id, dateIso)
        val nextDone = !(existing?.completed ?: false)
        hscDao.upsertSelfCareLog(
            SelfCareLogEntry(
                id = existing?.id ?: 0,
                activityId = activity.id,
                dateIso = dateIso,
                completed = nextDone,
                completedAtMillis = System.currentTimeMillis()
            )
        )
        if (!nextDone) return null

        awardXpOnce(
            key = "sc_act_${activity.id}_$dateIso",
            dateIso = dateIso,
            source = "SELF_CARE",
            points = 12,
            description = "Self-care: ${activity.title}"
        )

        val allActivities = hscDao.getAllActivities()
        val logsToday = hscDao.getSelfCareLogsInRange(dateIso, dateIso).filter { it.completed }.map { it.activityId }.toSet()
        val windowActivities = allActivities.filter { it.windowId == activity.windowId }
        val windowComplete = windowActivities.isNotEmpty() && windowActivities.all { it.id in logsToday }
        val allComplete = allActivities.isNotEmpty() && allActivities.all { it.id in logsToday }

        if (allComplete) {
            awardXpOnce("sc_all_$dateIso", dateIso, "SELF_CARE", 80, "Completed all daily self-care!")
            checkAndUnlockAchievements(dateIso)
            return "FULL_SELFCARE_AURA"
        }
        if (windowComplete) {
            val win = hscDao.getAllWindows().firstOrNull { it.id == activity.windowId }
            awardXpOnce("sc_win_${activity.windowId}_$dateIso", dateIso, "SELF_CARE", 25, "Completed ${win?.name ?: "routine"}")
            return "WINDOW_COMPLETE"
        }
        return null
    }

    fun calculateSelfCareStreak(activities: List<SelfCareActivity>, logs: List<SelfCareLogEntry>, todayIso: String): Int {
        if (activities.isEmpty()) return 0
        val threshold = maxOf(1, (activities.size * 0.7).toInt())
        val doneByDate = logs.filter { it.completed }.groupBy { it.dateIso }.mapValues { it.value.size }
        var streak = 0
        var cursor = todayIso
        if ((doneByDate[cursor] ?: 0) < threshold) {
            cursor = DateUtil.addDays(cursor, -1)
        }
        repeat(365) {
            if ((doneByDate[cursor] ?: 0) >= threshold) {
                streak++
                cursor = DateUtil.addDays(cursor, -1)
            } else return streak
        }
        return streak
    }

    // Measurements
    fun observeMeasurements(): Flow<List<BodyMeasurement>> = hscDao.observeMeasurements()
    suspend fun logBodyWeight(dateIso: String, weightKg: Double, notes: String = "") {
        if (weightKg <= 0.0) return
        hscDao.upsertMeasurement(BodyMeasurement(dateIso = dateIso, weightKg = weightKg, notes = notes))
    }

    // XP & Achievements
    fun observeXpEvents(): Flow<List<XpEvent>> = hscDao.observeXpEvents()
    fun observeAchievements(): Flow<List<AchievementUnlock>> = hscDao.observeAchievements()

    suspend fun awardXpOnce(key: String, dateIso: String, source: String, points: Int, description: String) {
        if (hscDao.getXpByKey(key) != null) return
        hscDao.insertXp(
            XpEvent(eventKey = key, dateIso = dateIso, source = source, points = points, description = description)
        )
    }

    suspend fun checkAndUnlockAchievements(todayIso: String) {
        val unlocks = mutableListOf<Triple<String, String, String>>()
        val allWater = nutritionDao.getWaterInRange(DateUtil.addDays(todayIso, -30), todayIso)
        if (allWater.isNotEmpty()) {
            unlocks.add(Triple("first_drop", "Hydration Awakened", "💧"))
        }
        val allCardio = cardioDao.getCardioInRange(DateUtil.addDays(todayIso, -365), todayIso)
        if (allCardio.isNotEmpty()) {
            unlocks.add(Triple("first_cardio", "Pulse Unleashed", "🏃"))
        }
        val scActivities = hscDao.getAllActivities()
        val scLogs = hscDao.getSelfCareLogsInRange(DateUtil.addDays(todayIso, -40), todayIso)
        val scStreak = calculateSelfCareStreak(scActivities, scLogs, todayIso)
        if (scStreak >= 7) {
            unlocks.add(Triple("sc_7", "7-Day Aura Streak", "✨"))
        }
        if (scStreak >= 30) {
            unlocks.add(Triple("sc_30", "30-Day Transformation", "👑"))
        }
        unlocks.forEach { (id, title, emoji) ->
            if (hscDao.getAchievement(id) == null) {
                hscDao.insertAchievement(
                    AchievementUnlock(
                        badgeId = id,
                        title = title,
                        description = "Earned through disciplined daily consistency.",
                        emoji = emoji,
                        unlockedDateIso = todayIso
                    )
                )
            }
        }
    }

    // Range helpers for export
    suspend fun getMealsInRange(startIso: String, endIso: String) = nutritionDao.getMealsInRange(startIso, endIso)
    suspend fun getWaterInRange(startIso: String, endIso: String) = nutritionDao.getWaterInRange(startIso, endIso)
    suspend fun getCardioInRange(startIso: String, endIso: String) = cardioDao.getCardioInRange(startIso, endIso)
    suspend fun getHabitLogsInRange(startIso: String, endIso: String) = hscDao.getHabitLogsInRange(startIso, endIso)
    suspend fun getAllHabits() = hscDao.getAllHabits()
    suspend fun getSelfCareLogsInRange(startIso: String, endIso: String) = hscDao.getSelfCareLogsInRange(startIso, endIso)
    suspend fun getAllSelfCareActivities() = hscDao.getAllActivities()
    suspend fun getAllSelfCareWindows() = hscDao.getAllWindows()
    suspend fun getMeasurementsInRange(startIso: String, endIso: String) = hscDao.getMeasurementsInRange(startIso, endIso)

    fun nutritionTotals(meals: List<MealLogEntry>): DailyNutritionTotals = DailyNutritionTotals(
        calories = meals.sumOf { it.calories },
        proteinG = meals.sumOf { it.proteinG },
        carbsG = meals.sumOf { it.carbsG },
        fatG = meals.sumOf { it.fatG },
        fibreG = meals.sumOf { it.fibreG }
    )
}
