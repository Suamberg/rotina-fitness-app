package com.rotinafitness.app.ui.screens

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
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.ui.MainViewModel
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

    val progress = (totalWaterMl.toFloat() / prefs.dailyWaterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
    val percent = (progress * 100).toInt()
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { viewModel.addWater(200, "Copo") }, modifier = Modifier.weight(1f)) {
                    Text("+200 ml")
                }
                FilledTonalButton(onClick = { viewModel.addWater(300, "Caneca") }, modifier = Modifier.weight(1f)) {
                    Text("+300 ml")
                }
                OutlinedButton(onClick = { viewModel.addWater(500, "Garrafa") }, modifier = Modifier.weight(1f)) {
                    Text("+500 ml")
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
                        Switch(
                            checked = prefs.waterRemindersEnabled,
                            onCheckedChange = viewModel::toggleWaterReminders
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2000, 2500, 3000, 3500).forEach { goal ->
                            if (prefs.dailyWaterGoalMl == goal) {
                                Button(onClick = { viewModel.updateWaterGoal(goal) }) { Text("${goal / 1000.0}L") }
                            } else {
                                OutlinedButton(onClick = { viewModel.updateWaterGoal(goal) }) { Text("${goal / 1000.0}L") }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Registros de hoje (${waterLogs.size})", style = MaterialTheme.typography.titleMedium)
        }

        items(waterLogs, key = { it.id }) { log ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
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
                    IconButton(onClick = { viewModel.deleteWater(log.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remover registro")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
