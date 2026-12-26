package com.rotinafitness.app.data.repository

import com.rotinafitness.app.data.local.AppDao
import com.rotinafitness.app.data.local.AuthSessionStorage
import com.rotinafitness.app.data.local.ExerciseEntity
import com.rotinafitness.app.data.local.MedicationEntity
import com.rotinafitness.app.data.local.MedicationLogEntity
import com.rotinafitness.app.data.local.PendingDeletionEntity
import com.rotinafitness.app.data.local.RoutineEntity
import com.rotinafitness.app.data.local.RoutineLogEntity
import com.rotinafitness.app.data.local.SupabaseRuntimeConfig
import com.rotinafitness.app.data.local.UserPreferences
import com.rotinafitness.app.data.local.UserPreferencesStore
import com.rotinafitness.app.data.local.WaterLogEntity
import com.rotinafitness.app.data.local.WorkoutDayEntity
import com.rotinafitness.app.data.local.WorkoutExerciseEntity
import com.rotinafitness.app.data.local.WorkoutPlanEntity
import com.rotinafitness.app.data.local.WorkoutSetLogEntity
import com.rotinafitness.app.data.remote.SupabaseRestClient
import com.rotinafitness.app.data.remote.SyncMappers
import com.rotinafitness.app.data.remote.SyncMappers.toRemoteJson
import com.rotinafitness.app.domain.calculator.FitnessCalculators
import com.rotinafitness.app.domain.importer.ExerciseFuzzyMatcher
import com.rotinafitness.app.domain.importer.WhatsAppWorkoutParser
import com.rotinafitness.app.domain.model.ActiveWorkoutPlanState
import com.rotinafitness.app.domain.model.AuthSession
import com.rotinafitness.app.domain.model.AuthSignUpResult
import com.rotinafitness.app.domain.model.DailyWaterSummary
import com.rotinafitness.app.domain.model.ExerciseCatalogSeed
import com.rotinafitness.app.domain.model.ExerciseGuide
import com.rotinafitness.app.domain.model.MedicationTodayItem
import com.rotinafitness.app.domain.model.RoutineTodayItem
import com.rotinafitness.app.domain.model.SupabaseAuthCallbackParser
import com.rotinafitness.app.domain.model.SyncStatus
import com.rotinafitness.app.domain.model.WaterLogItem
import com.rotinafitness.app.domain.model.WorkoutDayWithExercises
import com.rotinafitness.app.domain.model.WorkoutExerciseDetail
import com.rotinafitness.app.domain.model.WorkoutImportPayload
import com.rotinafitness.app.notifications.ExactMedicationAlarmScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FitnessRepository(
    private val dao: AppDao,
    private val prefs: UserPreferencesStore,
    private val authStore: AuthSessionStorage,
    private val supabase: SupabaseRestClient,
    private val alarmScheduler: ExactMedicationAlarmScheduler,
    private val scheduleWaterReminders: (Boolean) -> Unit,
    private val enqueueBackgroundSync: () -> Unit = {},
    private val onWaterChanged: () -> Unit = {}
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun todayKey(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    val preferences: Flow<UserPreferences> = prefs.preferences
    val authSession: Flow<AuthSession?> = authStore.session
    val isSupabaseConfigured: Boolean get() = supabase.isConfigured
    val supabaseBaseUrl: String get() = supabase.currentBaseUrl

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
                val allLogsByEx = allLogs.groupBy { it.workoutExerciseId }

                val mappedDays = days.map { day ->
                    val dayExs = workoutExercises
                        .filter { it.dayId == day.id }
                        .sortedBy { it.sortOrder }
                        .map { ex ->
                            val exLogs = allLogsByEx[ex.id].orEmpty()
                            val bestWeight = exLogs.maxOfOrNull { it.weightKg }?.takeIf { it > 0.0 }
                            val bestOneRm = exLogs.maxOfOrNull {
                                FitnessCalculators.estimateOneRepMaxKg(it.weightKg, it.repsCompleted)
                            }?.takeIf { it > 0.0 }
                            val recentSummaries = exLogs.take(3).map { log ->
                                val w = if (log.weightKg % 1.0 == 0.0) log.weightKg.toInt().toString() else log.weightKg.toString()
                                "${log.dateKey.takeLast(5)} • ${w} kg × ${log.repsCompleted}"
                            }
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
                                lastWeightKg = exLogs.firstOrNull()?.weightKg,
                                bestWeightKg = bestWeight,
                                estimatedOneRmKg = bestOneRm,
                                recentSetsSummary = recentSummaries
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
        dao.observeRoutineLogsForDate(todayKey()),
        dao.observeAllCompletedRoutineLogs()
    ) { routines, todayLogs, allCompletedLogs ->
        val completedIds = todayLogs.filter { it.completed }.map { it.routineId }.toSet()
        val datesByRoutine = allCompletedLogs.groupBy { it.routineId }
            .mapValues { entry -> entry.value.map { it.dateKey }.toSet() }
        val today = LocalDate.now()
        routines.map { routine ->
            val streak = FitnessCalculators.calculateStreakDays(
                completedDateKeys = datesByRoutine[routine.id].orEmpty(),
                today = today
            )
            RoutineTodayItem(
                id = routine.id,
                title = routine.title,
                description = routine.description,
                frequencyDays = routine.frequencyDaysCsv.parseCsvInts(),
                reminderTime = routine.reminderTime,
                completedToday = completedIds.contains(routine.id),
                streakDays = streak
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

    val weeklyWaterSummary: Flow<List<DailyWaterSummary>> = combine(
        dao.observeWaterLogsSince(LocalDate.now().minusDays(6).format(DateTimeFormatter.ISO_LOCAL_DATE)),
        prefs.preferences
    ) { logs, userPrefs ->
        val totalsByDay = logs.groupBy { it.dateKey }.mapValues { entry -> entry.value.sumOf { it.amountMl } }
        val ptLocale = Locale("pt", "BR")
        (6 downTo 0).map { offset ->
            val date = LocalDate.now().minusDays(offset.toLong())
            val key = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val label = date.dayOfWeek.getDisplayName(TextStyle.SHORT, ptLocale)
                .replace(".", "")
                .take(3)
                .replaceFirstChar { it.uppercase() }
            DailyWaterSummary(
                dateKey = key,
                dayLabel = label,
                totalMl = totalsByDay[key] ?: 0,
                goalMl = userPrefs.dailyWaterGoalMl
            )
        }
    }

    val waterStreakDays: Flow<Int> = combine(
        dao.observeWaterLogsSince(LocalDate.now().minusDays(90).format(DateTimeFormatter.ISO_LOCAL_DATE)),
        prefs.preferences
    ) { logs, userPrefs ->
        val metDays = logs.groupBy { it.dateKey }
            .filter { entry -> entry.value.sumOf { it.amountMl } >= userPrefs.dailyWaterGoalMl }
            .keys
        FitnessCalculators.calculateStreakDays(metDays)
    }

    suspend fun ensureSeeded() {
        loadRuntimeSupabaseConfig()
        val existingSlugs = dao.getAllExercises().map { it.slug }.toSet()
        val missingExercises = ExerciseCatalogSeed.exercises.filterNot { existingSlugs.contains(it.slug) }
        if (missingExercises.isNotEmpty()) {
            dao.upsertExercises(missingExercises.map { it.toEntity() })
        }

        if (dao.countWorkoutPlans() == 0) {
            val defaultTemplate = ExerciseCatalogSeed.shareTemplates.getValue("TR-2026")
            saveImportedWorkout(defaultTemplate, sourceType = "share_code", sourceCode = "TR-2026")
        }

        val now = System.currentTimeMillis()
        if (dao.countMedications() == 0) {
            val sampleMeds = listOf(
                MedicationEntity(
                    id = SyncMappers.deterministicUuid("med-demo-vitd"),
                    name = "Vitamina D3",
                    dosage = "2000 UI",
                    instructions = "Tomar após o almoço",
                    scheduleTime = "12:30",
                    stockCount = 24,
                    lowStockThreshold = 5,
                    updatedAt = now
                ),
                MedicationEntity(
                    id = SyncMappers.deterministicUuid("med-demo-creatina"),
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
                    id = SyncMappers.deterministicUuid("rot-demo-alongamento"),
                    title = "Alongamento matinal",
                    description = "10 min de mobilidade ao acordar",
                    frequencyDaysCsv = "1,2,3,4,5,6,7",
                    reminderTime = "07:30",
                    updatedAt = now
                ),
                RoutineEntity(
                    id = SyncMappers.deterministicUuid("rot-demo-caminhada"),
                    title = "Caminhada pós-almoço",
                    description = "15 min de caminhada leve",
                    frequencyDaysCsv = "1,2,3,4,5",
                    reminderTime = "13:15",
                    updatedAt = now
                ),
                RoutineEntity(
                    id = SyncMappers.deterministicUuid("rot-demo-sono"),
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

    // ---------- RUNTIME SUPABASE CONFIG ----------
    suspend fun loadRuntimeSupabaseConfig() {
        val saved = authStore.getSupabaseConfig() ?: return
        if (saved.url.startsWith("https://") && saved.anonKey.isNotBlank()) {
            supabase.updateCredentials(saved.url, saved.anonKey)
        }
    }

    suspend fun configureSupabaseRuntime(url: String, anonKey: String): Result<Unit> = runCatching {
        val cleanUrl = url.trim().trimEnd('/')
        val cleanKey = anonKey.trim()
        require(cleanUrl.startsWith("https://")) { "A URL do Supabase deve começar com https://" }
        require(cleanKey.isNotEmpty()) { "Informe a Publishable Key ou Anon Key do projeto." }
        authStore.saveSupabaseConfig(SupabaseRuntimeConfig(cleanUrl, cleanKey))
        supabase.updateCredentials(cleanUrl, cleanKey)
        enqueueBackgroundSync()
    }

    // ---------- AUTH ----------
    suspend fun signInWithPassword(email: String, password: String): Result<AuthSession> {
        return supabase.signInWithPassword(email, password).onSuccess { session ->
            authStore.saveSession(session)
            enqueueBackgroundSync()
        }
    }

    suspend fun signUpWithPassword(email: String, password: String): Result<AuthSignUpResult> {
        return supabase.signUpWithPassword(email, password).onSuccess { result ->
            if (result is AuthSignUpResult.SignedIn) {
                authStore.saveSession(result.session)
                enqueueBackgroundSync()
            }
        }
    }

    suspend fun sendMagicLink(email: String): Result<Unit> {
        return supabase.sendMagicLink(email, SupabaseAuthCallbackParser.REDIRECT_URI)
    }

    suspend fun completeAuthCallback(fragment: String?, query: String?): Result<AuthSession> = runCatching {
        val tokens = SupabaseAuthCallbackParser.parseFragmentOrQuery(fragment, query)
            ?: error("Link de login inválido ou sem tokens de sessão.")
        val user = supabase.fetchAuthUser(tokens.accessToken).getOrThrow()
        val session = AuthSession(
            accessToken = tokens.accessToken,
            refreshToken = tokens.refreshToken,
            userId = user.id,
            email = user.email.orEmpty(),
            expiresAtEpochSec = tokens.expiresAtEpochSec
        )
        authStore.saveSession(session)
        enqueueBackgroundSync()
        session
    }

    suspend fun signOut() {
        val current = authStore.getSession()
        if (current != null) {
            supabase.signOut(current.accessToken)
        }
        authStore.clearSession()
        prefs.clearLastSyncCursor()
    }

    private suspend fun getValidSession(): AuthSession? {
        val current = authStore.getSession() ?: return null
        val nowSec = Instant.now().epochSecond
        if (!current.isExpired(nowSec)) return current

        val refreshed = supabase.refreshSession(current.refreshToken).getOrNull()
        return if (refreshed != null) {
            val merged = refreshed.copy(email = refreshed.email.ifBlank { current.email })
            authStore.saveSession(merged)
            merged
        } else {
            null
        }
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
        onWaterChanged()
        triggerSyncIfAuthenticated()
    }

    suspend fun removeWaterLog(id: String) {
        val now = System.currentTimeMillis()
        dao.enqueuePendingDeletion(
            PendingDeletionEntity(
                id = "water_logs:$id",
                tableName = "water_logs",
                recordId = id,
                deletedAt = now
            )
        )
        dao.deleteWaterLog(id)
        onWaterChanged()
        triggerSyncIfAuthenticated()
    }

    suspend fun updateWaterGoal(goalMl: Int) {
        prefs.setDailyWaterGoalMl(goalMl)
        onWaterChanged()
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
        triggerSyncIfAuthenticated()
    }

    suspend fun toggleMedicationTakenToday(medicationId: String, currentlyTaken: Boolean) {
        val now = System.currentTimeMillis()
        val today = todayKey()
        if (currentlyTaken) {
            val existingLogs = dao.getMedicationLogsForMedOnDate(medicationId, today)
            existingLogs.forEach { log ->
                dao.enqueuePendingDeletion(
                    PendingDeletionEntity(
                        id = "medication_logs:${log.id}",
                        tableName = "medication_logs",
                        recordId = log.id,
                        deletedAt = now
                    )
                )
            }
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
        triggerSyncIfAuthenticated()
    }

    suspend fun refillMedicationStock(medicationId: String, units: Int = 30) {
        dao.addMedicationStock(medicationId, units, System.currentTimeMillis())
        triggerSyncIfAuthenticated()
    }

    suspend fun archiveMedication(medicationId: String) {
        dao.deactivateMedication(medicationId, System.currentTimeMillis())
        alarmScheduler.cancel(medicationId)
        triggerSyncIfAuthenticated()
    }

    fun canScheduleExactAlarms(): Boolean = alarmScheduler.canScheduleExact()

    fun scheduleTestMedicationAlarm() {
        alarmScheduler.scheduleTestAlarmInFiveSeconds()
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
        triggerSyncIfAuthenticated()
    }

    suspend fun toggleRoutineToday(routineId: String, completed: Boolean) {
        val now = System.currentTimeMillis()
        val today = todayKey()
        dao.upsertRoutineLog(
            RoutineLogEntity(
                id = SyncMappers.deterministicUuid("${routineId}_${today}"),
                routineId = routineId,
                dateKey = today,
                completed = completed,
                completedAt = now,
                updatedAt = now,
                pendingSync = true
            )
        )
        triggerSyncIfAuthenticated()
    }

    suspend fun archiveRoutine(routineId: String) {
        dao.deactivateRoutine(routineId, System.currentTimeMillis())
        triggerSyncIfAuthenticated()
    }

    // ---------- CUSTOM EXERCISES & SHARE ----------
    suspend fun addCustomExercise(
        namePt: String,
        equipment: String,
        primaryMuscle: String,
        instructions: List<String>
    ): ExerciseGuide {
        val cleanName = namePt.trim()
        val baseSlug = ExerciseFuzzyMatcher.normalize(cleanName).replace(" ", "-").ifBlank { "exercicio" }
        val slug = "$baseSlug-${UUID.randomUUID().toString().take(4)}"
        val guide = ExerciseGuide(
            slug = slug,
            namePt = cleanName,
            aliasesPt = listOf(ExerciseFuzzyMatcher.normalize(cleanName)),
            category = "strength",
            equipment = equipment.trim().ifBlank { "Equipamento livre" },
            primaryMuscles = listOf(primaryMuscle.trim().ifBlank { "Corpo inteiro" }),
            secondaryMuscles = emptyList(),
            instructionsPt = instructions.map { it.trim() }.filter { it.isNotBlank() }
                .ifEmpty { listOf("Execute o movimento com postura firme e amplitude controlada.") },
            commonMistakesPt = emptyList()
        )
        dao.upsertExercises(listOf(guide.toEntity()))
        return guide
    }

    suspend fun publishActiveWorkoutShareCode(plan: ActiveWorkoutPlanState): Result<String> = runCatching {
        check(supabase.isConfigured) { "Supabase não configurado neste build." }
        val session = getValidSession()
            ?: error("Entre na sua conta Supabase (ícone no topo da tela Hoje) para gerar um código na nuvem.")
        val payload = FitnessCalculators.toCanonicalPayload(plan)
        val shareCode = FitnessCalculators.generateShareCode("PT")
        supabase.publishSharedWorkoutTemplate(
            shareCode = shareCode,
            payload = payload,
            userId = session.userId,
            accessToken = session.accessToken
        ).getOrThrow()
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
        triggerSyncIfAuthenticated()
    }

    suspend fun undoLastWorkoutSet(workoutExerciseId: String): Boolean {
        val latest = dao.getLatestSetLogForExerciseOnDate(workoutExerciseId, todayKey()) ?: return false
        dao.enqueuePendingDeletion(
            PendingDeletionEntity(
                id = "workout_set_logs:${latest.id}",
                tableName = "workout_set_logs",
                recordId = latest.id,
                deletedAt = System.currentTimeMillis()
            )
        )
        dao.deleteSetLogById(latest.id)
        triggerSyncIfAuthenticated()
        return true
    }

    suspend fun parseWorkoutTextPreview(
        rawText: String,
        trainerName: String = "Personal Trainer"
    ): Result<WorkoutImportPayload> = runCatching {
        val catalog = getCurrentCatalog()
        val token = getValidSession()?.accessToken
        val remote = if (supabase.isConfigured) {
            supabase.invokeParseWorkoutEdgeFunction(rawText, trainerName, token).getOrNull()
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

        val token = getValidSession()?.accessToken
        val remote = if (supabase.isConfigured) {
            supabase.fetchTemplateByShareCode(normalized, token).getOrNull()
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
        triggerSyncIfAuthenticated()
    }

    // ---------- BIDIRECTIONAL SYNC ----------
    private suspend fun countAllPendingSync(): Int {
        return dao.getPendingWorkoutPlans().size +
            dao.getPendingWorkoutDays().size +
            dao.getPendingWorkoutExercises().size +
            dao.getPendingWorkoutSetLogs().size +
            dao.getPendingMedications().size +
            dao.getPendingMedicationLogs().size +
            dao.getPendingRoutines().size +
            dao.getPendingRoutineLogs().size +
            dao.getPendingWaterLogs().size +
            dao.getPendingDeletions().size
    }

    suspend fun getSyncStatus(customMessage: String? = null): SyncStatus {
        val pending = countAllPendingSync()
        val session = authStore.getSession()
        val currentPrefs = prefs.getSnapshot()
        val message = customMessage ?: when {
            !supabase.isConfigured ->
                "Offline-first ativo (configure a chave do Supabase na conta)"
            session == null ->
                "Offline-first ativo • Entre na conta para sincronizar ($pending pendente(s))"
            pending == 0 ->
                "Conectado (${session.email}) • Tudo sincronizado"
            else ->
                "Conectado (${session.email}) • $pending registro(s) aguardando sync"
        }
        return SyncStatus(
            supabaseConfigured = supabase.isConfigured,
            isAuthenticated = session != null,
            userEmail = session?.email,
            pendingCount = pending,
            lastSyncIso = currentPrefs.lastSyncIso,
            lastMessage = message
        )
    }

    suspend fun syncWithSupabase(): SyncStatus {
        if (!supabase.isConfigured) return getSyncStatus()

        val session = getValidSession()

        // 1. Catálogo público de exercícios (funciona autenticado ou anônimo)
        supabase.fetchRemoteExerciseCatalog(session?.accessToken)
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?.let { remoteList ->
                dao.upsertExercises(remoteList.map { it.toEntity() })
            }

        if (session == null) {
            return getSyncStatus("Catálogo atualizado. Entre na sua conta para sincronizar seus dados.")
        }

        val token = session.accessToken
        val userId = session.userId
        val syncErrors = mutableListOf<String>()
        var pushedCount = 0
        var pulledCount = 0

        // 2. PUSH (Room -> Supabase) em ordem topológica para respeitar chaves estrangeiras
        val pendingPlans = dao.getPendingWorkoutPlans()
        if (pendingPlans.isNotEmpty()) {
            supabase.pushRowsToTable("workout_plans", pendingPlans.map { it.toRemoteJson(userId) }, token)
                .onSuccess {
                    dao.markWorkoutPlansSynced(pendingPlans.map { it.id })
                    pushedCount += pendingPlans.size
                }
                .onFailure { syncErrors.add("workout_plans: ${it.message}") }
        }

        val pendingDays = dao.getPendingWorkoutDays()
        if (pendingDays.isNotEmpty()) {
            supabase.pushRowsToTable("workout_days", pendingDays.map { it.toRemoteJson(userId) }, token)
                .onSuccess {
                    dao.markWorkoutDaysSynced(pendingDays.map { it.id })
                    pushedCount += pendingDays.size
                }
                .onFailure { syncErrors.add("workout_days: ${it.message}") }
        }

        val pendingExercises = dao.getPendingWorkoutExercises()
        if (pendingExercises.isNotEmpty()) {
            supabase.pushRowsToTable("workout_day_exercises", pendingExercises.map { it.toRemoteJson(userId) }, token)
                .onSuccess {
                    dao.markWorkoutExercisesSynced(pendingExercises.map { it.id })
                    pushedCount += pendingExercises.size
                }
                .onFailure { syncErrors.add("workout_day_exercises: ${it.message}") }
        }

        val pendingSetLogs = dao.getPendingWorkoutSetLogs()
        if (pendingSetLogs.isNotEmpty()) {
            supabase.pushRowsToTable("workout_set_logs", pendingSetLogs.map { it.toRemoteJson(userId) }, token)
                .onSuccess {
                    dao.markWorkoutSetLogsSynced(pendingSetLogs.map { it.id })
                    pushedCount += pendingSetLogs.size
                }
                .onFailure { syncErrors.add("workout_set_logs: ${it.message}") }
        }

        val pendingMeds = dao.getPendingMedications()
        if (pendingMeds.isNotEmpty()) {
            supabase.pushRowsToTable("medications", pendingMeds.map { it.toRemoteJson(userId) }, token)
                .onSuccess {
                    dao.markMedicationsSynced(pendingMeds.map { it.id })
                    pushedCount += pendingMeds.size
                }
                .onFailure { syncErrors.add("medications: ${it.message}") }
        }

        val pendingMedLogs = dao.getPendingMedicationLogs()
        if (pendingMedLogs.isNotEmpty()) {
            supabase.pushRowsToTable("medication_logs", pendingMedLogs.map { it.toRemoteJson(userId) }, token)
                .onSuccess {
                    dao.markMedicationLogsSynced(pendingMedLogs.map { it.id })
                    pushedCount += pendingMedLogs.size
                }
                .onFailure { syncErrors.add("medication_logs: ${it.message}") }
        }

        val pendingRoutines = dao.getPendingRoutines()
        if (pendingRoutines.isNotEmpty()) {
            supabase.pushRowsToTable("routines", pendingRoutines.map { it.toRemoteJson(userId) }, token)
                .onSuccess {
                    dao.markRoutinesSynced(pendingRoutines.map { it.id })
                    pushedCount += pendingRoutines.size
                }
                .onFailure { syncErrors.add("routines: ${it.message}") }
        }

        val pendingRoutineLogs = dao.getPendingRoutineLogs()
        if (pendingRoutineLogs.isNotEmpty()) {
            supabase.pushRowsToTable(
                tableName = "routine_logs",
                rows = pendingRoutineLogs.map { it.toRemoteJson(userId) },
                accessToken = token,
                onConflict = "routine_id,date_key"
            )
                .onSuccess {
                    dao.markRoutineLogsSynced(pendingRoutineLogs.map { it.id })
                    pushedCount += pendingRoutineLogs.size
                }
                .onFailure { syncErrors.add("routine_logs: ${it.message}") }
        }

        val pendingWater = dao.getPendingWaterLogs()
        if (pendingWater.isNotEmpty()) {
            supabase.pushRowsToTable("water_logs", pendingWater.map { it.toRemoteJson(userId) }, token)
                .onSuccess {
                    dao.markWaterLogsSynced(pendingWater.map { it.id })
                    pushedCount += pendingWater.size
                }
                .onFailure { syncErrors.add("water_logs: ${it.message}") }
        }

        // 2.5. DELETE (Tombstones locais -> Supabase) antes do pull para evitar ressurreição
        val pendingDeletedIds = mutableMapOf<String, MutableSet<String>>()
        val pendingDeletions = dao.getPendingDeletions()
        for (deletion in pendingDeletions) {
            supabase.deleteRowFromTable(deletion.tableName, deletion.recordId, token)
                .onSuccess {
                    dao.deletePendingDeletion(deletion.id)
                    pushedCount += 1
                }
                .onFailure {
                    pendingDeletedIds.getOrPut(deletion.tableName) { mutableSetOf() }
                        .add(SyncMappers.ensureUuid(deletion.recordId))
                    syncErrors.add("delete ${deletion.tableName}: ${it.message}")
                }
        }

        fun isPendingDeleted(tableName: String, rawId: String): Boolean {
            return pendingDeletedIds[tableName]?.contains(SyncMappers.ensureUuid(rawId)) == true
        }

        // 3. PULL (Supabase -> Room) por delta de updated_at em ordem topológica (LWW)
        val currentPrefs = prefs.getSnapshot()
        val sinceIso = if (currentPrefs.lastSyncUserId == userId) currentPrefs.lastSyncIso else null
        var maxRemoteUpdatedIso: String? = sinceIso

        fun trackCursor(candidateIso: String?) {
            if (candidateIso.isNullOrBlank()) return
            val currentMax = maxRemoteUpdatedIso
            if (currentMax == null || SyncMappers.isoToEpochMs(candidateIso, 0L) > SyncMappers.isoToEpochMs(currentMax, 0L)) {
                maxRemoteUpdatedIso = candidateIso
            }
        }

        supabase.fetchRowsFromTable("workout_plans", token, sinceIso)
            .onSuccess { rows ->
                val toUpsert = rows.mapNotNull { SyncMappers.parseWorkoutPlan(it) }.mapNotNull { (remote, iso) ->
                    trackCursor(iso)
                    val local = dao.getWorkoutPlanById(remote.id)
                    if (SyncMappers.shouldApplyRemote(local?.pendingSync, local?.updatedAt, remote.updatedAt)) remote else null
                }
                if (toUpsert.isNotEmpty()) {
                    dao.upsertPlans(toUpsert)
                    pulledCount += toUpsert.size
                }
            }
            .onFailure { syncErrors.add("pull workout_plans: ${it.message}") }

        supabase.fetchRowsFromTable("workout_days", token, sinceIso)
            .onSuccess { rows ->
                val toUpsert = rows.mapNotNull { SyncMappers.parseWorkoutDay(it) }.mapNotNull { (remote, iso) ->
                    trackCursor(iso)
                    val local = dao.getWorkoutDayById(remote.id)
                    if (SyncMappers.shouldApplyRemote(local?.pendingSync, local?.updatedAt, remote.updatedAt)) remote else null
                }
                if (toUpsert.isNotEmpty()) {
                    dao.upsertDays(toUpsert)
                    pulledCount += toUpsert.size
                }
            }
            .onFailure { syncErrors.add("pull workout_days: ${it.message}") }

        supabase.fetchRowsFromTable("workout_day_exercises", token, sinceIso)
            .onSuccess { rows ->
                val toUpsert = rows.mapNotNull { SyncMappers.parseWorkoutExercise(it) }.mapNotNull { (remote, iso) ->
                    trackCursor(iso)
                    val local = dao.getWorkoutExerciseById(remote.id)
                    if (SyncMappers.shouldApplyRemote(local?.pendingSync, local?.updatedAt, remote.updatedAt)) remote else null
                }
                if (toUpsert.isNotEmpty()) {
                    dao.upsertWorkoutExercises(toUpsert)
                    pulledCount += toUpsert.size
                }
            }
            .onFailure { syncErrors.add("pull workout_day_exercises: ${it.message}") }

        supabase.fetchRowsFromTable("workout_set_logs", token, sinceIso)
            .onSuccess { rows ->
                val toUpsert = rows.mapNotNull { SyncMappers.parseWorkoutSetLog(it) }.mapNotNull { (remote, iso) ->
                    trackCursor(iso)
                    if (isPendingDeleted("workout_set_logs", remote.id)) return@mapNotNull null
                    val local = dao.getWorkoutSetLogById(remote.id)
                    if (SyncMappers.shouldApplyRemote(local?.pendingSync, local?.updatedAt, remote.updatedAt)) remote else null
                }
                if (toUpsert.isNotEmpty()) {
                    dao.upsertSetLogs(toUpsert)
                    pulledCount += toUpsert.size
                }
            }
            .onFailure { syncErrors.add("pull workout_set_logs: ${it.message}") }

        supabase.fetchRowsFromTable("medications", token, sinceIso)
            .onSuccess { rows ->
                val toUpsert = rows.mapNotNull { SyncMappers.parseMedication(it) }.mapNotNull { (remote, iso) ->
                    trackCursor(iso)
                    val local = dao.getMedicationById(remote.id)
                    if (SyncMappers.shouldApplyRemote(local?.pendingSync, local?.updatedAt, remote.updatedAt)) remote else null
                }
                if (toUpsert.isNotEmpty()) {
                    dao.upsertMedications(toUpsert)
                    toUpsert.filter { it.isActive }.forEach { alarmScheduler.scheduleDaily(it) }
                    pulledCount += toUpsert.size
                }
            }
            .onFailure { syncErrors.add("pull medications: ${it.message}") }

        supabase.fetchRowsFromTable("medication_logs", token, sinceIso)
            .onSuccess { rows ->
                val toUpsert = rows.mapNotNull { SyncMappers.parseMedicationLog(it) }.mapNotNull { (remote, iso) ->
                    trackCursor(iso)
                    if (isPendingDeleted("medication_logs", remote.id)) return@mapNotNull null
                    val local = dao.getMedicationLogById(remote.id)
                    if (SyncMappers.shouldApplyRemote(local?.pendingSync, local?.updatedAt, remote.updatedAt)) remote else null
                }
                if (toUpsert.isNotEmpty()) {
                    dao.upsertMedicationLogs(toUpsert)
                    pulledCount += toUpsert.size
                }
            }
            .onFailure { syncErrors.add("pull medication_logs: ${it.message}") }

        supabase.fetchRowsFromTable("routines", token, sinceIso)
            .onSuccess { rows ->
                val toUpsert = rows.mapNotNull { SyncMappers.parseRoutine(it) }.mapNotNull { (remote, iso) ->
                    trackCursor(iso)
                    val local = dao.getRoutineById(remote.id)
                    if (SyncMappers.shouldApplyRemote(local?.pendingSync, local?.updatedAt, remote.updatedAt)) remote else null
                }
                if (toUpsert.isNotEmpty()) {
                    dao.upsertRoutines(toUpsert)
                    pulledCount += toUpsert.size
                }
            }
            .onFailure { syncErrors.add("pull routines: ${it.message}") }

        supabase.fetchRowsFromTable("routine_logs", token, sinceIso)
            .onSuccess { rows ->
                val toUpsert = rows.mapNotNull { SyncMappers.parseRoutineLog(it) }.mapNotNull { (remote, iso) ->
                    trackCursor(iso)
                    val local = dao.getRoutineLogById(remote.id)
                    if (SyncMappers.shouldApplyRemote(local?.pendingSync, local?.updatedAt, remote.updatedAt)) remote else null
                }
                if (toUpsert.isNotEmpty()) {
                    dao.upsertRoutineLogs(toUpsert)
                    pulledCount += toUpsert.size
                }
            }
            .onFailure { syncErrors.add("pull routine_logs: ${it.message}") }

        supabase.fetchRowsFromTable("water_logs", token, sinceIso)
            .onSuccess { rows ->
                val toUpsert = rows.mapNotNull { SyncMappers.parseWaterLog(it) }.mapNotNull { (remote, iso) ->
                    trackCursor(iso)
                    if (isPendingDeleted("water_logs", remote.id)) return@mapNotNull null
                    val local = dao.getWaterLogById(remote.id)
                    if (SyncMappers.shouldApplyRemote(local?.pendingSync, local?.updatedAt, remote.updatedAt)) remote else null
                }
                if (toUpsert.isNotEmpty()) {
                    dao.upsertWaterLogs(toUpsert)
                    onWaterChanged()
                    pulledCount += toUpsert.size
                }
            }
            .onFailure { syncErrors.add("pull water_logs: ${it.message}") }

        if (syncErrors.isEmpty()) {
            prefs.setLastSyncCursor(userId, maxRemoteUpdatedIso ?: Instant.now().toString())
        }

        val summary = if (syncErrors.isEmpty()) {
            "Sincronizado (${session.email}) • ↑$pushedCount enviado(s), ↓$pulledCount recebido(s)"
        } else {
            "Sync parcial (${syncErrors.size} erro(s)): ${syncErrors.first()}"
        }

        return getSyncStatus(summary)
    }

    private suspend fun triggerSyncIfAuthenticated() {
        if (supabase.isConfigured && authStore.getSession() != null) {
            enqueueBackgroundSync()
        }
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
