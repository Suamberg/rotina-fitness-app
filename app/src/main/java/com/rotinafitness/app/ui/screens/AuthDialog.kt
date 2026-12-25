package com.rotinafitness.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rotinafitness.app.ui.AuthMode
import com.rotinafitness.app.ui.MainViewModel

@Composable
fun AuthDialog(viewModel: MainViewModel) {
    val authState by viewModel.authDialogState.collectAsStateWithLifecycle()
    val session by viewModel.authSession.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    if (!authState.isVisible) return

    AlertDialog(
        onDismissRequest = { if (!authState.isLoading) viewModel.dismissAuthDialog() },
        title = {
            Text(
                text = if (session != null) "Conta & Sincronização" else "Entrar no RotinaFitness"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!syncStatus.supabaseConfigured) {
                    Text(
                        text = "O Supabase não está configurado nesta compilação. O aplicativo continua operando 100% offline-first no dispositivo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (session != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = session!!.email.ifBlank { "Usuário autenticado" },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "ID: ${session!!.userId.take(8)}…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = syncStatus.lastMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (syncStatus.pendingCount > 0) {
                        Text(
                            text = "${syncStatus.pendingCount} alteração(ões) pendente(s) de envio.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { viewModel.triggerSync() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sincronizar agora")
                    }

                    OutlinedButton(
                        onClick = { viewModel.signOut() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sair da conta")
                    }
                } else {
                    Text(
                        text = "Sincronize treinos, água, remédios e rotina na nuvem com RLS por usuário.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AuthMode.entries.forEach { mode ->
                            FilterChip(
                                selected = authState.mode == mode,
                                onClick = { viewModel.setAuthMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = authState.email,
                        onValueChange = { viewModel.updateAuthEmail(it) },
                        label = { Text("E-mail") },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        enabled = !authState.isLoading,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (authState.mode != AuthMode.MAGIC_LINK) {
                        OutlinedTextField(
                            value = authState.password,
                            onValueChange = { viewModel.updateAuthPassword(it) },
                            label = { Text("Senha (mín. 6 caracteres)") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            enabled = !authState.isLoading,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Enviaremos um link mágico para abrir diretamente no app (rotinafitness://auth/callback).",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    authState.errorMessage?.let { error ->
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    authState.infoMessage?.let { info ->
                        Text(
                            text = info,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (syncStatus.supabaseConfigured && session == null) {
                Button(
                    onClick = { viewModel.submitAuth() },
                    enabled = !authState.isLoading &&
                        authState.email.isNotBlank() &&
                        (authState.mode == AuthMode.MAGIC_LINK || authState.password.length >= 6)
                ) {
                    if (authState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        val actionLabel = when (authState.mode) {
                            AuthMode.LOGIN -> "Entrar"
                            AuthMode.SIGNUP -> "Criar conta"
                            AuthMode.MAGIC_LINK -> "Enviar link"
                        }
                        Text(actionLabel)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { viewModel.dismissAuthDialog() },
                enabled = !authState.isLoading
            ) {
                Text("Fechar")
            }
        }
    )
}
