package com.rotinafitness.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.domain.importer.ExerciseFuzzyMatcher
import com.rotinafitness.app.domain.model.ExerciseCatalogSeed
import com.rotinafitness.app.domain.model.ExerciseGuide
import com.rotinafitness.app.domain.model.WorkoutDayWithExercises
import com.rotinafitness.app.domain.model.WorkoutExerciseDetail
import com.rotinafitness.app.ui.ImportDialogState
import com.rotinafitness.app.ui.MainViewModel
import com.rotinafitness.app.ui.ShareDialogState
import com.rotinafitness.app.ui.components.CatalogExerciseFormDialog
import com.rotinafitness.app.ui.components.ConfirmDeleteDialog
import com.rotinafitness.app.ui.components.EmptyStateCard
import com.rotinafitness.app.ui.components.GlobalRestTimerBar
import com.rotinafitness.app.ui.components.StatusPill
import com.rotinafitness.app.ui.components.UiFormatters
import com.rotinafitness.app.ui.components.WorkoutDayFormDialog
import com.rotinafitness.app.ui.components.WorkoutExerciseFormDialog
import com.rotinafitness.app.ui.components.WorkoutPlanFormDialog
import com.rotinafitness.app.ui.components.formatWeekdaysSummary
import com.rotinafitness.app.ui.theme.LocalExtendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(viewModel: MainViewModel) {
    val activePlan by viewModel.activePlan.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val selectedDayIndex by viewModel.selectedDayIndex.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val shareState by viewModel.shareState.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    var exerciseForGuide by remember { mutableStateOf<WorkoutExerciseDetail?>(null) }
    var guideOnlyFromCatalog by remember { mutableStateOf<ExerciseGuide?>(null) }
    var showCatalogSheet by remember { mutableStateOf(false) }

    var showPlanMenu by remember { mutableStateOf(false) }
    var showCreatePlanDialog by remember { mutableStateOf(false) }
    var showEditPlanDialog by remember { mutableStateOf(false) }
    var showDeletePlanConfirm by remember { mutableStateOf(false) }

    var showDayMenu by remember { mutableStateOf(false) }
    var showCreateDayDialog by remember { mutableStateOf(false) }
    var dayToEdit by remember { mutableStateOf<WorkoutDayWithExercises?>(null) }
    var dayToDelete by remember { mutableStateOf<WorkoutDayWithExercises?>(null) }
    var dayToClearExercises by remember { mutableStateOf<WorkoutDayWithExercises?>(null) }

    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var exerciseToEdit by remember { mutableStateOf<WorkoutExerciseDetail?>(null) }
    var exerciseToDelete by remember { mutableStateOf<WorkoutExerciseDetail?>(null) }
    var exerciseToClearSets by remember { mutableStateOf<WorkoutExerciseDetail?>(null) }

    val days = activePlan?.days.orEmpty()
    val safeIndex = selectedDayIndex.coerceIn(0, (days.size - 1).coerceAtLeast(0))
    val currentDay = days.getOrNull(safeIndex)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ---------- PLAN HEADER ----------
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = activePlan?.title ?: "Treino",
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activePlan != null) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill(
                                    text = activePlan!!.trainerName,
                                    icon = Icons.Filled.Person,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                StatusPill(
                                    text = UiFormatters.formatSourceLabel(
                                        activePlan!!.sourceType,
                                        activePlan!!.sourceCode
                                    ),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Box {
                        IconButton(onClick = { showPlanMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Opções da ficha")
                        }
                        DropdownMenu(
                            expanded = showPlanMenu,
                            onDismissRequest = { showPlanMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Nova Ficha Manual") },
                                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                onClick = {
                                    showPlanMenu = false
                                    showCreatePlanDialog = true
                                }
                            )
                            if (activePlan != null) {
                                DropdownMenuItem(
                                    text = { Text("Editar Ficha Atual") },
                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                    onClick = {
                                        showPlanMenu = false
                                        showEditPlanDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Compartilhar Ficha") },
                                    leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                                    onClick = {
                                        showPlanMenu = false
                                        viewModel.openShareDialog()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Excluir Ficha Atual") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showPlanMenu = false
                                        showDeletePlanConfirm = true
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = { viewModel.openImportDialog(0) }) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importar")
                    }
                    OutlinedButton(onClick = { showCatalogSheet = true }) {
                        Icon(
                            Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Catálogo (${catalog.size})")
                    }
                    if (activePlan != null) {
                        OutlinedButton(onClick = { viewModel.openShareDialog() }) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartilhar")
                        }
                    }
                }
            }
        }

        // ---------- EMPTY PLAN STATE ----------
        if (activePlan == null) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.FitnessCenter,
                    title = "Nenhuma ficha ativa",
                    subtitle = "Crie sua ficha manualmente do zero ou importe direto do WhatsApp, código curto ou arquivo .txt/.json.",
                    actionLabel = "Criar Ficha Manual",
                    onAction = { showCreatePlanDialog = true }
                )
            }
        }

        // ---------- LIVE REST TIMER ----------
        if (restTimer.isRunning) {
            item {
                GlobalRestTimerBar(
                    restTimer = restTimer,
                    onAdjust = viewModel::adjustRestTimer,
                    onSkip = viewModel::stopRestTimer
                )
            }
        }

        // ---------- DIVISION SELECTOR & SUMMARY CARD ----------
        if (activePlan != null) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    days.forEachIndexed { idx, day ->
                        FilterChip(
                            selected = idx == safeIndex,
                            onClick = { viewModel.selectWorkoutDay(idx) },
                            label = { Text("Treino ${day.label}") }
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { showCreateDayDialog = true },
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Divisão") }
                    )
                }

                currentDay?.let { day ->
                    Spacer(modifier = Modifier.height(8.dp))
                    val completedExercises = day.exercises.count { it.completedSetsToday >= it.sets && it.sets > 0 }
                    val totalExercises = day.exercises.size
                    val dayProgress = if (totalExercises > 0) {
                        completedExercises.toFloat() / totalExercises.toFloat()
                    } else 0f
                    val animatedDayProgress by animateFloatAsState(
                        targetValue = dayProgress,
                        animationSpec = tween(400),
                        label = "day_progress"
                    )
                    val extended = LocalExtendedColors.current

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Treino ${day.label} — ${day.name}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (day.weekdays.isNotEmpty()) {
                                            StatusPill(
                                                text = formatWeekdaysSummary(day.weekdays),
                                                icon = Icons.Filled.Schedule,
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusPill(
                                            text = "$completedExercises/$totalExercises feitos",
                                            containerColor = if (totalExercises > 0 && completedExercises == totalExercises) {
                                                extended.successContainer
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            },
                                            contentColor = if (totalExercises > 0 && completedExercises == totalExercises) {
                                                extended.onSuccessContainer
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            }
                                        )
                                    }
                                }
                                Box {
                                    IconButton(onClick = { showDayMenu = true }) {
                                        Icon(Icons.Filled.MoreVert, contentDescription = "Opções da divisão")
                                    }
                                    DropdownMenu(
                                        expanded = showDayMenu,
                                        onDismissRequest = { showDayMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Editar divisão") },
                                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                            onClick = {
                                                showDayMenu = false
                                                dayToEdit = day
                                            }
                                        )
                                        if (day.exercises.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("Limpar exercícios") },
                                                leadingIcon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
                                                onClick = {
                                                    showDayMenu = false
                                                    dayToClearExercises = day
                                                }
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Excluir divisão") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Filled.Delete,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                showDayMenu = false
                                                dayToDelete = day
                                            }
                                        )
                                    }
                                }
                            }

                            if (totalExercises > 0) {
                                LinearProgressIndicator(
                                    progress = { animatedDayProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(end = 10.dp)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (completedExercises == totalExercises) {
                                        extended.successAccent
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    strokeCap = StrokeCap.Round
                                )
                            }

                            FilledTonalButton(onClick = { showAddExerciseDialog = true }) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Adicionar Exercício")
                            }
                        }
                    }
                }
            }
        }

        if (currentDay != null && currentDay.exercises.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.FitnessCenter,
                    title = "Divisão sem exercícios",
                    subtitle = "Adicione exercícios manualmente ou importe uma ficha pronta.",
                    actionLabel = "Adicionar Exercício",
                    onAction = { showAddExerciseDialog = true }
                )
            }
        }

        // ---------- EXERCISE CARDS ----------
        items(currentDay?.exercises.orEmpty(), key = { it.id }) { item ->
            WorkoutExerciseCard(
                item = item,
                onOpenGuide = { exerciseForGuide = item },
                onEdit = { exerciseToEdit = item },
                onDelete = { exerciseToDelete = item },
                onUndoLastSet = {
                    viewModel.undoLastSet(item.id, item.guide?.namePt ?: item.rawName)
                },
                onClearTodaySets = { exerciseToClearSets = item },
                onLogSet = { weight, reps ->
                    viewModel.logSet(
                        workoutExerciseId = item.id,
                        nextSetNumber = item.completedSetsToday + 1,
                        repsCompleted = reps,
                        weightKg = weight,
                        restSeconds = item.restSeconds,
                        exerciseName = item.guide?.namePt ?: item.rawName
                    )
                }
            )
        }
    }

    exerciseForGuide?.let { ex ->
        ModalBottomSheet(onDismissRequest = { exerciseForGuide = null }) {
            ExerciseGuideSheetContent(ex)
        }
    }

    guideOnlyFromCatalog?.let { guide ->
        ModalBottomSheet(onDismissRequest = { guideOnlyFromCatalog = null }) {
            CatalogGuideSheetContent(guide)
        }
    }

    if (showCatalogSheet) {
        ModalBottomSheet(onDismissRequest = { showCatalogSheet = false }) {
            ExerciseCatalogSheetContent(
                catalog = catalog,
                onSelectGuide = { guideOnlyFromCatalog = it },
                onCreateCustom = { name, category, equipment, muscle, steps ->
                    viewModel.addCustomExercise(name, category, equipment, muscle, steps)
                },
                onUpdateCustom = { slug, name, category, equipment, muscle, steps ->
                    viewModel.updateCatalogExercise(slug, name, category, equipment, muscle, steps)
                },
                onDeleteCustom = { guide ->
                    viewModel.deleteCatalogExercise(guide)
                },
                onDeleteAll = { viewModel.deleteAllCatalogExercises() },
                onRestoreDefault = { viewModel.restoreDefaultCatalog() }
            )
        }
    }

    if (importState.isVisible) {
        ModalBottomSheet(onDismissRequest = { viewModel.dismissImportDialog() }) {
            ImportWorkoutSheetContent(
                state = importState,
                catalog = catalog,
                onTextChange = viewModel::updateImportRawText,
                onCodeChange = viewModel::updateImportShareCode,
                onJsonChange = viewModel::updateImportJsonText,
                onPreviewText = viewModel::previewWhatsAppImport,
                onPreviewCode = viewModel::previewShareCodeImport,
                onPreviewJson = viewModel::previewJsonImport,
                onConfirmSave = viewModel::confirmSaveImportedWorkout,
                onDismiss = viewModel::dismissImportDialog,
                onFileReadError = { viewModel.showMessage(it) }
            )
        }
    }

    if (shareState.isVisible && activePlan != null) {
        ModalBottomSheet(onDismissRequest = { viewModel.dismissShareDialog() }) {
            ShareWorkoutSheetContent(
                state = shareState,
                supabaseReady = syncStatus.supabaseConfigured,
                isAuthenticated = syncStatus.isAuthenticated,
                buildWhatsAppText = { viewModel.buildWhatsAppShareText() },
                buildJson = { viewModel.buildCanonicalJson() },
                onPublishCode = viewModel::publishCloudShareCode,
                onMessage = viewModel::showMessage,
                onDismiss = viewModel::dismissShareDialog
            )
        }
    }

    if (showCreatePlanDialog) {
        WorkoutPlanFormDialog(
            isEdit = false,
            onDismiss = { showCreatePlanDialog = false },
            onSave = { title, trainer -> viewModel.createManualPlan(title, trainer) }
        )
    }

    if (showEditPlanDialog && activePlan != null) {
        WorkoutPlanFormDialog(
            initialTitle = activePlan!!.title,
            initialTrainer = activePlan!!.trainerName,
            isEdit = true,
            onDismiss = { showEditPlanDialog = false },
            onSave = { title, trainer -> viewModel.updateActivePlan(title, trainer) }
        )
    }

    if (showDeletePlanConfirm && activePlan != null) {
        ConfirmDeleteDialog(
            title = "Excluir ficha de treino?",
            message = "A ficha '${activePlan!!.title}', todas as divisões, exercícios e séries registradas nela serão excluídos permanentemente.",
            onDismiss = { showDeletePlanConfirm = false },
            onConfirm = { viewModel.deleteActivePlan() }
        )
    }

    if (showCreateDayDialog && activePlan != null) {
        val nextLetter = ('A' + days.size.coerceAtMost(25)).toString()
        WorkoutDayFormDialog(
            suggestedLabel = nextLetter,
            onDismiss = { showCreateDayDialog = false },
            onSave = { label, name, weekdays ->
                viewModel.addWorkoutDay(label, name, weekdays)
            }
        )
    }

    dayToEdit?.let { day ->
        WorkoutDayFormDialog(
            existing = day,
            suggestedLabel = day.label,
            onDismiss = { dayToEdit = null },
            onSave = { label, name, weekdays ->
                viewModel.updateWorkoutDay(day.id, label, name, weekdays)
            }
        )
    }

    dayToDelete?.let { day ->
        ConfirmDeleteDialog(
            title = "Excluir Treino ${day.label}?",
            message = "A divisão 'Treino ${day.label} — ${day.name}', seus exercícios e séries serão excluídos permanentemente.",
            onDismiss = { dayToDelete = null },
            onConfirm = { viewModel.deleteWorkoutDay(day.id, day.label) }
        )
    }

    dayToClearExercises?.let { day ->
        ConfirmDeleteDialog(
            title = "Limpar exercícios do Treino ${day.label}?",
            message = "Todos os ${day.exercises.size} exercícios e séries da divisão '${day.name}' serão excluídos permanentemente.",
            confirmLabel = "Excluir todos",
            onDismiss = { dayToClearExercises = null },
            onConfirm = { viewModel.clearExercisesInDay(day.id, day.label) }
        )
    }

    if (showAddExerciseDialog && currentDay != null) {
        WorkoutExerciseFormDialog(
            catalog = catalog,
            onDismiss = { showAddExerciseDialog = false },
            onSave = { rawName, matchedSlug, sets, reps, restSec, notes ->
                viewModel.addExerciseToDay(currentDay.id, rawName, matchedSlug, sets, reps, restSec, notes)
            }
        )
    }

    exerciseToEdit?.let { ex ->
        WorkoutExerciseFormDialog(
            catalog = catalog,
            existing = ex,
            onDismiss = { exerciseToEdit = null },
            onSave = { rawName, matchedSlug, sets, reps, restSec, notes ->
                viewModel.updateWorkoutExercise(ex.id, rawName, matchedSlug, sets, reps, restSec, notes)
            }
        )
    }

    exerciseToDelete?.let { ex ->
        val name = ex.guide?.namePt ?: ex.rawName
        ConfirmDeleteDialog(
            title = "Excluir exercício?",
            message = "O exercício '$name' e seu histórico de séries serão excluídos permanentemente.",
            onDismiss = { exerciseToDelete = null },
            onConfirm = { viewModel.deleteWorkoutExercise(ex.id, name) }
        )
    }

    exerciseToClearSets?.let { ex ->
        val name = ex.guide?.namePt ?: ex.rawName
        ConfirmDeleteDialog(
            title = "Zerar séries de hoje?",
            message = "Remover todas as ${ex.completedSetsToday} série(s) registradas hoje para '$name'?",
            confirmLabel = "Zerar",
            onDismiss = { exerciseToClearSets = null },
            onConfirm = { viewModel.clearTodaySetsForExercise(ex.id, name) }
        )
    }
}

@Composable
private fun WorkoutExerciseCard(
    item: WorkoutExerciseDetail,
    onOpenGuide: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUndoLastSet: () -> Unit,
    onClearTodaySets: () -> Unit,
    onLogSet: (Double, Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val extended = LocalExtendedColors.current
    val isDone = item.completedSetsToday >= item.sets && item.sets > 0

    val defaultReps = remember(item.id, item.reps) {
        Regex("\\d+").find(item.reps)?.value ?: "10"
    }
    var weightText by remember(item.id, item.lastWeightKg) {
        mutableStateOf(
            item.lastWeightKg?.let { UiFormatters.formatKgClean(it) } ?: "20"
        )
    }
    var repsText by remember(item.id, defaultReps) { mutableStateOf(defaultReps) }
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) {
                extended.successContainer.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (isDone) BorderStroke(1.dp, extended.successAccent.copy(alpha = 0.45f)) else null
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.guide?.namePt ?: item.rawName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.sets} séries × ${item.reps} • Descanso ${item.restSeconds}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    item.guide?.primaryMuscles?.takeIf { it.isNotEmpty() }?.let { muscles ->
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            muscles.forEach { muscle ->
                                StatusPill(
                                    text = muscle,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = "${item.completedSetsToday}/${item.sets}",
                        icon = if (isDone) Icons.Filled.Check else null,
                        containerColor = if (isDone) extended.successContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isDone) extended.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Opções do exercício")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Guia e Evolução") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenGuide()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Editar exercício") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            if (item.completedSetsToday > 0) {
                                DropdownMenuItem(
                                    text = { Text("Desfazer última série") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onUndoLastSet()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Zerar séries de hoje") },
                                    leadingIcon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onClearTodaySets()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Excluir exercício") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            // Visual Set Dots/Pills Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (setNum in 1..item.sets) {
                    val completed = setNum <= item.completedSetsToday
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (completed) extended.successAccent else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (completed) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (completed) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = "$setNum",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (completed) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
                if (item.completedSetsToday > item.sets) {
                    StatusPill(
                        text = "+${item.completedSetsToday - item.sets} extra",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            // PR & 1RM Pills
            if (item.bestWeightKg != null || item.estimatedOneRmKg != null) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.bestWeightKg?.let { pr ->
                        StatusPill(
                            text = "PR ${UiFormatters.formatKgClean(pr)} kg",
                            icon = Icons.Filled.EmojiEvents,
                            containerColor = extended.streakContainer,
                            contentColor = extended.onStreakContainer,
                            onClick = onOpenGuide
                        )
                    }
                    item.estimatedOneRmKg?.let { oneRm ->
                        StatusPill(
                            text = "1RM est. ${UiFormatters.formatKgClean(oneRm)} kg",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = onOpenGuide
                        )
                    }
                }
            }

            // Trainer Notes Callout
            if (item.trainerNotes.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Personal: ${item.trainerNotes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // One-Handed Stepper Controls
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            weightText = UiFormatters.stepWeightKg(weightText, -2.5)
                        }
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Diminuir carga 2,5 kg")
                    }
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("Carga (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            weightText = UiFormatters.stepWeightKg(weightText, 2.5)
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Aumentar carga 2,5 kg")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            repsText = UiFormatters.stepIntValue(repsText, -1, 1, 200, defaultReps.toIntOrNull() ?: 10)
                        }
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Diminuir repetições")
                    }
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it },
                        label = { Text("Reps") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            repsText = UiFormatters.stepIntValue(repsText, 1, 1, 200, defaultReps.toIntOrNull() ?: 10)
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Aumentar repetições")
                    }
                }
            }

            // Tactile Primary Set Log Button
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val w = weightText.replace(",", ".").toDoubleOrNull() ?: 0.0
                    val r = repsText.toIntOrNull() ?: 0
                    onLogSet(w, r)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (isDone) "+ Série Extra" else "Registrar ${item.completedSetsToday + 1}ª Série"
                )
            }

            // Quick secondary row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onOpenGuide) {
                    Icon(
                        Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (item.guide != null) "Guia e Evolução" else "Detalhes")
                }
                if (item.completedSetsToday > 0) {
                    TextButton(onClick = onUndoLastSet) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Desfazer")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseGuideSheetContent(item: WorkoutExerciseDetail) {
    val extended = LocalExtendedColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = item.guide?.namePt ?: item.rawName,
            style = MaterialTheme.typography.headlineSmall
        )

        if (item.bestWeightKg != null || item.recentSetsSummary.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = extended.waterContainer),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = extended.waterAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Sua Evolução & Recorde (PR)",
                            style = MaterialTheme.typography.titleMedium,
                            color = extended.onWaterContainer
                        )
                    }
                    item.bestWeightKg?.let { pr ->
                        val oneRmText = item.estimatedOneRmKg?.let {
                            " • 1RM est. (Epley): ${UiFormatters.formatKgClean(it)} kg"
                        }.orEmpty()
                        Text(
                            "Maior carga: ${UiFormatters.formatKgClean(pr)} kg$oneRmText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.onWaterContainer
                        )
                    }
                    if (item.recentSetsSummary.isNotEmpty()) {
                        Text(
                            "Últimas séries: ${item.recentSetsSummary.joinToString(" | ")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = extended.onWaterContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        if (item.trainerNotes.isNotBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Recomendação do seu Personal",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        item.trainerNotes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        val guide = item.guide
        if (guide == null) {
            Text(
                text = "Este exercício foi salvo como '${item.rawName}' e não encontrou correspondência automática no catálogo local. Você ainda pode acompanhar suas séries e notas normalmente.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            GuideBody(guide)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun CatalogGuideSheetContent(guide: ExerciseGuide) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = guide.namePt, style = MaterialTheme.typography.headlineSmall)
        GuideBody(guide)
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun GuideBody(guide: ExerciseGuide) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StatusPill(
            text = guide.equipment,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
        guide.primaryMuscles.forEach { muscle ->
            StatusPill(
                text = muscle,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        guide.secondaryMuscles.forEach { muscle ->
            StatusPill(
                text = muscle,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    HorizontalDivider()
    Text("Como executar passo a passo", style = MaterialTheme.typography.titleMedium)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        guide.instructionsPt.forEachIndexed { index, step ->
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (guide.commonMistakesPt.isNotEmpty()) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Erros comuns para evitar",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                guide.commonMistakesPt.forEach { mistake ->
                    Text(
                        "• $mistake",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseCatalogSheetContent(
    catalog: List<ExerciseGuide>,
    onSelectGuide: (ExerciseGuide) -> Unit,
    onCreateCustom: (String, String, String, String, String) -> Unit,
    onUpdateCustom: (String, String, String, String, String, String) -> Unit,
    onDeleteCustom: (ExerciseGuide) -> Unit,
    onDeleteAll: () -> Unit,
    onRestoreDefault: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("all") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var guideToEdit by remember { mutableStateOf<ExerciseGuide?>(null) }
    var guideToDelete by remember { mutableStateOf<ExerciseGuide?>(null) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    val filtered = remember(catalog, query, selectedCategory) {
        val normQuery = ExerciseFuzzyMatcher.normalize(query)
        catalog.filter { guide ->
            val catOk = selectedCategory == "all" || guide.category == selectedCategory
            if (!catOk) return@filter false
            if (normQuery.isBlank()) return@filter true
            val haystack = ExerciseFuzzyMatcher.normalize(
                "${guide.namePt} ${guide.equipment} ${guide.primaryMuscles.joinToString(" ")} ${guide.aliasesPt.joinToString(" ")}"
            )
            haystack.contains(normQuery)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 560.dp),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Catálogo (${filtered.size})", style = MaterialTheme.typography.headlineSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Criar")
                    }
                    Box {
                        IconButton(onClick = { showHeaderMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções do catálogo")
                        }
                        DropdownMenu(
                            expanded = showHeaderMenu,
                            onDismissRequest = { showHeaderMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Restaurar padrão (24)") },
                                leadingIcon = { Icon(Icons.Filled.Restore, contentDescription = null) },
                                onClick = {
                                    showHeaderMenu = false
                                    onRestoreDefault()
                                }
                            )
                            if (catalog.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Excluir todos") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.DeleteSweep,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showHeaderMenu = false
                                        showDeleteAllConfirm = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                label = { Text("Buscar por exercício ou músculo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = selectedCategory == "all", onClick = { selectedCategory = "all" }, label = { Text("Todos") })
                FilterChip(selected = selectedCategory == "strength", onClick = { selectedCategory = "strength" }, label = { Text("Força") })
                FilterChip(selected = selectedCategory == "core", onClick = { selectedCategory = "core" }, label = { Text("Core") })
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Search,
                    title = "Nenhum exercício encontrado",
                    subtitle = "Crie um novo exercício ou restaure os 24 guias padrão.",
                    actionLabel = "Restaurar padrão (24)",
                    onAction = onRestoreDefault
                )
            }
        }

        items(filtered, key = { it.slug }) { guide ->
            var itemMenu by remember { mutableStateOf(false) }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectGuide(guide) },
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            guide.namePt,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${guide.primaryMuscles.joinToString(", ")} • ${guide.equipment}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box {
                        IconButton(onClick = { itemMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Opções do exercício")
                        }
                        DropdownMenu(
                            expanded = itemMenu,
                            onDismissRequest = { itemMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Ver guia") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
                                onClick = {
                                    itemMenu = false
                                    onSelectGuide(guide)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Editar") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    itemMenu = false
                                    guideToEdit = guide
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Excluir") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    itemMenu = false
                                    guideToDelete = guide
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CatalogExerciseFormDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { name, category, equipment, muscle, steps ->
                onCreateCustom(name, category, equipment, muscle, steps)
            }
        )
    }

    guideToEdit?.let { guide ->
        CatalogExerciseFormDialog(
            existing = guide,
            onDismiss = { guideToEdit = null },
            onSave = { name, category, equipment, muscle, steps ->
                onUpdateCustom(guide.slug, name, category, equipment, muscle, steps)
            }
        )
    }

    guideToDelete?.let { guide ->
        ConfirmDeleteDialog(
            title = "Excluir exercício do catálogo?",
            message = "Remover '${guide.namePt}' do catálogo local de guias?",
            onDismiss = { guideToDelete = null },
            onConfirm = { onDeleteCustom(guide) }
        )
    }

    if (showDeleteAllConfirm) {
        ConfirmDeleteDialog(
            title = "Esvaziar catálogo de exercícios?",
            message = "Todos os ${catalog.size} exercícios do catálogo local serão excluídos. Você pode restaurar os 24 padrões depois.",
            confirmLabel = "Excluir todos",
            onDismiss = { showDeleteAllConfirm = false },
            onConfirm = onDeleteAll
        )
    }
}

@Composable
private fun ShareWorkoutSheetContent(
    state: ShareDialogState,
    supabaseReady: Boolean,
    isAuthenticated: Boolean,
    buildWhatsAppText: () -> String,
    buildJson: () -> String,
    onPublishCode: () -> Unit,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Compartilhar Ficha", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Envie seu treino para o aluno ou outro celular via WhatsApp, JSON offline ou código curto na nuvem.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = {
                val text = buildWhatsAppText()
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Enviar ficha via"))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Enviar texto para WhatsApp")
        }

        OutlinedButton(
            onClick = {
                clipboard.setText(AnnotatedString(buildJson()))
                onMessage("JSON da ficha copiado para a área de transferência!")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Copiar JSON canônico (offline)")
        }

        HorizontalDivider()
        Text("Código curto no Supabase", style = MaterialTheme.typography.titleMedium)

        state.generatedCode?.let { code ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Código publicado!",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        code,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Link direto: rotinafitness://import/$code",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        FilledTonalButton(
            onClick = onPublishCode,
            enabled = supabaseReady && isAuthenticated && !state.isPublishing,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isPublishing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Icon(Icons.Filled.CloudUpload, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text("Gerar código PT-XXXX na nuvem")
        }

        if (!isAuthenticated) {
            Text(
                "Faça login no ícone de conta (tela Hoje) para publicar códigos na nuvem.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        state.errorMessage?.let { err ->
            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
            Text("Fechar")
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ImportWorkoutSheetContent(
    state: ImportDialogState,
    catalog: List<ExerciseGuide>,
    onTextChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onJsonChange: (String) -> Unit,
    onPreviewText: () -> Unit,
    onPreviewCode: () -> Unit,
    onPreviewJson: () -> Unit,
    onConfirmSave: () -> Unit,
    onDismiss: () -> Unit,
    onFileReadError: (String) -> Unit
) {
    val context = LocalContext.current
    var tabIndex by remember(state.initialTabIndex) { mutableIntStateOf(state.initialTabIndex) }
    val tabs = listOf("WhatsApp", "Código", "JSON")

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Não foi possível abrir o arquivo.")
        }.onSuccess { content ->
            val trimmed = content.trim()
            if (trimmed.startsWith("{")) {
                tabIndex = 2
                onJsonChange(trimmed)
                onPreviewJson()
            } else {
                tabIndex = 0
                onTextChange(trimmed)
                onPreviewText()
            }
        }.onFailure { err ->
            onFileReadError(err.message ?: "Erro ao ler arquivo.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Importar Ficha do Personal", style = MaterialTheme.typography.headlineSmall)

        OutlinedButton(
            onClick = { filePickerLauncher.launch(arrayOf("text/*", "application/json")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.FileOpen, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Escolher arquivo (.txt / .json)")
        }

        TabRow(selectedTabIndex = tabIndex) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = tabIndex == index,
                    onClick = { tabIndex = index },
                    text = { Text(title) }
                )
            }
        }

        when (tabIndex) {
            0 -> {
                Text(
                    "Cole a mensagem que o personal mandou no WhatsApp (ou compartilhe o texto direto para o app).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = state.rawText,
                    onValueChange = onTextChange,
                    label = { Text("Mensagem do WhatsApp") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onTextChange(ExerciseCatalogSeed.sampleWhatsAppMessage) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Usar Exemplo")
                    }
                    Button(
                        onClick = onPreviewText,
                        enabled = state.rawText.isNotBlank() && !state.isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Analisar Ficha")
                    }
                }
            }

            1 -> {
                Text(
                    "Digite o código curto enviado pelo personal (códigos de teste offline: TR-2026 ou INIC-01).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = state.shareCode,
                    onValueChange = onCodeChange,
                    label = { Text("Código (ex.: TR-2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onCodeChange("TR-2026") }) { Text("TR-2026") }
                    OutlinedButton(onClick = { onCodeChange("INIC-01") }) { Text("INIC-01") }
                    Button(
                        onClick = onPreviewCode,
                        enabled = state.shareCode.isNotBlank() && !state.isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Buscar")
                    }
                }
            }

            2 -> {
                Text(
                    "Cole um arquivo JSON no formato canônico para importar 100% offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = state.jsonText,
                    onValueChange = onJsonChange,
                    label = { Text("JSON da Ficha") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = onPreviewJson,
                    enabled = state.jsonText.isNotBlank() && !state.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Validar JSON")
                }
            }
        }

        if (state.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        state.errorMessage?.let { err ->
            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        state.previewPayload?.let { payload ->
            HorizontalDivider()
            Text("Pré-visualização da Ficha", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "${payload.title} • ${payload.trainerName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            payload.days.forEach { day ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Treino ${day.label} — ${day.name}", fontWeight = FontWeight.Bold)
                        day.exercises.forEach { ex ->
                            val matchedName = ex.matchedExerciseSlug?.let { slug ->
                                catalog.firstOrNull { it.slug == slug }?.namePt
                            }
                            val badge = if (matchedName != null) "✓ Guia: $matchedName" else "• Nome livre"
                            Text(
                                "${ex.rawName} (${ex.sets}×${ex.reps}, ${ex.restSeconds}s) — $badge",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancelar")
                }
                Button(onClick = onConfirmSave, modifier = Modifier.weight(1f)) {
                    Text("Confirmar Importação")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
