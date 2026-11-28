package com.telegramfeed.feature.sources

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.telegramfeed.core.designsystem.EmptyView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesScreen(
    viewModel: SourcesViewModel,
    onNavigateToChannel: (chatId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val allSources by viewModel.sources.collectAsState()
    val categories by viewModel.categories.collectAsState()

    var showCategorySheet by remember { mutableStateOf(false) }
    var isSearchExpanded by remember { mutableStateOf(false) }

    // Filter sources
    val filteredSources = allSources.filter { src ->
        val matchesQuery = uiState.searchQuery.isBlank() ||
                src.title.contains(uiState.searchQuery, ignoreCase = true) ||
                (src.username?.contains(uiState.searchQuery, ignoreCase = true) == true)

        val matchesFilter = when (uiState.filter) {
            SourceFilter.ALL -> true
            SourceFilter.ENABLED -> src.enabled
            SourceFilter.DISABLED -> !src.enabled
            SourceFilter.NEW -> src.isNew
        }

        matchesQuery && matchesFilter
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchExpanded) {
                        TextField(
                            value = uiState.searchQuery,
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text("Search sources...") },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Text("Sources (${allSources.size})")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        isSearchExpanded = !isSearchExpanded
                        if (!isSearchExpanded) viewModel.setSearchQuery("")
                    }) {
                        Icon(
                            if (isSearchExpanded) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search"
                        )
                    }
                    IconButton(onClick = { showCategorySheet = true }) {
                        Icon(Icons.Default.Category, contentDescription = "Manage Categories")
                    }
                    IconButton(onClick = { viewModel.startDiscovery() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Discover Sources")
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
            // Discovery progress bar
            if (uiState.isDiscovering) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Поиск каналов и групп в Telegram... (найдено: ${uiState.discoveryProgressCount})",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                Text(
                    text = "Ошибка: ${uiState.errorMessage}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                FilterChip(
                    selected = uiState.filter == SourceFilter.ALL,
                    onClick = { viewModel.setFilter(SourceFilter.ALL) },
                    label = { Text("All") },
                )
                Spacer(modifier = Modifier.width(6.dp))
                FilterChip(
                    selected = uiState.filter == SourceFilter.ENABLED,
                    onClick = { viewModel.setFilter(SourceFilter.ENABLED) },
                    label = { Text("Enabled") },
                )
                Spacer(modifier = Modifier.width(6.dp))
                FilterChip(
                    selected = uiState.filter == SourceFilter.DISABLED,
                    onClick = { viewModel.setFilter(SourceFilter.DISABLED) },
                    label = { Text("Disabled") },
                )
                Spacer(modifier = Modifier.width(6.dp))
                FilterChip(
                    selected = uiState.filter == SourceFilter.NEW,
                    onClick = { viewModel.setFilter(SourceFilter.NEW) },
                    label = { Text("New") },
                )
            }

            // Bulk Actions Bar
            if (uiState.selectedIds.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${uiState.selectedIds.size} selected",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = { viewModel.enableSelected(true) }) {
                            Text("Enable")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        OutlinedButton(onClick = { viewModel.enableSelected(false) }) {
                            Text("Disable")
                        }
                        IconButton(onClick = { viewModel.clearSelection() }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear Selection")
                        }
                    }
                }
            }

            // Sources List
            if (filteredSources.isEmpty()) {
                EmptyView(
                    message = "Каналы не найдены.\nНажмите «Обновить», чтобы синхронизировать каналы из Telegram.",
                    actionLabel = "Обновить каналы",
                    onAction = { viewModel.startDiscovery() },
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filteredSources, key = { it.telegramChatId }) { src ->
                        SourceCard(
                            source = src,
                            isSelected = uiState.selectedIds.contains(src.telegramChatId),
                            isSelectionMode = uiState.selectedIds.isNotEmpty(),
                            onToggleSelect = { viewModel.toggleSelection(src.telegramChatId) },
                            onToggleEnabled = { viewModel.toggleSource(src.telegramChatId, src.enabled) },
                            onClick = { onNavigateToChannel(src.telegramChatId) },
                        )
                    }
                }
            }
        }

        if (showCategorySheet) {
            CategoryManagementSheet(
                categories = categories,
                onCreateCategory = { viewModel.createCategory(it) },
                onDeleteCategory = { viewModel.deleteCategory(it) },
                onDismiss = { showCategorySheet = false },
            )
        }
    }
}
