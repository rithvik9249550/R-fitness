package com.example.data.repository

import com.example.core.CalorieEstimator
import com.example.core.DateUtil
import com.example.data.local.DailyWorkoutSession
import com.example.data.local.PersonalRecord
import com.example.data.local.SeedData
import com.example.data.local.WorkoutDao
import com.example.data.local.WorkoutExerciseRecord
import com.example.data.local.WorkoutSetRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ExerciseWithSets(
    val exercise: WorkoutExerciseRecord,
    val sets: List<WorkoutSetRecord>,
    val personalRecord: PersonalRecord? = null
) {
    val completedSets: Int get() = if (exercise.isWarmup) {
        if (exercise.warmupCompleted || sets.any { it.completed }) 1 else 0
    } else sets.count { it.completed }

    val totalSets: Int get() = if (exercise.isWarmup) 1 else sets.size.coerceAtLeast(1)

    val volumeKg: Double get() = if (exercise.isWarmup) 0.0 else sets.filter { it.completed }.sumOf { it.weightKg * it.reps }

    val isDone: Boolean get() = completedSets >= totalSets
}

data class FullWorkoutSession(
    val session: DailyWorkoutSession,
    val exercises: List<ExerciseWithSets>,
    val completionPercent: Int,
    val totalVolumeKg: Double,
    val completedSetCount: Int,
    val totalSetCount: Int
)

class WorkoutRepository(
    private val workoutDao: WorkoutDao,
    private val wellnessRepository: WellnessRepository
) {
    private val sessionMutex = Mutex()

    fun observeAllSessions(): Flow<List<DailyWorkoutSession>> = workoutDao.observeAllSessions()
    fun observeAllSets(): Flow<List<WorkoutSetRecord>> = workoutDao.observeAllSets()
    fun observeAllExercises(): Flow<List<WorkoutExerciseRecord>> = workoutDao.observeAllExercises()
    fun observePersonalRecords(): Flow<List<PersonalRecord>> = workoutDao.observePersonalRecords()

    fun observeFullSession(dateIso: String): Flow<FullWorkoutSession?> = combine(
        workoutDao.observeSessionByDate(dateIso),
        workoutDao.observeAllExercises(),
        workoutDao.observeSetsByDate(dateIso),
        workoutDao.observePersonalRecords()
    ) { session, allExercises, dateSets, prs ->
        if (session == null) return@combine null
        val prMap = prs.associateBy { it.exerciseName.lowercase() }
        val sessionExercises = allExercises
            .filter { it.sessionId == session.id }
            .sortedBy { it.orderIndex }
        val setsByEx = dateSets.groupBy { it.exerciseRecordId }

        val wrapped = sessionExercises.map { ex ->
            ExerciseWithSets(
                exercise = ex,
                sets = (setsByEx[ex.id] ?: emptyList()).sortedBy { it.setIndex },
                personalRecord = prMap[ex.name.lowercase()]
            )
        }
        val completedCount = wrapped.sumOf { it.completedSets }
        val totalCount = wrapped.sumOf { it.totalSets }.coerceAtLeast(1)
        val pct = if (session.isRestDay) 100 else ((completedCount * 100f) / totalCount).toInt().coerceIn(0, 100)
        val volume = wrapped.sumOf { it.volumeKg }
        FullWorkoutSession(
            session = session,
            exercises = wrapped,
            completionPercent = pct,
            totalVolumeKg = volume,
            completedSetCount = completedCount,
            totalSetCount = if (session.isRestDay) 0 else wrapped.sumOf { it.totalSets }
        )
    }

    /**
     * Ensures an independent, immutable-by-date workout snapshot exists for [dateIso].
     * Never overwrites existing past records!
     */
    suspend fun ensureSessionForDate(dateIso: String, startWeekday: Int, forceSplitDay: Int? = null): DailyWorkoutSession {
        return sessionMutex.withLock {
            val existing = workoutDao.getSessionByDate(dateIso)
            if (existing != null && forceSplitDay == null) {
                return@withLock existing
            }
            if (existing != null && forceSplitDay != null && existing.splitDay == forceSplitDay) {
                return@withLock existing
            }

            val splitDay = forceSplitDay ?: DateUtil.splitDayForDate(dateIso, startWeekday)
            val isRest = splitDay == 7
            val session = if (existing != null) {
                // Only replace exercises when user explicitly switches split day on that date
                val oldEx = workoutDao.getExercisesForSession(existing.id)
                oldEx.forEach {
                    workoutDao.deleteSetsForExercise(it.id)
                    workoutDao.deleteExercise(it)
                }
                existing.copy(
                    splitDay = splitDay,
                    title = SeedData.splitTitle(splitDay),
                    isRestDay = isRest,
                    status = if (isRest) "REST" else "PENDING",
                    estimatedCalories = 0
                ).also { workoutDao.upsertSession(it) }
            } else {
                val created = DailyWorkoutSession(
                    dateIso = dateIso,
                    splitDay = splitDay,
                    title = SeedData.splitTitle(splitDay),
                    isRestDay = isRest,
                    status = if (isRest) "REST" else "PENDING"
                )
                val newId = workoutDao.upsertSession(created)
                created.copy(id = newId)
            }

            if (!isRest) {
                val templates = workoutDao.getTemplateForDay(splitDay)
                templates.forEach { tmpl ->
                    val exId = workoutDao.insertExercise(
                        WorkoutExerciseRecord(
                            sessionId = session.id,
                            dateIso = dateIso,
                            orderIndex = tmpl.orderIndex,
                            name = tmpl.name,
                            muscleGroup = tmpl.muscleGroup,
                            isWarmup = tmpl.isWarmup
                        )
                    )
                    if (!tmpl.isWarmup) {
                        val prevSets = workoutDao.getPreviousSetsForExerciseName(tmpl.name, dateIso)
                        val latestDate = prevSets.firstOrNull()?.dateIso
                        val latestSessionSets = if (latestDate != null) {
                            prevSets.filter { it.dateIso == latestDate }.sortedBy { it.setIndex }
                        } else emptyList()

                        val setsToInsert = (1..tmpl.defaultSets).map { idx ->
                            val prev = latestSessionSets.firstOrNull { it.setIndex == idx }
                                ?: latestSessionSets.lastOrNull()
                            WorkoutSetRecord(
                                exerciseRecordId = exId,
                                dateIso = dateIso,
                                setIndex = idx,
                                weightKg = prev?.weightKg ?: 0.0,
                                reps = prev?.reps ?: 0,
                                completed = false,
                                prevWeightKg = prev?.weightKg,
                                prevReps = prev?.reps
                            )
                        }
                        workoutDao.insertSets(setsToInsert)
                    }
                }
            }
            session
        }
    }

    suspend fun toggleWarmup(exercise: WorkoutExerciseRecord, bodyWeightKg: Double) {
        val updated = exercise.copy(warmupCompleted = !exercise.warmupCompleted)
        workoutDao.updateExercise(updated)
        recomputeSessionStats(exercise.dateIso, bodyWeightKg)
    }

    suspend fun updateExerciseNameAndNotes(exercise: WorkoutExerciseRecord, newName: String, newNotes: String) {
        workoutDao.updateExercise(exercise.copy(name = newName.trim().ifEmpty { exercise.name }, notes = newNotes))
    }

    suspend fun addCustomExercise(
        sessionId: Long,
        dateIso: String,
        name: String,
        muscleGroup: String,
        setCount: Int,
        bodyWeightKg: Double
    ) {
        val existing = workoutDao.getExercisesForSession(sessionId)
        val nextIndex = (existing.maxOfOrNull { it.orderIndex } ?: -1) + 1
        val exId = workoutDao.insertExercise(
            WorkoutExerciseRecord(
                sessionId = sessionId,
                dateIso = dateIso,
                orderIndex = nextIndex,
                name = name.trim(),
                muscleGroup = muscleGroup,
                isCustom = true
            )
        )
        val count = setCount.coerceIn(1, 10)
        val sets = (1..count).map { idx ->
            WorkoutSetRecord(exerciseRecordId = exId, dateIso = dateIso, setIndex = idx)
        }
        workoutDao.insertSets(sets)
        recomputeSessionStats(dateIso, bodyWeightKg)
    }

    suspend fun deleteExerciseRecord(exercise: WorkoutExerciseRecord, bodyWeightKg: Double) {
        workoutDao.deleteSetsForExercise(exercise.id)
        workoutDao.deleteExercise(exercise)
        recomputeSessionStats(exercise.dateIso, bodyWeightKg)
    }

    suspend fun addSet(exercise: WorkoutExerciseRecord, bodyWeightKg: Double) {
        val current = workoutDao.getSetsForExercise(exercise.id)
        val last = current.maxByOrNull { it.setIndex }
        workoutDao.insertSet(
            WorkoutSetRecord(
                exerciseRecordId = exercise.id,
                dateIso = exercise.dateIso,
                setIndex = (last?.setIndex ?: 0) + 1,
                weightKg = last?.weightKg ?: 0.0,
                reps = last?.reps ?: 0,
                prevWeightKg = last?.prevWeightKg,
                prevReps = last?.prevReps
            )
        )
        recomputeSessionStats(exercise.dateIso, bodyWeightKg)
    }

    suspend fun removeSet(set: WorkoutSetRecord, bodyWeightKg: Double) {
        workoutDao.deleteSet(set)
        recomputeSessionStats(set.dateIso, bodyWeightKg)
    }

    /**
     * Updates a set's weight, reps, and completion status independently for its calendar date.
     * Returns true if a new Personal Record was just achieved!
     */
    suspend fun updateSet(
        set: WorkoutSetRecord,
        exerciseName: String,
        bodyWeightKg: Double
    ): Boolean {
        workoutDao.updateSet(set)
        var newPr = false
        if (set.completed && set.weightKg > 0.0 && set.reps > 0) {
            val e1rm = CalorieEstimator.estimateE1rm(set.weightKg, set.reps)
            val existingPr = workoutDao.getPersonalRecordByName(exerciseName)
            if (existingPr == null || set.weightKg > existingPr.maxWeightKg || e1rm > existingPr.bestE1rmKg + 0.25) {
                workoutDao.upsertPersonalRecord(
                    PersonalRecord(
                        id = existingPr?.id ?: 0,
                        exerciseName = exerciseName,
                        maxWeightKg = maxOf(existingPr?.maxWeightKg ?: 0.0, set.weightKg),
                        repsAtMaxWeight = if (set.weightKg >= (existingPr?.maxWeightKg ?: 0.0)) set.reps else existingPr?.repsAtMaxWeight ?: set.reps,
                        bestE1rmKg = maxOf(existingPr?.bestE1rmKg ?: 0.0, e1rm),
                        achievedDateIso = set.dateIso
                    )
                )
                if (existingPr != null) {
                    newPr = true
                    wellnessRepository.awardXpOnce(
                        key = "pr_${exerciseName.lowercase()}_${set.dateIso}",
                        dateIso = set.dateIso,
                        source = "WORKOUT",
                        points = 40,
                        description = "New PR on $exerciseName!"
                    )
                }
            }
        }
        recomputeSessionStats(set.dateIso, bodyWeightKg)
        return newPr
    }

    suspend fun updateSessionDuration(dateIso: String, durationMin: Int, restMin: Int, notes: String?, bodyWeightKg: Double) {
        val session = workoutDao.getSessionByDate(dateIso) ?: return
        val updated = session.copy(
            durationMinutes = durationMin.coerceAtLeast(0),
            restMinutes = restMin.coerceAtLeast(0),
            notes = notes ?: session.notes
        )
        workoutDao.upsertSession(updated)
        recomputeSessionStats(dateIso, bodyWeightKg)
    }

    suspend fun markSessionSkipped(dateIso: String) {
        val session = workoutDao.getSessionByDate(dateIso) ?: return
        if (!session.isRestDay) {
            workoutDao.upsertSession(session.copy(status = "SKIPPED"))
        }
    }

    suspend fun recomputeSessionStats(dateIso: String, bodyWeightKg: Double): DailyWorkoutSession? {
        val session = workoutDao.getSessionByDate(dateIso) ?: return null
        if (session.isRestDay) return session
        val exercises = workoutDao.getExercisesForSession(session.id)
        val sets = workoutDao.getSetsInRange(dateIso, dateIso)
        val setsByEx = sets.groupBy { it.exerciseRecordId }

        var totalSets = 0
        var completedSets = 0
        exercises.forEach { ex ->
            if (ex.isWarmup) {
                totalSets += 1
                if (ex.warmupCompleted) completedSets += 1
            } else {
                val exSets = setsByEx[ex.id] ?: emptyList()
                totalSets += exSets.size
                completedSets += exSets.count { it.completed }
            }
        }

        val status = when {
            totalSets == 0 -> "PENDING"
            completedSets >= totalSets -> "COMPLETED"
            completedSets > 0 -> "PARTIAL"
            session.status == "SKIPPED" -> "SKIPPED"
            else -> "PENDING"
        }

        val estCalories = CalorieEstimator.estimateWorkoutCalories(
            bodyWeightKg = bodyWeightKg,
            totalDurationMinutes = session.durationMinutes,
            restMinutes = session.restMinutes,
            completedSets = completedSets,
            muscleGroupSummary = session.title
        )

        val updated = session.copy(
            status = status,
            estimatedCalories = estCalories,
            completedAtMillis = if (status == "COMPLETED" && session.completedAtMillis == 0L) System.currentTimeMillis() else session.completedAtMillis
        )
        workoutDao.upsertSession(updated)

        if (status == "COMPLETED") {
            wellnessRepository.awardXpOnce(
                key = "workout_done_$dateIso",
                dateIso = dateIso,
                source = "WORKOUT",
                points = 120,
                description = "Completed ${session.title} workout"
            )
            wellnessRepository.checkAndUnlockAchievements(dateIso)
        } else if (status == "PARTIAL") {
            wellnessRepository.awardXpOnce(
                key = "workout_start_$dateIso",
                dateIso = dateIso,
                source = "WORKOUT",
                points = 25,
                description = "Started ${session.title}"
            )
        }
        return updated
    }

    fun calculateCurrentStreak(sessions: List<DailyWorkoutSession>, todayIso: String): Int {
        val statusMap = sessions.associate { it.dateIso to it.status }
        var streak = 0
        var cursor = todayIso
        // If today isn't done yet, start checking from yesterday so streak isn't unfairly broken mid-day
        if (statusMap[cursor] !in listOf("COMPLETED", "REST", "PARTIAL")) {
            cursor = DateUtil.addDays(cursor, -1)
        }
        repeat(365) {
            when (statusMap[cursor]) {
                "COMPLETED", "REST" -> {
                    streak++
                    cursor = DateUtil.addDays(cursor, -1)
                }
                else -> return streak
            }
        }
        return streak
    }

    suspend fun getSessionsInRange(startIso: String, endIso: String) = workoutDao.getSessionsInRange(startIso, endIso)
    suspend fun getExercisesInRange(startIso: String, endIso: String) = workoutDao.getExercisesInRange(startIso, endIso)
    suspend fun getSetsInRange(startIso: String, endIso: String) = workoutDao.getSetsInRange(startIso, endIso)
    suspend fun getAllPrs() = workoutDao.getAllPersonalRecords()
}
