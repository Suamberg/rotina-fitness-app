package com.rotinafitness.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.core.content.IntentCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.ui.AppTab
import com.rotinafitness.app.ui.MainViewModel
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
        requestNotificationPermissionIfNeeded()
        handleIncomingIntent(intent)

        setContent {
            RotinaFitnessTheme {
                val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
                val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(snackbarMessage) {
                    snackbarMessage?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearSnackbar()
                    }
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar {
                            AppTab.entries.forEach { tab ->
                                val icon = when (tab) {
                                    AppTab.TODAY -> Icons.Filled.Home
                                    AppTab.WORKOUT -> Icons.Filled.FitnessCenter
                                    AppTab.MEDICATIONS -> Icons.Filled.Medication
                                    AppTab.HYDRATION -> Icons.Filled.WaterDrop
                                    AppTab.ROUTINE -> Icons.Filled.CheckCircle
                                }
                                NavigationBarItem(
                                    selected = selectedTab == tab,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            AppTab.TODAY -> TodayScreen(viewModel)
                            AppTab.WORKOUT -> WorkoutScreen(viewModel)
                            AppTab.MEDICATIONS -> MedicationScreen(viewModel)
                            AppTab.HYDRATION -> HydrationScreen(viewModel)
                            AppTab.ROUTINE -> RoutineScreen(viewModel)
                        }
                    }
                    com.rotinafitness.app.ui.screens.AuthDialog(viewModel)
                    com.rotinafitness.app.ui.components.UpdateAppDialog(viewModel)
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
