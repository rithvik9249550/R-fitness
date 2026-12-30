package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "split_template_exercises")
data class SplitTemplateExercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val splitDay: Int,           // 1..6 (7 is Rest & Recovery)
    val orderIndex: Int,
    val name: String,
    val muscleGroup: String,
    val defaultSets: Int = 3,
    val isWarmup: Boolean = false
)

@Entity(
    tableName = "daily_workout_sessions",
    indices = [Index(value = ["dateIso"], unique = true)]
)
data class DailyWorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val splitDay: Int,
    val title: String,
    val isRestDay: Boolean = false,
    val durationMinutes: Int = 0,
    val restMinutes: Int = 0,
    val estimatedCalories: Int = 0,
    val notes: String = "",
    val startedAtMillis: Long = 0L,
    val completedAtMillis: Long = 0L,
    val status: String = "PENDING" // PENDING, PARTIAL, COMPLETED, SKIPPED, REST
)

@Entity(
    tableName = "workout_exercises",
    indices = [Index("sessionId"), Index("dateIso")]
)
data class WorkoutExerciseRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val dateIso: String,
    val orderIndex: Int,
    val name: String,
    val muscleGroup: String,
    val isWarmup: Boolean = false,
    val isCustom: Boolean = false,
    val notes: String = "",
    val warmupCompleted: Boolean = false
)

@Entity(
    tableName = "workout_sets",
    indices = [Index("exerciseRecordId"), Index("dateIso")]
)
data class WorkoutSetRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseRecordId: Long,
    val dateIso: String,
    val setIndex: Int, // 1, 2, 3...
    val weightKg: Double = 0.0,
    val reps: Int = 0,
    val completed: Boolean = false,
    val prevWeightKg: Double? = null,
    val prevReps: Int? = null
)

@Entity(
    tableName = "personal_records",
    indices = [Index(value = ["exerciseName"], unique = true)]
)
data class PersonalRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseName: String,
    val maxWeightKg: Double = 0.0,
    val repsAtMaxWeight: Int = 0,
    val bestE1rmKg: Double = 0.0,
    val achievedDateIso: String = ""
)

@Entity(tableName = "food_items")
data class FoodItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val servingSize: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fibreG: Double,
    val defaultMealCategory: String // Breakfast, Lunch, Snacks, Dinner
)

@Entity(
    tableName = "meal_logs",
    indices = [Index("dateIso")]
)
data class MealLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val mealCategory: String, // Breakfast, Lunch, Snacks, Dinner
    val foodName: String,
    val servingLabel: String,
    val servings: Double = 1.0,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fibreG: Double,
    val loggedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "water_logs",
    indices = [Index("dateIso")]
)
data class WaterLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val amountMl: Int,
    val loggedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "cardio_types")
data class CardioTypeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String = "🏃",
    val isCustom: Boolean = false
)

@Entity(
    tableName = "cardio_logs",
    indices = [Index("dateIso")]
)
data class CardioLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val cardioType: String,
    val durationMinutes: Int,
    val distanceKm: Double = 0.0,
    val intensity: String = "Moderate", // Low, Moderate, High
    val estimatedCalories: Int,
    val manualCalories: Int? = null,
    val notes: String = "",
    val loggedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "habit_definitions")
data class HabitDefinition(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String,
    val frequency: String = "Daily", // Daily, Weekly, Monthly
    val goalValue: Double = 1.0,
    val unit: String = "check",
    val specialType: String = "GENERAL", // GENERAL, CIGARETTE, ALCOHOL, SCREEN_TIME, STUDY
    val isLowerBetter: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    indices = [Index(value = ["habitId", "dateIso"], unique = true), Index("dateIso")]
)
data class HabitLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val dateIso: String,
    val value: Double = 0.0,
    val completed: Boolean = false,
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "self_care_windows")
data class SelfCareWindow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startHour: Int,
    val startMinute: Int = 0,
    val endHour: Int,
    val endMinute: Int = 0,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "self_care_activities",
    indices = [Index("windowId")]
)
data class SelfCareActivity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val windowId: Long,
    val targetFrequency: String = "Daily", // Daily, Weekly
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 7,
    val reminderMinute: Int = 0,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "self_care_logs",
    indices = [Index(value = ["activityId", "dateIso"], unique = true), Index("dateIso")]
)
data class SelfCareLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityId: Long,
    val dateIso: String,
    val completed: Boolean = false,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "xp_events",
    indices = [Index(value = ["eventKey"], unique = true), Index("dateIso")]
)
data class XpEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventKey: String,
    val dateIso: String,
    val source: String, // WORKOUT, WATER, NUTRITION, CARDIO, HABIT, SELF_CARE, STUDY
    val points: Int,
    val description: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "achievements",
    indices = [Index(value = ["badgeId"], unique = true)]
)
data class AchievementUnlock(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val badgeId: String,
    val title: String,
    val description: String,
    val emoji: String,
    val unlockedDateIso: String
)

@Entity(
    tableName = "body_measurements",
    indices = [Index(value = ["dateIso"], unique = true)]
)
data class BodyMeasurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateIso: String,
    val weightKg: Double,
    val notes: String = ""
)
