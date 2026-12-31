package com.rotinafitness.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.data.local.AppThemeMode
import com.rotinafitness.app.ui.AppTab
import com.rotinafitness.app.ui.MainViewModel
import com.rotinafitness.app.ui.components.GlobalRestTimerBar
import com.rotinafitness.app.ui.components.UpdateAppDialog
import com.rotinafitness.app.ui.screens.AuthDialog
import com.rotinafitness.app.ui.screens.HydrationScreen
import com.rotinafitness.app.ui.screens.MedicationScreen
import com.rotinafitness.app.ui.screens.RoutineScreen
import com.rotinafitness.app.ui.screens.TodayScreen
import com.rotinafitness.app.ui.screens.WorkoutScreen
import com.rotinafitness.app.ui.theme.RotinaFitnessTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val app = application as RotinaFitnessApp
        MainViewModel.Factory(
            repository = app.container.repository,
            onRestTimerFinished = { exerciseName ->
                app.container.restTimerNotifier.notifyRestFinished(exerciseName)
            },
            appUpdateManager = app.container.appUpdateManager
        )
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleIncomingIntent(intent)

        setContent {
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val themeMode = AppThemeMode.fromStorageKey(preferences.themeMode)
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            RotinaFitnessTheme(darkTheme = darkTheme) {
                val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
                val medications by viewModel.medications.collectAsStateWithLifecycle()
                val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
                val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                val pendingMedsCount = medications.count { !it.takenToday }

                LaunchedEffect(snackbarMessage) {
                    snackbarMessage?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearSnackbar()
                    }
                }

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        Column {
                            AnimatedVisibility(
                                visible = restTimer.isRunning && selectedTab != AppTab.WORKOUT,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                GlobalRestTimerBar(
                                    restTimer = restTimer,
                                    onAdjust = viewModel::adjustRestTimer,
                                    onSkip = viewModel::stopRestTimer,
                                    onOpenWorkout = { viewModel.selectTab(AppTab.WORKOUT) },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                tonalElevation = 2.dp
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = selectedTab == tab
                                    val icon = when (tab) {
                                        AppTab.TODAY -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                        AppTab.WORKOUT -> if (selected) Icons.Filled.FitnessCenter else Icons.Outlined.FitnessCenter
                                        AppTab.MEDICATIONS -> if (selected) Icons.Filled.Medication else Icons.Outlined.Medication
                                        AppTab.HYDRATION -> if (selected) Icons.Filled.WaterDrop else Icons.Outlined.WaterDrop
                                        AppTab.ROUTINE -> if (selected) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            when {
                                                tab == AppTab.MEDICATIONS && pendingMedsCount > 0 -> {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge { Text(pendingMedsCount.toString()) }
                                                        }
                                                    ) {
                                                        Icon(icon, contentDescription = tab.label)
                                                    }
                                                }
                                                tab == AppTab.TODAY && updateState.isUpdateAvailable -> {
                                                    BadgedBox(badge = { Badge() }) {
                                                        Icon(icon, contentDescription = tab.label)
                                                    }
                                                }
                                                else -> Icon(icon, contentDescription = tab.label)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        Crossfade(
                            targetState = selectedTab,
                            animationSpec = tween(durationMillis = 180),
                            label = "tab_crossfade"
                        ) { tab ->
                            when (tab) {
                                AppTab.TODAY -> TodayScreen(viewModel)
                                AppTab.WORKOUT -> WorkoutScreen(viewModel)
                                AppTab.MEDICATIONS -> MedicationScreen(viewModel)
                                AppTab.HYDRATION -> HydrationScreen(viewModel)
                                AppTab.ROUTINE -> RoutineScreen(viewModel)
                            }
                        }
                    }
                    AuthDialog(viewModel)
                    UpdateAppDialog(viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                if (!sharedText.isNullOrBlank()) {
                    viewModel.handleIncomingSharedText(sharedText)
                } else {
                    val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    if (streamUri != null) {
                        val fileContent = runCatching {
                            contentResolver.openInputStream(streamUri)?.use { stream ->
                                val maxBytes = 256 * 1024
                                val buffer = ByteArray(maxBytes)
                                var totalRead = 0
                                while (totalRead < maxBytes) {
                                    val count = stream.read(buffer, totalRead, maxBytes - totalRead)
                                    if (count <= 0) break
                                    totalRead += count
                                }
                                String(buffer, 0, totalRead, Charsets.UTF_8)
                            }
                        }.getOrNull()
                        if (!fileContent.isNullOrBlank()) {
                            viewModel.handleIncomingSharedText(fileContent)
                        }
                    }
                }
            }
            Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return
                if (uri.scheme == "rotinafitness" && uri.host == "import") {
                    val code = uri.lastPathSegment
                    if (!code.isNullOrBlank()) {
                        viewModel.handleIncomingDeepLinkCode(code)
                    }
                } else if (uri.scheme == "rotinafitness" && uri.host == "auth") {
                    viewModel.handleAuthCallbackDeepLink(uri.fragment, uri.query)
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
