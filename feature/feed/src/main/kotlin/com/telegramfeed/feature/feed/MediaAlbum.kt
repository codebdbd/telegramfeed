package com.telegramfeed.feature.feed

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import java.io.File

/** One attachment of a post, parsed from the stored media reference string. */
sealed class MediaItemRef {
    data class Photo(val path: String) : MediaItemRef()
    /** Downloaded video (or GIF animation); [thumbPath] may be empty. */
    data class Video(val path: String, val thumbPath: String?) : MediaItemRef()
    /** Video not downloaded yet – only a preview frame is available. */
    data class VideoPreview(val thumbPath: String) : MediaItemRef()

    companion object {
        fun parse(raw: String): MediaItemRef = when {
            raw.startsWith("video:") -> {
                val parts = raw.removePrefix("video:").split("|", limit = 2)
                Video(parts[0], parts.getOrNull(1)?.takeIf { it.isNotBlank() })
            }
            raw.startsWith("videothumb:") -> VideoPreview(raw.removePrefix("videothumb:"))
            else -> Photo(raw.removePrefix("photo:"))
        }
    }
}

private val MediaItemRef.isVideo: Boolean
    get() = this is MediaItemRef.Video || this is MediaItemRef.VideoPreview

/**
 * Builds the Coil model for a cover image. For videos without a usable thumbnail
 * a frame is extracted from the video file itself, so every video gets a cover.
 */
@Composable
private fun rememberCoverModel(item: MediaItemRef): Any? {
    val context = LocalContext.current
    return remember(item) {
        fun existing(path: String?) = path?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() && it.length() > 0 }
        fun videoFrame(file: File) = ImageRequest.Builder(context)
            .data(file)
            .decoderFactory(VideoFrameDecoder.Factory())
            .videoFrameMillis(1000)
            .crossfade(true)
            .build()

        when (item) {
            is MediaItemRef.Photo -> existing(item.path)
            is MediaItemRef.Video -> {
                val thumb = existing(item.thumbPath)
                when {
                    // TDLib thumbnails of animations can be MPEG4 – decode them as video frames
                    thumb != null && thumb.extension.equals("mp4", true) -> videoFrame(thumb)
                    thumb != null -> thumb
                    else -> existing(item.path)?.let(::videoFrame)
                }
            }
            is MediaItemRef.VideoPreview -> existing(item.thumbPath)?.let {
                if (it.extension.equals("mp4", true)) videoFrame(it) else it
            }
        }
    }
}

/**
 * Telegram-like album: all photos/videos of a post in one compact grid.
 * Tapping any tile opens the fullscreen swipeable viewer.
 */
@Composable
fun MediaAlbum(
    mediaRefs: List<String>,
    modifier: Modifier = Modifier,
) {
    val items = remember(mediaRefs) { mediaRefs.map(MediaItemRef::parse) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    if (items.isEmpty()) return

    val gap = 2.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp)),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        val rows: List<List<Int>> = when (items.size) {
            1 -> listOf(listOf(0))
            2 -> listOf(listOf(0, 1))
            3 -> listOf(listOf(0), listOf(1, 2))
            4 -> listOf(listOf(0, 1), listOf(2, 3))
            else -> listOf(listOf(0)) + (1 until items.size).chunked(3)
        }

        rows.forEachIndexed { rowIndex, row ->
            val height: Dp = when {
                items.size == 1 -> 0.dp // natural height
                row.size == 1 -> 240.dp
                row.size == 2 -> if (rowIndex == 0) 200.dp else 150.dp
                else -> 120.dp
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                row.forEach { index ->
                    MediaTile(
                        item = items[index],
                        single = items.size == 1,
                        modifier = Modifier
                            .weight(1f)
                            .then(if (height > 0.dp) Modifier.height(height) else Modifier),
                        onClick = { viewerIndex = index },
                    )
                }
            }
        }
    }

    viewerIndex?.let { start ->
        FullScreenMediaViewer(
            items = items,
            startIndex = start,
            onDismiss = { viewerIndex = null },
        )
    }
}

@Composable
private fun MediaTile(
    item: MediaItemRef,
    single: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val cover = rememberCoverModel(item)
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .then(
                if (single) Modifier.heightIn(min = 160.dp, max = 460.dp) else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (cover != null) {
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = if (single) ContentScale.FillWidth else ContentScale.Crop,
                modifier = if (single) Modifier.fillMaxWidth() else Modifier.fillMaxSize(),
            )
        } else if (single) {
            Box(Modifier.fillMaxWidth().height(200.dp))
        }
        if (item.isVideo) {
            PlayBadge()
        }
    }
}

@Composable
private fun PlayBadge(size: Dp = 52.dp) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.6f),
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = "Видео",
                tint = Color.White,
                modifier = Modifier.size(size * 0.6f),
            )
        }
    }
}

/** Fullscreen black viewer: swipe between album items, pinch / double-tap zoom, inline video playback. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenMediaViewer(
    items: List<MediaItemRef>,
    startIndex: Int,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val pagerState = rememberPagerState(initialPage = startIndex) { items.size }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondBoundsPageCount = 1,
            ) { page ->
                when (val item = items[page]) {
                    is MediaItemRef.Photo -> ZoomableImage(model = rememberCoverModel(item))
                    is MediaItemRef.Video -> {
                        val file = remember(item) { File(item.path) }
                        if (pagerState.currentPage == page && file.exists()) {
                            FullScreenVideo(file)
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                AsyncImage(
                                    model = rememberCoverModel(item),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                PlayBadge(64.dp)
                            }
                        }
                    }
                    is MediaItemRef.VideoPreview -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = rememberCoverModel(item),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Text(
                                "Видео ещё загружается…",
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(32.dp),
                            )
                        }
                    }
                }
            }

            // Top bar: close + counter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color.White)
                }
                if (items.size > 1) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${items.size}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomableImage(model: Any?) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                // Pinch-zoom & pan; single-finger swipes go to the pager when not zoomed
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointers = event.changes.count { it.pressed }
                        if (pointers > 1 || scale > 1f) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, 5f)
                            offset = if (scale > 1f) offset + event.calculatePan() else Offset.Zero
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                ),
        )
    }
}

@Composable
private fun FullScreenVideo(file: File) {
    val context = LocalContext.current
    val player = remember(file) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = true
            }
        },
        update = { it.player = player },
        modifier = Modifier.fillMaxSize(),
    )
}
