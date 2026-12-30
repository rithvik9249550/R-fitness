package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.core.DateUtil
import com.example.core.SettingsStore
import com.example.data.local.AppDatabase
import com.example.data.local.BodyMeasurement
import com.example.data.local.CardioLogEntry
import com.example.data.local.DailyWorkoutSession
import com.example.data.local.FoodItem
import com.example.data.local.HabitLogEntry
import com.example.data.local.MealLogEntry
import com.example.data.local.SelfCareLogEntry
import com.example.data.local.WaterLogEntry
import com.example.data.local.WorkoutExerciseRecord
import com.example.data.local.WorkoutSetRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class ExportRange(val label: String) {
    TODAY("Today"),
    WEEK("This Week"),
    MONTH("This Month"),
    CUSTOM("Custom Range"),
    ALL("Complete History")
}

data class ExportPayload(
    val jsonString: String,
    val markdownSummary: String,
    val fileLabel: String
)

/**
 * Fully offline structured JSON & Markdown export/import engine for ChatGPT analysis
 * and device-local backup/restore. Never sends data to any external server.
 */
class ExportImportEngine(
    private val context: Context,
    private val database: AppDatabase,
    private val settingsStore: SettingsStore
) {

    suspend fun generateExport(
        range: ExportRange,
        customStartIso: String = DateUtil.addDays(DateUtil.todayIso(), -14),
        customEndIso: String = DateUtil.todayIso()
    ): ExportPayload = withContext(Dispatchers.IO) {
        val today = DateUtil.todayIso()
        val settings = settingsStore.current()
        val (startIso, endIso) = when (range) {
            ExportRange.TODAY -> today to today
            ExportRange.WEEK -> DateUtil.startOfWeekIso(today, settings.startingWeekday) to today
            ExportRange.MONTH -> DateUtil.addDays(today, -29) to today
            ExportRange.CUSTOM -> {
                if (customStartIso <= customEndIso) customStartIso to customEndIso else customEndIso to customStartIso
            }
            ExportRange.ALL -> "2020-01-01" to DateUtil.addDays(today, 365)
        }

        val wDao = database.workoutDao()
        val nDao = database.nutritionDao()
        val cDao = database.cardioDao()
        val hDao = database.habitSelfCareDao()

        val sessions = wDao.getSessionsInRange(startIso, endIso)
        val exercises = wDao.getExercisesInRange(startIso, endIso)
        val sets = wDao.getSetsInRange(startIso, endIso)
        val prs = wDao.getAllPersonalRecords()
        val meals = nDao.getMealsInRange(startIso, endIso)
        val water = nDao.getWaterInRange(startIso, endIso)
        val cardio = cDao.getCardioInRange(startIso, endIso)
        val habits = hDao.getAllHabits()
        val habitLogs = hDao.getHabitLogsInRange(startIso, endIso)
        val scWindows = hDao.getAllWindows()
        val scActivities = hDao.getAllActivities()
        val scLogs = hDao.getSelfCareLogsInRange(startIso, endIso)
        val measurements = hDao.getMeasurementsInRange(startIso, endIso)
        val foods = nDao.getAllFoods()

        val exBySession = exercises.groupBy { it.sessionId }
        val setsByEx = sets.groupBy { it.exerciseRecordId }
        val habitById = habits.associateBy { it.id }
        val actById = scActivities.associateBy { it.id }
        val winById = scWindows.associateBy { it.id }

        val root = JSONObject().apply {
            put("app", "R fitness")
            put("schemaVersion", 1)
            put("exportedAt", today)
            put("rangeLabel", range.label)
            put("startDate", startIso)
            put("endDate", endIso)
            put("profile", JSONObject().apply {
                put("name", settings.userName)
                put("age", settings.age)
                put("heightCm", settings.heightCm)
                put("currentWeightKg", settings.currentWeightKg)
                put("targetWeightKg", settings.targetWeightKg)
                put("goal", settings.fitnessGoal)
                put("targets", JSONObject().apply {
                    put("waterMl", settings.waterTargetMl)
                    put("calories", settings.calorieTarget)
                    put("proteinG", settings.proteinTargetG)
                    put("carbsG", settings.carbsTargetG)
                    put("fatG", settings.fatTargetG)
                    put("cigaretteMax", settings.cigaretteMaxPerDay)
                    put("screenTimeLimitMin", settings.screenTimeLimitMin)
                    put("studyTargetMin", settings.studyTargetMin)
                })
            })

            put("workouts", JSONArray().apply {
                sessions.forEach { s ->
                    put(JSONObject().apply {
                        put("date", s.dateIso)
                        put("splitDay", s.splitDay)
                        put("title", s.title)
                        put("isRestDay", s.isRestDay)
                        put("status", s.status)
                        put("durationMinutes", s.durationMinutes)
                        put("restMinutes", s.restMinutes)
                        put("estimatedCalories", s.estimatedCalories)
                        put("notes", s.notes)
                        put("exercises", JSONArray().apply {
                            (exBySession[s.id] ?: emptyList()).forEach { ex ->
                                put(JSONObject().apply {
                                    put("name", ex.name)
                                    put("muscleGroup", ex.muscleGroup)
                                    put("isWarmup", ex.isWarmup)
                                    put("warmupCompleted", ex.warmupCompleted)
                                    put("notes", ex.notes)
                                    put("sets", JSONArray().apply {
                                        (setsByEx[ex.id] ?: emptyList()).forEach { st ->
                                            put(JSONObject().apply {
                                                put("setNumber", st.setIndex)
                                                put("weightKg", st.weightKg)
                                                put("reps", st.reps)
                                                put("completed", st.completed)
                                            })
                                        }
                                    })
                                })
                            }
                        })
                    })
                }
            })

            put("personalRecords", JSONArray().apply {
                prs.forEach { pr ->
                    put(JSONObject().apply {
                        put("exercise", pr.exerciseName)
                        put("maxWeightKg", pr.maxWeightKg)
                        put("repsAtMaxWeight", pr.repsAtMaxWeight)
                        put("bestEstimated1RMKg", String.format("%.1f", pr.bestE1rmKg).toDoubleOrNull() ?: pr.bestE1rmKg)
                        put("achievedDate", pr.achievedDateIso)
                    })
                }
            })

            put("nutrition", JSONArray().apply {
                meals.forEach { m ->
                    put(JSONObject().apply {
                        put("date", m.dateIso)
                        put("category", m.mealCategory)
                        put("food", m.foodName)
                        put("serving", m.servingLabel)
                        put("calories", m.calories)
                        put("proteinG", m.proteinG)
                        put("carbsG", m.carbsG)
                        put("fatG", m.fatG)
                        put("fibreG", m.fibreG)
                    })
                }
            })

            put("water", JSONArray().apply {
                water.forEach { w ->
                    put(JSONObject().apply {
                        put("date", w.dateIso)
                        put("amountMl", w.amountMl)
                    })
                }
            })

            put("cardio", JSONArray().apply {
                cardio.forEach { c ->
                    put(JSONObject().apply {
                        put("date", c.dateIso)
                        put("type", c.cardioType)
                        put("durationMinutes", c.durationMinutes)
                        put("distanceKm", c.distanceKm)
                        put("intensity", c.intensity)
                        put("estimatedCalories", c.estimatedCalories)
                        put("manualCalories", c.manualCalories ?: JSONObject.NULL)
                        put("notes", c.notes)
                    })
                }
            })

            put("habits", JSONArray().apply {
                habitLogs.forEach { hl ->
                    val def = habitById[hl.habitId]
                    put(JSONObject().apply {
                        put("date", hl.dateIso)
                        put("name", def?.name ?: "Habit")
                        put("type", def?.specialType ?: "GENERAL")
                        put("value", hl.value)
                        put("unit", def?.unit ?: "")
                        put("goal", def?.goalValue ?: 1.0)
                        put("completed", hl.completed)
                    })
                }
            })

            put("selfCare", JSONArray().apply {
                scLogs.forEach { sl ->
                    val act = actById[sl.activityId]
                    val win = act?.let { winById[it.windowId] }
                    put(JSONObject().apply {
                        put("date", sl.dateIso)
                        put("window", win?.name ?: "Routine")
                        put("activity", act?.title ?: "Activity")
                        put("category", act?.category ?: "Custom")
                        put("completed", sl.completed)
                    })
                }
            })

            put("measurements", JSONArray().apply {
                measurements.forEach { bm ->
                    put(JSONObject().apply {
                        put("date", bm.dateIso)
                        put("weightKg", bm.weightKg)
                        put("notes", bm.notes)
                    })
                }
            })

            put("foodDatabase", JSONArray().apply {
                foods.forEach { f ->
                    put(JSONObject().apply {
                        put("name", f.name)
                        put("servingSize", f.servingSize)
                        put("calories", f.calories)
                        put("proteinG", f.proteinG)
                        put("carbsG", f.carbsG)
                        put("fatG", f.fatG)
                        put("fibreG", f.fibreG)
                        put("defaultMealCategory", f.defaultMealCategory)
                    })
                }
            })
        }

        val completedWorkouts = sessions.count { it.status == "COMPLETED" }
        val totalSetsDone = sets.count { it.completed }
        val totalVolume = sets.filter { it.completed }.sumOf { it.weightKg * it.reps }.toInt()
        val totalWaterMl = water.sumOf { it.amountMl }
        val totalNutritionKcal = meals.sumOf { it.calories }
        val totalProtein = meals.sumOf { it.proteinG }.toInt()
        val totalCardioMin = cardio.sumOf { it.durationMinutes }
        val totalCardioKcal = cardio.sumOf { it.manualCalories ?: it.estimatedCalories }
        val cigCount = habitLogs.filter { habitById[it.habitId]?.specialType == "CIGARETTE" }.sumOf { it.value }.toInt()
        val drinkCount = habitLogs.filter { habitById[it.habitId]?.specialType == "ALCOHOL" }.sumOf { it.value }.toInt()
        val screenMin = habitLogs.filter { habitById[it.habitId]?.specialType == "SCREEN_TIME" }.sumOf { it.value }.toInt()
        val studyMin = habitLogs.filter { habitById[it.habitId]?.specialType == "STUDY" }.sumOf { it.value }.toInt()
        val scDone = scLogs.count { it.completed }

        val md = buildString {
            appendLine("# R fitness — Export Summary (${range.label})")
            appendLine("**Period:** $startIso to $endIso")
            appendLine("**Profile:** ${settings.userName} • ${settings.currentWeightKg} kg → ${settings.targetWeightKg} kg • Goal: ${settings.fitnessGoal}")
            appendLine()
            appendLine("## Training")
            appendLine("- Completed workouts: **$completedWorkouts** (${sessions.size} logged days)")
            appendLine("- Completed sets: **$totalSetsDone** • Total volume: **${totalVolume} kg**")
            appendLine("- Personal Records tracked: **${prs.size}**")
            appendLine()
            appendLine("## Nutrition & Hydration")
            appendLine("- Calories logged: **$totalNutritionKcal kcal** • Protein: **${totalProtein} g**")
            appendLine("- Total water: **$totalWaterMl ml**")
            appendLine()
            appendLine("## Cardio")
            appendLine("- Sessions: **${cardio.size}** • Duration: **$totalCardioMin min** • Burn: **$totalCardioKcal kcal**")
            appendLine()
            appendLine("## Habits & Self-Care")
            appendLine("- Cigarettes recorded: **$cigCount** (daily goal < ${settings.cigaretteMaxPerDay})")
            appendLine("- Alcohol drinks recorded: **$drinkCount**")
            appendLine("- Screen time logged: **${DateUtil.formatMinutesAsHours(screenMin)}**")
            appendLine("- Study time logged: **${DateUtil.formatMinutesAsHours(studyMin)}**")
            appendLine("- Self-care tasks completed: **$scDone**")
            appendLine()
            appendLine("_Suggested prompt: \"Analyze my R fitness JSON data for progressive overload, recovery balance, macro consistency, and one high-impact improvement for next week.\"_")
        }

        ExportPayload(
            jsonString = root.toString(2),
            markdownSummary = md,
            fileLabel = "r_fitness_${range.name.lowercase()}_$today"
        )
    }

    suspend fun shareFile(content: String, filename: String, mimeType: String, chooserTitle: String) {
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, filename)
            file.writeText(content)
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "R fitness Export")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    suspend fun importBackupJson(jsonString: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonString)
            val wDao = database.workoutDao()
            val nDao = database.nutritionDao()
            val cDao = database.cardioDao()
            val hDao = database.habitSelfCareDao()

            var importedItems = 0

            // Import custom food DB
            root.optJSONArray("foodDatabase")?.let { arr ->
                val list = mutableListOf<FoodItem>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        FoodItem(
                            name = o.optString("name"),
                            servingSize = o.optString("servingSize", "1 serving"),
                            calories = o.optInt("calories"),
                            proteinG = o.optDouble("proteinG", 0.0),
                            carbsG = o.optDouble("carbsG", 0.0),
                            fatG = o.optDouble("fatG", 0.0),
                            fibreG = o.optDouble("fibreG", 0.0),
                            defaultMealCategory = o.optString("defaultMealCategory", "Lunch")
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    nDao.insertFoods(list)
                    importedItems += list.size
                }
            }

            // Import workout sessions, exercises, sets
            root.optJSONArray("workouts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dateIso = o.optString("date")
                    if (dateIso.isBlank()) continue
                    val sid = wDao.upsertSession(
                        DailyWorkoutSession(
                            dateIso = dateIso,
                            splitDay = o.optInt("splitDay", 1),
                            title = o.optString("title", "WORKOUT"),
                            isRestDay = o.optBoolean("isRestDay", false),
                            durationMinutes = o.optInt("durationMinutes", 0),
                            restMinutes = o.optInt("restMinutes", 0),
                            estimatedCalories = o.optInt("estimatedCalories", 0),
                            notes = o.optString("notes", ""),
                            status = o.optString("status", "PENDING")
                        )
                    )
                    o.optJSONArray("exercises")?.let { exArr ->
                        for (j in 0 until exArr.length()) {
                            val exo = exArr.getJSONObject(j)
                            val exId = wDao.insertExercise(
                                WorkoutExerciseRecord(
                                    sessionId = sid,
                                    dateIso = dateIso,
                                    orderIndex = j,
                                    name = exo.optString("name"),
                                    muscleGroup = exo.optString("muscleGroup", "Other"),
                                    isWarmup = exo.optBoolean("isWarmup", false),
                                    warmupCompleted = exo.optBoolean("warmupCompleted", false),
                                    notes = exo.optString("notes", "")
                                )
                            )
                            exo.optJSONArray("sets")?.let { sArr ->
                                val sets = mutableListOf<WorkoutSetRecord>()
                                for (k in 0 until sArr.length()) {
                                    val so = sArr.getJSONObject(k)
                                    sets.add(
                                        WorkoutSetRecord(
                                            exerciseRecordId = exId,
                                            dateIso = dateIso,
                                            setIndex = so.optInt("setNumber", k + 1),
                                            weightKg = so.optDouble("weightKg", 0.0),
                                            reps = so.optInt("reps", 0),
                                            completed = so.optBoolean("completed", false)
                                        )
                                    )
                                }
                                wDao.insertSets(sets)
                            }
                        }
                    }
                    importedItems++
                }
            }

            // Import meals
            root.optJSONArray("nutrition")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    nDao.insertMeal(
                        MealLogEntry(
                            dateIso = o.optString("date"),
                            mealCategory = o.optString("category", "Lunch"),
                            foodName = o.optString("food"),
                            servingLabel = o.optString("serving", "1 serving"),
                            calories = o.optInt("calories"),
                            proteinG = o.optDouble("proteinG", 0.0),
                            carbsG = o.optDouble("carbsG", 0.0),
                            fatG = o.optDouble("fatG", 0.0),
                            fibreG = o.optDouble("fibreG", 0.0)
                        )
                    )
                    importedItems++
                }
            }

            // Import water
            root.optJSONArray("water")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    nDao.insertWater(WaterLogEntry(dateIso = o.optString("date"), amountMl = o.optInt("amountMl")))
                    importedItems++
                }
            }

            // Import cardio
            root.optJSONArray("cardio")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    cDao.insertCardioLog(
                        CardioLogEntry(
                            dateIso = o.optString("date"),
                            cardioType = o.optString("type", "Running"),
                            durationMinutes = o.optInt("durationMinutes", 20),
                            distanceKm = o.optDouble("distanceKm", 0.0),
                            intensity = o.optString("intensity", "Moderate"),
                            estimatedCalories = o.optInt("estimatedCalories", 0),
                            manualCalories = if (o.isNull("manualCalories")) null else o.optInt("manualCalories"),
                            notes = o.optString("notes", "")
                        )
                    )
                    importedItems++
                }
            }

            // Import habits by matching name
            val habitsByName = hDao.getAllHabits().associateBy { it.name.lowercase() }
            root.optJSONArray("habits")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val h = habitsByName[o.optString("name").lowercase()] ?: continue
                    hDao.upsertHabitLog(
                        HabitLogEntry(
                            habitId = h.id,
                            dateIso = o.optString("date"),
                            value = o.optDouble("value", 0.0),
                            completed = o.optBoolean("completed", false)
                        )
                    )
                    importedItems++
                }
            }

            // Import self-care logs by matching title
            val actsByTitle = hDao.getAllActivities().associateBy { it.title.lowercase() }
            root.optJSONArray("selfCare")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val a = actsByTitle[o.optString("activity").lowercase()] ?: continue
                    hDao.upsertSelfCareLog(
                        SelfCareLogEntry(
                            activityId = a.id,
                            dateIso = o.optString("date"),
                            completed = o.optBoolean("completed", false)
                        )
                    )
                    importedItems++
                }
            }

            // Import measurements
            root.optJSONArray("measurements")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    hDao.upsertMeasurement(
                        BodyMeasurement(
                            dateIso = o.optString("date"),
                            weightKg = o.optDouble("weightKg", 70.0),
                            notes = o.optString("notes", "")
                        )
                    )
                    importedItems++
                }
            }

            "Restored $importedItems records safely."
        }
    }

    suspend fun resetAllData() = withContext(Dispatchers.IO) {
        val w = database.workoutDao()
        val n = database.nutritionDao()
        val c = database.cardioDao()
        val h = database.habitSelfCareDao()
        w.clearSets()
        w.clearExercises()
        w.clearSessions()
        w.clearPrs()
        n.clearMeals()
        n.clearWater()
        n.clearFoods()
        c.clearCardioLogs()
        c.clearCardioTypes()
        h.clearHabitLogs()
        h.clearHabits()
        h.clearSelfCareLogs()
        h.clearSelfCareActivities()
        h.clearSelfCareWindows()
        h.clearXp()
        h.clearAchievements()
        h.clearMeasurements()
        settingsStore.resetDefaults()
        AppDatabase.populateDefaults(database)
    }
}
