package com.rotinafitness.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.domain.model.RoutineTodayItem
import com.rotinafitness.app.ui.MainViewModel
import com.rotinafitness.app.ui.components.ConfirmDeleteDialog
import com.rotinafitness.app.ui.components.RoutineFormDialog
import com.rotinafitness.app.ui.components.formatWeekdaysSummary

@Composable
fun RoutineScreen(viewModel: MainViewModel) {
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var routineToEdit by remember { mutableStateOf<RoutineTodayItem?>(null) }
    var routineToDelete by remember { mutableStateOf<RoutineTodayItem?>(null) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Novo hábito")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                val done = routines.count { it.completedToday }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rotina & Hábitos", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "$done de ${routines.size} concluídos hoje",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (routines.isNotEmpty()) {
                        TextButton(onClick = { showDeleteAllConfirm = true }) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Excluir todos")
                        }
                    }
                }
            }

            if (routines.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Nenhum hábito cadastrado. Toque no botão + para criar sua rotina.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(routines, key = { it.id }) { routine ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.toggleRoutine(routine) }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = routine.completedToday,
                                onCheckedChange = { viewModel.toggleRoutine(routine) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(routine.title, style = MaterialTheme.typography.titleMedium)
                                if (routine.description.isNotBlank()) {
                                    Text(
                                        text = routine.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatWeekdaysSummary(routine.frequencyDays) +
                                        (routine.reminderTime?.let { " • $it" } ?: ""),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (routine.streakDays > 0) {
                                    Text(
                                        text = "${routine.streakDays} dia(s) seguidos",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = { routineToEdit = routine }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Editar hábito")
                            }
                            IconButton(onClick = { viewModel.archiveRoutine(routine) }) {
                                Icon(Icons.Filled.Archive, contentDescription = "Arquivar hábito")
                            }
                            IconButton(onClick = { routineToDelete = routine }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Excluir hábito",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }

    if (showAddDialog) {
        RoutineFormDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, desc, days, time ->
                viewModel.addRoutine(title, desc, days, time)
            }
        )
    }

    routineToEdit?.let { routine ->
        RoutineFormDialog(
            existing = routine,
            onDismiss = { routineToEdit = null },
            onSave = { title, desc, days, time ->
                viewModel.updateRoutine(routine.id, title, desc, days, time)
            }
        )
    }

    routineToDelete?.let { routine ->
        ConfirmDeleteDialog(
            title = "Excluir hábito?",
            message = "O hábito '${routine.title}' e seu histórico de conclusões serão excluídos permanentemente.",
            onDismiss = { routineToDelete = null },
            onConfirm = { viewModel.deleteRoutine(routine) }
        )
    }

    if (showDeleteAllConfirm) {
        ConfirmDeleteDialog(
            title = "Excluir todos os hábitos?",
            message = "Todos os hábitos da sua rotina e seus históricos de conclusão serão excluídos permanentemente.",
            confirmLabel = "Excluir todos",
            onDismiss = { showDeleteAllConfirm = false },
            onConfirm = { viewModel.deleteAllRoutines() }
        )
    }
}
