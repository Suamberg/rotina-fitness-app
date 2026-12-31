package com.rotinafitness.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.data.local.AppThemeMode
import com.rotinafitness.app.domain.model.MedicationTodayItem
import com.rotinafitness.app.domain.model.RoutineTodayItem
import com.rotinafitness.app.ui.AppTab
import com.rotinafitness.app.ui.MainViewModel
import com.rotinafitness.app.ui.components.CircularProgressRing
import com.rotinafitness.app.ui.components.ConfirmDeleteDialog
import com.rotinafitness.app.ui.components.EmptyStateCard
import com.rotinafitness.app.ui.components.MedicationFormDialog
import com.rotinafitness.app.ui.components.RoutineFormDialog
import com.rotinafitness.app.ui.components.SectionHeader
import com.rotinafitness.app.ui.components.StatusPill
import com.rotinafitness.app.ui.components.UiFormatters
import com.rotinafitness.app.ui.theme.LocalExtendedColors
import java.time.LocalDate
import java.time.LocalTime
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
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    val haptics = LocalHapticFeedback.current
    val extended = LocalExtendedColors.current
    val themeMode = AppThemeMode.fromStorageKey(prefs.themeMode)

    var showTopMenu by remember { mutableStateOf(false) }
    var showConfirmResetAll by remember { mutableStateOf(false) }
    var medToEdit by remember { mutableStateOf<MedicationTodayItem?>(null) }
    var medToDelete by remember { mutableStateOf<MedicationTodayItem?>(null) }
    var routineToEdit by remember { mutableStateOf<RoutineTodayItem?>(null) }
    var routineToDelete by remember { mutableStateOf<RoutineTodayItem?>(null) }

    val dateFormatted = remember {
        LocalDate.now().format(
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR"))
        ).replaceFirstChar { it.uppercase() }
    }
    val greeting = remember { UiFormatters.greetingForHour(LocalTime.now().hour) }

    val todayDayOfWeek = remember { LocalDate.now().dayOfWeek.value }
    val dayOfWorkout = activePlan?.days?.firstOrNull { it.weekdays.contains(todayDayOfWeek) }
        ?: activePlan?.days?.firstOrNull()

    val completedSets = dayOfWorkout?.exercises?.sumOf { it.completedSetsToday.coerceAtMost(it.sets) } ?: 0
    val targetSets = dayOfWorkout?.exercises?.sumOf { it.sets } ?: 0
    val workoutProgress = if (targetSets > 0) (completedSets.toFloat() / targetSets).coerceIn(0f, 1f) else 0f
    val animatedWorkoutProgress by animateFloatAsState(
        targetValue = workoutProgress,
        animationSpec = tween(400),
        label = "today_workout_progress"
    )

    val waterProgress = (totalWaterMl.toFloat() / prefs.dailyWaterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedWaterProgress by animateFloatAsState(
        targetValue = waterProgress,
        animationSpec = tween(400),
        label = "today_water_progress"
    )
    val remainingWaterMl = (prefs.dailyWaterGoalMl - totalWaterMl).coerceAtLeast(0)

    val takenMeds = medications.count { it.takenToday }
    val doneRoutines = routines.count { it.completedToday }
    val overallPct = UiFormatters.calculateDailyCompletionPercent(
        waterMl = totalWaterMl,
        waterGoalMl = prefs.dailyWaterGoalMl,
        completedSets = completedSets,
        targetSets = targetSets,
        takenMeds = takenMeds,
        totalMeds = medications.size,
        doneRoutines = doneRoutines,
        totalRoutines = routines.size
    )

    val sortedMeds = remember(medications) { medications.sortedBy { it.takenToday } }
    val sortedRoutines = remember(routines) { routines.sortedBy { it.completedToday } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ---------- HEADER ----------
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = dateFormatted,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.cycleThemeMode() }) {
                            val themeIcon = when (themeMode) {
                                AppThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Filled.LightMode
                                AppThemeMode.DARK -> Icons.Filled.DarkMode
                            }
                            Icon(
                                imageVector = themeIcon,
                                contentDescription = "Alternar tema (${themeMode.labelPt})",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                        Box {
                            IconButton(onClick = { showTopMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções")
                            }
                            DropdownMenu(
                                expanded = showTopMenu,
                                onDismissRequest = { showTopMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Tema: ${themeMode.labelPt} (alternar)") },
                                    leadingIcon = { Icon(Icons.Filled.BrightnessAuto, contentDescription = null) },
                                    onClick = {
                                        showTopMenu = false
                                        viewModel.cycleThemeMode()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Atualizar aplicativo (v${updateState.installedVersion})") },
                                    leadingIcon = { Icon(Icons.Filled.SystemUpdate, contentDescription = null) },
                                    onClick = {
                                        showTopMenu = false
                                        viewModel.openUpdateDialog()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Excluir todos os dados") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.DeleteSweep,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showTopMenu = false
                                        showConfirmResetAll = true
                                    }
                                )
                            }
                        }
                    }
                }

                // Sync Status Pill
                val isSynced = syncStatus.supabaseConfigured && syncStatus.isAuthenticated && syncStatus.pendingCount == 0
                val hasPending = syncStatus.isAuthenticated && syncStatus.pendingCount > 0
                val pillIcon = when {
                    isSynced -> Icons.Filled.CloudDone
                    hasPending -> Icons.Filled.CloudUpload
                    else -> Icons.Filled.CloudOff
                }
                val pillText = when {
                    isSynced -> "Sincronizado"
                    hasPending -> "${syncStatus.pendingCount} pendente(s) • Tocar para enviar"
                    syncStatus.supabaseConfigured -> "Offline • Entrar para sincronizar"
                    else -> "Modo offline-first ativo"
                }
                val pillContainer = when {
                    isSynced -> extended.successContainer
                    hasPending -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val pillContent = when {
                    isSynced -> extended.onSuccessContainer
                    hasPending -> MaterialTheme.colorScheme.onTertiaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                StatusPill(
                    text = pillText,
                    icon = pillIcon,
                    containerColor = pillContainer,
                    contentColor = pillContent,
                    onClick = {
                        if (syncStatus.supabaseConfigured && syncStatus.isAuthenticated) {
                            viewModel.triggerSync()
                        } else {
                            viewModel.openAuthDialog()
                        }
                    }
                )
            }
        }

        // ---------- OTA UPDATE BANNER ----------
        if (updateState.isUpdateAvailable && updateState.latestRelease != null) {
            item {
                val rel = updateState.latestRelease!!
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Atualização ${rel.tagName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "Toque para baixar e instalar sem perder dados.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Button(
                            onClick = { viewModel.openUpdateDialog() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                        ) {
                            Text("Atualizar")
                        }
                    }
                }
            }
        }

        // ---------- DAILY OVERVIEW HERO CARD ----------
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
                        progress = overallPct / 100f,
                        size = 92.dp,
                        strokeWidth = 9.dp,
                        indicatorColor = if (overallPct >= 100) extended.successAccent else MaterialTheme.colorScheme.primary
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$overallPct%",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "hoje",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Resumo do Dia",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OverviewPillarRow(
                            icon = Icons.Filled.FitnessCenter,
                            label = "Treino",
                            value = if (targetSets > 0) "$completedSets/$targetSets séries" else "Sem ficha",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        OverviewPillarRow(
                            icon = Icons.Filled.WaterDrop,
                            label = "Água",
                            value = "${(waterProgress * 100).toInt()}% • ${UiFormatters.formatMlPt(totalWaterMl)}",
                            tint = extended.waterAccent
                        )
                        val healthTotal = medications.size + routines.size
                        val healthDone = takenMeds + doneRoutines
                        OverviewPillarRow(
                            icon = Icons.Filled.CheckCircle,
                            label = "Saúde & Hábitos",
                            value = if (healthTotal > 0) "$healthDone/$healthTotal feitos" else "Livre",
                            tint = extended.streakAccent
                        )
                    }
                }
            }
        }

        // ---------- QUICK HYDRATION CARD ----------
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = extended.waterContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(extended.waterAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = extended.waterAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hidratação",
                                style = MaterialTheme.typography.titleMedium,
                                color = extended.onWaterContainer
                            )
                            Text(
                                text = if (remainingWaterMl > 0) {
                                    "Faltam ${UiFormatters.formatMlPt(remainingWaterMl)} para a meta"
                                } else {
                                    "Meta diária concluída!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.onWaterContainer.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = "${(waterProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = extended.waterAccent
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedWaterProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                        color = extended.waterAccent,
                        trackColor = extended.onWaterContainer.copy(alpha = 0.14f),
                        strokeCap = StrokeCap.Round
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.addWater(250)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extended.waterAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+250 ml")
                        }
                        FilledTonalButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.addWater(500)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+500 ml")
                        }
                        OutlinedButton(onClick = { viewModel.selectTab(AppTab.HYDRATION) }) {
                            Text("Abrir")
                        }
                    }
                }
            }
        }

        // ---------- TODAY'S WORKOUT CARD ----------
        item {
            if (activePlan != null && dayOfWorkout != null) {
                val nextExercise = dayOfWorkout.exercises.firstOrNull { it.completedSetsToday < it.sets }
                val workoutDone = targetSets > 0 && completedSets >= targetSets

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.FitnessCenter,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Treino ${dayOfWorkout.label} — ${dayOfWorkout.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${activePlan?.title} • ${dayOfWorkout.exercises.size} exercícios",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            StatusPill(
                                text = "$completedSets/$targetSets",
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        LinearProgressIndicator(
                            progress = { animatedWorkoutProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                            strokeCap = StrokeCap.Round
                        )

                        Text(
                            text = when {
                                workoutDone -> "Treino de hoje concluído! Bom descanso."
                                nextExercise != null -> "Próximo: ${nextExercise.guide?.namePt ?: nextExercise.rawName}"
                                else -> "Adicione exercícios para começar."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val index = activePlan?.days?.indexOf(dayOfWorkout)?.coerceAtLeast(0) ?: 0
                                    viewModel.selectWorkoutDay(index)
                                    viewModel.selectTab(AppTab.WORKOUT)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ir para o Treino")
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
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
            } else {
                EmptyStateCard(
                    icon = Icons.Filled.FitnessCenter,
                    title = "Nenhuma ficha de treino ativa",
                    subtitle = "Crie sua ficha manualmente ou importe o treino do seu personal pelo WhatsApp.",
                    actionLabel = "Configurar Treino",
                    onAction = { viewModel.selectTab(AppTab.WORKOUT) }
                )
            }
        }

        // ---------- MEDICATIONS SECTION ----------
        item {
            SectionHeader(
                title = "Remédios de Hoje",
                badgeText = "$takenMeds/${medications.size}",
                actionLabel = "Gerenciar",
                onActionClick = { viewModel.selectTab(AppTab.MEDICATIONS) }
            )
        }

        if (sortedMeds.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Medication,
                    title = "Sem remédios para hoje",
                    subtitle = "Cadastre remédios diários com alarme exato e controle de estoque.",
                    actionLabel = "Adicionar",
                    onAction = { viewModel.selectTab(AppTab.MEDICATIONS) }
                )
            }
        } else {
            items(sortedMeds, key = { it.id }) { med ->
                var menuExpanded by remember { mutableStateOf(false) }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (med.takenToday) 0.78f else 1f),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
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
                                imageVector = when {
                                    med.takenToday -> Icons.Filled.Check
                                    med.isLowStock -> Icons.Filled.Warning
                                    else -> Icons.Filled.Medication
                                },
                                contentDescription = null,
                                tint = when {
                                    med.takenToday -> extended.successAccent
                                    med.isLowStock -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = med.name,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (med.takenToday) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    text = med.scheduleTime,
                                    icon = Icons.Filled.Schedule,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (med.isLowStock) {
                                    StatusPill(
                                        text = "${med.stockCount} un.",
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                } else {
                                    Text(
                                        text = med.dosage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (med.takenToday) {
                            FilledTonalButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleMedication(med)
                                }
                            ) {
                                Text("Tomado")
                            }
                        } else {
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleMedication(med)
                                }
                            ) {
                                Text("Tomar")
                            }
                        }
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
                }
            }
        }

        // ---------- ROUTINES SECTION ----------
        item {
            SectionHeader(
                title = "Rotina & Hábitos",
                badgeText = "$doneRoutines/${routines.size}",
                actionLabel = "Ver todos",
                onActionClick = { viewModel.selectTab(AppTab.ROUTINE) }
            )
        }

        if (sortedRoutines.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.CheckCircle,
                    title = "Sem hábitos configurados",
                    subtitle = "Adicione hábitos diários para acompanhar sua consistência.",
                    actionLabel = "Criar hábito",
                    onAction = { viewModel.selectTab(AppTab.ROUTINE) }
                )
            }
        } else {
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
                            .padding(start = 6.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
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
                            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                            if (routine.streakDays > 0 || !routine.reminderTime.isNullOrBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (routine.streakDays > 0) {
                                        StatusPill(
                                            text = "${routine.streakDays}d seguidos",
                                            icon = Icons.Filled.LocalFireDepartment,
                                            containerColor = extended.streakContainer,
                                            contentColor = extended.onStreakContainer
                                        )
                                    }
                                    routine.reminderTime?.let {
                                        StatusPill(
                                            text = it,
                                            icon = Icons.Filled.Schedule,
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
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
            message = "O remédio '${med.name}', seu alarme e seu histórico de doses serão excluídos permanentemente.",
            onDismiss = { medToDelete = null },
            onConfirm = { viewModel.deleteMedication(med) }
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
            message = "O hábito '${routine.title}' e seu histórico de conclusão serão excluídos permanentemente.",
            onDismiss = { routineToDelete = null },
            onConfirm = { viewModel.deleteRoutine(routine) }
        )
    }

    if (showConfirmResetAll) {
        ConfirmDeleteDialog(
            title = "Excluir todos os dados?",
            message = "Isso apagará permanentemente todas as fichas de treino, séries, remédios, hábitos e registros de água (o catálogo de exercícios será mantido). Deseja continuar?",
            confirmLabel = "Excluir tudo",
            onDismiss = { showConfirmResetAll = false },
            onConfirm = { viewModel.deleteAllAppData() }
        )
    }
}

@Composable
private fun OverviewPillarRow(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}
