package com.telegramfeed.feature.bookmarks

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.telegramfeed.core.designsystem.DateDivider
import com.telegramfeed.core.designsystem.EmptyView
import com.telegramfeed.core.designsystem.LinkedText
import com.telegramfeed.feature.feed.PostCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    val bookmarkedPosts by viewModel.bookmarkedPosts.collectAsState()
    val savedLinks by viewModel.savedLinks.collectAsState()

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedMainTab by remember { mutableIntStateOf(0) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    val titleText = if (selectedMainTab == 0) {
                        if (bookmarkedPosts.isEmpty()) "Избранное" else "Избранное (${bookmarkedPosts.size})"
                    } else {
                        "Ссылки (${savedLinks.size})"
                    }
                    Text(titleText, style = MaterialTheme.typography.titleLarge)
                },
                actions = {
                    if (selectedMainTab == 1) {
                        IconButton(onClick = {
                            val formatted = viewModel.getFormattedLinksText()
                            if (formatted.isNotBlank()) {
                                clipboardManager.setText(AnnotatedString(formatted))
                                Toast.makeText(context, "Список скопирован в буфер", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Список ссылок пуст", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Копировать список")
                        }
                        IconButton(onClick = {
                            val formatted = viewModel.getFormattedLinksText()
                            if (formatted.isNotBlank()) {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, formatted)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Сохранённые ссылки"))
                            } else {
                                Toast.makeText(context, "Список ссылок пуст", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Поделиться списком")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (savedLinks.isNotEmpty()) {
                TabRow(selectedTabIndex = selectedMainTab) {
                    Tab(
                        selected = selectedMainTab == 0,
                        onClick = { selectedMainTab = 0 },
                        text = { Text("Избранное (${bookmarkedPosts.size})") }
                    )
                    Tab(
                        selected = selectedMainTab == 1,
                        onClick = { selectedMainTab = 1 },
                        text = { Text("Ссылки (${savedLinks.size})") }
                    )
                }
            }

            if (selectedMainTab == 0 || savedLinks.isEmpty()) {
                if (bookmarkedPosts.isEmpty()) {
                    EmptyView(
                        message = "В избранном пока пусто.\nСвайпните пост вправо в ленте или нажмите на закладку, чтобы сохранить его сюда."
                    )
                } else {
                    val dayFormat = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
                    var lastDay = ""

                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(bookmarkedPosts, key = { "${it.chatId}_${it.messageId}" }) { post ->
                            val currentDay = dayFormat.format(Date(post.publishedAt * 1000L))
                            if (currentDay != lastDay) {
                                DateDivider(label = currentDay)
                                lastDay = currentDay
                            }

                            PostCard(
                                post = post,
                                onToggleBookmark = { viewModel.removeBookmark(post) },
                                onToggleRead = {
                                    viewModel.removeBookmark(post)
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val dismissJob = launch {
                                            delay(1200L)
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                        }
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Удалено из избранного",
                                            actionLabel = "Отменить",
                                            duration = SnackbarDuration.Indefinite,
                                        )
                                        dismissJob.cancel()
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreBookmark(post)
                                        }
                                    }
                                },
                                onOpenComments = { onPostClick(post.chatId, post.messageId) },
                                onOpenSource = {},
                                onShare = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        putExtra(Intent.EXTRA_TEXT, post.text)
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, null))
                                },
                                onSaveLink = { provider, url, benefit ->
                                    viewModel.saveLink(provider, url, benefit, post.chatId, post.messageId)
                                    Toast.makeText(context, "Ссылка сохранена в список", Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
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
}
