package com.example.data

import android.content.Context
import com.example.core.SettingsStore
import com.example.data.local.AppDatabase
import com.example.data.repository.ExportImportEngine
import com.example.data.repository.WellnessRepository
import com.example.data.repository.WorkoutRepository

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.getInstance(context)
    val settingsStore: SettingsStore = SettingsStore(context)
    val wellnessRepository: WellnessRepository = WellnessRepository(
        nutritionDao = database.nutritionDao(),
        cardioDao = database.cardioDao(),
        hscDao = database.habitSelfCareDao()
    )
    val workoutRepository: WorkoutRepository = WorkoutRepository(
        workoutDao = database.workoutDao(),
        wellnessRepository = wellnessRepository
    )
    val exportImportEngine: ExportImportEngine = ExportImportEngine(
        context = context,
        database = database,
        settingsStore = settingsStore
    )
}
