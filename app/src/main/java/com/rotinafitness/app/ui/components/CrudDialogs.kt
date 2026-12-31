package com.rotinafitness.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rotinafitness.app.domain.importer.ExerciseFuzzyMatcher
import com.rotinafitness.app.domain.model.ExerciseGuide
import com.rotinafitness.app.domain.model.MedicationTodayItem
import com.rotinafitness.app.domain.model.RoutineTodayItem
import com.rotinafitness.app.domain.model.WaterLogItem
import com.rotinafitness.app.domain.model.WorkoutDayWithExercises
import com.rotinafitness.app.domain.model.WorkoutExerciseDetail

private val WEEKDAY_OPTIONS = listOf(
    1 to "Seg",
    2 to "Ter",
    3 to "Qua",
    4 to "Qui",
    5 to "Sex",
    6 to "Sáb",
    7 to "Dom"
)

fun formatWeekdaysSummary(days: List<Int>): String {
    if (days.isEmpty()) return "Sem dias definidos"
    val distinct = days.distinct().sorted()
    if (distinct == listOf(1, 2, 3, 4, 5, 6, 7)) return "Todos os dias"
    if (distinct == listOf(1, 2, 3, 4, 5)) return "Seg a Sex"
    val labels = WEEKDAY_OPTIONS.toMap()
    return distinct.mapNotNull { labels[it] }.joinToString(", ")
}

@Composable
private fun WeekdayChipsSelector(
    selectedDays: Set<Int>,
    onToggleDay: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WEEKDAY_OPTIONS.forEach { (dayNum, label) ->
            FilterChip(
                selected = selectedDays.contains(dayNum),
                onClick = { onToggleDay(dayNum) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "Excluir",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun MedicationFormDialog(
    existing: MedicationTodayItem? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        dosage: String,
        instructions: String,
        scheduleTime: String,
        stockCount: Int,
        lowStockThreshold: Int
    ) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var dosage by remember(existing?.id) { mutableStateOf(existing?.dosage.orEmpty()) }
    var instructions by remember(existing?.id) { mutableStateOf(existing?.instructions.orEmpty()) }
    var time by remember(existing?.id) { mutableStateOf(existing?.scheduleTime ?: "08:00") }
    var stockText by remember(existing?.id) { mutableStateOf((existing?.stockCount ?: 30).toString()) }
    var lowStockText by remember(existing?.id) { mutableStateOf((existing?.lowStockThreshold ?: 5).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Novo Remédio Diário" else "Editar Remédio") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Dosagem (ex.: 50 mg)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Horário do alarme (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("07:00", "08:00", "12:00", "20:00", "22:00").forEach { preset ->
                        FilterChip(
                            selected = time.trim() == preset,
                            onClick = { time = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("Estoque (un.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lowStockText,
                        onValueChange = { lowStockText = it },
                        label = { Text("Alerta mín.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Observação (ex.: em jejum)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        dosage,
                        instructions,
                        time,
                        (stockText.toIntOrNull() ?: 0).coerceAtLeast(0),
                        (lowStockText.toIntOrNull() ?: 5).coerceAtLeast(0)
                    )
                    onDismiss()
                },
                enabled = name.isNotBlank()
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun RoutineFormDialog(
    existing: RoutineTodayItem? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, frequencyDays: List<Int>, reminderTime: String?) -> Unit
) {
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var time by remember(existing?.id) { mutableStateOf(existing?.reminderTime.orEmpty()) }
    var selectedDays by remember(existing?.id) {
        mutableStateOf(
            existing?.frequencyDays?.takeIf { it.isNotEmpty() }?.toSet() ?: setOf(1, 2, 3, 4, 5, 6, 7)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Novo Hábito Diário" else "Editar Hábito") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título (ex.: Ler 20 min)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição opcional") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Horário de referência (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("07:00", "08:00", "12:00", "20:00", "22:00").forEach { preset ->
                        FilterChip(
                            selected = time.trim() == preset,
                            onClick = { time = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                Text("Dias da semana", style = MaterialTheme.typography.labelMedium)
                WeekdayChipsSelector(
                    selectedDays = selectedDays,
                    onToggleDay = { day ->
                        selectedDays = if (selectedDays.contains(day)) {
                            if (selectedDays.size > 1) selectedDays - day else selectedDays
                        } else {
                            selectedDays + day
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        description,
                        selectedDays.sorted(),
                        time.trim().ifBlank { null }
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank()
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun WaterLogFormDialog(
    existing: WaterLogItem? = null,
    onDismiss: () -> Unit,
    onSave: (amountMl: Int, beverageType: String) -> Unit
) {
    var amountText by remember(existing?.id) { mutableStateOf((existing?.amountMl ?: 250).toString()) }
    var beverage by remember(existing?.id) { mutableStateOf(existing?.beverageType ?: "Água") }

    val parsedAmount = amountText.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Adicionar Bebida" else "Editar Registro de Água") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Volume (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = beverage,
                    onValueChange = { beverage = it },
                    label = { Text("Bebida (ex.: Água, Chá, Garrafa)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Água", "Copo", "Garrafa", "Chá", "Isotônico").forEach { preset ->
                        FilterChip(
                            selected = beverage.equals(preset, ignoreCase = true),
                            onClick = { beverage = preset },
                            label = { Text(preset) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(parsedAmount.coerceIn(20, 5000), beverage.trim().ifBlank { "Água" })
                    onDismiss()
                },
                enabled = parsedAmount in 20..5000
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun WaterGoalAndWindowDialog(
    currentGoalMl: Int,
    currentWakeHour: Int,
    currentSleepHour: Int,
    onDismiss: () -> Unit,
    onSave: (goalMl: Int, wakeHour: Int, sleepHour: Int) -> Unit
) {
    var goalText by remember { mutableStateOf(currentGoalMl.toString()) }
    var wakeText by remember { mutableStateOf(currentWakeHour.toString()) }
    var sleepText by remember { mutableStateOf(currentSleepHour.toString()) }
    val parsedGoal = goalText.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Meta e Horários de Água") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it },
                    label = { Text("Meta diária (ml, 500 a 10000)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wakeText,
                        onValueChange = { wakeText = it },
                        label = { Text("Início (0–23h)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sleepText,
                        onValueChange = { sleepText = it },
                        label = { Text("Fim (0–23h)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val wake = (wakeText.toIntOrNull() ?: currentWakeHour).coerceIn(0, 23)
                    val sleep = (sleepText.toIntOrNull() ?: currentSleepHour).coerceIn(0, 23)
                    onSave(parsedGoal.coerceIn(500, 10000), wake, sleep)
                    onDismiss()
                },
                enabled = parsedGoal in 500..10000
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun WorkoutPlanFormDialog(
    initialTitle: String = "",
    initialTrainer: String = "Personal Trainer",
    isEdit: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, trainerName: String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var trainer by remember { mutableStateOf(initialTrainer) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Editar Ficha de Treino" else "Nova Ficha de Treino") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nome da ficha (ex.: Hipertrofia ABC)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trainer,
                    onValueChange = { trainer = it },
                    label = { Text("Personal / Origem") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(title.trim(), trainer.trim().ifBlank { "Personal Trainer" })
                    onDismiss()
                },
                enabled = title.isNotBlank()
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun WorkoutDayFormDialog(
    existing: WorkoutDayWithExercises? = null,
    suggestedLabel: String = "A",
    onDismiss: () -> Unit,
    onSave: (label: String, name: String, weekdays: List<Int>) -> Unit
) {
    var label by remember(existing?.id) { mutableStateOf(existing?.label ?: suggestedLabel) }
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var selectedDays by remember(existing?.id) {
        mutableStateOf(existing?.weekdays?.toSet().orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nova Divisão de Treino" else "Editar Divisão") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it.take(4).uppercase() },
                        label = { Text("Sigla") },
                        singleLine = true,
                        modifier = Modifier.weight(0.35f)
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Foco (ex.: Peito e Tríceps)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.65f)
                    )
                }
                Text("Dias recomendados (opcional)", style = MaterialTheme.typography.labelMedium)
                WeekdayChipsSelector(
                    selectedDays = selectedDays,
                    onToggleDay = { day ->
                        selectedDays = if (selectedDays.contains(day)) selectedDays - day else selectedDays + day
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanLabel = label.trim().ifBlank { suggestedLabel }
                    onSave(cleanLabel, name.trim().ifBlank { "Treino $cleanLabel" }, selectedDays.sorted())
                    onDismiss()
                },
                enabled = label.isNotBlank() || name.isNotBlank()
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun WorkoutExerciseFormDialog(
    catalog: List<ExerciseGuide>,
    existing: WorkoutExerciseDetail? = null,
    onDismiss: () -> Unit,
    onSave: (
        rawName: String,
        matchedSlug: String?,
        sets: Int,
        reps: String,
        restSeconds: Int,
        trainerNotes: String
    ) -> Unit
) {
    var rawName by remember(existing?.id) {
        mutableStateOf(existing?.guide?.namePt ?: existing?.rawName.orEmpty())
    }
    var selectedSlug by remember(existing?.id) { mutableStateOf(existing?.exerciseSlug) }
    var setsText by remember(existing?.id) { mutableStateOf((existing?.sets ?: 3).toString()) }
    var repsText by remember(existing?.id) { mutableStateOf(existing?.reps ?: "10-12") }
    var restText by remember(existing?.id) { mutableStateOf((existing?.restSeconds ?: 60).toString()) }
    var notes by remember(existing?.id) { mutableStateOf(existing?.trainerNotes.orEmpty()) }

    val suggestions = remember(rawName, catalog) {
        val norm = ExerciseFuzzyMatcher.normalize(rawName)
        if (norm.length < 2) emptyList()
        else catalog.filter {
            ExerciseFuzzyMatcher.normalize("${it.namePt} ${it.aliasesPt.joinToString(" ")}").contains(norm)
        }.take(4)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Adicionar Exercício" else "Editar Exercício") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = rawName,
                    onValueChange = {
                        rawName = it
                        selectedSlug = null
                    },
                    label = { Text("Nome do exercício") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (suggestions.isNotEmpty() && selectedSlug == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        suggestions.forEach { guide ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        rawName = guide.namePt
                                        selectedSlug = guide.slug
                                    },
                                shape = MaterialTheme.shapes.small,
                                colors = androidx.compose.material3.CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Text(
                                    text = "${guide.namePt} • ${guide.equipment}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it },
                        label = { Text("Séries") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repsText,
                        onValueChange = { repsText = it },
                        label = { Text("Reps") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = restText,
                        onValueChange = { restText = it },
                        label = { Text("Desc. (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(45, 60, 90, 120).forEach { seconds ->
                        FilterChip(
                            selected = restText.trim() == seconds.toString(),
                            onClick = { restText = seconds.toString() },
                            label = { Text("${seconds}s") }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observação do personal (opcional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        rawName.trim(),
                        selectedSlug,
                        (setsText.toIntOrNull() ?: 3).coerceIn(1, 20),
                        repsText.trim().ifBlank { "10-12" },
                        (restText.toIntOrNull() ?: 60).coerceIn(0, 600),
                        notes.trim()
                    )
                    onDismiss()
                },
                enabled = rawName.isNotBlank()
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun CatalogExerciseFormDialog(
    existing: ExerciseGuide? = null,
    onDismiss: () -> Unit,
    onSave: (
        namePt: String,
        category: String,
        equipment: String,
        primaryMuscle: String,
        instructionsText: String
    ) -> Unit
) {
    var name by remember(existing?.slug) { mutableStateOf(existing?.namePt.orEmpty()) }
    var category by remember(existing?.slug) { mutableStateOf(existing?.category ?: "strength") }
    var muscle by remember(existing?.slug) { mutableStateOf(existing?.primaryMuscles?.joinToString(", ").orEmpty()) }
    var equipment by remember(existing?.slug) { mutableStateOf(existing?.equipment.orEmpty()) }
    var steps by remember(existing?.slug) { mutableStateOf(existing?.instructionsPt?.joinToString("\n").orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Novo Exercício no Guia" else "Editar Exercício do Guia") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do exercício") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = category == "strength",
                        onClick = { category = "strength" },
                        label = { Text("Força") }
                    )
                    FilterChip(
                        selected = category == "core",
                        onClick = { category = "core" },
                        label = { Text("Core") }
                    )
                }
                OutlinedTextField(
                    value = muscle,
                    onValueChange = { muscle = it },
                    label = { Text("Músculo principal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = equipment,
                    onValueChange = { equipment = it },
                    label = { Text("Equipamento") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = steps,
                    onValueChange = { steps = it },
                    label = { Text("Passos (um por linha)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name.trim(), category, equipment.trim(), muscle.trim(), steps)
                    onDismiss()
                },
                enabled = name.isNotBlank()
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
