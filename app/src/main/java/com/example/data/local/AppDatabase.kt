package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        SplitTemplateExercise::class,
        DailyWorkoutSession::class,
        WorkoutExerciseRecord::class,
        WorkoutSetRecord::class,
        PersonalRecord::class,
        FoodItem::class,
        MealLogEntry::class,
        WaterLogEntry::class,
        CardioTypeEntity::class,
        CardioLogEntry::class,
        HabitDefinition::class,
        HabitLogEntry::class,
        SelfCareWindow::class,
        SelfCareActivity::class,
        SelfCareLogEntry::class,
        XpEvent::class,
        AchievementUnlock::class,
        BodyMeasurement::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun nutritionDao(): NutritionDao
    abstract fun cardioDao(): CardioDao
    abstract fun habitSelfCareDao(): HabitSelfCareDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rfitness_local.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                populateDefaults(getInstance(context))
                            }
                        }
                    })
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun populateDefaults(database: AppDatabase) {
            val workoutDao = database.workoutDao()
            if (workoutDao.getTemplateForDay(1).isEmpty()) {
                workoutDao.insertTemplates(SeedData.predefinedSplitExercises)
            }
            val nutritionDao = database.nutritionDao()
            if (nutritionDao.getAllFoods().isEmpty()) {
                nutritionDao.insertFoods(SeedData.defaultFoods)
            }
            val cardioDao = database.cardioDao()
            // Insert cardio types safely
            cardioDao.insertCardioTypes(SeedData.defaultCardioTypes)

            val hscDao = database.habitSelfCareDao()
            if (hscDao.getAllHabits().isEmpty()) {
                hscDao.insertHabits(SeedData.defaultHabits)
            }
            if (hscDao.getAllWindows().isEmpty()) {
                val ids = SeedData.defaultSelfCareWindows.map { hscDao.upsertWindow(it) }
                hscDao.insertActivities(SeedData.defaultSelfCareActivities(ids))
            }
        }
    }
}
