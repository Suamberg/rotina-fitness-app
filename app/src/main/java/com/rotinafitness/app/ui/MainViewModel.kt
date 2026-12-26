package com.rotinafitness.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rotinafitness.app.data.local.UserPreferences
import com.rotinafitness.app.data.repository.FitnessRepository
import com.rotinafitness.app.domain.calculator.FitnessCalculators
import com.rotinafitness.app.domain.model.ActiveWorkoutPlanState
import com.rotinafitness.app.domain.model.AuthSession
import com.rotinafitness.app.domain.model.AuthSignUpResult
import com.rotinafitness.app.domain.model.DailyWaterSummary
import com.rotinafitness.app.domain.model.ExerciseGuide
import com.rotinafitness.app.domain.model.MedicationTodayItem
import com.rotinafitness.app.domain.model.RoutineTodayItem
import com.rotinafitness.app.domain.model.SyncStatus
import com.rotinafitness.app.domain.model.WaterLogItem
import com.rotinafitness.app.domain.model.WorkoutImportPayload
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class AppTab(val label: String) {
    TODAY("Hoje"),
    WORKOUT("Treino"),
    MEDICATIONS("Remédios"),
    HYDRATION("Água"),
    ROUTINE("Rotina")
}

enum class AuthMode(val label: String) {
    LOGIN("Entrar"),
    SIGNUP("Criar conta"),
    MAGIC_LINK("Magic Link")
}

data class AuthDialogState(
    val isVisible: Boolean = false,
    val mode: AuthMode = AuthMode.LOGIN,
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

data class ImportDialogState(
    val isVisible: Boolean = false,
    val initialTabIndex: Int = 0,
    val rawText: String = "",
    val shareCode: String = "",
    val jsonText: String = "",
    val previewPayload: WorkoutImportPayload? = null,
    val previewSourceType: String = "whatsapp",
    val previewSourceCode: String? = null,
    val errorMessage: String? = null,
    val isLoading: Boolean = false
)

data class ShareDialogState(
    val isVisible: Boolean = false,
    val generatedCode: String? = null,
    val isPublishing: Boolean = false,
    val errorMessage: String? = null
)

data class RestTimerState(
    val isRunning: Boolean = false,
    val secondsRemaining: Int = 0,
    val exerciseName: String = ""
)

class MainViewModel(
    private val repository: FitnessRepository,
    private val onRestTimerFinished: (String) -> Unit = {}
) : ViewModel() {

    private val shareJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    val activePlan: StateFlow<ActiveWorkoutPlanState?> = repository.activeWorkoutPlan
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val catalog: StateFlow<List<ExerciseGuide>> = repository.exercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val medications: StateFlow<List<MedicationTodayItem>> = repository.medicationsToday
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val routines: StateFlow<List<RoutineTodayItem>> = repository.routinesToday
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterLogs: StateFlow<List<WaterLogItem>> = repository.waterLogsToday
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalWaterMl: StateFlow<Int> = repository.totalWaterTodayMl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val weeklyWaterSummary: StateFlow<List<DailyWaterSummary>> = repository.weeklyWaterSummary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val waterStreakDays: StateFlow<Int> = repository.waterStreakDays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val preferences: StateFlow<UserPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val authSession: StateFlow<AuthSession?> = repository.authSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _selectedTab = MutableStateFlow(AppTab.TODAY)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedDayIndex = MutableStateFlow(0)
    val selectedDayIndex: StateFlow<Int> = _selectedDayIndex.asStateFlow()

    private val _importState = MutableStateFlow(ImportDialogState())
    val importState: StateFlow<ImportDialogState> = _importState.asStateFlow()

    private val _shareState = MutableStateFlow(ShareDialogState())
    val shareState: StateFlow<ShareDialogState> = _shareState.asStateFlow()

    private val _authDialogState = MutableStateFlow(AuthDialogState())
    val authDialogState: StateFlow<AuthDialogState> = _authDialogState.asStateFlow()

    private val _restTimer = MutableStateFlow(RestTimerState())
    val restTimer: StateFlow<RestTimerState> = _restTimer.asStateFlow()

    private val _syncStatus = MutableStateFlow(SyncStatus())
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.loadRuntimeSupabaseConfig()
            _syncStatus.value = repository.getSyncStatus()
        }
        viewModelScope.launch {
            repository.authSession.collect {
                _syncStatus.value = repository.getSyncStatus()
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectWorkoutDay(index: Int) {
        _selectedDayIndex.value = index.coerceAtLeast(0)
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    // ---------- AUTH ----------
    fun openAuthDialog() {
        _authDialogState.update {
            it.copy(isVisible = true, errorMessage = null, infoMessage = null)
        }
        refreshSyncStatus()
    }

    fun dismissAuthDialog() {
        _authDialogState.update {
            it.copy(isVisible = false, password = "", errorMessage = null, infoMessage = null)
        }
    }

    fun setAuthMode(mode: AuthMode) {
        _authDialogState.update {
            it.copy(mode = mode, errorMessage = null, infoMessage = null)
        }
    }

    fun updateAuthEmail(email: String) {
        _authDialogState.update { it.copy(email = email, errorMessage = null, infoMessage = null) }
    }

    fun updateAuthPassword(password: String) {
        _authDialogState.update { it.copy(password = password, errorMessage = null, infoMessage = null) }
    }

    fun submitAuth() {
        val state = _authDialogState.value
        viewModelScope.launch {
            _authDialogState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (state.mode) {
                AuthMode.LOGIN -> {
                    repository.signInWithPassword(state.email, state.password)
                        .onSuccess { session ->
                            _authDialogState.value = AuthDialogState(isVisible = false)
                            _snackbarMessage.value = "Bem-vindo, ${session.email}! Sincronizando..."
                            _syncStatus.value = repository.syncWithSupabase()
                        }
                        .onFailure { err ->
                            _authDialogState.update {
                                it.copy(isLoading = false, errorMessage = err.message ?: "Erro ao entrar.")
                            }
                        }
                }
                AuthMode.SIGNUP -> {
                    repository.signUpWithPassword(state.email, state.password)
                        .onSuccess { result ->
                            when (result) {
                                is AuthSignUpResult.SignedIn -> {
                                    _authDialogState.value = AuthDialogState(isVisible = false)
                                    _snackbarMessage.value = "Conta criada (${result.session.email})! Sincronizando..."
                                    _syncStatus.value = repository.syncWithSupabase()
                                }
                                is AuthSignUpResult.ConfirmationRequired -> {
                                    _authDialogState.update {
                                        it.copy(
                                            isLoading = false,
                                            password = "",
                                            infoMessage = "Enviamos um e-mail de confirmação para ${result.email}. Confirme e clique em Entrar."
                                        )
                                    }
                                }
                            }
                        }
                        .onFailure { err ->
                            _authDialogState.update {
                                it.copy(isLoading = false, errorMessage = err.message ?: "Erro ao criar conta.")
                            }
                        }
                }
                AuthMode.MAGIC_LINK -> {
                    repository.sendMagicLink(state.email)
                        .onSuccess {
                            _authDialogState.update {
                                it.copy(
                                    isLoading = false,
                                    infoMessage = "Magic Link enviado para ${state.email.trim()}. Abra o link no seu celular para concluir o login."
                                )
                            }
                        }
                        .onFailure { err ->
                            _authDialogState.update {
                                it.copy(isLoading = false, errorMessage = err.message ?: "Erro ao enviar Magic Link.")
                            }
                        }
                }
            }
        }
    }

    fun handleAuthCallbackDeepLink(fragment: String?, query: String?) {
        viewModelScope.launch {
            repository.completeAuthCallback(fragment, query)
                .onSuccess { session ->
                    _authDialogState.value = AuthDialogState(isVisible = false)
                    _snackbarMessage.value = "Login via Magic Link concluído (${session.email})!"
                    _syncStatus.value = repository.syncWithSupabase()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Não foi possível concluir o login pelo link."
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _authDialogState.value = AuthDialogState(isVisible = false)
            _syncStatus.value = repository.getSyncStatus()
            _snackbarMessage.value = "Você saiu da conta. Seus dados continuam salvos localmente."
        }
    }

    fun currentSupabaseUrl(): String = repository.supabaseBaseUrl

    fun saveSupabaseRuntimeConfig(url: String, anonKey: String) {
        viewModelScope.launch {
            _authDialogState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            repository.configureSupabaseRuntime(url, anonKey)
                .onSuccess {
                    _syncStatus.value = repository.getSyncStatus()
                    _authDialogState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = "Supabase conectado! Agora você pode entrar ou criar sua conta."
                        )
                    }
                    _snackbarMessage.value = "Servidor Supabase conectado com sucesso!"
                }
                .onFailure { err ->
                    _authDialogState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Configuração inválida."
                        )
                    }
                }
        }
    }

    // ---------- WATER ----------
    fun addWater(amountMl: Int, beverageType: String = "Água") {
        viewModelScope.launch {
            repository.logWater(amountMl, beverageType)
            _snackbarMessage.value = "+${amountMl} ml registrados ($beverageType)"
            refreshSyncStatus()
        }
    }

    fun deleteWater(id: String) {
        viewModelScope.launch {
            repository.removeWaterLog(id)
            refreshSyncStatus()
        }
    }

    fun updateWaterGoal(goalMl: Int) {
        viewModelScope.launch {
            repository.updateWaterGoal(goalMl)
            _snackbarMessage.value = "Meta diária atualizada para $goalMl ml"
        }
    }

    fun toggleWaterReminders(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateWaterReminders(enabled)
            _snackbarMessage.value = if (enabled) "Lembretes de água ativados" else "Lembretes de água pausados"
        }
    }

    // ---------- MEDICATIONS ----------
    fun toggleMedication(med: MedicationTodayItem) {
        viewModelScope.launch {
            repository.toggleMedicationTakenToday(med.id, med.takenToday)
            _snackbarMessage.value = if (med.takenToday) {
                "Dose de ${med.name} desmarcada (estoque restaurado)"
            } else {
                "Dose de ${med.name} confirmada!"
            }
            refreshSyncStatus()
        }
    }

    fun addMedication(
        name: String,
        dosage: String,
        instructions: String,
        scheduleTime: String,
        stockCount: Int
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addMedication(name, dosage, instructions, scheduleTime, stockCount)
            _snackbarMessage.value = "Remédio '$name' cadastrado com alarme às $scheduleTime"
            refreshSyncStatus()
        }
    }

    fun refillMedication(medicationId: String, amount: Int = 30) {
        viewModelScope.launch {
            repository.refillMedicationStock(medicationId, amount)
            _snackbarMessage.value = "Estoque reposto (+$amount unidades)"
            refreshSyncStatus()
        }
    }

    fun archiveMedication(med: MedicationTodayItem) {
        viewModelScope.launch {
            repository.archiveMedication(med.id)
            _snackbarMessage.value = "Remédio '${med.name}' arquivado"
            refreshSyncStatus()
        }
    }

    fun canScheduleExactAlarms(): Boolean = repository.canScheduleExactAlarms()

    fun triggerTestMedicationAlarm() {
        repository.scheduleTestMedicationAlarm()
        _snackbarMessage.value = "Alarme de teste agendado para daqui a 5 segundos! Bloqueie a tela para testar."
    }

    // ---------- ROUTINES ----------
    fun toggleRoutine(routine: RoutineTodayItem) {
        viewModelScope.launch {
            repository.toggleRoutineToday(routine.id, !routine.completedToday)
            refreshSyncStatus()
        }
    }

    fun addRoutine(title: String, description: String, reminderTime: String?) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addRoutine(title, description, listOf(1, 2, 3, 4, 5, 6, 7), reminderTime)
            _snackbarMessage.value = "Hábito '$title' adicionado à rotina"
            refreshSyncStatus()
        }
    }

    fun archiveRoutine(routine: RoutineTodayItem) {
        viewModelScope.launch {
            repository.archiveRoutine(routine.id)
            _snackbarMessage.value = "Hábito '${routine.title}' arquivado"
            refreshSyncStatus()
        }
    }

    // ---------- CUSTOM EXERCISES & SHARE ----------
    fun addCustomExercise(
        namePt: String,
        equipment: String,
        primaryMuscle: String,
        instructionsText: String
    ) {
        if (namePt.isBlank()) return
        viewModelScope.launch {
            val steps = instructionsText.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
            val created = repository.addCustomExercise(namePt, equipment, primaryMuscle, steps)
            _snackbarMessage.value = "Exercício '${created.namePt}' adicionado ao catálogo!"
        }
    }

    fun openShareDialog() {
        _shareState.value = ShareDialogState(isVisible = true)
    }

    fun dismissShareDialog() {
        _shareState.value = ShareDialogState(isVisible = false)
    }

    fun buildWhatsAppShareText(shareCode: String? = _shareState.value.generatedCode): String {
        val plan = activePlan.value ?: return ""
        return FitnessCalculators.formatWorkoutForWhatsApp(plan, shareCode)
    }

    fun buildCanonicalJson(): String {
        val plan = activePlan.value ?: return "{}"
        return shareJson.encodeToString(FitnessCalculators.toCanonicalPayload(plan))
    }

    fun publishCloudShareCode() {
        val plan = activePlan.value ?: return
        viewModelScope.launch {
            _shareState.update { it.copy(isPublishing = true, errorMessage = null) }
            repository.publishActiveWorkoutShareCode(plan)
                .onSuccess { code ->
                    _shareState.update { it.copy(isPublishing = false, generatedCode = code) }
                    _snackbarMessage.value = "Código '$code' publicado na nuvem!"
                }
                .onFailure { err ->
                    _shareState.update {
                        it.copy(
                            isPublishing = false,
                            errorMessage = err.message ?: "Erro ao publicar código."
                        )
                    }
                }
        }
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    // ---------- WORKOUT & TIMER ----------
    fun logSet(
        workoutExerciseId: String,
        nextSetNumber: Int,
        repsCompleted: Int,
        weightKg: Double,
        restSeconds: Int,
        exerciseName: String
    ) {
        viewModelScope.launch {
            repository.logWorkoutSet(workoutExerciseId, nextSetNumber, repsCompleted, weightKg)
            startRestTimer(restSeconds, exerciseName)
            _snackbarMessage.value = "Série $nextSetNumber registrada ($weightKg kg x $repsCompleted)"
            refreshSyncStatus()
        }
    }

    fun undoLastSet(workoutExerciseId: String, exerciseName: String) {
        viewModelScope.launch {
            val removed = repository.undoLastWorkoutSet(workoutExerciseId)
            if (removed) {
                _snackbarMessage.value = "Última série de $exerciseName removida"
                refreshSyncStatus()
            }
        }
    }

    fun startRestTimer(seconds: Int, exerciseName: String) {
        timerJob?.cancel()
        if (seconds <= 0) {
            _restTimer.value = RestTimerState()
            return
        }
        _restTimer.value = RestTimerState(
            isRunning = true,
            secondsRemaining = seconds,
            exerciseName = exerciseName
        )
        timerJob = viewModelScope.launch {
            while (_restTimer.value.secondsRemaining > 0) {
                delay(1000L)
                _restTimer.update {
                    it.copy(secondsRemaining = (it.secondsRemaining - 1).coerceAtLeast(0))
                }
            }
            _restTimer.value = RestTimerState()
            onRestTimerFinished(exerciseName)
            _snackbarMessage.value = "Descanso finalizado! Próxima série de $exerciseName."
        }
    }

    fun adjustRestTimer(deltaSeconds: Int) {
        _restTimer.update {
            val next = (it.secondsRemaining + deltaSeconds).coerceAtLeast(0)
            it.copy(secondsRemaining = next, isRunning = next > 0)
        }
        if (_restTimer.value.secondsRemaining == 0) {
            timerJob?.cancel()
        }
    }

    fun stopRestTimer() {
        timerJob?.cancel()
        _restTimer.value = RestTimerState()
    }

    // ---------- IMPORT ----------
    fun openImportDialog(tabIndex: Int = 0) {
        _importState.update { it.copy(isVisible = true, initialTabIndex = tabIndex, errorMessage = null) }
    }

    fun dismissImportDialog() {
        _importState.update { it.copy(isVisible = false, errorMessage = null, previewPayload = null) }
    }

    fun updateImportRawText(text: String) {
        _importState.update { it.copy(rawText = text, errorMessage = null) }
    }

    fun updateImportShareCode(code: String) {
        _importState.update { it.copy(shareCode = code.uppercase(), errorMessage = null) }
    }

    fun updateImportJsonText(json: String) {
        _importState.update { it.copy(jsonText = json, errorMessage = null) }
    }

    fun handleIncomingSharedText(text: String) {
        _selectedTab.value = AppTab.WORKOUT
        val looksLikeJson = text.trim().startsWith("{")
        _importState.value = ImportDialogState(
            isVisible = true,
            initialTabIndex = if (looksLikeJson) 2 else 0,
            rawText = if (looksLikeJson) "" else text,
            jsonText = if (looksLikeJson) text else ""
        )
        if (looksLikeJson) {
            previewJsonImport()
        } else {
            previewWhatsAppImport()
        }
    }

    fun handleIncomingDeepLinkCode(code: String) {
        _selectedTab.value = AppTab.WORKOUT
        _importState.value = ImportDialogState(
            isVisible = true,
            initialTabIndex = 1,
            shareCode = code.uppercase()
        )
        previewShareCodeImport()
    }

    fun previewWhatsAppImport() {
        val text = _importState.value.rawText
        viewModelScope.launch {
            _importState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.parseWorkoutTextPreview(text)
            result.onSuccess { payload ->
                _importState.update {
                    it.copy(
                        isLoading = false,
                        previewPayload = payload,
                        previewSourceType = "whatsapp",
                        previewSourceCode = null
                    )
                }
            }.onFailure { err ->
                _importState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Erro ao analisar texto.")
                }
            }
        }
    }

    fun previewShareCodeImport() {
        val code = _importState.value.shareCode
        viewModelScope.launch {
            _importState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.resolveShareCodePreview(code)
            result.onSuccess { payload ->
                _importState.update {
                    it.copy(
                        isLoading = false,
                        previewPayload = payload,
                        previewSourceType = "share_code",
                        previewSourceCode = code.trim().uppercase()
                    )
                }
            }.onFailure { err ->
                _importState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Código não encontrado.")
                }
            }
        }
    }

    fun previewJsonImport() {
        val rawJson = _importState.value.jsonText
        viewModelScope.launch {
            _importState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.parseJsonPreview(rawJson)
            result.onSuccess { payload ->
                _importState.update {
                    it.copy(
                        isLoading = false,
                        previewPayload = payload,
                        previewSourceType = "json",
                        previewSourceCode = null
                    )
                }
            }.onFailure { err ->
                _importState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "JSON inválido.")
                }
            }
        }
    }

    fun confirmSaveImportedWorkout() {
        val state = _importState.value
        val payload = state.previewPayload ?: return
        viewModelScope.launch {
            repository.saveImportedWorkout(
                payload = payload,
                sourceType = state.previewSourceType,
                sourceCode = state.previewSourceCode
            )
            _selectedDayIndex.value = 0
            _importState.value = ImportDialogState(isVisible = false)
            _snackbarMessage.value = "Ficha '${payload.title}' importada com sucesso!"
            refreshSyncStatus()
        }
    }

    // ---------- SYNC ----------
    fun refreshSyncStatus() {
        viewModelScope.launch {
            _syncStatus.value = repository.getSyncStatus()
        }
    }

    fun triggerSync() {
        viewModelScope.launch {
            _syncStatus.value = repository.syncWithSupabase()
            _snackbarMessage.value = _syncStatus.value.lastMessage
        }
    }

    class Factory(
        private val repository: FitnessRepository,
        private val onRestTimerFinished: (String) -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, onRestTimerFinished) as T
        }
    }
}
