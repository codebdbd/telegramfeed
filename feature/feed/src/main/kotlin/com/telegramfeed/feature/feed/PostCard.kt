package com.telegramfeed.feature.feed

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ModeComment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.telegramfeed.core.designsystem.AvatarView
import com.telegramfeed.core.designsystem.LinkHandler
import com.telegramfeed.core.designsystem.LinkedText
import com.telegramfeed.core.designsystem.ReactionChip
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostCard(
    post: FeedPost,
    onToggleBookmark: () -> Unit,
    onToggleRead: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenSource: () -> Unit,
    onShare: () -> Unit,
    onUrlClick: ((String) -> Unit)? = null,
    onSaveLink: ((provider: String, url: String, benefit: String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showSaveLinkDialog by remember { mutableStateOf(false) }
    val detectedLinks = remember(post.text) { LinkHandler.extractLinks(post.text) }
    val dateFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (post.isRead) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .combinedClickable(
                onClick = {},
                onLongClick = { showMenu = true }
            ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header: Avatar, Source Title, Pinned icon, Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarView(
                    title = post.sourceTitle,
                    avatarUrl = post.sourceAvatar,
                    size = 36.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.sourceTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (post.isPinned) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    if (post.forwardOrigin != null) {
                        Text(
                            text = "Forwarded from ${post.forwardOrigin}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = dateFormat.format(Date(post.publishedAt * 1000L)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Media album (photos/videos grouped in one post, tap → fullscreen)
            if (post.mediaUrls.isNotEmpty()) {
                MediaAlbum(mediaRefs = post.mediaUrls)
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Post Text
            if (post.text.isNotBlank()) {
                LinkedText(
                    text = post.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    onUrlClick = onUrlClick,
                )
            }

            // Footer: Reactions, Comments, Bookmark, Share
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ReactionChip(emoji = "👍", count = 0, isSelected = false, onClick = {})
                    Spacer(modifier = Modifier.width(4.dp))
                    ReactionChip(emoji = "❤️", count = 0, isSelected = false, onClick = {})
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenComments) {
                        Icon(
                            Icons.Default.ModeComment,
                            contentDescription = "Comments",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            if (post.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (post.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onToggleRead) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = if (post.isRead) "Восстановить из архива" else "В архив",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "Share",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Context dropdown menu
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
        ) {
            DropdownMenuItem(
                text = { Text(if (post.isBookmarked) "Remove bookmark" else "Bookmark") },
                onClick = {
                    showMenu = false
                    onToggleBookmark()
                }
            )
            DropdownMenuItem(
                text = { Text(if (post.isRead) "Mark as unread" else "Mark as read") },
                onClick = {
                    showMenu = false
                    onToggleRead()
                }
            )
            DropdownMenuItem(
                text = { Text("Open channel") },
                onClick = {
                    showMenu = false
                    onOpenSource()
                }
            )
            DropdownMenuItem(
                text = { Text("Share") },
                onClick = {
                    showMenu = false
                    onShare()
                }
            )
            if (detectedLinks.isNotEmpty()) {
                DropdownMenuItem(
                    text = { Text("Сохранить ссылку в список...") },
                    onClick = {
                        showMenu = false
                        showSaveLinkDialog = true
                    }
                )
            }
        }

        if (showSaveLinkDialog && detectedLinks.isNotEmpty()) {
            var selectedLinkIndex by remember { mutableIntStateOf(0) }
            val currentTargetUrl = detectedLinks.getOrNull(selectedLinkIndex)?.targetUrl ?: detectedLinks.first().targetUrl
            var providerText by remember { mutableStateOf(post.sourceTitle) }
            var urlText by remember(selectedLinkIndex) { mutableStateOf(currentTargetUrl) }
            var benefitText by remember {
                mutableStateOf(post.text.lines().firstOrNull { it.isNotBlank() } ?: post.text)
            }

            AlertDialog(
                onDismissRequest = { showSaveLinkDialog = false },
                title = { Text("Сохранить ссылку") },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (detectedLinks.size > 1) {
                            Text("Выберите ссылку:", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                detectedLinks.forEachIndexed { index, link ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selectedLinkIndex == index) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable {
                                            selectedLinkIndex = index
                                            urlText = link.targetUrl
                                        }
                                    ) {
                                        Text(
                                            text = link.displayText.take(24),
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        OutlinedTextField(
                            value = providerText,
                            onValueChange = { providerText = it },
                            label = { Text("Название провайдера") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = urlText,
                            onValueChange = { urlText = it },
                            label = { Text("Ссылка") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = benefitText,
                            onValueChange = { benefitText = it },
                            label = { Text("Что дает") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onSaveLink?.invoke(providerText, urlText, benefitText)
                            showSaveLinkDialog = false
                        }
                    ) {
                        Text("Сохранить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSaveLinkDialog = false }) {
                        Text("Отмена")
                    }
                }
            )
        }
    }
}
