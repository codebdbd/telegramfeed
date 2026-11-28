package com.telegramfeed.feature.settings

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.telegramfeed.core.designsystem.AvatarView
import com.telegramfeed.core.model.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showPasswordDialog by remember { mutableStateOf(false) }
    var backupPassword by remember { mutableStateOf("") }
    var isExportAction by remember { mutableStateOf(true) }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            // ACCOUNTS SECTION
            item {
                SectionHeader(title = "Accounts")
            }
            items(uiState.allAccounts, key = { it.localAccountId }) { acc ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.switchAccount(acc.localAccountId) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AvatarView(
                        title = acc.alias ?: "User",
                        size = 40.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = acc.alias ?: "User #${acc.telegramUserId}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = if (acc.active) "Active account" else "Tap to switch",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (acc.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (acc.active) {
                        Icon(Icons.Default.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { viewModel.removeAccount(acc.localAccountId) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove account", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = onNavigateToAuth,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Another Account")
                }
                Divider(modifier = Modifier.padding(vertical = 12.dp))
            }

            // LANGUAGE & APPEARANCE
            item {
                SectionHeader(title = "Language & Display")
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Language", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(
                        text = when (uiState.settings.language) {
                            AppLanguage.SYSTEM -> "System"
                            AppLanguage.UK -> "Українська"
                            AppLanguage.RU -> "Русский"
                            AppLanguage.EN -> "English"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            val next = when (uiState.settings.language) {
                                AppLanguage.SYSTEM -> AppLanguage.UK
                                AppLanguage.UK -> AppLanguage.RU
                                AppLanguage.RU -> AppLanguage.EN
                                AppLanguage.EN -> AppLanguage.SYSTEM
                            }
                            viewModel.setLanguage(next)
                        }
                    )
                }
                Divider(modifier = Modifier.padding(vertical = 12.dp))
            }

            // STORAGE & MEDIA CACHE
            item {
                SectionHeader(title = "Storage & Cache")
                val cacheMb = uiState.mediaCacheSizeBytes / (1024 * 1024)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Media Cache Size", style = MaterialTheme.typography.bodyLarge)
                        Text("$cacheMb MB used (Limit: 1 GB)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { viewModel.clearMediaCache() }) {
                        Text("Clear")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("History retention for read posts", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(
                        text = "${uiState.settings.retentionDays ?: "Unlimited"} days",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            val nextDays = when (uiState.settings.retentionDays) {
                                30 -> 90
                                90 -> 180
                                180 -> null
                                else -> 30
                            }
                            viewModel.setRetentionDays(nextDays)
                        }
                    )
                }
                Divider(modifier = Modifier.padding(vertical = 12.dp))
            }

            // SECURITY
            item {
                SectionHeader(title = "Security")
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Biometric App Lock", style = MaterialTheme.typography.bodyLarge)
                        Text("Require biometric/PIN to open app", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = uiState.settings.biometricLockEnabled,
                        onCheckedChange = { viewModel.setBiometricLock(it) },
                    )
                }
                Divider(modifier = Modifier.padding(vertical = 12.dp))
            }

            // BACKUP & EXPORT
            item {
                SectionHeader(title = "Backup & Restore")
                Text(
                    text = "Encrypted backup contains categories, enabled sources, filters, and bookmarks. Telegram sessions are never exported.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            isExportAction = true
                            showPasswordDialog = true
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Export Backup")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            isExportAction = false
                            showPasswordDialog = true
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Import Backup")
                    }
                }
                Divider(modifier = Modifier.padding(vertical = 12.dp))
            }

            // DIAGNOSTICS & ABOUT
            item {
                SectionHeader(title = "Diagnostics & System")
                OutlinedButton(
                    onClick = onNavigateToDiagnostics,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.BugReport, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("System Status & Logs")
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Telegram Feed Reader v0.1.0\nUnofficial Telegram client compliant with Telegram API Terms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 24.dp),
                )
            }
        }

        if (showPasswordDialog) {
            AlertDialog(
                onDismissRequest = { showPasswordDialog = false },
                title = { Text(if (isExportAction) "Set Backup Password" else "Enter Backup Password") },
                text = {
                    Column {
                        Text(
                            text = "AES-256-GCM encryption with PBKDF2 (310,000 iterations). Remember this password to restore your backup.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        OutlinedTextField(
                            value = backupPassword,
                            onValueChange = { backupPassword = it },
                            label = { Text("Password") },
                            singleLine = true,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (backupPassword.isNotBlank()) {
                                showPasswordDialog = false
                                // trigger SAF or export
                            }
                        }
                    ) {
                        Text(if (isExportAction) "Export" else "Import")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPasswordDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}
