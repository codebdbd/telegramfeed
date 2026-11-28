package com.telegramfeed.feature.comments

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.DraftDao
import com.telegramfeed.core.database.entity.DraftEntity
import com.telegramfeed.core.telegram.FetchedMessage
import com.telegramfeed.core.telegram.MessageFetcher
import com.telegramfeed.core.telegram.TelegramClientManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import java.util.UUID
import javax.inject.Inject

data class CommentsUiState(
    val parentMessageText: String = "",
    val comments: List<FetchedMessage> = emptyList(),
    val replyingToCommentId: Long? = null,
    val draftText: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class CommentsViewModel @Inject constructor(
    private val clientManager: TelegramClientManager,
    private val messageFetcher: MessageFetcher,
    private val draftDao: DraftDao,
    private val accountDao: AccountDao,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val chatId: Long = checkNotNull(savedStateHandle["chatId"])
    val messageId: Long = checkNotNull(savedStateHandle["messageId"])

    private val _uiState = MutableStateFlow(CommentsUiState())
    val uiState: StateFlow<CommentsUiState> = _uiState.asStateFlow()

    private var activeAccountId: String? = null

    init {
        loadComments()
    }

    private fun loadComments() {
        viewModelScope.launch {
            val accounts = accountDao.getAll()
            accounts.collect { accList ->
                val active = accList.firstOrNull { it.active } ?: accList.firstOrNull()
                if (active != null) {
                    activeAccountId = active.localAccountId
                    fetchCommentsFromTelegram(active.localAccountId)
                }
            }
        }
    }

    private suspend fun fetchCommentsFromTelegram(accountId: String) {
        _uiState.value = _uiState.value.copy(isLoading = true)
        try {
            val threadMessages = messageFetcher.fetchMessageThreadHistory(
                accountId = accountId,
                chatId = chatId,
                messageId = messageId,
                limit = 50,
            )
            // Oldest on top (reverse list from TDLib if it returns newest first)
            _uiState.value = _uiState.value.copy(
                comments = threadMessages.sortedBy { it.date },
                isLoading = false,
            )
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                error = e.message ?: "Failed to load comments"
            )
        }
    }

    fun setReplyingTo(commentId: Long?) {
        _uiState.value = _uiState.value.copy(replyingToCommentId = commentId)
    }

    fun setDraftText(text: String) {
        _uiState.value = _uiState.value.copy(draftText = text)
    }

    fun sendComment() {
        val accountId = activeAccountId ?: return
        val text = _uiState.value.draftText.trim()
        if (text.isBlank()) return

        val replyToId = _uiState.value.replyingToCommentId ?: messageId
        _uiState.value = _uiState.value.copy(isLoading = true, draftText = "", replyingToCommentId = null)

        viewModelScope.launch {
            val client = clientManager.getActiveClient(accountId)
            if (client == null) {
                saveDraft(accountId, text, replyToId, "No client connection")
                return@launch
            }

            try {
                val inputContent = TdApi.InputMessageText(
                    TdApi.FormattedText(text, emptyArray()),
                    null,
                    false
                )
                val replyTo = TdApi.InputMessageReplyToMessage(replyToId, null, 0)

                val result = client.send(
                    TdApi.SendMessage().apply {
                        this.chatId = chatId
                        this.replyTo = replyTo
                        this.inputMessageContent = inputContent
                    }
                )

                if (result is TdApi.Message) {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                    fetchCommentsFromTelegram(accountId)
                } else {
                    saveDraft(accountId, text, replyToId, "Delivery outcome uncertain")
                }
            } catch (e: Exception) {
                saveDraft(accountId, text, replyToId, e.message ?: "Send comment failed")
            }
        }
    }

    private suspend fun saveDraft(accountId: String, text: String, replyToId: Long?, reason: String) {
        val draft = DraftEntity(
            draftId = UUID.randomUUID().toString(),
            accountId = accountId,
            destinationChatId = chatId,
            replyToMessageId = replyToId,
            threadId = messageId,
            text = text,
            status = "FAILED",
            lastAttempt = System.currentTimeMillis(),
            remoteMessageId = null,
        )
        draftDao.upsert(draft)
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            error = "Comment not sent ($reason). Saved as draft.",
            draftText = text
        )
    }
}
