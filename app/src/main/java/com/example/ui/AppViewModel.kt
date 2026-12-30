package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.RFitnessApp
import com.example.core.DateUtil
import com.example.core.UserSettings
import com.example.data.local.AchievementUnlock
import com.example.data.local.BodyMeasurement
import com.example.data.local.CardioLogEntry
import com.example.data.local.CardioTypeEntity
import com.example.data.local.DailyWorkoutSession
import com.example.data.local.FoodItem
import com.example.data.local.HabitDefinition
import com.example.data.local.HabitLogEntry
import com.example.data.local.MealLogEntry
import com.example.data.local.PersonalRecord
import com.example.data.local.SelfCareActivity
import com.example.data.local.SelfCareLogEntry
import com.example.data.local.SelfCareWindow
import com.example.data.local.WaterLogEntry
import com.example.data.local.WorkoutExerciseRecord
import com.example.data.local.WorkoutSetRecord
import com.example.data.local.XpEvent
import com.example.data.repository.DailyNutritionTotals
import com.example.data.repository.ExportPayload
import com.example.data.repository.ExportRange
import com.example.data.repository.FullWorkoutSession
import com.example.ui.glass.AppDestination
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CelebrationBanner(
    val title: String,
    val subtitle: String = "",
    val emoji: String = "✨"
)

data class RestTimerState(
    val totalSeconds: Int = 90,
    val remainingSeconds: Int = 0,
    val isRunning: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as RFitnessApp).container
    private val settingsStore = container.settingsStore
    private val workoutRepo = container.workoutRepository
    private val wellnessRepo = container.wellnessRepository
    private val exportEngine = container.exportImportEngine

    val todayIso: String = DateUtil.todayIso()

    private val _selectedDestination = MutableStateFlow(AppDestination.HOME)
    val selectedDestination: StateFlow<AppDestination> = _selectedDestination.asStateFlow()

    private val _progressSubTab = MutableStateFlow(0) // 0=Analytics, 1=Habits, 2=Self-Care
    val progressSubTab: StateFlow<Int> = _progressSubTab.asStateFlow()

    private val _activeDateIso = MutableStateFlow(todayIso)
    val activeDateIso: StateFlow<String> = _activeDateIso.asStateFlow()

    private val _celebration = MutableStateFlow<CelebrationBanner?>(null)
    val celebration: StateFlow<CelebrationBanner?> = _celebration.asStateFlow()

    // Workout Stopwatch & Rest Timer
    private val _stopwatchRunning = MutableStateFlow(false)
    val stopwatchRunning: StateFlow<Boolean> = _stopwatchRunning.asStateFlow()
    private val _stopwatchSeconds = MutableStateFlow(0)
    val stopwatchSeconds: StateFlow<Int> = _stopwatchSeconds.asStateFlow()
    private var stopwatchJob: Job? = null

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()
    private var restTimerJob: Job? = null

    // Export preview state
    private val _exportPayload = MutableStateFlow<ExportPayload?>(null)
    val exportPayload: StateFlow<ExportPayload?> = _exportPayload.asStateFlow()
    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    // Reactive Core Flows
    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val allSessions: StateFlow<List<DailyWorkoutSession>> = workoutRepo.observeAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWorkoutExercises: StateFlow<List<WorkoutExerciseRecord>> = workoutRepo.observeAllExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWorkoutSets: StateFlow<List<WorkoutSetRecord>> = workoutRepo.observeAllSets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personalRecords: StateFlow<List<PersonalRecord>> = workoutRepo.observePersonalRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeWorkout: StateFlow<FullWorkoutSession?> = _activeDateIso
        .flatMapLatest { date -> workoutRepo.observeFullSession(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val todayWorkout: StateFlow<FullWorkoutSession?> = workoutRepo.observeFullSession(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val foods: StateFlow<List<FoodItem>> = wellnessRepo.observeFoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeMeals: StateFlow<List<MealLogEntry>> = _activeDateIso
        .flatMapLatest { wellnessRepo.observeMealsByDate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayMeals: StateFlow<List<MealLogEntry>> = wellnessRepo.observeMealsByDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMeals: StateFlow<List<MealLogEntry>> = wellnessRepo.observeAllMeals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeWater: StateFlow<List<WaterLogEntry>> = _activeDateIso
        .flatMapLatest { wellnessRepo.observeWaterByDate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayWater: StateFlow<List<WaterLogEntry>> = wellnessRepo.observeWaterByDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWater: StateFlow<List<WaterLogEntry>> = wellnessRepo.observeAllWater()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cardioTypes: StateFlow<List<CardioTypeEntity>> = wellnessRepo.observeCardioTypes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCardio: StateFlow<List<CardioLogEntry>> = _activeDateIso
        .flatMapLatest { wellnessRepo.observeCardioByDate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayCardio: StateFlow<List<CardioLogEntry>> = wellnessRepo.observeCardioByDate(todayIso)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCardio: StateFlow<List<CardioLogEntry>> = wellnessRepo.observeAllCardio()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val habits: StateFlow<List<HabitDefinition>> = wellnessRepo.observeHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHabitLogs: StateFlow<List<HabitLogEntry>> = wellnessRepo.observeAllHabitLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selfCareWindows: StateFlow<List<SelfCareWindow>> = wellnessRepo.observeWindows()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selfCareActivities: StateFlow<List<SelfCareActivity>> = wellnessRepo.observeActivities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSelfCareLogs: StateFlow<List<SelfCareLogEntry>> = wellnessRepo.observeAllSelfCareLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val xpEvents: StateFlow<List<XpEvent>> = wellnessRepo.observeXpEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<AchievementUnlock>> = wellnessRepo.observeAchievements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val measurements: StateFlow<List<BodyMeasurement>> = wellnessRepo.observeMeasurements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val s = settingsStore.current()
            workoutRepo.ensureSessionForDate(todayIso, s.startingWeekday)
        }
    }

    fun navigateTo(dest: AppDestination, progressTab: Int? = null) {
        _selectedDestination.value = dest
        if (progressTab != null) {
            _progressSubTab.value = progressTab
        }
    }

    fun setProgressSubTab(tab: Int) {
        _progressSubTab.value = tab.coerceIn(0, 2)
    }

    fun selectDate(dateIso: String, forceLoadSession: Boolean = true) {
        _activeDateIso.value = dateIso
        if (forceLoadSession) {
            viewModelScope.launch {
                val s = settingsStore.current()
                workoutRepo.ensureSessionForDate(dateIso, s.startingWeekday)
            }
        }
    }

    fun switchSplitDayForActiveDate(splitDay: Int) {
        viewModelScope.launch {
            val s = settingsStore.current()
            workoutRepo.ensureSessionForDate(_activeDateIso.value, s.startingWeekday, forceSplitDay = splitDay)
        }
    }

    // Workout actions
    fun toggleWarmup(exercise: WorkoutExerciseRecord) {
        viewModelScope.launch {
            workoutRepo.toggleWarmup(exercise, settings.value.currentWeightKg)
        }
    }

    fun updateSet(set: WorkoutSetRecord, exerciseName: String, autoStartRestOnComplete: Boolean = false) {
        viewModelScope.launch {
            val wasDone = set.completed
            val newPr = workoutRepo.updateSet(set, exerciseName, settings.value.currentWeightKg)
            if (newPr) {
                triggerCelebration("New Personal Record!", "$exerciseName • ${set.weightKg} kg × ${set.reps}", "🏆")
            }
            if (autoStartRestOnComplete && wasDone) {
                startRestTimer(settings.value.defaultRestSeconds)
            }
        }
    }

    fun addSet(exercise: WorkoutExerciseRecord) {
        viewModelScope.launch { workoutRepo.addSet(exercise, settings.value.currentWeightKg) }
    }

    fun removeSet(set: WorkoutSetRecord) {
        viewModelScope.launch { workoutRepo.removeSet(set, settings.value.currentWeightKg) }
    }

    fun updateExercise(exercise: WorkoutExerciseRecord, name: String, notes: String) {
        viewModelScope.launch { workoutRepo.updateExerciseNameAndNotes(exercise, name, notes) }
    }

    fun addCustomExercise(sessionId: Long, name: String, muscleGroup: String, sets: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            workoutRepo.addCustomExercise(
                sessionId = sessionId,
                dateIso = _activeDateIso.value,
                name = name,
                muscleGroup = muscleGroup,
                setCount = sets,
                bodyWeightKg = settings.value.currentWeightKg
            )
        }
    }

    fun deleteExercise(exercise: WorkoutExerciseRecord) {
        viewModelScope.launch { workoutRepo.deleteExerciseRecord(exercise, settings.value.currentWeightKg) }
    }

    fun saveSessionDurationAndNotes(durationMin: Int, restMin: Int, notes: String) {
        viewModelScope.launch {
            workoutRepo.updateSessionDuration(_activeDateIso.value, durationMin, restMin, notes, settings.value.currentWeightKg)
        }
    }

    fun markActiveSkipped() {
        viewModelScope.launch { workoutRepo.markSessionSkipped(_activeDateIso.value) }
    }

    // Stopwatch
    fun toggleStopwatch() {
        if (_stopwatchRunning.value) {
            _stopwatchRunning.value = false
            stopwatchJob?.cancel()
            val mins = (_stopwatchSeconds.value / 60).coerceAtLeast(1)
            viewModelScope.launch {
                val curr = activeWorkout.value?.session ?: return@launch
                workoutRepo.updateSessionDuration(
                    curr.dateIso,
                    maxOf(curr.durationMinutes, mins),
                    curr.restMinutes,
                    null,
                    settings.value.currentWeightKg
                )
            }
        } else {
            _stopwatchRunning.value = true
            stopwatchJob?.cancel()
            stopwatchJob = viewModelScope.launch {
                while (_stopwatchRunning.value) {
                    delay(1000)
                    _stopwatchSeconds.value += 1
                }
            }
        }
    }

    fun resetStopwatch() {
        stopwatchJob?.cancel()
        _stopwatchRunning.value = false
        _stopwatchSeconds.value = 0
    }

    // Rest Timer
    fun startRestTimer(seconds: Int) {
        restTimerJob?.cancel()
        val safeSec = seconds.coerceIn(5, 600)
        _restTimer.value = RestTimerState(totalSeconds = safeSec, remainingSeconds = safeSec, isRunning = true)
        restTimerJob = viewModelScope.launch {
            val endTime = System.currentTimeMillis() + safeSec * 1000L
            while (true) {
                val rem = ((endTime - System.currentTimeMillis() + 999L) / 1000L).toInt()
                if (rem <= 0) {
                    _restTimer.value = RestTimerState(totalSeconds = safeSec, remainingSeconds = 0, isRunning = false)
                    vibratePulse()
                    triggerCelebration("Rest Complete", "Time for your next set!", "⚡")
                    break
                }
                _restTimer.value = RestTimerState(totalSeconds = safeSec, remainingSeconds = rem, isRunning = true)
                delay(250)
            }
        }
    }

    fun stopRestTimer() {
        restTimerJob?.cancel()
        _restTimer.value = _restTimer.value.copy(isRunning = false, remainingSeconds = 0)
    }

    // Water & Nutrition
    fun addWater(amountMl: Int, dateIso: String = _activeDateIso.value) {
        viewModelScope.launch {
            val prev = (if (dateIso == todayIso) todayWater.value else activeWater.value).sumOf { it.amountMl }
            val target = settings.value.waterTargetMl
            wellnessRepo.addWater(dateIso, amountMl, target)
            if (prev < target && prev + amountMl >= target) {
                triggerCelebration("Hydration Goal Hit!", "$target ml completed • +35 XP", "💧")
            }
        }
    }

    fun deleteWater(entry: WaterLogEntry) {
        viewModelScope.launch { wellnessRepo.deleteWater(entry) }
    }

    fun saveFood(food: FoodItem) {
        viewModelScope.launch { wellnessRepo.saveFood(food) }
    }

    fun deleteFood(food: FoodItem) {
        viewModelScope.launch { wellnessRepo.deleteFood(food) }
    }

    fun logMeal(category: String, food: FoodItem, servings: Double, dateIso: String = _activeDateIso.value) {
        viewModelScope.launch { wellnessRepo.logMeal(dateIso, category, food, servings) }
    }

    fun logQuickMeal(entry: MealLogEntry) {
        viewModelScope.launch { wellnessRepo.logCustomMeal(entry) }
    }

    fun deleteMeal(entry: MealLogEntry) {
        viewModelScope.launch { wellnessRepo.deleteMeal(entry) }
    }

    fun nutritionTotals(meals: List<MealLogEntry>): DailyNutritionTotals = wellnessRepo.nutritionTotals(meals)

    // Cardio
    fun addCardioType(name: String, emoji: String) {
        if (name.isBlank()) return
        viewModelScope.launch { wellnessRepo.addCardioType(name, emoji) }
    }

    fun logCardio(
        type: String,
        durationMin: Int,
        distanceKm: Double,
        intensity: String,
        manualCalories: Int?,
        notes: String,
        dateIso: String = _activeDateIso.value
    ) {
        viewModelScope.launch {
            wellnessRepo.logCardio(
                dateIso = dateIso,
                type = type,
                durationMin = durationMin,
                distanceKm = distanceKm,
                intensity = intensity,
                bodyWeightKg = settings.value.currentWeightKg,
                manualCalories = manualCalories,
                notes = notes
            )
            triggerCelebration("Cardio Logged!", "$type • $durationMin min • +60 XP", "🏃")
        }
    }

    fun deleteCardio(entry: CardioLogEntry) {
        viewModelScope.launch { wellnessRepo.deleteCardio(entry) }
    }

    // Habits
    fun saveHabit(habit: HabitDefinition) {
        viewModelScope.launch { wellnessRepo.saveHabit(habit) }
    }

    fun deleteHabit(habit: HabitDefinition) {
        viewModelScope.launch { wellnessRepo.deleteHabit(habit) }
    }

    fun updateHabitLog(habit: HabitDefinition, value: Double, completed: Boolean, dateIso: String = _activeDateIso.value) {
        viewModelScope.launch {
            val tag = wellnessRepo.updateHabitLog(habit, dateIso, value, completed)
            when (tag) {
                "CIG_MILESTONE" -> triggerCelebration("Strong Choice!", "Under ${habit.goalValue.toInt()} today • Keep protecting your lungs", "🌬️")
                "STUDY_BURST" -> triggerCelebration("Study Target Reached!", "${value.toInt()} min focused • +45 XP", "⚡")
                "ALCOHOL_FREE" -> triggerCelebration("Clear Mind Milestone!", "Alcohol-free day logged", "✨")
            }
        }
    }

    // Self-Care
    fun saveSelfCareWindow(window: SelfCareWindow) {
        viewModelScope.launch { wellnessRepo.saveWindow(window) }
    }

    fun deleteSelfCareWindow(window: SelfCareWindow) {
        viewModelScope.launch { wellnessRepo.deleteWindow(window) }
    }

    fun saveSelfCareActivity(activity: SelfCareActivity) {
        viewModelScope.launch { wellnessRepo.saveActivity(activity) }
    }

    fun deleteSelfCareActivity(activity: SelfCareActivity) {
        viewModelScope.launch { wellnessRepo.deleteActivity(activity) }
    }

    fun moveSelfCareActivity(activity: SelfCareActivity, delta: Int) {
        viewModelScope.launch { wellnessRepo.moveActivityOrder(activity, delta, selfCareActivities.value) }
    }

    fun toggleSelfCareActivity(activity: SelfCareActivity, dateIso: String = _activeDateIso.value) {
        viewModelScope.launch {
            when (wellnessRepo.toggleSelfCareActivity(activity, dateIso)) {
                "FULL_SELFCARE_AURA" -> triggerCelebration("Ultra Self-Care Complete!", "Every daily ritual completed • +80 XP", "💎")
                "WINDOW_COMPLETE" -> triggerCelebration("Routine Complete!", "Glowing progress • +25 XP", "✨")
            }
        }
    }

    // Measurements & Settings
    fun logBodyWeight(weightKg: Double, notes: String = "") {
        viewModelScope.launch {
            wellnessRepo.logBodyWeight(todayIso, weightKg, notes)
            settingsStore.update { it.copy(currentWeightKg = weightKg) }
            triggerCelebration("Weight Updated", "$weightKg kg recorded", "⚖️")
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun workoutStreak(): Int = workoutRepo.calculateCurrentStreak(allSessions.value, todayIso)
    fun selfCareStreak(): Int = wellnessRepo.calculateSelfCareStreak(selfCareActivities.value, allSelfCareLogs.value, todayIso)

    // Export & Backup
    fun buildExport(range: ExportRange, customStartIso: String = DateUtil.addDays(todayIso, -14), customEndIso: String = todayIso) {
        viewModelScope.launch {
            val payload = exportEngine.generateExport(range, customStartIso, customEndIso)
            _exportPayload.value = payload
        }
    }

    fun shareExportJson(range: ExportRange, customStartIso: String = DateUtil.addDays(todayIso, -14), customEndIso: String = todayIso) {
        viewModelScope.launch {
            val payload = exportEngine.generateExport(range, customStartIso, customEndIso)
            _exportPayload.value = payload
            exportEngine.shareFile(
                content = payload.jsonString,
                filename = "${payload.fileLabel}.json",
                mimeType = "application/json",
                chooserTitle = "Share R fitness JSON to ChatGPT"
            )
        }
    }

    fun shareExportMarkdown(range: ExportRange, customStartIso: String = DateUtil.addDays(todayIso, -14), customEndIso: String = todayIso) {
        viewModelScope.launch {
            val payload = exportEngine.generateExport(range, customStartIso, customEndIso)
            _exportPayload.value = payload
            exportEngine.shareFile(
                content = payload.markdownSummary,
                filename = "${payload.fileLabel}.md",
                mimeType = "text/markdown",
                chooserTitle = "Share R fitness Summary"
            )
        }
    }

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val result = exportEngine.importBackupJson(json)
            _exportMessage.value = result.getOrElse { "Import failed: ${it.localizedMessage}" }
        }
    }

    fun clearExportMessage() {
        _exportMessage.value = null
    }

    fun resetAllData() {
        viewModelScope.launch {
            exportEngine.resetAllData()
            val s = settingsStore.current()
            workoutRepo.ensureSessionForDate(todayIso, s.startingWeekday)
            _exportMessage.value = "All data reset to clean R fitness defaults."
        }
    }

    private fun triggerCelebration(title: String, subtitle: String, emoji: String) {
        viewModelScope.launch {
            _celebration.value = CelebrationBanner(title, subtitle, emoji)
            delay(2600)
            if (_celebration.value?.title == title) {
                _celebration.value = null
            }
        }
    }

    private fun vibratePulse() {
        runCatching {
            val ctx = getApplication<Application>()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(180)
            }
        }
    }
}
