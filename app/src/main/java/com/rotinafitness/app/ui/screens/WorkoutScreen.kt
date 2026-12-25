package com.rotinafitness.app.ui.screens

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.domain.model.ExerciseCatalogSeed
import com.rotinafitness.app.domain.model.ExerciseGuide
import com.rotinafitness.app.domain.model.WorkoutExerciseDetail
import com.rotinafitness.app.ui.ImportDialogState
import com.rotinafitness.app.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(viewModel: MainViewModel) {
    val activePlan by viewModel.activePlan.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val selectedDayIndex by viewModel.selectedDayIndex.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()

    var exerciseForGuide by remember { mutableStateOf<WorkoutExerciseDetail?>(null) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activePlan?.title ?: "Treino",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Personal: ${activePlan?.trainerName ?: "—"} • Origem: ${activePlan?.sourceType ?: "—"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(onClick = { viewModel.openImportDialog(0) }) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importar")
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
                onDismiss = viewModel::dismissImportDialog
            )
        }
    }
}

@Composable
private fun WorkoutExerciseCard(
    item: WorkoutExerciseDetail,
    onOpenGuide: () -> Unit,
    onLogSet: (Double, Int) -> Unit
) {
    val defaultReps = remember(item.id) {
        Regex("\\d+").find(item.reps)?.value ?: "10"
    }
    var weightText by remember(item.id, item.lastWeightKg) {
        mutableStateOf(item.lastWeightKg?.toString() ?: "20")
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

            OutlinedButton(
                onClick = onOpenGuide,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (item.guide != null) "Guia de Execução e Postura" else "Detalhes do Exercício")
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

        Spacer(modifier = Modifier.height(24.dp))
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
    onDismiss: () -> Unit
) {
    var tabIndex by remember(state.initialTabIndex) { mutableIntStateOf(state.initialTabIndex) }
    val tabs = listOf("WhatsApp", "Código", "JSON")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Importar Ficha do Personal", style = MaterialTheme.typography.headlineSmall)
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
