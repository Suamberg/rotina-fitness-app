package com.rotinafitness.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.ui.MainViewModel
import java.util.Locale

@Composable
fun UpdateAppDialog(viewModel: MainViewModel) {
    val state by viewModel.updateState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, state.awaitingInstallPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && state.awaitingInstallPermission) {
                viewModel.onInstallPermissionResultOrResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!state.isDialogVisible) return

    val release = state.latestRelease

    AlertDialog(
        onDismissRequest = { if (!state.isDownloading) viewModel.dismissUpdateDialog() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Atualização do App")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Versão instalada: v${state.installedVersion} (build ${state.installedVersionCode})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (state.isChecking) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Verificando novidades no GitHub...", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                state.errorMessage?.let { err ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }
                }

                if (release != null) {
                    val sizeMb = formatMb(release.apkSizeBytes)
                    if (state.isUpdateAvailable) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Nova versão ${release.tagName} disponível!",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Tamanho aproximado: $sizeMb",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    } else if (!state.isChecking) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Você já está na versão mais recente (${release.tagName}).",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    if (release.notes.isNotBlank()) {
                        Text(
                            text = release.notes.take(800),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (state.isDownloading) {
                    val progress = if (state.totalBytes > 0L) {
                        (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val pct = (progress * 100).toInt()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Baixando: $pct% (${formatMb(state.downloadedBytes)} / ${formatMb(state.totalBytes)})",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                if (state.awaitingInstallPermission) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Permissão necessária",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = "Ative 'Permitir desta fonte' nas configurações do Android. Ao voltar para o app, a instalação abrirá automaticamente.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Button(
                                onClick = {
                                    viewModel.buildManageUnknownSourcesIntent()?.let { intent ->
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Permitir instalação desta fonte")
                            }
                        }
                    }
                }

                if (state.readyToInstallFile != null && !state.isDownloading && !state.awaitingInstallPermission) {
                    OutlinedButton(
                        onClick = { viewModel.triggerInstallReadyApk() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Abrir instalador do APK baixado")
                    }
                }

                if (!state.isUpdateAvailable && release != null && !state.isDownloading && !state.isChecking) {
                    TextButton(
                        onClick = { viewModel.downloadAndInstallUpdate() },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Reinstalar APK atual (${release.tagName})")
                    }
                }
            }
        },
        confirmButton = {
            if (!state.isDownloading && !state.awaitingInstallPermission) {
                if (state.isUpdateAvailable && release != null) {
                    Button(onClick = { viewModel.downloadAndInstallUpdate() }) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Baixar e Atualizar agora")
                    }
                } else {
                    Button(
                        onClick = { viewModel.checkForAppUpdate(silent = false) },
                        enabled = !state.isChecking
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verificar novamente")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { viewModel.dismissUpdateDialog() },
                enabled = !state.isDownloading
            ) {
                Text("Fechar")
            }
        }
    )
}

private fun formatMb(bytes: Long): String {
    if (bytes <= 0L) return "—"
    return String.format(Locale("pt", "BR"), "%.1f MB", bytes / (1024.0 * 1024.0))
}
