package com.rotinafitness.app.data.repository

import com.rotinafitness.app.data.local.AppDao
import com.rotinafitness.app.data.local.ExerciseEntity
import com.rotinafitness.app.data.local.MedicationEntity
import com.rotinafitness.app.data.local.MedicationLogEntity
import com.rotinafitness.app.data.local.RoutineEntity
import com.rotinafitness.app.data.local.RoutineLogEntity
import com.rotinafitness.app.data.local.UserPreferences
import com.rotinafitness.app.data.local.UserPreferencesStore
import com.rotinafitness.app.data.local.WaterLogEntity
import com.rotinafitness.app.data.local.WorkoutDayEntity
import com.rotinafitness.app.data.local.WorkoutExerciseEntity
import com.rotinafitness.app.data.local.WorkoutPlanEntity
import com.rotinafitness.app.data.local.WorkoutSetLogEntity
import com.rotinafitness.app.data.remote.SupabaseRestClient
import com.rotinafitness.app.domain.importer.ExerciseFuzzyMatcher
import com.rotinafitness.app.domain.importer.WhatsAppWorkoutParser
import com.rotinafitness.app.domain.model.ActiveWorkoutPlanState
import com.rotinafitness.app.domain.model.ExerciseCatalogSeed
import com.rotinafitness.app.domain.model.ExerciseGuide
import com.rotinafitness.app.domain.model.MedicationTodayItem
import com.rotinafitness.app.domain.model.RoutineTodayItem
import com.rotinafitness.app.domain.model.SyncStatus
import com.rotinafitness.app.domain.model.WaterLogItem
import com.rotinafitness.app.domain.model.WorkoutDayWithExercises
import com.rotinafitness.app.domain.model.WorkoutExerciseDetail
import com.rotinafitness.app.domain.model.WorkoutImportPayload
import com.rotinafitness.app.notifications.ExactMedicationAlarmScheduler
import com.rotinafitness.app.notifications.HydrationReminderWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FitnessRepository(
    private val dao: AppDao,
    private val prefs: UserPreferencesStore,
    private val supabase: SupabaseRestClient,
    private val alarmScheduler: ExactMedicationAlarmScheduler,
    private val scheduleWaterReminders: (Boolean) -> Unit
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun todayKey(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    val preferences: Flow<UserPreferences> = prefs.preferences

    val exercises: Flow<List<ExerciseGuide>> = dao.observeExercises().map { list ->
        list.map { it.toDomain() }
    }

    val activeWorkoutPlan: Flow<ActiveWorkoutPlanState?> = dao.observeActivePlan().flatMapLatest { plan ->
        if (plan == null) {
            flowOf(null)
        } else {
            combine(
                dao.observeDaysForPlan(plan.id),
                dao.observeAllWorkoutExercises(),
                dao.observeExercises(),
                dao.observeSetLogsForDate(todayKey()),
                dao.observeAllSetLogs()
            ) { days, workoutExercises, catalog, todayLogs, allLogs ->
                val guideMap = catalog.associate { it.slug to it.toDomain() }
                val logsTodayByEx = todayLogs.groupBy { it.workoutExerciseId }
                val lastWeightByEx = allLogs
                    .groupBy { it.workoutExerciseId }
                    .mapValues { entry -> entry.value.firstOrNull()?.weightKg }

                val mappedDays = days.map { day ->
                    val dayExs = workoutExercises
                        .filter { it.dayId == day.id }
                        .sortedBy { it.sortOrder }
                        .map { ex ->
                            WorkoutExerciseDetail(
                                id = ex.id,
                                dayId = ex.dayId,
                                rawName = ex.rawName,
                                exerciseSlug = ex.exerciseSlug,
                                guide = ex.exerciseSlug?.let { guideMap[it] },
                                sets = ex.sets,
                                reps = ex.reps,
                                restSeconds = ex.restSeconds,
                                trainerNotes = ex.trainerNotes,
                                sortOrder = ex.sortOrder,
                                completedSetsToday = logsTodayByEx[ex.id]?.size ?: 0,
                                lastWeightKg = lastWeightByEx[ex.id]
                            )
                        }
                    WorkoutDayWithExercises(
                        id = day.id,
                        planId = day.planId,
                        label = day.label,
                        name = day.name,
                        weekdays = day.weekdaysCsv.parseCsvInts(),
                        sortOrder = day.sortOrder,
                        exercises = dayExs
                    )
                }

                ActiveWorkoutPlanState(
                    id = plan.id,
                    title = plan.title,
                    trainerName = plan.trainerName,
                    sourceType = plan.sourceType,
                    sourceCode = plan.sourceCode,
                    days = mappedDays
                )
            }
        }
    }

    val medicationsToday: Flow<List<MedicationTodayItem>> = combine(
        dao.observeActiveMedications(),
        dao.observeMedicationLogsForDate(todayKey())
    ) { meds, logs ->
        val takenIds = logs.filter { it.status == "taken" }.map { it.medicationId }.toSet()
        meds.map { med ->
            MedicationTodayItem(
                id = med.id,
                name = med.name,
                dosage = med.dosage,
                instructions = med.instructions,
                scheduleTime = med.scheduleTime,
                stockCount = med.stockCount,
                lowStockThreshold = med.lowStockThreshold,
                takenToday = takenIds.contains(med.id)
            )
        }
    }

    val routinesToday: Flow<List<RoutineTodayItem>> = combine(
        dao.observeActiveRoutines(),
        dao.observeRoutineLogsForDate(todayKey())
    ) { routines, logs ->
        val completedIds = logs.filter { it.completed }.map { it.routineId }.toSet()
        routines.map { routine ->
            RoutineTodayItem(
                id = routine.id,
                title = routine.title,
                description = routine.description,
                frequencyDays = routine.frequencyDaysCsv.parseCsvInts(),
                reminderTime = routine.reminderTime,
                completedToday = completedIds.contains(routine.id)
            )
        }
    }

    val waterLogsToday: Flow<List<WaterLogItem>> = dao.observeWaterLogsForDate(todayKey()).map { list ->
        list.map {
            WaterLogItem(
                id = it.id,
                amountMl = it.amountMl,
                beverageType = it.beverageType,
                loggedAt = it.loggedAt
            )
        }
    }

    val totalWaterTodayMl: Flow<Int> = waterLogsToday.map { logs -> logs.sumOf { it.amountMl } }

    suspend fun ensureSeeded() {
        if (dao.countExercises() == 0) {
            dao.upsertExercises(ExerciseCatalogSeed.exercises.map { it.toEntity() })
        }

        if (dao.countWorkoutPlans() == 0) {
            val defaultTemplate = ExerciseCatalogSeed.shareTemplates.getValue("TR-2026")
            saveImportedWorkout(defaultTemplate, sourceType = "share_code", sourceCode = "TR-2026")
        }

        val now = System.currentTimeMillis()
        if (dao.countMedications() == 0) {
            val sampleMeds = listOf(
                MedicationEntity(
                    id = "med-demo-vitd",
                    name = "Vitamina D3",
                    dosage = "2000 UI",
                    instructions = "Tomar após o almoço",
                    scheduleTime = "12:30",
                    stockCount = 24,
                    lowStockThreshold = 5,
                    updatedAt = now
                ),
                MedicationEntity(
                    id = "med-demo-creatina",
                    name = "Creatina Monohidratada",
                    dosage = "5 g",
                    instructions = "Tomar com água diariamente",
                    scheduleTime = "18:00",
                    stockCount = 4,
                    lowStockThreshold = 5,
                    updatedAt = now
                )
            )
            sampleMeds.forEach {
                dao.upsertMedication(it)
                alarmScheduler.scheduleDaily(it)
            }
        }

        if (dao.countRoutines() == 0) {
            val sampleRoutines = listOf(
                RoutineEntity(
                    id = "rot-demo-alongamento",
                    title = "Alongamento matinal",
                    description = "10 min de mobilidade ao acordar",
                    frequencyDaysCsv = "1,2,3,4,5,6,7",
                    reminderTime = "07:30",
                    updatedAt = now
                ),
                RoutineEntity(
                    id = "rot-demo-caminhada",
                    title = "Caminhada pós-almoço",
                    description = "15 min de caminhada leve",
                    frequencyDaysCsv = "1,2,3,4,5",
                    reminderTime = "13:15",
                    updatedAt = now
                ),
                RoutineEntity(
                    id = "rot-demo-sono",
                    title = "Desligar telas antes de dormir",
                    description = "30 min sem celular",
                    frequencyDaysCsv = "1,2,3,4,5,6,7",
                    reminderTime = "22:00",
                    updatedAt = now
                )
            )
            sampleRoutines.forEach { dao.upsertRoutine(it) }
        }

        val currentPrefs = prefs.getSnapshot()
        scheduleWaterReminders(currentPrefs.waterRemindersEnabled)
    }

    // ---------- WATER ----------
    suspend fun logWater(amountMl: Int, beverageType: String = "Água") {
        val now = System.currentTimeMillis()
        dao.upsertWaterLog(
            WaterLogEntity(
                id = UUID.randomUUID().toString(),
                amountMl = amountMl.coerceIn(20, 5000),
                beverageType = beverageType,
                dateKey = todayKey(),
                loggedAt = now,
                updatedAt = now,
                pendingSync = true
            )
        )
    }

    suspend fun removeWaterLog(id: String) {
        dao.deleteWaterLog(id)
    }

    suspend fun updateWaterGoal(goalMl: Int) {
        prefs.setDailyWaterGoalMl(goalMl)
    }

    suspend fun updateWaterReminders(enabled: Boolean) {
        prefs.setWaterRemindersEnabled(enabled)
        scheduleWaterReminders(enabled)
    }

    // ---------- MEDICATIONS ----------
    suspend fun addMedication(
        name: String,
        dosage: String,
        instructions: String,
        scheduleTime: String,
        stockCount: Int
    ) {
        val now = System.currentTimeMillis()
        val med = MedicationEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            dosage = dosage.trim(),
            instructions = instructions.trim(),
            scheduleTime = scheduleTime.trim().ifEmpty { "08:00" },
            stockCount = stockCount.coerceAtLeast(0),
            lowStockThreshold = 5,
            isActive = true,
            updatedAt = now,
            pendingSync = true
        )
        dao.upsertMedication(med)
        alarmScheduler.scheduleDaily(med)
    }

    suspend fun toggleMedicationTakenToday(medicationId: String, currentlyTaken: Boolean) {
        val now = System.currentTimeMillis()
        val today = todayKey()
        if (currentlyTaken) {
            dao.deleteMedicationLogsForDate(medicationId, today)
            dao.addMedicationStock(medicationId, 1, now)
        } else {
            dao.upsertMedicationLog(
                MedicationLogEntity(
                    id = UUID.randomUUID().toString(),
                    medicationId = medicationId,
                    status = "taken",
                    dateKey = today,
                    takenAt = now,
                    updatedAt = now,
                    pendingSync = true
                )
            )
            dao.decrementMedicationStock(medicationId, now)
        }
    }

    suspend fun refillMedicationStock(medicationId: String, units: Int = 30) {
        dao.addMedicationStock(medicationId, units, System.currentTimeMillis())
    }

    // ---------- ROUTINES ----------
    suspend fun addRoutine(
        title: String,
        description: String,
        frequencyDays: List<Int>,
        reminderTime: String?
    ) {
        val now = System.currentTimeMillis()
        dao.upsertRoutine(
            RoutineEntity(
                id = UUID.randomUUID().toString(),
                title = title.trim(),
                description = description.trim(),
                frequencyDaysCsv = frequencyDays.ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) }.joinToString(","),
                reminderTime = reminderTime?.trim()?.takeIf { it.isNotEmpty() },
                isActive = true,
                updatedAt = now,
                pendingSync = true
            )
        )
    }

    suspend fun toggleRoutineToday(routineId: String, completed: Boolean) {
        val now = System.currentTimeMillis()
        dao.upsertRoutineLog(
            RoutineLogEntity(
                id = "${routineId}_${todayKey()}",
                routineId = routineId,
                dateKey = todayKey(),
                completed = completed,
                completedAt = now,
                updatedAt = now,
                pendingSync = true
            )
        )
    }

    // ---------- WORKOUT LOGS & IMPORT ----------
    suspend fun logWorkoutSet(
        workoutExerciseId: String,
        setNumber: Int,
        repsCompleted: Int,
        weightKg: Double
    ) {
        val now = System.currentTimeMillis()
        dao.upsertSetLog(
            WorkoutSetLogEntity(
                id = UUID.randomUUID().toString(),
                workoutExerciseId = workoutExerciseId,
                setNumber = setNumber.coerceAtLeast(1),
                repsCompleted = repsCompleted.coerceAtLeast(0),
                weightKg = weightKg.coerceAtLeast(0.0),
                dateKey = todayKey(),
                completedAt = now,
                updatedAt = now,
                pendingSync = true
            )
        )
    }

    suspend fun parseWorkoutTextPreview(
        rawText: String,
        trainerName: String = "Personal Trainer"
    ): Result<WorkoutImportPayload> = runCatching {
        val catalog = getCurrentCatalog()
        val remote = if (supabase.isConfigured) {
            supabase.invokeParseWorkoutEdgeFunction(rawText, trainerName).getOrNull()
        } else {
            null
        }
        val payload = remote ?: WhatsAppWorkoutParser.parseWhatsAppText(rawText, catalog, trainerName)
        check(payload.days.isNotEmpty() && payload.days.any { it.exercises.isNotEmpty() }) {
            "Nenhum exercício identificado. Use linhas como: Supino reto barra 4x10 60s"
        }
        payload
    }

    suspend fun resolveShareCodePreview(shareCode: String): Result<WorkoutImportPayload> = runCatching {
        val normalized = shareCode.trim().uppercase()
        check(normalized.isNotEmpty()) { "Informe um código válido (ex.: TR-2026 ou INIC-01)." }

        val remote = if (supabase.isConfigured) {
            supabase.fetchTemplateByShareCode(normalized).getOrNull()
        } else {
            null
        }

        remote ?: ExerciseCatalogSeed.shareTemplates[normalized]
            ?: error("Código '$normalized' não encontrado. Teste TR-2026 ou INIC-01.")
    }

    suspend fun parseJsonPreview(jsonText: String): Result<WorkoutImportPayload> = runCatching {
        val catalog = getCurrentCatalog()
        val payload = WhatsAppWorkoutParser.parseCanonicalJson(jsonText, catalog)
        check(payload.days.isNotEmpty() && payload.days.any { it.exercises.isNotEmpty() }) {
            "O JSON não contém dias/exercícios válidos."
        }
        payload
    }

    suspend fun saveImportedWorkout(
        payload: WorkoutImportPayload,
        sourceType: String,
        sourceCode: String? = null
    ) {
        val now = System.currentTimeMillis()
        val catalog = getCurrentCatalog()
        val planId = UUID.randomUUID().toString()

        val plan = WorkoutPlanEntity(
            id = planId,
            title = payload.title.ifBlank { "Ficha Importada" },
            trainerName = payload.trainerName.ifBlank { "Personal Trainer" },
            sourceType = sourceType,
            sourceCode = sourceCode,
            isActive = true,
            updatedAt = now,
            pendingSync = true
        )

        val dayEntities = mutableListOf<WorkoutDayEntity>()
        val exerciseEntities = mutableListOf<WorkoutExerciseEntity>()

        payload.days.forEachIndexed { dayIndex, dayDto ->
            val dayId = UUID.randomUUID().toString()
            dayEntities.add(
                WorkoutDayEntity(
                    id = dayId,
                    planId = planId,
                    label = dayDto.label.ifBlank { ('A' + dayIndex).toString() },
                    name = dayDto.name.ifBlank { "Treino ${dayDto.label}" },
                    weekdaysCsv = dayDto.weekdays.joinToString(","),
                    sortOrder = dayIndex,
                    updatedAt = now,
                    pendingSync = true
                )
            )

            dayDto.exercises.forEachIndexed { exIndex, exDto ->
                val resolvedSlug = exDto.matchedExerciseSlug
                    ?.takeIf { slug -> catalog.any { it.slug == slug } }
                    ?: ExerciseFuzzyMatcher.match(exDto.rawName, catalog)?.guide?.slug

                exerciseEntities.add(
                    WorkoutExerciseEntity(
                        id = UUID.randomUUID().toString(),
                        dayId = dayId,
                        exerciseSlug = resolvedSlug,
                        rawName = exDto.rawName,
                        sets = exDto.sets.coerceIn(1, 20),
                        reps = exDto.reps.ifBlank { "10-12" },
                        restSeconds = exDto.restSeconds.coerceIn(0, 600),
                        trainerNotes = exDto.trainerNotes,
                        sortOrder = exIndex,
                        updatedAt = now,
                        pendingSync = true
                    )
                )
            }
        }

        dao.importWorkoutPlanTransaction(plan, dayEntities, exerciseEntities, now)
    }

    // ---------- SYNC ----------
    suspend fun getSyncStatus(): SyncStatus {
        val pending = dao.getPendingWaterLogs().size +
            dao.getPendingMedicationLogs().size +
            dao.getPendingRoutineLogs().size
        val message = if (supabase.isConfigured) {
            if (pending == 0) "Conectado ao Supabase (tudo sincronizado)" else "$pending registro(s) aguardando sync"
        } else {
            "Offline-first ativo (configure SUPABASE_URL no local.properties)"
        }
        return SyncStatus(
            supabaseConfigured = supabase.isConfigured,
            pendingCount = pending,
            lastMessage = message
        )
    }

    suspend fun syncWithSupabase(): SyncStatus {
        if (!supabase.isConfigured) return getSyncStatus()

        val catalogResult = supabase.fetchRemoteExerciseCatalog()
        catalogResult.getOrNull()?.takeIf { it.isNotEmpty() }?.let { remoteList ->
            dao.upsertExercises(remoteList.map { it.toEntity() })
        }

        val pendingWater = dao.getPendingWaterLogs()
        if (pendingWater.isNotEmpty()) {
            val rows = pendingWater.map {
                buildJsonObject {
                    put("id", it.id)
                    put("amount_ml", it.amountMl)
                    put("beverage_type", it.beverageType)
                    put("date_key", it.dateKey)
                    put("logged_at", Instant.ofEpochMilli(it.loggedAt).toString())
                }
            }
            if (supabase.pushRowsToTable("water_logs", rows).isSuccess) {
                dao.markWaterLogsSynced(pendingWater.map { it.id })
            }
        }

        return getSyncStatus()
    }

    private suspend fun getCurrentCatalog(): List<ExerciseGuide> {
        val entities = dao.getAllExercises()
        return if (entities.isEmpty()) ExerciseCatalogSeed.exercises else entities.map { it.toDomain() }
    }

    private fun ExerciseGuide.toEntity(): ExerciseEntity = ExerciseEntity(
        slug = slug,
        namePt = namePt,
        aliasesPtCsv = aliasesPt.joinToString("|"),
        category = category,
        equipment = equipment,
        primaryMusclesCsv = primaryMuscles.joinToString("|"),
        secondaryMusclesCsv = secondaryMuscles.joinToString("|"),
        instructionsJson = json.encodeToString(instructionsPt),
        commonMistakesJson = json.encodeToString(commonMistakesPt),
        mediaUrl = mediaUrl
    )

    private fun ExerciseEntity.toDomain(): ExerciseGuide = ExerciseGuide(
        slug = slug,
        namePt = namePt,
        aliasesPt = aliasesPtCsv.split("|").filter { it.isNotBlank() },
        category = category,
        equipment = equipment,
        primaryMuscles = primaryMusclesCsv.split("|").filter { it.isNotBlank() },
        secondaryMuscles = secondaryMusclesCsv.split("|").filter { it.isNotBlank() },
        instructionsPt = runCatching { json.decodeFromString<List<String>>(instructionsJson) }.getOrDefault(emptyList()),
        commonMistakesPt = runCatching { json.decodeFromString<List<String>>(commonMistakesJson) }.getOrDefault(emptyList()),
        mediaUrl = mediaUrl
    )

    private fun String.parseCsvInts(): List<Int> =
        split(",").mapNotNull { it.trim().toIntOrNull() }
}
