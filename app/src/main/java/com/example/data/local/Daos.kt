package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM split_template_exercises WHERE splitDay = :splitDay ORDER BY orderIndex ASC")
    suspend fun getTemplateForDay(splitDay: Int): List<SplitTemplateExercise>

    @Query("SELECT * FROM split_template_exercises ORDER BY splitDay ASC, orderIndex ASC")
    fun observeAllTemplates(): Flow<List<SplitTemplateExercise>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplates(items: List<SplitTemplateExercise>)

    @Query("SELECT * FROM daily_workout_sessions WHERE dateIso = :dateIso LIMIT 1")
    fun observeSessionByDate(dateIso: String): Flow<DailyWorkoutSession?>

    @Query("SELECT * FROM daily_workout_sessions WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getSessionByDate(dateIso: String): DailyWorkoutSession?

    @Query("SELECT * FROM daily_workout_sessions ORDER BY dateIso DESC")
    fun observeAllSessions(): Flow<List<DailyWorkoutSession>>

    @Query("SELECT * FROM daily_workout_sessions WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getSessionsInRange(startIso: String, endIso: String): List<DailyWorkoutSession>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: DailyWorkoutSession): Long

    @Query("SELECT * FROM workout_exercises WHERE sessionId = :sessionId ORDER BY orderIndex ASC")
    fun observeExercisesForSession(sessionId: Long): Flow<List<WorkoutExerciseRecord>>

    @Query("SELECT * FROM workout_exercises WHERE sessionId = :sessionId ORDER BY orderIndex ASC")
    suspend fun getExercisesForSession(sessionId: Long): List<WorkoutExerciseRecord>

    @Query("SELECT * FROM workout_exercises WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC, orderIndex ASC")
    suspend fun getExercisesInRange(startIso: String, endIso: String): List<WorkoutExerciseRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: WorkoutExerciseRecord): Long

    @Update
    suspend fun updateExercise(exercise: WorkoutExerciseRecord)

    @Delete
    suspend fun deleteExercise(exercise: WorkoutExerciseRecord)

    @Query("SELECT * FROM workout_sets WHERE dateIso = :dateIso ORDER BY exerciseRecordId ASC, setIndex ASC")
    fun observeSetsByDate(dateIso: String): Flow<List<WorkoutSetRecord>>

    @Query("SELECT * FROM workout_sets WHERE exerciseRecordId = :exerciseId ORDER BY setIndex ASC")
    suspend fun getSetsForExercise(exerciseId: Long): List<WorkoutSetRecord>

    @Query("SELECT * FROM workout_sets WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC, exerciseRecordId ASC, setIndex ASC")
    suspend fun getSetsInRange(startIso: String, endIso: String): List<WorkoutSetRecord>

    @Query("SELECT * FROM workout_sets ORDER BY dateIso ASC")
    fun observeAllSets(): Flow<List<WorkoutSetRecord>>

    @Query("SELECT * FROM workout_exercises ORDER BY dateIso ASC, orderIndex ASC")
    fun observeAllExercises(): Flow<List<WorkoutExerciseRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: WorkoutSetRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSets(sets: List<WorkoutSetRecord>)

    @Update
    suspend fun updateSet(set: WorkoutSetRecord)

    @Delete
    suspend fun deleteSet(set: WorkoutSetRecord)

    @Query("DELETE FROM workout_sets WHERE exerciseRecordId = :exerciseId")
    suspend fun deleteSetsForExercise(exerciseId: Long)

    @Query(
        """
        SELECT ws.* FROM workout_sets ws
        INNER JOIN workout_exercises we ON ws.exerciseRecordId = we.id
        WHERE LOWER(we.name) = LOWER(:exerciseName)
          AND ws.dateIso < :beforeDateIso
          AND ws.completed = 1
        ORDER BY ws.dateIso DESC, ws.setIndex ASC
        LIMIT 12
        """
    )
    suspend fun getPreviousSetsForExerciseName(exerciseName: String, beforeDateIso: String): List<WorkoutSetRecord>

    @Query("SELECT * FROM personal_records ORDER BY exerciseName ASC")
    fun observePersonalRecords(): Flow<List<PersonalRecord>>

    @Query("SELECT * FROM personal_records WHERE LOWER(exerciseName) = LOWER(:name) LIMIT 1")
    suspend fun getPersonalRecordByName(name: String): PersonalRecord?

    @Query("SELECT * FROM personal_records")
    suspend fun getAllPersonalRecords(): List<PersonalRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPersonalRecord(pr: PersonalRecord)

    @Query("DELETE FROM daily_workout_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM workout_exercises")
    suspend fun clearExercises()

    @Query("DELETE FROM workout_sets")
    suspend fun clearSets()

    @Query("DELETE FROM personal_records")
    suspend fun clearPrs()
}

@Dao
interface NutritionDao {
    @Query("SELECT * FROM food_items ORDER BY name ASC")
    fun observeFoods(): Flow<List<FoodItem>>

    @Query("SELECT * FROM food_items ORDER BY name ASC")
    suspend fun getAllFoods(): List<FoodItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFood(food: FoodItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoods(foods: List<FoodItem>)

    @Delete
    suspend fun deleteFood(food: FoodItem)

    @Query("SELECT * FROM meal_logs WHERE dateIso = :dateIso ORDER BY loggedAtMillis ASC")
    fun observeMealsByDate(dateIso: String): Flow<List<MealLogEntry>>

    @Query("SELECT * FROM meal_logs ORDER BY dateIso DESC, loggedAtMillis DESC")
    fun observeAllMeals(): Flow<List<MealLogEntry>>

    @Query("SELECT * FROM meal_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getMealsInRange(startIso: String, endIso: String): List<MealLogEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(entry: MealLogEntry): Long

    @Delete
    suspend fun deleteMeal(entry: MealLogEntry)

    @Query("SELECT * FROM water_logs WHERE dateIso = :dateIso ORDER BY loggedAtMillis DESC")
    fun observeWaterByDate(dateIso: String): Flow<List<WaterLogEntry>>

    @Query("SELECT * FROM water_logs ORDER BY dateIso DESC")
    fun observeAllWater(): Flow<List<WaterLogEntry>>

    @Query("SELECT * FROM water_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getWaterInRange(startIso: String, endIso: String): List<WaterLogEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWater(entry: WaterLogEntry): Long

    @Delete
    suspend fun deleteWater(entry: WaterLogEntry)

    @Query("DELETE FROM meal_logs")
    suspend fun clearMeals()

    @Query("DELETE FROM water_logs")
    suspend fun clearWater()

    @Query("DELETE FROM food_items")
    suspend fun clearFoods()
}

@Dao
interface CardioDao {
    @Query("SELECT * FROM cardio_types ORDER BY isCustom ASC, name ASC")
    fun observeCardioTypes(): Flow<List<CardioTypeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCardioType(type: CardioTypeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCardioTypes(types: List<CardioTypeEntity>)

    @Delete
    suspend fun deleteCardioType(type: CardioTypeEntity)

    @Query("SELECT * FROM cardio_logs WHERE dateIso = :dateIso ORDER BY loggedAtMillis DESC")
    fun observeCardioByDate(dateIso: String): Flow<List<CardioLogEntry>>

    @Query("SELECT * FROM cardio_logs ORDER BY dateIso DESC, loggedAtMillis DESC")
    fun observeAllCardio(): Flow<List<CardioLogEntry>>

    @Query("SELECT * FROM cardio_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getCardioInRange(startIso: String, endIso: String): List<CardioLogEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCardioLog(log: CardioLogEntry): Long

    @Delete
    suspend fun deleteCardioLog(log: CardioLogEntry)

    @Query("DELETE FROM cardio_logs")
    suspend fun clearCardioLogs()

    @Query("DELETE FROM cardio_types")
    suspend fun clearCardioTypes()
}

@Dao
interface HabitSelfCareDao {
    // Habits
    @Query("SELECT * FROM habit_definitions ORDER BY CASE WHEN specialType = 'GENERAL' THEN 1 ELSE 0 END, id ASC")
    fun observeHabits(): Flow<List<HabitDefinition>>

    @Query("SELECT * FROM habit_definitions")
    suspend fun getAllHabits(): List<HabitDefinition>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitDefinition): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabits(habits: List<HabitDefinition>)

    @Delete
    suspend fun deleteHabit(habit: HabitDefinition)

    @Query("SELECT * FROM habit_logs WHERE dateIso = :dateIso")
    fun observeHabitLogsByDate(dateIso: String): Flow<List<HabitLogEntry>>

    @Query("SELECT * FROM habit_logs ORDER BY dateIso DESC")
    fun observeAllHabitLogs(): Flow<List<HabitLogEntry>>

    @Query("SELECT * FROM habit_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getHabitLogsInRange(startIso: String, endIso: String): List<HabitLogEntry>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND dateIso = :dateIso LIMIT 1")
    suspend fun getHabitLog(habitId: Long, dateIso: String): HabitLogEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(entry: HabitLogEntry): Long

    // Self-Care Windows
    @Query("SELECT * FROM self_care_windows ORDER BY sortOrder ASC, startHour ASC")
    fun observeWindows(): Flow<List<SelfCareWindow>>

    @Query("SELECT * FROM self_care_windows ORDER BY sortOrder ASC")
    suspend fun getAllWindows(): List<SelfCareWindow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWindow(window: SelfCareWindow): Long

    @Delete
    suspend fun deleteWindow(window: SelfCareWindow)

    // Self-Care Activities
    @Query("SELECT * FROM self_care_activities ORDER BY sortOrder ASC, id ASC")
    fun observeActivities(): Flow<List<SelfCareActivity>>

    @Query("SELECT * FROM self_care_activities ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllActivities(): List<SelfCareActivity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(activity: SelfCareActivity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(activities: List<SelfCareActivity>)

    @Delete
    suspend fun deleteActivity(activity: SelfCareActivity)

    // Self-Care Logs
    @Query("SELECT * FROM self_care_logs WHERE dateIso = :dateIso")
    fun observeSelfCareLogsByDate(dateIso: String): Flow<List<SelfCareLogEntry>>

    @Query("SELECT * FROM self_care_logs ORDER BY dateIso DESC")
    fun observeAllSelfCareLogs(): Flow<List<SelfCareLogEntry>>

    @Query("SELECT * FROM self_care_logs WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getSelfCareLogsInRange(startIso: String, endIso: String): List<SelfCareLogEntry>

    @Query("SELECT * FROM self_care_logs WHERE activityId = :activityId AND dateIso = :dateIso LIMIT 1")
    suspend fun getSelfCareLog(activityId: Long, dateIso: String): SelfCareLogEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSelfCareLog(entry: SelfCareLogEntry): Long

    // XP & Achievements
    @Query("SELECT * FROM xp_events ORDER BY createdAtMillis DESC")
    fun observeXpEvents(): Flow<List<XpEvent>>

    @Query("SELECT * FROM xp_events WHERE eventKey = :key LIMIT 1")
    suspend fun getXpByKey(key: String): XpEvent?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertXp(event: XpEvent): Long

    @Query("SELECT * FROM achievements ORDER BY unlockedDateIso DESC")
    fun observeAchievements(): Flow<List<AchievementUnlock>>

    @Query("SELECT * FROM achievements WHERE badgeId = :badgeId LIMIT 1")
    suspend fun getAchievement(badgeId: String): AchievementUnlock?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievement(badge: AchievementUnlock): Long

    // Body Measurements
    @Query("SELECT * FROM body_measurements ORDER BY dateIso ASC")
    fun observeMeasurements(): Flow<List<BodyMeasurement>>

    @Query("SELECT * FROM body_measurements WHERE dateIso BETWEEN :startIso AND :endIso ORDER BY dateIso ASC")
    suspend fun getMeasurementsInRange(startIso: String, endIso: String): List<BodyMeasurement>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeasurement(item: BodyMeasurement): Long

    // Clears
    @Query("DELETE FROM habit_logs")
    suspend fun clearHabitLogs()

    @Query("DELETE FROM habit_definitions")
    suspend fun clearHabits()

    @Query("DELETE FROM self_care_logs")
    suspend fun clearSelfCareLogs()

    @Query("DELETE FROM self_care_activities")
    suspend fun clearSelfCareActivities()

    @Query("DELETE FROM self_care_windows")
    suspend fun clearSelfCareWindows()

    @Query("DELETE FROM xp_events")
    suspend fun clearXp()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("DELETE FROM body_measurements")
    suspend fun clearMeasurements()
}
