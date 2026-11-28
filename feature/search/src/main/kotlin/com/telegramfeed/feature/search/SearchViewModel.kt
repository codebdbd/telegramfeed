package com.telegramfeed.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.MessageDao
import com.telegramfeed.core.database.entity.MessageEntity
import com.telegramfeed.core.telegram.MessageFetcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val results: List<MessageEntity> = emptyList(),
    val isLoading: Boolean = false,
    val selectedChannelId: Long? = null,
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val messageDao: MessageDao,
    private val messageFetcher: MessageFetcher,
    private val accountDao: AccountDao,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var activeAccountId: String? = null

    init {
        viewModelScope.launch {
            accountDao.getAll().collect { accounts ->
                val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
                activeAccountId = active?.localAccountId
            }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(query = query)
        searchJob?.cancel()
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(results = emptyList(), isLoading = false)
            return
        }

        searchJob = viewModelScope.launch {
            delay(300) // Debounce 300ms
            performSearch(query)
        }
    }

    private suspend fun performSearch(query: String) {
        val accountId = activeAccountId ?: return
        _uiState.value = _uiState.value.copy(isLoading = true)

        try {
            // 1. Local FTS
            val localResults = messageDao.searchFts(query)

            // 2. Remote Telegram search
            val remoteMessages = messageFetcher.searchMessages(
                accountId = accountId,
                query = query,
                chatId = _uiState.value.selectedChannelId,
                limit = 30,
            )

            val remoteEntities = remoteMessages.map { rm ->
                MessageEntity(
                    accountId = accountId,
                    chatId = rm.chatId,
                    messageId = rm.messageId,
                    publishedAt = rm.date,
                    editedAt = null,
                    kind = "POST",
                    formattedText = rm.text,
                    mediaRefs = rm.mediaUrls.joinToString(","),
                    forwardedOrigin = rm.forwardOrigin,
                    pinned = rm.isPinned,
                    deletedAt = null,
                    cacheState = "SEARCH",
                )
            }

            // Deduplicate by (chatId, messageId)
            val combined = (localResults + remoteEntities)
                .distinctBy { "${it.chatId}_${it.messageId}" }
                .sortedByDescending { it.publishedAt }

            _uiState.value = _uiState.value.copy(results = combined, isLoading = false)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }
}
