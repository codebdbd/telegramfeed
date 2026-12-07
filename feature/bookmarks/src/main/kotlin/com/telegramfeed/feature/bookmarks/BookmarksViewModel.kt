package com.telegramfeed.feature.bookmarks

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.BookmarkDao
import com.telegramfeed.core.database.dao.BookmarkFolderDao
import com.telegramfeed.core.database.dao.MessageDao
import com.telegramfeed.core.database.dao.SavedLinkDao
import com.telegramfeed.core.database.dao.SourceDao
import com.telegramfeed.core.database.entity.BookmarkEntity
import com.telegramfeed.core.database.entity.BookmarkFolderEntity
import com.telegramfeed.core.database.entity.SavedLinkEntity
import com.telegramfeed.core.export.ExportManager
import com.telegramfeed.core.export.ExportMessageItem
import com.telegramfeed.core.export.ExportResult
import com.telegramfeed.feature.feed.FeedPost
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class ExportType { HTML, MARKDOWN, PDF }

data class BookmarksUiState(
    val selectedFolderId: String? = null,
    val selectedBookmarkIds: Set<String> = emptySet(),
    val exportStatus: String? = null,
    val activeAccountId: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val bookmarkDao: BookmarkDao,
    private val folderDao: BookmarkFolderDao,
    private val messageDao: MessageDao,
    private val sourceDao: SourceDao,
    private val accountDao: AccountDao,
    private val exportManager: ExportManager,
    private val savedLinkDao: SavedLinkDao,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BookmarksUiState())
    val uiState: StateFlow<BookmarksUiState> = _uiState.asStateFlow()

    private val activeAccount = accountDao.getAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val folders: StateFlow<List<BookmarkFolderEntity>> = activeAccount.flatMapLatest { accounts ->
        val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
        if (active != null) {
            folderDao.getAll(active.localAccountId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val savedLinks: StateFlow<List<SavedLinkEntity>> = activeAccount.flatMapLatest { accounts ->
        val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
        if (active != null) {
            savedLinkDao.getAll(active.localAccountId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    fun deleteSavedLink(id: Long) {
        viewModelScope.launch {
            savedLinkDao.deleteById(id)
        }
    }

    fun getFormattedLinksText(): String {
        return savedLinks.value.joinToString(separator = "\n") { it.toFormattedLine() }
    }

    fun exportSavedLinksToUri(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { os ->
                java.io.OutputStreamWriter(os, Charsets.UTF_8).use { writer ->
                    writer.write(getFormattedLinksText())
                }
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    val bookmarks: StateFlow<List<BookmarkEntity>> = activeAccount.flatMapLatest { accounts ->
        val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
        if (active != null) {
            _uiState.value = _uiState.value.copy(activeAccountId = active.localAccountId)
            val folderId = _uiState.value.selectedFolderId
            if (folderId == null) {
                bookmarkDao.getAll(active.localAccountId)
            } else {
                bookmarkDao.getForFolder(folderId)
            }
        } else {
            flowOf(emptyList())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val bookmarkedPosts: StateFlow<List<FeedPost>> = activeAccount.flatMapLatest { accounts ->
        val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
        if (active == null) {
            flowOf(emptyList())
        } else {
            val accId = active.localAccountId
            combine(
                bookmarkDao.getAll(accId),
                messageDao.getBookmarkedMessages(accId),
                sourceDao.getAll(accId),
            ) { bookmarkList, messages, sources ->
                val messageMap = messages.associateBy { "${it.chatId}_${it.messageId}" }
                val sourceMap = sources.associateBy { it.telegramChatId }

                bookmarkList.map { b ->
                    val msg = messageMap["${b.chatId}_${b.messageId}"]
                    val src = sourceMap[b.chatId]
                    val mediaList = when {
                        msg == null || msg.mediaRefs.isBlank() -> emptyList()
                        msg.mediaRefs.contains('\n') -> msg.mediaRefs.split('\n').filter { it.isNotBlank() }
                        else -> msg.mediaRefs.split(",").filter { it.isNotBlank() }
                    }
                    FeedPost(
                        accountId = b.accountId,
                        chatId = b.chatId,
                        messageId = b.messageId,
                        sourceTitle = src?.title ?: "Telegram",
                        sourceAvatar = src?.avatarRef,
                        publishedAt = msg?.publishedAt ?: (b.savedAt / 1000L),
                        text = msg?.formattedText ?: b.savedTextSnapshot.orEmpty(),
                        mediaUrls = mediaList,
                        forwardOrigin = msg?.forwardedOrigin,
                        isPinned = msg?.pinned ?: false,
                        isRead = false,
                        isBookmarked = true,
                    )
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    fun removeBookmark(post: FeedPost) {
        viewModelScope.launch {
            bookmarkDao.deleteById("${post.accountId}_${post.chatId}_${post.messageId}")
        }
    }

    fun restoreBookmark(post: FeedPost) {
        viewModelScope.launch {
            bookmarkDao.insert(
                BookmarkEntity(
                    bookmarkId = "${post.accountId}_${post.chatId}_${post.messageId}",
                    accountId = post.accountId,
                    chatId = post.chatId,
                    messageId = post.messageId,
                    savedAt = System.currentTimeMillis(),
                    savedTextSnapshot = post.text,
                    deletedInTelegram = false,
                )
            )
        }
    }

    fun saveLink(provider: String, url: String, benefit: String, chatId: Long?, messageId: Long?) {
        val accountId = _uiState.value.activeAccountId ?: return
        viewModelScope.launch {
            savedLinkDao.insert(
                SavedLinkEntity(
                    accountId = accountId,
                    provider = provider,
                    url = url,
                    benefit = benefit,
                    sourceChatId = chatId,
                    sourceMessageId = messageId,
                )
            )
        }
    }

    fun selectFolder(folderId: String?) {
        _uiState.value = _uiState.value.copy(selectedFolderId = folderId)
    }

    fun toggleSelection(bookmarkId: String) {
        val current = _uiState.value.selectedBookmarkIds
        _uiState.value = _uiState.value.copy(
            selectedBookmarkIds = if (current.contains(bookmarkId)) current - bookmarkId else current + bookmarkId
        )
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(selectedBookmarkIds = emptySet())
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            bookmarkDao.deleteById(bookmarkId)
        }
    }

    fun deleteSelected() {
        val selected = _uiState.value.selectedBookmarkIds
        viewModelScope.launch {
            selected.forEach { bookmarkDao.deleteById(it) }
            clearSelection()
        }
    }

    fun createFolder(title: String) {
        val accountId = _uiState.value.activeAccountId ?: return
        viewModelScope.launch {
            val folder = BookmarkFolderEntity(
                folderId = UUID.randomUUID().toString(),
                accountId = accountId,
                title = title,
                order = (folders.value.maxOfOrNull { it.order } ?: 0) + 1,
            )
            folderDao.insert(folder)
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            folderDao.deleteById(folderId)
            if (_uiState.value.selectedFolderId == folderId) {
                selectFolder(null)
            }
        }
    }

    fun exportBookmarks(context: Context, uri: Uri, type: ExportType) {
        val items = bookmarks.value.map { b ->
            ExportMessageItem(
                messageId = b.messageId,
                sourceTitle = "Chat #${b.chatId}",
                timestamp = b.savedAt / 1000L,
                text = b.savedTextSnapshot ?: "",
            )
        }

        viewModelScope.launch {
            val res = when (type) {
                ExportType.HTML -> exportManager.exportToHtml(context, uri, items)
                ExportType.MARKDOWN -> exportManager.exportToMarkdown(context, uri, items)
                ExportType.PDF -> exportManager.exportToPdf(context, uri, items)
            }
            when (res) {
                is ExportResult.Success -> _uiState.value = _uiState.value.copy(exportStatus = "Export successful")
                is ExportResult.Error -> _uiState.value = _uiState.value.copy(exportStatus = "Export failed: ${res.message}")
            }
        }
    }
}
