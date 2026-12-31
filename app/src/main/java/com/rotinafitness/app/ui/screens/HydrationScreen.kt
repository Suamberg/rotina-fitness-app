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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.domain.model.WaterLogItem
import com.rotinafitness.app.ui.MainViewModel
import com.rotinafitness.app.ui.components.ConfirmDeleteDialog
import com.rotinafitness.app.ui.components.WaterGoalAndWindowDialog
import com.rotinafitness.app.ui.components.WaterLogFormDialog
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HydrationScreen(viewModel: MainViewModel) {
    val totalWaterMl by viewModel.totalWaterMl.collectAsStateWithLifecycle()
    val waterLogs by viewModel.waterLogs.collectAsStateWithLifecycle()
    val weeklySummary by viewModel.weeklyWaterSummary.collectAsStateWithLifecycle()
    val streakDays by viewModel.waterStreakDays.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var showAddCustomDialog by remember { mutableStateOf(false) }
    var logToEdit by remember { mutableStateOf<WaterLogItem?>(null) }
    var logToDelete by remember { mutableStateOf<WaterLogItem?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showClearTodayConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    val progress = (totalWaterMl.toFloat() / prefs.dailyWaterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
    val percent = (progress * 100).toInt()
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())
    val hasAnyWeeklyHistory = weeklySummary.any { it.totalMl > 0 }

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
                Text("Consumo de Água", style = MaterialTheme.typography.headlineSmall)
                AssistChip(
                    onClick = {},
                    leadingIcon = { Icon(Icons.Filled.LocalFireDepartment, contentDescription = null) },
                    label = { Text("Sequência: $streakDays dia(s)") }
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = "$totalWaterMl ml",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$percent% da meta diária (${prefs.dailyWaterGoalMl} ml)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    )
                }
            }
        }

        item {
            Text("Adicionar rápido", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { viewModel.addWater(200, "Copo") }) {
                    Text("+200 ml")
                }
                FilledTonalButton(onClick = { viewModel.addWater(300, "Caneca") }) {
                    Text("+300 ml")
                }
                OutlinedButton(onClick = { viewModel.addWater(500, "Garrafa") }) {
                    Text("+500 ml")
                }
                FilledTonalButton(onClick = { showAddCustomDialog = true }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Outro")
                }
            }
        }

        if (weeklySummary.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val metCount = weeklySummary.count { it.goalMet }
                        Text(
                            text = "Últimos 7 Dias ($metCount/7 metas batidas)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        weeklySummary.forEach { day ->
                            val dayProgress = (day.totalMl.toFloat() / day.goalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = day.dayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (day.goalMet) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.width(34.dp)
                                )
                                LinearProgressIndicator(
                                    progress = { dayProgress },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                )
                                Text(
                                    text = "${day.totalMl} ml",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (day.goalMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(64.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lembretes automáticos", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "A cada 2h entre ${prefs.wakeHour}h e ${prefs.sleepHour}h até bater a meta.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showGoalDialog = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Editar meta e horários")
                        }
                        Switch(
                            checked = prefs.waterRemindersEnabled,
                            onCheckedChange = viewModel::toggleWaterReminders
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2000, 2500, 3000, 3500).forEach { goal ->
                            if (prefs.dailyWaterGoalMl == goal) {
                                Button(onClick = { viewModel.updateWaterGoal(goal) }) { Text("${goal / 1000.0}L") }
                            } else {
                                OutlinedButton(onClick = { viewModel.updateWaterGoal(goal) }) { Text("${goal / 1000.0}L") }
                            }
                        }
                        OutlinedButton(onClick = { showGoalDialog = true }) {
                            Text("Personalizar")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Registros de hoje (${waterLogs.size})", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (waterLogs.isNotEmpty()) {
                        TextButton(onClick = { showClearTodayConfirm = true }) {
                            Text("Limpar hoje")
                        }
                    }
                    if (hasAnyWeeklyHistory || waterLogs.isNotEmpty()) {
                        TextButton(onClick = { showClearAllConfirm = true }) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Limpar tudo")
                        }
                    }
                }
            }
        }

        if (waterLogs.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nenhum registro de água hoje.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(waterLogs, key = { it.id }) { log ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${log.amountMl} ml — ${log.beverageType}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = timeFormatter.format(Instant.ofEpochMilli(log.loggedAt)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { logToEdit = log }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar registro")
                    }
                    IconButton(onClick = { logToDelete = log }) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Remover registro",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddCustomDialog) {
        WaterLogFormDialog(
            onDismiss = { showAddCustomDialog = false },
            onSave = { ml, beverage -> viewModel.addWater(ml, beverage) }
        )
    }

    logToEdit?.let { log ->
        WaterLogFormDialog(
            existing = log,
            onDismiss = { logToEdit = null },
            onSave = { ml, beverage -> viewModel.updateWater(log.id, ml, beverage) }
        )
    }

    logToDelete?.let { log ->
        ConfirmDeleteDialog(
            title = "Excluir registro?",
            message = "Remover ${log.amountMl} ml (${log.beverageType}) do histórico?",
            onDismiss = { logToDelete = null },
            onConfirm = { viewModel.deleteWater(log.id) }
        )
    }

    if (showGoalDialog) {
        WaterGoalAndWindowDialog(
            currentGoalMl = prefs.dailyWaterGoalMl,
            currentWakeHour = prefs.wakeHour,
            currentSleepHour = prefs.sleepHour,
            onDismiss = { showGoalDialog = false },
            onSave = { goal, wake, sleep ->
                viewModel.updateWaterGoalAndWindow(goal, wake, sleep)
            }
        )
    }

    if (showClearTodayConfirm) {
        ConfirmDeleteDialog(
            title = "Limpar registros de hoje?",
            message = "Todos os ${waterLogs.size} registro(s) de água de hoje serão removidos.",
            confirmLabel = "Limpar hoje",
            onDismiss = { showClearTodayConfirm = false },
            onConfirm = { viewModel.clearTodayWater() }
        )
    }

    if (showClearAllConfirm) {
        ConfirmDeleteDialog(
            title = "Excluir todo o histórico de água?",
            message = "Todos os registros de água de hoje e dos dias anteriores serão excluídos permanentemente.",
            confirmLabel = "Excluir tudo",
            onDismiss = { showClearAllConfirm = false },
            onConfirm = { viewModel.clearAllWater() }
        )
    }
}
