package com.telegramfeed.core.sync

import com.telegramfeed.core.database.dao.MessageDao
import com.telegramfeed.core.database.dao.SourceDao
import com.telegramfeed.core.database.entity.MessageEntity
import com.telegramfeed.core.telegram.MessageFetcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

sealed class SyncStatus {
    data object Idle : SyncStatus()
    data class Syncing(val currentSource: String, val progress: Float) : SyncStatus()
    data class Partial(val message: String) : SyncStatus()
    data class Error(val message: String) : SyncStatus()
}

@Singleton
class SyncManager @Inject constructor(
    private val sourceDao: SourceDao,
    private val messageDao: MessageDao,
    private val messageFetcher: MessageFetcher,
    private val cursorManager: SyncCursorManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _syncStatus = MutableStateFlow<SyncStatus>(SyncStatus.Idle)
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    private val backoffPolicy = BackoffPolicy()

    fun triggerSync(accountId: String) {
        scope.launch {
            syncAccount(accountId)
        }
    }

    suspend fun syncAccount(accountId: String) {
        _syncStatus.value = SyncStatus.Syncing("Enabled sources", 0f)
        try {
            val sources = sourceDao.getEnabledList(accountId)
            if (sources.isEmpty()) {
                _syncStatus.value = SyncStatus.Idle
                return
            }

            var completed = 0
            for (source in sources) {
                _syncStatus.value = SyncStatus.Syncing(source.title, completed.toFloat() / sources.size)
                syncSource(accountId, source.telegramChatId)
                completed++
            }
            _syncStatus.value = SyncStatus.Idle
        } catch (e: Exception) {
            _syncStatus.value = SyncStatus.Error(e.message ?: "Sync failed")
        }
    }

    suspend fun syncSource(accountId: String, chatId: Long) {
        val cursor = cursorManager.getCursor(accountId, chatId)
        val fromId = cursor?.newestSeenId ?: 0L

        backoffPolicy.executeWithRetry {
            val messages = messageFetcher.fetchChatHistory(
                accountId = accountId,
                chatId = chatId,
                fromMessageId = 0,
                limit = 50,
            )

            var newestId = fromId
            for (msg in messages) {
                if (msg.messageId > newestId) newestId = msg.messageId
            }

            // Group messages of the same album (mediaAlbumId != 0) into ONE post:
            // all photos/videos + caption text together, keyed by the smallest message id.
            val singles = messages.filter { it.mediaAlbumId == 0L }
            val albums = messages.filter { it.mediaAlbumId != 0L }.groupBy { it.mediaAlbumId }

            data class MergedPost(
                val messageId: Long,
                val date: Long,
                val text: String,
                val media: List<String>,
                val forwardOrigin: String?,
                val pinned: Boolean,
                val absorbedIds: List<Long>,
            )

            val merged = mutableListOf<MergedPost>()
            singles.forEach { msg ->
                merged += MergedPost(msg.messageId, msg.date, msg.text, msg.mediaUrls, msg.forwardOrigin, msg.isPinned, emptyList())
            }
            albums.values.forEach { group ->
                val sorted = group.sortedBy { it.messageId }
                val primary = sorted.first()
                merged += MergedPost(
                    messageId = primary.messageId,
                    date = sorted.maxOf { it.date },
                    text = sorted.map { it.text }.filter { it.isNotBlank() }.joinToString("\n\n"),
                    media = sorted.flatMap { it.mediaUrls },
                    forwardOrigin = sorted.firstNotNullOfOrNull { it.forwardOrigin },
                    pinned = sorted.any { it.isPinned },
                    absorbedIds = sorted.drop(1).map { it.messageId },
                )
            }

            val now = System.currentTimeMillis()
            for (post in merged) {
                // Skip service/empty messages that have neither text nor media
                if (post.text.isBlank() && post.media.isEmpty()) continue

                val entity = MessageEntity(
                    accountId = accountId,
                    chatId = chatId,
                    messageId = post.messageId,
                    publishedAt = post.date,
                    editedAt = null,
                    kind = "POST",
                    formattedText = post.text,
                    mediaRefs = post.media.joinToString("\n"),
                    forwardedOrigin = post.forwardOrigin,
                    pinned = post.pinned,
                    deletedAt = null,
                    cacheState = "CACHED",
                )
                messageDao.upsert(entity)
                // Hide the album parts that were previously stored as separate posts
                post.absorbedIds.forEach { id ->
                    messageDao.markDeleted(accountId, chatId, id, now)
                }
            }

            if (newestId > fromId) {
                cursorManager.updateNewestSeen(accountId, chatId, newestId)
            }
        }
    }
}
