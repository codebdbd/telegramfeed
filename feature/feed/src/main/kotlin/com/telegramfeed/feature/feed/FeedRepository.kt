package com.telegramfeed.feature.feed

import com.telegramfeed.core.database.dao.BookmarkDao
import com.telegramfeed.core.database.dao.CategoryDao
import com.telegramfeed.core.database.dao.CategorySourceDao
import com.telegramfeed.core.database.dao.DuplicateClusterDao
import com.telegramfeed.core.database.dao.MessageDao
import com.telegramfeed.core.database.dao.ReadProgressDao
import com.telegramfeed.core.database.dao.SourceDao
import com.telegramfeed.core.database.entity.BookmarkEntity
import com.telegramfeed.core.database.entity.MessageEntity
import com.telegramfeed.core.database.entity.ReadProgressEntity
import com.telegramfeed.core.database.entity.SourceEntity
import com.telegramfeed.core.sync.SyncManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class FeedPost(
    val accountId: String,
    val chatId: Long,
    val messageId: Long,
    val sourceTitle: String,
    val sourceAvatar: String?,
    val publishedAt: Long,
    val text: String,
    val mediaUrls: List<String>,
    val forwardOrigin: String?,
    val isPinned: Boolean,
    val isRead: Boolean,
    val isBookmarked: Boolean,
    val duplicateSources: List<String> = emptyList(),
)

@Singleton
class FeedRepository @Inject constructor(
    private val messageDao: MessageDao,
    private val sourceDao: SourceDao,
    private val categoryDao: CategoryDao,
    private val categorySourceDao: CategorySourceDao,
    private val readProgressDao: ReadProgressDao,
    private val bookmarkDao: BookmarkDao,
    private val duplicateClusterDao: DuplicateClusterDao,
    private val syncManager: SyncManager,
) {

    fun getFeed(
        accountId: String,
        categoryId: String?,
        showRead: Boolean,
        sortOrder: FeedSortOrder = FeedSortOrder.NEWEST_FIRST,
    ): Flow<List<FeedPost>> {
        val messagesFlow = when {
            categoryId == null && sortOrder == FeedSortOrder.NEWEST_FIRST ->
                messageDao.getFeedMessagesDesc(accountId, 1000)
            categoryId == null && sortOrder == FeedSortOrder.OLDEST_FIRST ->
                messageDao.getFeedMessagesAsc(accountId, 1000)
            categoryId != null && sortOrder == FeedSortOrder.NEWEST_FIRST ->
                messageDao.getFeedMessagesForCategoryDesc(accountId, categoryId, 1000)
            categoryId != null && sortOrder == FeedSortOrder.OLDEST_FIRST ->
                messageDao.getFeedMessagesForCategoryAsc(accountId, categoryId, 1000)
            else ->
                messageDao.getFeedMessagesDesc(accountId, 1000)
        }

        return combine(
            messagesFlow,
            sourceDao.getEnabled(accountId),
            readProgressDao.getAllForAccount(accountId),
            bookmarkDao.getAll(accountId),
        ) { messages, enabledSources, readList, bookmarks ->
            val sourceMap = enabledSources.associateBy { it.telegramChatId }
            val readSet = readList.filter { it.localRead }.map { "${it.chatId}_${it.messageId}" }.toSet()
            val bookmarkSet = bookmarks.map { "${it.chatId}_${it.messageId}" }.toSet()

            messages.mapNotNull { msg ->
                val source = sourceMap[msg.chatId] ?: return@mapNotNull null
                val isRead = readSet.contains("${msg.chatId}_${msg.messageId}")

                if (!showRead && isRead) {
                    return@mapNotNull null
                }

                val isBookmarked = bookmarkSet.contains("${msg.chatId}_${msg.messageId}")
                val mediaList = when {
                    msg.mediaRefs.isBlank() -> emptyList()
                    msg.mediaRefs.contains('\n') -> msg.mediaRefs.split('\n').filter { it.isNotBlank() }
                    else -> msg.mediaRefs.split(",").filter { it.isNotBlank() }
                }

                FeedPost(
                    accountId = msg.accountId,
                    chatId = msg.chatId,
                    messageId = msg.messageId,
                    sourceTitle = source.title,
                    sourceAvatar = source.avatarRef,
                    publishedAt = msg.publishedAt,
                    text = msg.formattedText,
                    mediaUrls = mediaList,
                    forwardOrigin = msg.forwardedOrigin,
                    isPinned = msg.pinned,
                    isRead = isRead,
                    isBookmarked = isBookmarked,
                )
            }
        }
    }

    suspend fun toggleBookmark(accountId: String, chatId: Long, messageId: Long, current: Boolean, textSnapshot: String) {
        val bookmarkId = "${accountId}_${chatId}_$messageId"
        if (current) {
            bookmarkDao.deleteById(bookmarkId)
        } else {
            bookmarkDao.insert(
                BookmarkEntity(
                    bookmarkId = bookmarkId,
                    accountId = accountId,
                    chatId = chatId,
                    messageId = messageId,
                    savedTextSnapshot = textSnapshot,
                    savedAt = System.currentTimeMillis(),
                    deletedInTelegram = false,
                )
            )
        }
    }

    suspend fun markRead(accountId: String, chatId: Long, messageId: Long, read: Boolean) {
        readProgressDao.upsert(
            ReadProgressEntity(
                accountId = accountId,
                chatId = chatId,
                messageId = messageId,
                localRead = read,
                viewedAt = if (read) System.currentTimeMillis() else null,
                manualOverride = true,
                anchorOffset = null,
            )
        )
    }

    fun refresh(accountId: String) {
        syncManager.triggerSync(accountId)
    }
}
