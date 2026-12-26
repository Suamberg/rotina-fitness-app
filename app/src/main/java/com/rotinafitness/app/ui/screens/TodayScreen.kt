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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.ui.AppTab
import com.rotinafitness.app.ui.MainViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TodayScreen(viewModel: MainViewModel) {
    val activePlan by viewModel.activePlan.collectAsStateWithLifecycle()
    val medications by viewModel.medications.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val totalWaterMl by viewModel.totalWaterMl.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    val dateFormatted = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("pt", "BR"))
    ).replaceFirstChar { it.uppercase() }

    val waterProgress = (totalWaterMl.toFloat() / prefs.dailyWaterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
    val todayDayOfWeek = LocalDate.now().dayOfWeek.value
    val dayOfWorkout = activePlan?.days?.firstOrNull { it.weekdays.contains(todayDayOfWeek) }
        ?: activePlan?.days?.firstOrNull()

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Minha Rotina de Hoje",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = dateFormatted,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { viewModel.openAuthDialog() }) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = "Conta Supabase",
                        tint = if (syncStatus.isAuthenticated) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(
                    onClick = {
                        if (syncStatus.supabaseConfigured && !syncStatus.isAuthenticated) {
                            viewModel.openAuthDialog()
                        } else {
                            viewModel.triggerSync()
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (syncStatus.supabaseConfigured && syncStatus.isAuthenticated) {
                            Icons.Filled.CloudDone
                        } else {
                            Icons.Filled.CloudOff
                        },
                        contentDescription = "Sincronizar com Supabase",
                        tint = if (syncStatus.supabaseConfigured && syncStatus.isAuthenticated) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            Text(
                text = syncStatus.lastMessage,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable { viewModel.openAuthDialog() }
            )
        }

        // Card Água
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hidratação", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "$totalWaterMl / ${prefs.dailyWaterGoalMl} ml",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { waterProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.addWater(250) }, modifier = Modifier.weight(1f)) {
                            Text("+250 ml")
                        }
                        FilledTonalButton(onClick = { viewModel.addWater(500) }, modifier = Modifier.weight(1f)) {
                            Text("+500 ml")
                        }
                        OutlinedButton(onClick = { viewModel.selectTab(AppTab.HYDRATION) }) {
                            Text("Ver")
                        }
                    }
                }
            }
        }

        // Card Treino do Dia
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Treino do Dia", style = MaterialTheme.typography.titleMedium)
                    }
                    if (activePlan != null && dayOfWorkout != null) {
                        Text(
                            text = "Treino ${dayOfWorkout.label} — ${dayOfWorkout.name}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${activePlan?.title} • ${activePlan?.trainerName} • ${dayOfWorkout.exercises.size} exercícios",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text("Nenhuma ficha ativa ainda. Importe o treino do seu personal.")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val index = activePlan?.days?.indexOf(dayOfWorkout)?.coerceAtLeast(0) ?: 0
                                viewModel.selectWorkoutDay(index)
                                viewModel.selectTab(AppTab.WORKOUT)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Abrir Treino")
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.selectTab(AppTab.WORKOUT)
                                viewModel.openImportDialog(0)
                            }
                        ) {
                            Text("Importar")
                        }
                    }
                }
            }
        }

        // Remédios do Dia
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Remédios de Hoje", style = MaterialTheme.typography.titleMedium)
                AssistChip(
                    onClick = { viewModel.selectTab(AppTab.MEDICATIONS) },
                    label = { Text("Gerenciar") }
                )
            }
        }

        items(medications, key = { it.id }) { med ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (med.isLowStock) Icons.Filled.Warning else Icons.Filled.Medication,
                        contentDescription = null,
                        tint = if (med.isLowStock) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${med.name} (${med.dosage})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Horário: ${med.scheduleTime} • Estoque: ${med.stockCount} un.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (med.isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (med.takenToday) {
                        OutlinedButton(onClick = { viewModel.toggleMedication(med) }) {
                            Text("Tomado")
                        }
                    } else {
                        Button(onClick = { viewModel.toggleMedication(med) }) {
                            Text("Tomar")
                        }
                    }
                }
            }
        }

        // Checklist da Rotina
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val done = routines.count { it.completedToday }
                Text("Rotina & Hábitos ($done/${routines.size})", style = MaterialTheme.typography.titleMedium)
                AssistChip(
                    onClick = { viewModel.selectTab(AppTab.ROUTINE) },
                    label = { Text("Ver todos") }
                )
            }
        }

        items(routines, key = { it.id }) { routine ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.toggleRoutine(routine) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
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
                        if (routine.streakDays > 0) {
                            Text(
                                text = "${routine.streakDays} dia(s) seguidos",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                    routine.reminderTime?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
