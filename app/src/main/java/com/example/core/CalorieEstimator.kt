package com.example.core

import kotlin.math.roundToInt

/**
 * Science-informed MET-based calorie estimator.
 * Never multiplies lifted tonnage by an arbitrary factor.
 * Formula: Calories = MET * bodyWeightKg * activeDurationHours * intensityAdjustment
 */
object CalorieEstimator {

    fun estimateWorkoutCalories(
        bodyWeightKg: Double,
        totalDurationMinutes: Int,
        restMinutes: Int,
        completedSets: Int,
        muscleGroupSummary: String
    ): Int {
        if (totalDurationMinutes <= 0 && completedSets <= 0) return 0
        val effectiveWeight = bodyWeightKg.coerceIn(35.0, 220.0)
        // Estimate active time: if session stopwatch wasn't used, approximate ~1.6 min active + ~1.4 min rest per set
        val totalMin = if (totalDurationMinutes > 0) totalDurationMinutes else (completedSets * 3.0).roundToInt()
        val activeMin = (totalMin - restMinutes.coerceAtMost((totalMin * 0.65).roundToInt())).coerceAtLeast(1)
        val restMin = (totalMin - activeMin).coerceAtLeast(0)

        val lower = muscleGroupSummary.lowercase()
        val activeMet = when {
            lower.contains("leg") -> 6.2
            lower.contains("back") -> 5.8
            lower.contains("chest") -> 5.4
            lower.contains("shoulder") -> 5.0
            else -> 4.8
        }
        val restMet = 1.6 // light standing/recovery between sets

        val activeKcal = activeMet * effectiveWeight * (activeMin / 60.0)
        val restKcal = restMet * effectiveWeight * (restMin / 60.0)
        val intensityFactor = when {
            completedSets >= 25 -> 1.08
            completedSets >= 15 -> 1.03
            completedSets > 0 -> 0.98
            else -> 0.9
        }
        return ((activeKcal + restKcal) * intensityFactor).roundToInt().coerceAtLeast(0)
    }

    fun estimateCardioCalories(
        cardioTypeName: String,
        bodyWeightKg: Double,
        durationMinutes: Int,
        intensity: String,
        distanceKm: Double = 0.0
    ): Int {
        if (durationMinutes <= 0) return 0
        val effectiveWeight = bodyWeightKg.coerceIn(35.0, 220.0)
        val lower = cardioTypeName.lowercase()
        val baseMet = when {
            lower.contains("stair") -> 8.8
            lower.contains("run") -> 9.0
            lower.contains("treadmill") -> 7.2
            lower.contains("cycl") -> 7.5
            lower.contains("walk") -> 3.6
            lower.contains("hiit") -> 9.8
            else -> 6.0
        }
        val intensityMultiplier = when (intensity.lowercase()) {
            "low" -> 0.80
            "high" -> 1.22
            else -> 1.0
        }
        val speedBonus = if (distanceKm > 0.0 && durationMinutes > 0) {
            val kmh = distanceKm / (durationMinutes / 60.0)
            when {
                lower.contains("run") && kmh > 11.0 -> 1.15
                lower.contains("walk") && kmh > 5.5 -> 1.12
                else -> 1.0
            }
        } else 1.0

        return (baseMet * intensityMultiplier * speedBonus * effectiveWeight * (durationMinutes / 60.0))
            .roundToInt()
            .coerceAtLeast(1)
    }

    fun estimateE1rm(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return weightKg * (1.0 + reps / 30.0) // Epley formula
    }
}
