package com.telegramfeed.feature.feed

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bookmark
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.telegramfeed.core.designsystem.DateDivider
import com.telegramfeed.core.designsystem.EmptyView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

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
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    if (pullToRefreshState.isRefreshing) {
        LaunchedEffect(true) {
            viewModel.refresh()
            pullToRefreshState.endRefresh()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Telegram Feed", style = MaterialTheme.typography.titleLarge) },
                scrollBehavior = scrollBehavior,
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
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                )
            )
        },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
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

                            val archiveAction = {
                                val newRead = !post.isRead
                                viewModel.setRead(post, newRead)
                                showQuickSnackbar(
                                    scope = coroutineScope,
                                    snackbarHostState = snackbarHostState,
                                    message = if (newRead) "Перенесено в архив" else "Восстановлено из архива",
                                    durationMs = 1200L,
                                    actionLabel = "Отменить",
                                    onAction = { viewModel.setRead(post, !newRead) },
                                )
                            }

                            SwipeablePostContainer(
                                post = post,
                                dismissOnArchive = !uiState.showRead && !post.isRead,
                                onSwipeLeftArchive = archiveAction,
                                onSwipeRightBookmark = {
                                    val wasBookmarked = post.isBookmarked
                                    if (!wasBookmarked) {
                                        viewModel.toggleBookmark(post)
                                    }
                                    showQuickSnackbar(
                                        scope = coroutineScope,
                                        snackbarHostState = snackbarHostState,
                                        message = if (wasBookmarked) "Уже в избранном" else "Добавлено в избранное",
                                        durationMs = 600L,
                                    )
                                },
                            ) {
                                PostCard(
                                    post = post,
                                    onToggleBookmark = { viewModel.toggleBookmark(post) },
                                    onToggleRead = archiveAction,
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
                }

                PullToRefreshContainer(
                    state = pullToRefreshState,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }
    }
}

@Composable
private fun SwipeablePostContainer(
    post: FeedPost,
    dismissOnArchive: Boolean,
    onSwipeLeftArchive: () -> Unit,
    onSwipeRightBookmark: () -> Unit,
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val offsetX = remember(post.chatId, post.messageId) { Animatable(0f) }
    var widthPx by remember { mutableIntStateOf(0) }
    var hapticTriggered by remember { mutableStateOf(false) }

    val threshold = if (widthPx > 0) widthPx * 0.45f else 360f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { widthPx = it.width },
    ) {
        val currentOffset = offsetX.value
        if (abs(currentOffset) > 12f) {
            val isRight = currentOffset > 0f
            val bgColor = if (isRight) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
            ) {
                if (isRight) {
                    Row(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = "В избранное",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "В избранное",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (post.isRead) "Вернуть" else "В архив",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = "В архив",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(post.chatId, post.messageId, widthPx) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalDx = 0f
                        var totalDy = 0f
                        var isHorizontalSwipe = false
                        var canceledByVertical = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y

                            if (!isHorizontalSwipe && !canceledByVertical) {
                                if (abs(totalDy) > slop && abs(totalDy) >= abs(totalDx) * 0.6f) {
                                    // Vertical or diagonal scroll — yield to LazyColumn
                                    canceledByVertical = true
                                    break
                                }
                                if (abs(totalDx) > slop * 2.5f && abs(totalDx) > abs(totalDy) * 2.0f) {
                                    isHorizontalSwipe = true
                                }
                            }

                            if (isHorizontalSwipe) {
                                change.consume()
                                val maxDrag = widthPx.toFloat().coerceAtLeast(400f)
                                val next = (offsetX.value + delta.x).coerceIn(-maxDrag, maxDrag)
                                scope.launch { offsetX.snapTo(next) }
                                val crossed = abs(next) >= threshold
                                if (crossed && !hapticTriggered) {
                                    hapticTriggered = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (!crossed) {
                                    hapticTriggered = false
                                }
                            }
                        }

                        if (isHorizontalSwipe) {
                            hapticTriggered = false
                            val finalOffset = offsetX.value
                            scope.launch {
                                when {
                                    finalOffset <= -threshold -> {
                                        if (dismissOnArchive && widthPx > 0) {
                                            offsetX.animateTo(-widthPx.toFloat(), spring())
                                        }
                                        onSwipeLeftArchive()
                                        if (!dismissOnArchive) {
                                            offsetX.animateTo(0f, spring())
                                        }
                                    }
                                    finalOffset >= threshold -> {
                                        onSwipeRightBookmark()
                                        offsetX.animateTo(0f, spring())
                                    }
                                    else -> {
                                        offsetX.animateTo(0f, spring())
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            content()
        }
    }
}

private fun showQuickSnackbar(
    scope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    message: String,
    durationMs: Long,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    scope.launch {
        snackbarHostState.currentSnackbarData?.dismiss()
        val dismissJob = launch {
            delay(durationMs)
            snackbarHostState.currentSnackbarData?.dismiss()
        }
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Indefinite,
        )
        dismissJob.cancel()
        if (result == SnackbarResult.ActionPerformed) {
            onAction?.invoke()
        }
    }
}
