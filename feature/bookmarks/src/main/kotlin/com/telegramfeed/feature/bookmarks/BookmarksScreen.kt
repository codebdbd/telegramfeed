package com.telegramfeed.feature.bookmarks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.telegramfeed.core.designsystem.EmptyView
import com.telegramfeed.core.designsystem.LinkedText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    viewModel: BookmarksViewModel,
    onPostClick: (chatId: Long, messageId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val folders by viewModel.folders.collectAsState()
    val savedLinks by viewModel.savedLinks.collectAsState()

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var selectedMainTab by remember { mutableIntStateOf(0) }

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderTitle by remember { mutableStateOf("") }
    var showExportMenu by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (selectedMainTab == 0) "Bookmarks (${bookmarks.size})" else "Saved Links (${savedLinks.size})")
                },
                actions = {
                    if (selectedMainTab == 0) {
                        IconButton(onClick = { showCreateFolderDialog = true }) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = "New Folder")
                        }
                        IconButton(onClick = { showExportMenu = true }) {
                            Icon(Icons.Default.FileDownload, contentDescription = "Export")
                        }

                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export as HTML") },
                                onClick = { showExportMenu = false /* trigger SAF */ }
                            )
                            DropdownMenuItem(
                                text = { Text("Export as Markdown") },
                                onClick = { showExportMenu = false /* trigger SAF */ }
                            )
                            DropdownMenuItem(
                                text = { Text("Export as PDF") },
                                onClick = { showExportMenu = false /* trigger SAF */ }
                            )
                        }
                    } else {
                        IconButton(onClick = {
                            val formatted = viewModel.getFormattedLinksText()
                            if (formatted.isNotBlank()) {
                                clipboardManager.setText(AnnotatedString(formatted))
                                android.widget.Toast.makeText(context, "Список скопирован в буфер", android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                android.widget.Toast.makeText(context, "Список ссылок пуст", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Копировать список")
                        }
                        IconButton(onClick = {
                            val formatted = viewModel.getFormattedLinksText()
                            if (formatted.isNotBlank()) {
                                val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    putExtra(android.content.Intent.EXTRA_TEXT, formatted)
                                    type = "text/plain"
                                }
                                context.startActivity(android.content.Intent.createChooser(sendIntent, "Сохранённые ссылки"))
                            } else {
                                android.widget.Toast.makeText(context, "Список ссылок пуст", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Поделиться списком")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                )
            )
        },
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedMainTab) {
                Tab(
                    selected = selectedMainTab == 0,
                    onClick = { selectedMainTab = 0 },
                    text = { Text("Закладки (${bookmarks.size})") }
                )
                Tab(
                    selected = selectedMainTab == 1,
                    onClick = { selectedMainTab = 1 },
                    text = { Text("Ссылки (${savedLinks.size})") }
                )
            }

            if (selectedMainTab == 0) {
                // Folders Tab Row
                ScrollableTabRow(
                    selectedTabIndex = if (uiState.selectedFolderId == null) 0
                    else (folders.indexOfFirst { it.folderId == uiState.selectedFolderId } + 1).coerceAtLeast(0),
                    edgePadding = 12.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Tab(
                        selected = uiState.selectedFolderId == null,
                        onClick = { viewModel.selectFolder(null) },
                        text = { Text("All Bookmarks") }
                    )
                    folders.forEach { f ->
                        Tab(
                            selected = uiState.selectedFolderId == f.folderId,
                            onClick = { viewModel.selectFolder(f.folderId) },
                            text = { Text(f.title) }
                        )
                    }
                }

                if (bookmarks.isEmpty()) {
                    EmptyView(message = "No bookmarks in this folder")
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
                        items(bookmarks, key = { it.bookmarkId }) { b ->
                            Card(
                                onClick = { onPostClick(b.chatId, b.messageId) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Chat #${b.chatId}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (b.deletedInTelegram) {
                                            Badge(containerColor = MaterialTheme.colorScheme.error) {
                                                Text("Deleted in Telegram", style = MaterialTheme.typography.labelSmall)
                                            }
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = dateFormat.format(Date(b.savedAt)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        )
                                        IconButton(
                                            onClick = { viewModel.deleteBookmark(b.bookmarkId) },
                                            modifier = Modifier.padding(start = 4.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete bookmark",
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }

                                    if (!b.savedTextSnapshot.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinkedText(
                                            text = b.savedTextSnapshot!!,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (savedLinks.isEmpty()) {
                    EmptyView(
                        message = "Нет сохранённых ссылок.\n\nСохраняйте ссылки из постов через меню карточки (... -> Сохранить ссылку в список...)"
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
                        items(savedLinks, key = { it.id }) { link ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = link.provider,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = dateFormat.format(Date(link.createdAt)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        )
                                        IconButton(
                                            onClick = { viewModel.deleteSavedLink(link.id) },
                                            modifier = Modifier.padding(start = 4.dp),
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Удалить ссылку",
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinkedText(
                                        text = link.url,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )

                                    if (link.benefit.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = link.benefit,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showCreateFolderDialog) {
            AlertDialog(
                onDismissRequest = { showCreateFolderDialog = false },
                title = { Text("New Folder") },
                text = {
                    OutlinedTextField(
                        value = newFolderTitle,
                        onValueChange = { newFolderTitle = it },
                        label = { Text("Folder title") },
                        singleLine = true,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (newFolderTitle.isNotBlank()) {
                                viewModel.createFolder(newFolderTitle.trim())
                                newFolderTitle = ""
                                showCreateFolderDialog = false
                            }
                        }
                    ) {
                        Text("Create")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showCreateFolderDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
