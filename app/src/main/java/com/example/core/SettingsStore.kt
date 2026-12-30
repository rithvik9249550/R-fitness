package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.dataStore by preferencesDataStore(name = "rfitness_settings")

data class UserSettings(
    // Personal profile
    val userName: String = "Athlete",
    val age: Int = 24,
    val heightCm: Double = 175.0,
    val currentWeightKg: Double = 70.0,
    val targetWeightKg: Double = 72.0,
    val fitnessGoal: String = "Build Lean Muscle & Consistency",
    val startingWeekday: Int = Calendar.MONDAY,
    val defaultRestSeconds: Int = 90,
    // Daily editable targets
    val waterTargetMl: Int = 3000,
    val calorieTarget: Int = 2400,
    val proteinTargetG: Int = 150,
    val carbsTargetG: Int = 260,
    val fatTargetG: Int = 70,
    val fibreTargetG: Int = 30,
    val cigaretteMaxPerDay: Int = 2,
    val screenTimeLimitMin: Int = 180,
    val studyTargetMin: Int = 120,
    // Liquid Glass Studio Customization
    val gradientId: String = "ultra_instinct",
    val accentId: String = "aura_blue",
    val backgroundImageUri: String = "",
    val backgroundBlur: Float = 16f,
    val backgroundDarkness: Float = 0.58f,
    val glassTransparency: Float = 0.11f,
    val glowIntensity: Float = 0.65f,
    val animationsEnabled: Boolean = true,
    val gyroscopeEnabled: Boolean = true
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val AGE = intPreferencesKey("age")
        val HEIGHT_CM = doublePreferencesKey("height_cm")
        val CURRENT_WEIGHT = doublePreferencesKey("current_weight_kg")
        val TARGET_WEIGHT = doublePreferencesKey("target_weight_kg")
        val FITNESS_GOAL = stringPreferencesKey("fitness_goal")
        val STARTING_WEEKDAY = intPreferencesKey("starting_weekday")
        val DEFAULT_REST_SEC = intPreferencesKey("default_rest_sec")
        val WATER_TARGET = intPreferencesKey("water_target_ml")
        val CALORIE_TARGET = intPreferencesKey("calorie_target")
        val PROTEIN_TARGET = intPreferencesKey("protein_target_g")
        val CARBS_TARGET = intPreferencesKey("carbs_target_g")
        val FAT_TARGET = intPreferencesKey("fat_target_g")
        val FIBRE_TARGET = intPreferencesKey("fibre_target_g")
        val CIG_MAX = intPreferencesKey("cigarette_max_per_day")
        val SCREEN_LIMIT = intPreferencesKey("screen_time_limit_min")
        val STUDY_TARGET = intPreferencesKey("study_target_min")
        val GRADIENT_ID = stringPreferencesKey("gradient_id")
        val ACCENT_ID = stringPreferencesKey("accent_id")
        val BG_URI = stringPreferencesKey("bg_image_uri")
        val BG_BLUR = floatPreferencesKey("bg_blur")
        val BG_DARKNESS = floatPreferencesKey("bg_darkness")
        val GLASS_ALPHA = floatPreferencesKey("glass_alpha")
        val GLOW = floatPreferencesKey("glow_intensity")
        val ANIMATIONS = booleanPreferencesKey("animations_enabled")
        val GYRO = booleanPreferencesKey("gyroscope_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            userName = p[Keys.USER_NAME] ?: "Athlete",
            age = p[Keys.AGE] ?: 24,
            heightCm = p[Keys.HEIGHT_CM] ?: 175.0,
            currentWeightKg = p[Keys.CURRENT_WEIGHT] ?: 70.0,
            targetWeightKg = p[Keys.TARGET_WEIGHT] ?: 72.0,
            fitnessGoal = p[Keys.FITNESS_GOAL] ?: "Build Lean Muscle & Consistency",
            startingWeekday = p[Keys.STARTING_WEEKDAY] ?: Calendar.MONDAY,
            defaultRestSeconds = p[Keys.DEFAULT_REST_SEC] ?: 90,
            waterTargetMl = p[Keys.WATER_TARGET] ?: 3000,
            calorieTarget = p[Keys.CALORIE_TARGET] ?: 2400,
            proteinTargetG = p[Keys.PROTEIN_TARGET] ?: 150,
            carbsTargetG = p[Keys.CARBS_TARGET] ?: 260,
            fatTargetG = p[Keys.FAT_TARGET] ?: 70,
            fibreTargetG = p[Keys.FIBRE_TARGET] ?: 30,
            cigaretteMaxPerDay = p[Keys.CIG_MAX] ?: 2,
            screenTimeLimitMin = p[Keys.SCREEN_LIMIT] ?: 180,
            studyTargetMin = p[Keys.STUDY_TARGET] ?: 120,
            gradientId = p[Keys.GRADIENT_ID] ?: "ultra_instinct",
            accentId = p[Keys.ACCENT_ID] ?: "aura_blue",
            backgroundImageUri = p[Keys.BG_URI] ?: "",
            backgroundBlur = p[Keys.BG_BLUR] ?: 16f,
            backgroundDarkness = p[Keys.BG_DARKNESS] ?: 0.58f,
            glassTransparency = p[Keys.GLASS_ALPHA] ?: 0.11f,
            glowIntensity = p[Keys.GLOW] ?: 0.65f,
            animationsEnabled = p[Keys.ANIMATIONS] ?: true,
            gyroscopeEnabled = p[Keys.GYRO] ?: true
        )
    }

    suspend fun current(): UserSettings = settingsFlow.first()

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        context.dataStore.edit { p ->
            val curr = UserSettings(
                userName = p[Keys.USER_NAME] ?: "Athlete",
                age = p[Keys.AGE] ?: 24,
                heightCm = p[Keys.HEIGHT_CM] ?: 175.0,
                currentWeightKg = p[Keys.CURRENT_WEIGHT] ?: 70.0,
                targetWeightKg = p[Keys.TARGET_WEIGHT] ?: 72.0,
                fitnessGoal = p[Keys.FITNESS_GOAL] ?: "Build Lean Muscle & Consistency",
                startingWeekday = p[Keys.STARTING_WEEKDAY] ?: Calendar.MONDAY,
                defaultRestSeconds = p[Keys.DEFAULT_REST_SEC] ?: 90,
                waterTargetMl = p[Keys.WATER_TARGET] ?: 3000,
                calorieTarget = p[Keys.CALORIE_TARGET] ?: 2400,
                proteinTargetG = p[Keys.PROTEIN_TARGET] ?: 150,
                carbsTargetG = p[Keys.CARBS_TARGET] ?: 260,
                fatTargetG = p[Keys.FAT_TARGET] ?: 70,
                fibreTargetG = p[Keys.FIBRE_TARGET] ?: 30,
                cigaretteMaxPerDay = p[Keys.CIG_MAX] ?: 2,
                screenTimeLimitMin = p[Keys.SCREEN_LIMIT] ?: 180,
                studyTargetMin = p[Keys.STUDY_TARGET] ?: 120,
                gradientId = p[Keys.GRADIENT_ID] ?: "ultra_instinct",
                accentId = p[Keys.ACCENT_ID] ?: "aura_blue",
                backgroundImageUri = p[Keys.BG_URI] ?: "",
                backgroundBlur = p[Keys.BG_BLUR] ?: 16f,
                backgroundDarkness = p[Keys.BG_DARKNESS] ?: 0.58f,
                glassTransparency = p[Keys.GLASS_ALPHA] ?: 0.11f,
                glowIntensity = p[Keys.GLOW] ?: 0.65f,
                animationsEnabled = p[Keys.ANIMATIONS] ?: true,
                gyroscopeEnabled = p[Keys.GYRO] ?: true
            )
            val next = transform(curr)
            p[Keys.USER_NAME] = next.userName
            p[Keys.AGE] = next.age
            p[Keys.HEIGHT_CM] = next.heightCm
            p[Keys.CURRENT_WEIGHT] = next.currentWeightKg
            p[Keys.TARGET_WEIGHT] = next.targetWeightKg
            p[Keys.FITNESS_GOAL] = next.fitnessGoal
            p[Keys.STARTING_WEEKDAY] = next.startingWeekday
            p[Keys.DEFAULT_REST_SEC] = next.defaultRestSeconds
            p[Keys.WATER_TARGET] = next.waterTargetMl
            p[Keys.CALORIE_TARGET] = next.calorieTarget
            p[Keys.PROTEIN_TARGET] = next.proteinTargetG
            p[Keys.CARBS_TARGET] = next.carbsTargetG
            p[Keys.FAT_TARGET] = next.fatTargetG
            p[Keys.FIBRE_TARGET] = next.fibreTargetG
            p[Keys.CIG_MAX] = next.cigaretteMaxPerDay
            p[Keys.SCREEN_LIMIT] = next.screenTimeLimitMin
            p[Keys.STUDY_TARGET] = next.studyTargetMin
            p[Keys.GRADIENT_ID] = next.gradientId
            p[Keys.ACCENT_ID] = next.accentId
            p[Keys.BG_URI] = next.backgroundImageUri
            p[Keys.BG_BLUR] = next.backgroundBlur
            p[Keys.BG_DARKNESS] = next.backgroundDarkness
            p[Keys.GLASS_ALPHA] = next.glassTransparency
            p[Keys.GLOW] = next.glowIntensity
            p[Keys.ANIMATIONS] = next.animationsEnabled
            p[Keys.GYRO] = next.gyroscopeEnabled
        }
    }

    suspend fun resetDefaults() {
        context.dataStore.edit { it.clear() }
    }
}
