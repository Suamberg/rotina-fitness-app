package com.rotinafitness.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.domain.model.RoutineTodayItem
import com.rotinafitness.app.ui.MainViewModel
import com.rotinafitness.app.ui.components.ConfirmDeleteDialog
import com.rotinafitness.app.ui.components.EmptyStateCard
import com.rotinafitness.app.ui.components.RoutineFormDialog
import com.rotinafitness.app.ui.components.StatusPill
import com.rotinafitness.app.ui.components.formatWeekdaysSummary
import com.rotinafitness.app.ui.theme.LocalExtendedColors

@Composable
fun RoutineScreen(viewModel: MainViewModel) {
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val extended = LocalExtendedColors.current

    var showAddDialog by remember { mutableStateOf(false) }
    var routineToEdit by remember { mutableStateOf<RoutineTodayItem?>(null) }
    var routineToDelete by remember { mutableStateOf<RoutineTodayItem?>(null) }
    var showTopMenu by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }

    val doneCount = routines.count { it.completedToday }
    val bestStreak = routines.maxOfOrNull { it.streakDays } ?: 0
    val progress = if (routines.isNotEmpty()) doneCount.toFloat() / routines.size else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(400),
        label = "routine_progress"
    )
    val sortedRoutines = remember(routines) { routines.sortedBy { it.completedToday } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Novo Hábito") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---------- HEADER ----------
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rotina & Hábitos", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Construa consistência com metas simples e diárias.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (routines.isNotEmpty()) {
                        Box {
                            IconButton(onClick = { showTopMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções")
                            }
                            DropdownMenu(
                                expanded = showTopMenu,
                                onDismissRequest = { showTopMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Excluir todos os hábitos") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.DeleteSweep,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showDeleteAllConfirm = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // ---------- PROGRESS CARD ----------
            if (routines.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$doneCount de ${routines.size} concluídos hoje",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (bestStreak > 0) {
                                    StatusPill(
                                        text = "Melhor: ${bestStreak}d",
                                        icon = Icons.Filled.LocalFireDepartment,
                                        containerColor = extended.streakContainer,
                                        contentColor = extended.onStreakContainer
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (doneCount == routines.size) extended.successAccent else MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            if (sortedRoutines.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.CheckCircle,
                        title = "Nenhum hábito cadastrado",
                        subtitle = "Crie hábitos diários como leitura, alongamento ou suplementação.",
                        actionLabel = "Criar primeiro hábito",
                        onAction = { showAddDialog = true }
                    )
                }
            }

            items(sortedRoutines, key = { it.id }) { routine ->
                var menuExpanded by remember { mutableStateOf(false) }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (routine.completedToday) 0.72f else 1f)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.toggleRoutine(routine)
                        },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = routine.completedToday,
                            onCheckedChange = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleRoutine(routine)
                            }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = routine.title,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (routine.completedToday) TextDecoration.LineThrough else TextDecoration.None
                            )
                            if (routine.description.isNotBlank()) {
                                Text(
                                    text = routine.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = formatWeekdaysSummary(routine.frequencyDays),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                routine.reminderTime?.let {
                                    StatusPill(
                                        text = it,
                                        icon = Icons.Filled.Schedule,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                if (routine.streakDays > 0) {
                                    StatusPill(
                                        text = "${routine.streakDays}d",
                                        icon = Icons.Filled.LocalFireDepartment,
                                        containerColor = extended.streakContainer,
                                        contentColor = extended.onStreakContainer
                                    )
                                }
                            }
                        }
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Opções do hábito")
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Editar") },
                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        routineToEdit = routine
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Arquivar") },
                                    leadingIcon = { Icon(Icons.Filled.Archive, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.archiveRoutine(routine)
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
                                        menuExpanded = false
                                        routineToDelete = routine
                                    }
                                )
                            }
                        }
                    }
                }
            }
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
