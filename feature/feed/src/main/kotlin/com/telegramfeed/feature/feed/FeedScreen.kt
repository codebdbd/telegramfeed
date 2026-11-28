package com.telegramfeed.feature.feed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.telegramfeed.core.designsystem.DateDivider
import com.telegramfeed.core.designsystem.EmptyView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToComments: (chatId: Long, messageId: Long) -> Unit,
    onNavigateToSource: (chatId: Long) -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToSources: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsState()
    val posts by viewModel.posts.collectAsState()
    val categories by viewModel.categories.collectAsState()

    val pullToRefreshState = rememberPullToRefreshState()
    val context = LocalContext.current
    if (pullToRefreshState.isRefreshing) {
        LaunchedEffect(true) {
            viewModel.refresh()
            pullToRefreshState.endRefresh()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Telegram Feed", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    IconButton(onClick = { viewModel.toggleSortOrder() }) {
                        Icon(
                            Icons.Default.SwapVert,
                            contentDescription = if (uiState.sortOrder == FeedSortOrder.NEWEST_FIRST)
                                "Сначала новые (нажмите для хронологического порядка)"
                            else
                                "Хронологически от старых (нажмите для новых сначала)"
                        )
                    }
                    IconButton(onClick = { viewModel.toggleShowRead() }) {
                        Icon(
                            if (uiState.showRead) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Toggle Read Posts"
                        )
                    }
                    IconButton(onClick = onNavigateToSearch) {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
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
            if (categories.isNotEmpty()) {
                ScrollableTabRow(
                    selectedTabIndex = if (uiState.selectedCategoryId == null) 0
                    else (categories.indexOfFirst { it.categoryId == uiState.selectedCategoryId } + 1).coerceAtLeast(0),
                    edgePadding = 12.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Tab(
                        selected = uiState.selectedCategoryId == null,
                        onClick = { viewModel.selectCategory(null) },
                        text = { Text("All") }
                    )
                    categories.forEach { cat ->
                        Tab(
                            selected = uiState.selectedCategoryId == cat.categoryId,
                            onClick = { viewModel.selectCategory(cat.categoryId) },
                            text = { Text(cat.title) }
                        )
                    }
                }
            }

            // Feed Content with PullToRefresh
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(pullToRefreshState.nestedScrollConnection)
            ) {
                if (posts.isEmpty()) {
                    EmptyView(
                        message = "В ленте пока нет сообщений.\nПерейдите в «Источники», чтобы включить каналы, либо войдите в Telegram.",
                        actionLabel = "Выбрать каналы в Источниках",
                        onAction = onNavigateToSources,
                    )
                } else {
                    val dayFormat = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
                    var lastDay = ""

                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(posts, key = { "${it.chatId}_${it.messageId}" }) { post ->
                            val currentDay = dayFormat.format(Date(post.publishedAt * 1000L))
                            if (currentDay != lastDay) {
                                DateDivider(label = currentDay)
                                lastDay = currentDay
                            }

                            PostCard(
                                post = post,
                                onToggleBookmark = { viewModel.toggleBookmark(post) },
                                onToggleRead = { viewModel.toggleRead(post) },
                                onOpenComments = { onNavigateToComments(post.chatId, post.messageId) },
                                onOpenSource = { onNavigateToSource(post.chatId) },
                                onShare = {
                                    val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        putExtra(android.content.Intent.EXTRA_TEXT, post.text)
                                        type = "text/plain"
                                    }
                                    context.startActivity(android.content.Intent.createChooser(sendIntent, null))
                                },
                                onSaveLink = { provider, url, benefit ->
                                    viewModel.saveLink(provider, url, benefit, post.chatId, post.messageId)
                                    android.widget.Toast.makeText(context, "Ссылка сохранена в список", android.widget.Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                    }
                }

                PullToRefreshContainer(
                    state = pullToRefreshState,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}
