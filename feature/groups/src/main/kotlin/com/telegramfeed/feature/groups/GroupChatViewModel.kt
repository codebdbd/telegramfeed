package com.telegramfeed.feature.groups

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.DraftDao
import com.telegramfeed.core.database.dao.MessageDao
import com.telegramfeed.core.database.dao.SourceDao
import com.telegramfeed.core.database.entity.DraftEntity
import com.telegramfeed.core.database.entity.MessageEntity
import com.telegramfeed.core.database.entity.SourceEntity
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

data class GroupChatUiState(
    val group: SourceEntity? = null,
    val messages: List<MessageEntity> = emptyList(),
    val replyingToMessage: MessageEntity? = null,
    val draftText: String = "",
    val isLoading: Boolean = false,
    val canSend: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class GroupChatViewModel @Inject constructor(
    private val sourceDao: SourceDao,
    private val messageDao: MessageDao,
    private val draftDao: DraftDao,
    private val accountDao: AccountDao,
    private val clientManager: TelegramClientManager,
    private val messageFetcher: MessageFetcher,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val chatId: Long = checkNotNull(savedStateHandle["chatId"])
    private val _uiState = MutableStateFlow(GroupChatUiState())
    val uiState: StateFlow<GroupChatUiState> = _uiState.asStateFlow()

    private var currentAccountId: String? = null

    init {
        loadGroupAndMessages()
    }

    private fun loadGroupAndMessages() {
        viewModelScope.launch {
            val accounts = accountDao.getAll()
            accounts.collect { accList ->
                val active = accList.firstOrNull { it.active } ?: accList.firstOrNull()
                if (active != null) {
                    currentAccountId = active.localAccountId
                    sourceDao.getAll(active.localAccountId).collect { sources ->
                        val group = sources.firstOrNull { it.telegramChatId == chatId }
                        _uiState.value = _uiState.value.copy(group = group)
                    }
                }
            }
        }

        viewModelScope.launch {
            if (currentAccountId != null) {
                messageDao.getForSource(currentAccountId!!, chatId).collect { msgList ->
                    _uiState.value = _uiState.value.copy(messages = msgList)
                }
            }
        }
    }

    fun setReplyingTo(message: MessageEntity?) {
        _uiState.value = _uiState.value.copy(replyingToMessage = message)
    }

    fun setDraftText(text: String) {
        _uiState.value = _uiState.value.copy(draftText = text)
    }

    fun sendMessage() {
        val accountId = currentAccountId ?: return
        val text = _uiState.value.draftText.trim()
        if (text.isBlank()) return

        val replyToId = _uiState.value.replyingToMessage?.messageId
        _uiState.value = _uiState.value.copy(isLoading = true, draftText = "", replyingToMessage = null)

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
                val replyTo = if (replyToId != null) TdApi.InputMessageReplyToMessage(replyToId, null, 0) else null

                val result = client.send(
                    TdApi.SendMessage().apply {
                        this.chatId = chatId
                        this.replyTo = replyTo
                        this.inputMessageContent = inputContent
                    }
                )

                if (result is TdApi.Message) {
                    // Message successfully queued in TDLib
                    _uiState.value = _uiState.value.copy(isLoading = false)
                } else {
                    // Unknown or error outcome: DO NOT AUTO-RESEND, save as draft!
                    saveDraft(accountId, text, replyToId, "Delivery outcome uncertain")
                }
            } catch (e: Exception) {
                // Save draft on failure
                saveDraft(accountId, text, replyToId, e.message ?: "Send failed")
            }
        }
    }

    private suspend fun saveDraft(accountId: String, text: String, replyToId: Long?, errorReason: String) {
        val draft = DraftEntity(
            draftId = UUID.randomUUID().toString(),
            accountId = accountId,
            destinationChatId = chatId,
            replyToMessageId = replyToId,
            threadId = null,
            text = text,
            status = "FAILED",
            lastAttempt = System.currentTimeMillis(),
            remoteMessageId = null,
        )
        draftDao.upsert(draft)
        _uiState.value = _uiState.value.copy(
            isLoading = false,
            error = "Message not sent ($errorReason). Saved as draft.",
            draftText = text
        )
    }
}
