package com.telegramfeed.feature.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.CategoryDao
import com.telegramfeed.core.database.dao.SavedLinkDao
import com.telegramfeed.core.database.entity.CategoryEntity
import com.telegramfeed.core.database.entity.SavedLinkEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class FeedSortOrder {
    NEWEST_FIRST, // От новых к старым (по умолчанию)
    OLDEST_FIRST, // Хронологически (от старых к новым)
}

data class FeedUiState(
    val selectedCategoryId: String? = null,
    val showRead: Boolean = false,
    val sortOrder: FeedSortOrder = FeedSortOrder.NEWEST_FIRST,
    val isLoading: Boolean = false,
    val activeAccountId: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FeedViewModel @Inject constructor(
    private val feedRepository: FeedRepository,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val savedLinkDao: SavedLinkDao,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private val activeAccount = accountDao.getAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val categories: StateFlow<List<CategoryEntity>> = activeAccount.flatMapLatest { accounts ->
        val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
        if (active != null) {
            categoryDao.getCategoriesForAccount(active.localAccountId)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val posts: StateFlow<List<FeedPost>> = combineParameters()

    private var initialSyncTriggered = false

    private fun combineParameters(): StateFlow<List<FeedPost>> {
        return kotlinx.coroutines.flow.combine(
            activeAccount,
            _uiState,
        ) { accounts, state ->
            val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
            val accId = active?.localAccountId ?: "default_account"
            if (_uiState.value.activeAccountId != accId) {
                _uiState.value = _uiState.value.copy(activeAccountId = accId)
            }
            if (!initialSyncTriggered) {
                initialSyncTriggered = true
                feedRepository.refresh(accId)
            }
            data class FeedParams(
                val accountId: String,
                val categoryId: String?,
                val showRead: Boolean,
                val sortOrder: FeedSortOrder,
            )
            FeedParams(accId, state.selectedCategoryId, state.showRead, state.sortOrder)
        }.flatMapLatest { params ->
            feedRepository.getFeed(
                accountId = params.accountId,
                categoryId = params.categoryId,
                showRead = params.showRead,
                sortOrder = params.sortOrder,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )
    }

    fun selectCategory(categoryId: String?) {
        _uiState.value = _uiState.value.copy(selectedCategoryId = categoryId)
    }

    fun toggleShowRead() {
        _uiState.value = _uiState.value.copy(showRead = !_uiState.value.showRead)
    }

    fun toggleSortOrder() {
        val newOrder = if (_uiState.value.sortOrder == FeedSortOrder.NEWEST_FIRST) {
            FeedSortOrder.OLDEST_FIRST
        } else {
            FeedSortOrder.NEWEST_FIRST
        }
        _uiState.value = _uiState.value.copy(sortOrder = newOrder)
    }

    fun toggleBookmark(post: FeedPost) {
        val accountId = _uiState.value.activeAccountId ?: return
        viewModelScope.launch {
            feedRepository.toggleBookmark(
                accountId = accountId,
                chatId = post.chatId,
                messageId = post.messageId,
                current = post.isBookmarked,
                textSnapshot = post.text,
            )
        }
    }

    fun toggleRead(post: FeedPost) {
        setRead(post, !post.isRead)
    }

    fun setRead(post: FeedPost, read: Boolean) {
        val accountId = _uiState.value.activeAccountId ?: return
        viewModelScope.launch {
            feedRepository.markRead(
                accountId = accountId,
                chatId = post.chatId,
                messageId = post.messageId,
                read = read,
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

    fun refresh() {
        val accountId = _uiState.value.activeAccountId ?: return
        feedRepository.refresh(accountId)
    }
}
