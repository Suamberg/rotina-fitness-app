package com.rotinafitness.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.domain.model.MedicationTodayItem
import com.rotinafitness.app.ui.MainViewModel
import com.rotinafitness.app.ui.components.CircularProgressRing
import com.rotinafitness.app.ui.components.ConfirmDeleteDialog
import com.rotinafitness.app.ui.components.EmptyStateCard
import com.rotinafitness.app.ui.components.MedicationFormDialog
import com.rotinafitness.app.ui.components.StatusPill
import com.rotinafitness.app.ui.theme.LocalExtendedColors

@Composable
fun MedicationScreen(viewModel: MainViewModel) {
    val medications by viewModel.medications.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val extended = LocalExtendedColors.current

    var showAddDialog by remember { mutableStateOf(false) }
    var medToEdit by remember { mutableStateOf<MedicationTodayItem?>(null) }
    var medToDelete by remember { mutableStateOf<MedicationTodayItem?>(null) }
    var showTopMenu by remember { mutableStateOf(false) }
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

    val takenCount = medications.count { it.takenToday }
    val lowStockCount = medications.count { it.isLowStock }
    val progress = if (medications.isNotEmpty()) takenCount.toFloat() / medications.size else 0f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Novo Remédio") }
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
                        Text("Remédios Diários", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Alertas no horário exato e controle automático de estoque.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (medications.isNotEmpty()) {
                        Box {
                            IconButton(onClick = { showTopMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções")
                            }
                            DropdownMenu(
                                expanded = showTopMenu,
                                onDismissRequest = { showTopMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Excluir todos os remédios") },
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

            // ---------- ADHERENCE SUMMARY CARD ----------
            if (medications.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressRing(
                                progress = progress,
                                size = 76.dp,
                                strokeWidth = 8.dp,
                                indicatorColor = if (takenCount == medications.size) extended.successAccent else MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "$takenCount/${medications.size}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (takenCount == medications.size) {
                                        "Todas as doses confirmadas!"
                                    } else {
                                        "${medications.size - takenCount} dose(s) pendente(s) hoje"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (lowStockCount > 0) {
                                    StatusPill(
                                        text = "$lowStockCount com estoque baixo",
                                        icon = Icons.Filled.Warning,
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                FilledTonalButton(onClick = { viewModel.triggerTestMedicationAlarm() }) {
                                    Icon(
                                        Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Testar Alarme (5s)")
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    FilledTonalButton(onClick = { viewModel.triggerTestMedicationAlarm() }) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Testar Alarme (5s)")
                    }
                }
            }

            // ---------- EXACT ALARM WARNING ----------
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExact) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(8.dp))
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
                    EmptyStateCard(
                        icon = Icons.Filled.Medication,
                        title = "Nenhum remédio cadastrado",
                        subtitle = "Adicione seus remédios de uso diário para receber alarmes e controlar o estoque.",
                        actionLabel = "Cadastrar remédio",
                        onAction = { showAddDialog = true }
                    )
                }
            }

            items(medications, key = { it.id }) { med ->
                var menuExpanded by remember { mutableStateOf(false) }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (med.takenToday) 0.8f else 1f),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 14.dp, end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            med.takenToday -> extended.successContainer
                                            med.isLowStock -> MaterialTheme.colorScheme.errorContainer
                                            else -> MaterialTheme.colorScheme.primaryContainer
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (med.takenToday) Icons.Filled.Check else Icons.Filled.Medication,
                                    contentDescription = null,
                                    tint = when {
                                        med.takenToday -> extended.successAccent
                                        med.isLowStock -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = med.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (med.takenToday) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = med.dosage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            StatusPill(
                                text = med.scheduleTime,
                                icon = Icons.Filled.Alarm,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = "Opções do remédio")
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
                                            medToEdit = med
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Arquivar") },
                                        leadingIcon = { Icon(Icons.Filled.Archive, contentDescription = null) },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.archiveMedication(med)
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
                                            medToDelete = med
                                        }
                                    )
                                }
                            }
                        }

                        if (med.instructions.isNotBlank()) {
                            Text(
                                text = med.instructions,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPill(
                                text = "Estoque: ${med.stockCount} un." + if (med.isLowStock) " • baixo" else "",
                                icon = if (med.isLowStock) Icons.Filled.Warning else null,
                                containerColor = if (med.isLowStock) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = if (med.isLowStock) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            StatusPill(
                                text = "+30 un.",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.refillMedication(med.id, 30)
                                }
                            )
                        }

                        Box(modifier = Modifier.padding(end = 8.dp)) {
                            if (med.takenToday) {
                                FilledTonalButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleMedication(med)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Dose confirmada (Desfazer)")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.toggleMedication(med)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Confirmar Dose")
                                }
                            }
                        }
                    }
                }
            }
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
