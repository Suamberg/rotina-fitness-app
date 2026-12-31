package com.rotinafitness.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.domain.model.WaterLogItem
import com.rotinafitness.app.ui.MainViewModel
import com.rotinafitness.app.ui.components.CircularProgressRing
import com.rotinafitness.app.ui.components.ConfirmDeleteDialog
import com.rotinafitness.app.ui.components.EmptyStateCard
import com.rotinafitness.app.ui.components.SectionHeader
import com.rotinafitness.app.ui.components.StatusPill
import com.rotinafitness.app.ui.components.UiFormatters
import com.rotinafitness.app.ui.components.WaterGoalAndWindowDialog
import com.rotinafitness.app.ui.components.WaterLogFormDialog
import com.rotinafitness.app.ui.theme.LocalExtendedColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun HydrationScreen(viewModel: MainViewModel) {
    val totalWaterMl by viewModel.totalWaterMl.collectAsStateWithLifecycle()
    val waterLogs by viewModel.waterLogs.collectAsStateWithLifecycle()
    val weeklySummary by viewModel.weeklyWaterSummary.collectAsStateWithLifecycle()
    val streakDays by viewModel.waterStreakDays.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    val haptics = LocalHapticFeedback.current
    val extended = LocalExtendedColors.current

    var showAddCustomDialog by remember { mutableStateOf(false) }
    var logToEdit by remember { mutableStateOf<WaterLogItem?>(null) }
    var logToDelete by remember { mutableStateOf<WaterLogItem?>(null) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showClearMenu by remember { mutableStateOf(false) }
    var showClearTodayConfirm by remember { mutableStateOf(false) }
    var showClearAllConfirm by remember { mutableStateOf(false) }

    val progress = (totalWaterMl.toFloat() / prefs.dailyWaterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
    val percent = (progress * 100).toInt()
    val remainingMl = (prefs.dailyWaterGoalMl - totalWaterMl).coerceAtLeast(0)
    val todayKey = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault()) }
    val hasAnyWeeklyHistory = weeklySummary.any { it.totalMl > 0 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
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
                    Text("Consumo de Água", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "Meta diária: ${UiFormatters.formatMlPt(prefs.dailyWaterGoalMl)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    text = "${streakDays}d",
                    icon = Icons.Filled.LocalFireDepartment,
                    containerColor = extended.streakContainer,
                    contentColor = extended.onStreakContainer
                )
                IconButton(onClick = { showGoalDialog = true }) {
                    Icon(Icons.Filled.Tune, contentDescription = "Configurar meta e horários")
                }
            }
        }

        // ---------- CIRCULAR GAUGE HERO CARD ----------
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = extended.waterContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp, horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressRing(
                        progress = progress,
                        size = 168.dp,
                        strokeWidth = 14.dp,
                        trackColor = extended.onWaterContainer.copy(alpha = 0.14f),
                        indicatorColor = if (remainingMl == 0) extended.successAccent else extended.waterAccent
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = if (remainingMl == 0) extended.successAccent else extended.waterAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = UiFormatters.formatMlPt(totalWaterMl),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = extended.onWaterContainer
                            )
                            Text(
                                text = "$percent% da meta",
                                style = MaterialTheme.typography.labelMedium,
                                color = extended.onWaterContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Text(
                        text = if (remainingMl > 0) {
                            "Faltam ${UiFormatters.formatMlPt(remainingMl)} para bater a meta hoje"
                        } else {
                            "Meta diária atingida! Excelente hidratação."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = extended.onWaterContainer
                    )
                }
            }
        }

        // ---------- 2x2 QUICK ADD GRID ----------
        item {
            SectionHeader(title = "Adicionar rápido")
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickWaterTile(
                        title = "+200 ml",
                        subtitle = "Copo",
                        icon = Icons.Filled.LocalDrink,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.addWater(200, "Copo")
                        }
                    )
                    QuickWaterTile(
                        title = "+300 ml",
                        subtitle = "Caneca",
                        icon = Icons.Filled.LocalDrink,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.addWater(300, "Caneca")
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickWaterTile(
                        title = "+500 ml",
                        subtitle = "Garrafa",
                        icon = Icons.Filled.WaterDrop,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.addWater(500, "Garrafa")
                        }
                    )
                    QuickWaterTile(
                        title = "Outro",
                        subtitle = "Personalizado",
                        icon = Icons.Filled.Add,
                        modifier = Modifier.weight(1f),
                        onClick = { showAddCustomDialog = true }
                    )
                }
            }
        }

        // ---------- 7-DAY VERTICAL BAR CHART ----------
        if (weeklySummary.isNotEmpty()) {
            item {
                val metCount = weeklySummary.count { it.goalMet }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Últimos 7 Dias",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                text = "$metCount/7 metas",
                                containerColor = if (metCount >= 5) extended.successContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (metCount >= 5) extended.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            weeklySummary.forEach { day ->
                                val isToday = day.dateKey == todayKey
                                val fraction = (day.totalMl.toFloat() / day.goalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val animatedFraction by animateFloatAsState(
                                    targetValue = fraction,
                                    animationSpec = tween(420),
                                    label = "bar_${day.dateKey}"
                                )
                                val barColor = when {
                                    day.goalMet -> extended.successAccent
                                    isToday -> extended.waterAccent
                                    else -> extended.waterAccent.copy(alpha = 0.55f)
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = UiFormatters.formatLitersShortPt(day.totalMl),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = if (day.goalMet) extended.successAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.72f)
                                            .height(96.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        if (animatedFraction > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .fillMaxHeight(animatedFraction.coerceAtLeast(0.06f))
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(barColor)
                                            )
                                        }
                                    }
                                    Text(
                                        text = day.dayLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isToday || day.goalMet) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isToday) extended.waterAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---------- REMINDERS & GOAL PRESETS ----------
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lembretes automáticos", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "A cada 2h entre ${prefs.wakeHour}h e ${prefs.sleepHour}h até bater a meta.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                            val label = UiFormatters.formatLitersShortPt(goal)
                            FilterChip(
                                selected = prefs.dailyWaterGoalMl == goal,
                                onClick = { viewModel.updateWaterGoal(goal) },
                                label = { Text(label) }
                            )
                        }
                        FilterChip(
                            selected = prefs.dailyWaterGoalMl !in listOf(2000, 2500, 3000, 3500),
                            onClick = { showGoalDialog = true },
                            label = { Text("Personalizar") }
                        )
                    }
                }
            }
        }

        // ---------- TODAY'S TIMELINE ----------
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Registros de hoje",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    StatusPill(text = waterLogs.size.toString())
                }
                if (hasAnyWeeklyHistory || waterLogs.isNotEmpty()) {
                    Box {
                        IconButton(onClick = { showClearMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Opções do histórico")
                        }
                        DropdownMenu(
                            expanded = showClearMenu,
                            onDismissRequest = { showClearMenu = false }
                        ) {
                            if (waterLogs.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Limpar hoje") },
                                    leadingIcon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
                                    onClick = {
                                        showClearMenu = false
                                        showClearTodayConfirm = true
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Limpar todo o histórico") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showClearMenu = false
                                    showClearAllConfirm = true
                                }
                            )
                        }
                    }
                }
            }
        }

        if (waterLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.WaterDrop,
                    title = "Nenhum registro hoje",
                    subtitle = "Use os atalhos acima para registrar seu primeiro copo do dia."
                )
            }
        } else {
            items(waterLogs, key = { it.id }) { log ->
                var itemMenuExpanded by remember { mutableStateOf(false) }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(extended.waterContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = extended.waterAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${UiFormatters.formatMlPt(log.amountMl)} • ${log.beverageType}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = timeFormatter.format(Instant.ofEpochMilli(log.loggedAt)),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box {
                            IconButton(onClick = { itemMenuExpanded = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Opções do registro")
                            }
                            DropdownMenu(
                                expanded = itemMenuExpanded,
                                onDismissRequest = { itemMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Editar") },
                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                    onClick = {
                                        itemMenuExpanded = false
                                        logToEdit = log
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
                                        itemMenuExpanded = false
                                        logToDelete = log
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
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

@Composable
private fun QuickWaterTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extended = LocalExtendedColors.current
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(extended.waterContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = extended.waterAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
