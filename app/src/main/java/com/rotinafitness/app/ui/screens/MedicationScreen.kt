package com.rotinafitness.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.domain.model.MedicationTodayItem
import com.rotinafitness.app.ui.MainViewModel
import com.rotinafitness.app.ui.components.ConfirmDeleteDialog
import com.rotinafitness.app.ui.components.MedicationFormDialog

@Composable
fun MedicationScreen(viewModel: MainViewModel) {
    val medications by viewModel.medications.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showAddDialog by remember { mutableStateOf(false) }
    var medToEdit by remember { mutableStateOf<MedicationTodayItem?>(null) }
    var medToDelete by remember { mutableStateOf<MedicationTodayItem?>(null) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var canScheduleExact by remember { mutableStateOf(viewModel.canScheduleExactAlarms()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canScheduleExact = viewModel.canScheduleExactAlarms()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Adicionar remédio")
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
                Text("Remédios de Uso Diário", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Alarmes exatos via AlarmManager com re-agendamento automático ao reiniciar ou atualizar o app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(onClick = { viewModel.triggerTestMedicationAlarm() }) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Testar Alarme (5s)")
                    }
                    if (medications.isNotEmpty()) {
                        TextButton(onClick = { showDeleteAllConfirm = true }) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Excluir todos")
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExact) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Permissão de alarme exato desativada",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Text(
                                "No Android 12+, permita alarmes exatos para os remédios tocarem no minuto certo mesmo com a tela apagada.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Button(
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    context.startActivity(intent)
                                }
                            ) {
                                Text("Permitir Alarmes Exatos")
                            }
                        }
                    }
                }
            }

            if (medications.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Nenhum remédio cadastrado. Toque no botão + para adicionar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            items(medications, key = { it.id }) { med ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(med.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(med.dosage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(med.scheduleTime, style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        if (med.instructions.isNotBlank()) {
                            Text(med.instructions, style = MaterialTheme.typography.bodyMedium)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (med.isLowStock) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                }
                                Text(
                                    text = "Estoque: ${med.stockCount} un." + if (med.isLowStock) " (baixo!)" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (med.isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { medToEdit = med }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Editar remédio")
                                }
                                IconButton(onClick = { viewModel.archiveMedication(med) }) {
                                    Icon(Icons.Filled.Archive, contentDescription = "Arquivar remédio")
                                }
                                IconButton(onClick = { medToDelete = med }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Excluir remédio",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (med.takenToday) {
                                OutlinedButton(
                                    onClick = { viewModel.toggleMedication(med) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Desfazer Tomada")
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.toggleMedication(med) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Confirmar Dose")
                                }
                            }
                            FilledTonalButton(onClick = { viewModel.refillMedication(med.id, 30) }) {
                                Text("+30 est.")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp)) }
        }
    }

    if (showAddDialog) {
        MedicationFormDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, dosage, instructions, time, stock, threshold ->
                viewModel.addMedication(name, dosage, instructions, time, stock, threshold)
            }
        )
    }

    medToEdit?.let { med ->
        MedicationFormDialog(
            existing = med,
            onDismiss = { medToEdit = null },
            onSave = { name, dosage, instructions, time, stock, threshold ->
                viewModel.updateMedication(med.id, name, dosage, instructions, time, stock, threshold)
            }
        )
    }

    medToDelete?.let { med ->
        ConfirmDeleteDialog(
            title = "Excluir remédio?",
            message = "O remédio '${med.name}', seu alarme e todo o histórico de doses serão excluídos permanentemente.",
            onDismiss = { medToDelete = null },
            onConfirm = { viewModel.deleteMedication(med) }
        )
    }

    if (showDeleteAllConfirm) {
        ConfirmDeleteDialog(
            title = "Excluir todos os remédios?",
            message = "Todos os remédios cadastrados, alarmes agendados e históricos de doses serão excluídos permanentemente.",
            confirmLabel = "Excluir todos",
            onDismiss = { showDeleteAllConfirm = false },
            onConfirm = { viewModel.deleteAllMedications() }
        )
    }
}
