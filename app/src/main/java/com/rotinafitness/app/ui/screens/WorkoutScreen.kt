package com.rotinafitness.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.domain.importer.ExerciseFuzzyMatcher
import com.rotinafitness.app.domain.model.ExerciseCatalogSeed
import com.rotinafitness.app.domain.model.ExerciseGuide
import com.rotinafitness.app.domain.model.WorkoutExerciseDetail
import com.rotinafitness.app.ui.ImportDialogState
import com.rotinafitness.app.ui.MainViewModel
import com.rotinafitness.app.ui.ShareDialogState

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

    val days = activePlan?.days.orEmpty()
    val safeIndex = selectedDayIndex.coerceIn(0, (days.size - 1).coerceAtLeast(0))
    val currentDay = days.getOrNull(safeIndex)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = activePlan?.title ?: "Treino",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Personal: ${activePlan?.trainerName ?: "—"} • Origem: ${activePlan?.sourceType ?: "—"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = { viewModel.openImportDialog(0) }) {
                        Icon(Icons.Filled.FileDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importar")
                    }
                    OutlinedButton(
                        onClick = { viewModel.openShareDialog() },
                        enabled = activePlan != null
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartilhar")
                    }
                    OutlinedButton(onClick = { showCatalogSheet = true }) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Catálogo (${catalog.size})")
                    }
                }
            }
        }

        // Cronômetro de Descanso ao vivo
        if (restTimer.isRunning) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Descanso: ${restTimer.secondsRemaining}s",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(restTimer.exerciseName, style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { viewModel.adjustRestTimer(-15) }) { Text("-15s") }
                        TextButton(onClick = { viewModel.adjustRestTimer(15) }) { Text("+15s") }
                        Button(onClick = { viewModel.stopRestTimer() }) { Text("Pular") }
                    }
                }
            }
        }

        // Seletor de divisão A / B / C
        if (days.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    days.forEachIndexed { idx, day ->
                        FilterChip(
                            selected = idx == safeIndex,
                            onClick = { viewModel.selectWorkoutDay(idx) },
                            label = { Text("Treino ${day.label}") }
                        )
                    }
                }
                currentDay?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Foco: ${it.name} (${it.exercises.size} exercícios)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        items(currentDay?.exercises.orEmpty(), key = { it.id }) { item ->
            WorkoutExerciseCard(
                item = item,
                onOpenGuide = { exerciseForGuide = item },
                onUndoLastSet = {
                    viewModel.undoLastSet(item.id, item.guide?.namePt ?: item.rawName)
                },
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

        item { Spacer(modifier = Modifier.height(16.dp)) }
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
                onCreateCustom = { name, equipment, muscle, steps ->
                    viewModel.addCustomExercise(name, equipment, muscle, steps)
                }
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
}

@Composable
private fun WorkoutExerciseCard(
    item: WorkoutExerciseDetail,
    onOpenGuide: () -> Unit,
    onUndoLastSet: () -> Unit,
    onLogSet: (Double, Int) -> Unit
) {
    val defaultReps = remember(item.id) {
        Regex("\\d+").find(item.reps)?.value ?: "10"
    }
    var weightText by remember(item.id, item.lastWeightKg) {
        mutableStateOf(
            item.lastWeightKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "20"
        )
    }
    var repsText by remember(item.id) { mutableStateOf(defaultReps) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.guide?.namePt ?: item.rawName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.sets} séries × ${item.reps} • Descanso: ${item.restSeconds}s",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    item.guide?.primaryMuscles?.takeIf { it.isNotEmpty() }?.let { muscles ->
                        Text(
                            text = "Músculos: ${muscles.joinToString(", ")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "${item.completedSetsToday}/${item.sets}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.completedSetsToday >= item.sets) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (item.bestWeightKg != null || item.estimatedOneRmKg != null) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item.bestWeightKg?.let { pr ->
                        AssistChip(
                            onClick = onOpenGuide,
                            leadingIcon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null) },
                            label = { Text("PR: ${formatKg(pr)} kg") }
                        )
                    }
                    item.estimatedOneRmKg?.let { oneRm ->
                        AssistChip(
                            onClick = onOpenGuide,
                            label = { Text("1RM est.: ${formatKg(oneRm)} kg") }
                        )
                    }
                }
            }

            if (item.trainerNotes.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Personal: ${item.trainerNotes}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Carga (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = it },
                    label = { Text("Reps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                Button(
                    onClick = {
                        val w = weightText.replace(",", ".").toDoubleOrNull() ?: 0.0
                        val r = repsText.toIntOrNull() ?: 0
                        onLogSet(w, r)
                    }
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Série")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenGuide,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (item.guide != null) "Guia e Evolução" else "Detalhes")
                }
                if (item.completedSetsToday > 0) {
                    TextButton(onClick = onUndoLastSet) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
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
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sua Evolução & Recorde (PR)", style = MaterialTheme.typography.titleMedium)
                    }
                    item.bestWeightKg?.let { pr ->
                        val oneRmText = item.estimatedOneRmKg?.let { " • 1RM estimado (Epley): ${formatKg(it)} kg" }.orEmpty()
                        Text("Maior carga: ${formatKg(pr)} kg$oneRmText", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (item.recentSetsSummary.isNotEmpty()) {
                        Text(
                            "Últimas séries: ${item.recentSetsSummary.joinToString(" | ")}",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        if (item.trainerNotes.isNotBlank()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Recomendação do seu Personal",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(item.trainerNotes, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        val guide = item.guide
        if (guide == null) {
            Text(
                text = "Este exercício foi importado como '${item.rawName}' e não encontrou correspondência automática no catálogo local. Você ainda pode acompanhar suas séries e notas do personal normalmente.",
                style = MaterialTheme.typography.bodyMedium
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
    Text("Equipamento: ${guide.equipment}", style = MaterialTheme.typography.bodyMedium)
    Text(
        "Músculos principais: ${guide.primaryMuscles.joinToString(", ")}",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold
    )
    if (guide.secondaryMuscles.isNotEmpty()) {
        Text(
            "Secundários: ${guide.secondaryMuscles.joinToString(", ")}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    HorizontalDivider()
    Text("Como executar passo a passo", style = MaterialTheme.typography.titleMedium)
    guide.instructionsPt.forEachIndexed { index, step ->
        Text("${index + 1}. $step", style = MaterialTheme.typography.bodyMedium)
    }

    if (guide.commonMistakesPt.isNotEmpty()) {
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Erros comuns para evitar", style = MaterialTheme.typography.titleMedium)
        }
        guide.commonMistakesPt.forEach { mistake ->
            Text("• $mistake", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ExerciseCatalogSheetContent(
    catalog: List<ExerciseGuide>,
    onSelectGuide: (ExerciseGuide) -> Unit,
    onCreateCustom: (String, String, String, String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("all") }
    var showCreateDialog by remember { mutableStateOf(false) }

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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Catálogo (${filtered.size})", style = MaterialTheme.typography.headlineSmall)
            FilledTonalButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Criar")
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            label = { Text("Buscar por exercício ou músculo") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = selectedCategory == "all", onClick = { selectedCategory = "all" }, label = { Text("Todos") })
            FilterChip(selected = selectedCategory == "strength", onClick = { selectedCategory = "strength" }, label = { Text("Força") })
            FilterChip(selected = selectedCategory == "core", onClick = { selectedCategory = "core" }, label = { Text("Core") })
        }

        filtered.forEach { guide ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(guide.namePt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${guide.primaryMuscles.joinToString(", ")} • ${guide.equipment}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { onSelectGuide(guide) }) {
                        Text("Guia")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var equipment by remember { mutableStateOf("") }
        var muscle by remember { mutableStateOf("") }
        var steps by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Novo Exercício no Guia") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome do exercício") }, singleLine = true)
                    OutlinedTextField(value = muscle, onValueChange = { muscle = it }, label = { Text("Músculo principal") }, singleLine = true)
                    OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Equipamento") }, singleLine = true)
                    OutlinedTextField(value = steps, onValueChange = { steps = it }, label = { Text("Passos (um por linha)") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCustom(name, equipment, muscle, steps)
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancelar") }
            }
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
            style = MaterialTheme.typography.bodyMedium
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
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Código publicado!", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(code, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Link direto: rotinafitness://import/$code", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        FilledTonalButton(
            onClick = onPublishCode,
            enabled = supabaseReady && isAuthenticated && !state.isPublishing,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isPublishing) {
                CircularProgressIndicator(modifier = Modifier.padding(end = 8.dp))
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
                    style = MaterialTheme.typography.bodyMedium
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
                    style = MaterialTheme.typography.bodyMedium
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
                    style = MaterialTheme.typography.bodyMedium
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
            Text("${payload.title} • ${payload.trainerName}", style = MaterialTheme.typography.bodyMedium)
            payload.days.forEach { day ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Treino ${day.label} — ${day.name}", fontWeight = FontWeight.Bold)
                        day.exercises.forEach { ex ->
                            val matchedName = ex.matchedExerciseSlug?.let { slug ->
                                catalog.firstOrNull { it.slug == slug }?.namePt
                            }
                            val badge = if (matchedName != null) "✓ Guia: $matchedName" else "• Nome livre"
                            Text(
                                "${ex.rawName} (${ex.sets}x${ex.reps}, ${ex.restSeconds}s) — $badge",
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

private fun formatKg(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
