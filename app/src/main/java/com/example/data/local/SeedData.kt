package com.example.data.local

/**
 * Exact predefined R fitness weekly split, default foods, cardio types, special habits,
 * self-care windows/activities, and motivational prompts.
 */
object SeedData {

    fun splitTitle(day: Int): String = when (day) {
        1 -> "BACK & BICEPS"
        2 -> "CHEST & TRICEPS"
        3 -> "LEGS"
        4 -> "SHOULDERS & ABS"
        5 -> "BACK & BICEPS"
        6 -> "CHEST & TRICEPS"
        7 -> "REST & RECOVERY"
        else -> "BACK & BICEPS"
    }

    fun splitShortTitle(day: Int): String = when (day) {
        1 -> "Back & Biceps I"
        2 -> "Chest & Triceps I"
        3 -> "Legs"
        4 -> "Shoulders & Abs"
        5 -> "Back & Biceps II"
        6 -> "Chest & Triceps II"
        7 -> "Rest Day"
        else -> "Back & Biceps"
    }

    fun splitEmoji(day: Int): String = when (day) {
        1 -> "🔥"
        2 -> "⚡"
        3 -> "🦵"
        4 -> "🛡️"
        5 -> "💪"
        6 -> "🚀"
        7 -> "🌊"
        else -> "🏋️"
    }

    // EXACT 60-exercise predefined weekly split — do not omit, rename, or rearrange.
    val predefinedSplitExercises: List<SplitTemplateExercise> = buildList {
        // DAY 1 – BACK & BICEPS (11)
        listOf(
            "Lat Pulldown" to "Back",
            "V-Grip Lat Pulldown" to "Back",
            "Back Rows" to "Back",
            "Wide-Grip Back Rows" to "Back",
            "Single-Arm Lat Pulldown" to "Back",
            "Rear Delts" to "Shoulders",
            "Back Extensions" to "Back",
            "Biceps Curls" to "Biceps",
            "Preacher Curls" to "Biceps",
            "Hammer Curls" to "Biceps",
            "Forearm Curls" to "Forearms"
        ).forEachIndexed { i, (name, group) ->
            add(SplitTemplateExercise(splitDay = 1, orderIndex = i, name = name, muscleGroup = group, defaultSets = 3))
        }

        // DAY 2 – CHEST & TRICEPS (10)
        listOf(
            "Flat Bench Press" to "Chest",
            "Incline Bench Press" to "Chest",
            "Cable Fly Up" to "Chest",
            "Cable Fly Down" to "Chest",
            "Chest Machine Fly" to "Chest",
            "Single-Arm Triceps" to "Triceps",
            "Overhead Triceps" to "Triceps",
            "Reverse-Grip Triceps" to "Triceps",
            "Triceps Pushdown" to "Triceps",
            "Forearms" to "Forearms"
        ).forEachIndexed { i, (name, group) ->
            add(SplitTemplateExercise(splitDay = 2, orderIndex = i, name = name, muscleGroup = group, defaultSets = 3))
        }

        // DAY 3 – LEGS (7)
        add(SplitTemplateExercise(splitDay = 3, orderIndex = 0, name = "Leg Warm-up", muscleGroup = "Legs", defaultSets = 1, isWarmup = true))
        listOf(
            "Squat Machine" to "Legs",
            "Leg Press" to "Legs",
            "Leg Raises" to "Legs",
            "Hamstrings" to "Legs",
            "Glutes" to "Glutes",
            "Calf Raises" to "Calves"
        ).forEachIndexed { i, (name, group) ->
            add(SplitTemplateExercise(splitDay = 3, orderIndex = i + 1, name = name, muscleGroup = group, defaultSets = 3))
        }

        // DAY 4 – SHOULDERS & ABS (10)
        listOf(
            "Lateral Raises" to "Shoulders",
            "Cable Lateral Raises" to "Shoulders",
            "Dumbbell Shoulder Press" to "Shoulders",
            "Arnold Press" to "Shoulders",
            "Front Raises" to "Shoulders",
            "Rear Delts" to "Shoulders",
            "Forearm Exercise" to "Forearms",
            "Ab Crunches" to "Abs",
            "Russian Twists" to "Abs",
            "Leg Raises" to "Abs"
        ).forEachIndexed { i, (name, group) ->
            add(SplitTemplateExercise(splitDay = 4, orderIndex = i, name = name, muscleGroup = group, defaultSets = 3))
        }

        // DAY 5 – BACK & BICEPS (12)
        add(SplitTemplateExercise(splitDay = 5, orderIndex = 0, name = "Leg Warm-up", muscleGroup = "Legs", defaultSets = 1, isWarmup = true))
        listOf(
            "Pull-ups" to "Back",
            "Cable Rows" to "Back",
            "Wide Cable Rows" to "Back",
            "Landmine Rows" to "Back",
            "Barbell Rows" to "Back",
            "Deadlift" to "Back",
            "Lat Pushdown" to "Back",
            "Serratus Exercise" to "Back",
            "Biceps Curls" to "Biceps",
            "Preacher Curls" to "Biceps",
            "Hammer Curls" to "Biceps"
        ).forEachIndexed { i, (name, group) ->
            add(SplitTemplateExercise(splitDay = 5, orderIndex = i + 1, name = name, muscleGroup = group, defaultSets = 3))
        }

        // DAY 6 – CHEST & TRICEPS (10)
        listOf(
            "Dumbbell Chest Fly" to "Chest",
            "Incline Dumbbell Chest Press" to "Chest",
            "Cable Fly Up" to "Chest",
            "Cable Fly Down" to "Chest",
            "Chest Machine Fly" to "Chest",
            "Single-Arm Triceps" to "Triceps",
            "Overhead Triceps" to "Triceps",
            "Reverse-Grip Triceps" to "Triceps",
            "Triceps Pushdown" to "Triceps",
            "ABS" to "Abs"
        ).forEachIndexed { i, (name, group) ->
            add(SplitTemplateExercise(splitDay = 6, orderIndex = i, name = name, muscleGroup = group, defaultSets = 3))
        }
    }

    val defaultCardioTypes: List<CardioTypeEntity> = listOf(
        CardioTypeEntity(name = "Running", emoji = "🏃"),
        CardioTypeEntity(name = "Walking", emoji = "🚶"),
        CardioTypeEntity(name = "Cycling", emoji = "🚴"),
        CardioTypeEntity(name = "Treadmill", emoji = "⚡"),
        CardioTypeEntity(name = "Stair Climbing", emoji = "🪜")
    )

    val defaultFoods: List<FoodItem> = listOf(
        FoodItem(name = "Whole Eggs (2 large)", servingSize = "2 eggs", calories = 144, proteinG = 12.6, carbsG = 0.8, fatG = 9.5, fibreG = 0.0, defaultMealCategory = "Breakfast"),
        FoodItem(name = "Oats with Milk", servingSize = "1 bowl (60g)", calories = 310, proteinG = 12.0, carbsG = 48.0, fatG = 7.0, fibreG = 6.0, defaultMealCategory = "Breakfast"),
        FoodItem(name = "Grilled Chicken Breast", servingSize = "150g", calories = 248, proteinG = 46.0, carbsG = 0.0, fatG = 5.4, fibreG = 0.0, defaultMealCategory = "Lunch"),
        FoodItem(name = "Steamed White Rice", servingSize = "1 cup (185g)", calories = 242, proteinG = 4.4, carbsG = 53.0, fatG = 0.4, fibreG = 0.6, defaultMealCategory = "Lunch"),
        FoodItem(name = "Greek Yogurt", servingSize = "170g", calories = 120, proteinG = 17.0, carbsG = 6.0, fatG = 2.0, fibreG = 0.0, defaultMealCategory = "Snacks"),
        FoodItem(name = "Whey Protein Shake", servingSize = "1 scoop (32g)", calories = 125, proteinG = 24.0, carbsG = 3.0, fatG = 1.5, fibreG = 0.0, defaultMealCategory = "Snacks"),
        FoodItem(name = "Banana", servingSize = "1 medium", calories = 105, proteinG = 1.3, carbsG = 27.0, fatG = 0.4, fibreG = 3.1, defaultMealCategory = "Snacks"),
        FoodItem(name = "Paneer Bhurji", servingSize = "100g", calories = 265, proteinG = 18.0, carbsG = 4.0, fatG = 20.0, fibreG = 0.5, defaultMealCategory = "Dinner"),
        FoodItem(name = "Dal Tadka", servingSize = "1 bowl (200g)", calories = 190, proteinG = 10.0, carbsG = 26.0, fatG = 5.0, fibreG = 7.0, defaultMealCategory = "Dinner"),
        FoodItem(name = "Mixed Salad", servingSize = "1 bowl", calories = 65, proteinG = 2.0, carbsG = 10.0, fatG = 1.8, fibreG = 4.0, defaultMealCategory = "Dinner")
    )

    val defaultHabits: List<HabitDefinition> = listOf(
        HabitDefinition(
            name = "Cigarette Counter",
            emoji = "🚭",
            frequency = "Daily",
            goalValue = 2.0,
            unit = "cigs",
            specialType = "CIGARETTE",
            isLowerBetter = true
        ),
        HabitDefinition(
            name = "Alcohol Tracker",
            emoji = "🫗",
            frequency = "Daily",
            goalValue = 0.0,
            unit = "drinks",
            specialType = "ALCOHOL",
            isLowerBetter = true
        ),
        HabitDefinition(
            name = "Screen Time",
            emoji = "📱",
            frequency = "Daily",
            goalValue = 180.0,
            unit = "min",
            specialType = "SCREEN_TIME",
            isLowerBetter = true
        ),
        HabitDefinition(
            name = "Study Time",
            emoji = "📚",
            frequency = "Daily",
            goalValue = 120.0,
            unit = "min",
            specialType = "STUDY",
            isLowerBetter = false
        )
    )

    val defaultSelfCareWindows: List<SelfCareWindow> = listOf(
        SelfCareWindow(name = "Morning Routine", startHour = 5, startMinute = 0, endHour = 10, endMinute = 0, sortOrder = 0),
        SelfCareWindow(name = "Afternoon Routine", startHour = 12, startMinute = 0, endHour = 16, endMinute = 0, sortOrder = 1),
        SelfCareWindow(name = "Evening Routine", startHour = 17, startMinute = 0, endHour = 21, endMinute = 0, sortOrder = 2),
        SelfCareWindow(name = "Night Routine", startHour = 21, startMinute = 0, endHour = 24, endMinute = 0, sortOrder = 3)
    )

    fun defaultSelfCareActivities(windowIds: List<Long>): List<SelfCareActivity> {
        val m = windowIds.getOrElse(0) { 1L }
        val a = windowIds.getOrElse(1) { m }
        val e = windowIds.getOrElse(2) { m }
        val n = windowIds.getOrElse(3) { m }
        return listOf(
            SelfCareActivity(title = "Morning Routine Check-in", category = "Morning routine", windowId = m, sortOrder = 0),
            SelfCareActivity(title = "Oral Hygiene", category = "Oral hygiene", windowId = m, sortOrder = 1),
            SelfCareActivity(title = "Morning Shower", category = "Shower", windowId = m, sortOrder = 2),
            SelfCareActivity(title = "AM Skincare", category = "Skincare", windowId = m, sortOrder = 3),
            SelfCareActivity(title = "Hair Care", category = "Hair care", windowId = m, sortOrder = 4),
            SelfCareActivity(title = "Personal Grooming", category = "Personal grooming", windowId = m, sortOrder = 5),
            SelfCareActivity(title = "Midday Meditation", category = "Meditation", windowId = a, sortOrder = 6),
            SelfCareActivity(title = "Mobility & Stretching", category = "Stretching", windowId = e, sortOrder = 7),
            SelfCareActivity(title = "Evening Reading", category = "Reading", windowId = e, sortOrder = 8),
            SelfCareActivity(title = "PM Skincare", category = "Skincare", windowId = n, sortOrder = 9),
            SelfCareActivity(title = "Night Routine Reset", category = "Night routine", windowId = n, sortOrder = 10),
            SelfCareActivity(title = "Sleep Routine (Screens Off)", category = "Sleep routine", windowId = n, sortOrder = 11)
        )
    }

    val motivationalMessages: List<String> = listOf(
        "Evolve every day — quiet consistency breaks every limit.",
        "Control your breath, own your sets, trust the process.",
        "One disciplined hour today builds next year's physique.",
        "Small daily victories compound into transformation.",
        "No shortcuts. Just clean reps, hydration, and recovery.",
        "Show up even at 70% — momentum is your superpower.",
        "Recovery sharpens strength. Honor rest like you honor iron."
    )

    val mealCategories: List<String> = listOf("Breakfast", "Lunch", "Snacks", "Dinner")

    val selfCareCategories: List<String> = listOf(
        "Skincare", "Hair care", "Oral hygiene", "Shower", "Sleep routine",
        "Morning routine", "Night routine", "Meditation", "Stretching",
        "Personal grooming", "Reading", "Custom"
    )
}
