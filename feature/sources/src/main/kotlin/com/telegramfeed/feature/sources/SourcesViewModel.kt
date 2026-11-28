package com.telegramfeed.feature.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.CategoryDao
import com.telegramfeed.core.database.dao.CategorySourceDao
import com.telegramfeed.core.database.dao.SourceDao
import com.telegramfeed.core.database.entity.AccountEntity
import com.telegramfeed.core.database.entity.CategoryEntity
import com.telegramfeed.core.database.entity.CategorySourceEntity
import com.telegramfeed.core.database.entity.SourceEntity
import com.telegramfeed.core.sync.SyncManager
import com.telegramfeed.core.telegram.DiscoveryProgress
import com.telegramfeed.core.telegram.SourceDiscoveryService
import com.telegramfeed.core.telegram.TelegramClientManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class SourceFilter { ALL, ENABLED, DISABLED, NEW }
enum class SourceSort { NAME, ACTIVITY }

data class SourcesUiState(
    val filter: SourceFilter = SourceFilter.ALL,
    val sort: SourceSort = SourceSort.NAME,
    val searchQuery: String = "",
    val selectedIds: Set<Long> = emptySet(),
    val isDiscovering: Boolean = false,
    val discoveryProgressCount: Int = 0,
    val activeAccountId: String? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SourcesViewModel @Inject constructor(
    private val sourceDao: SourceDao,
    private val categoryDao: CategoryDao,
    private val categorySourceDao: CategorySourceDao,
    private val accountDao: AccountDao,
    private val discoveryService: SourceDiscoveryService,
    private val clientManager: TelegramClientManager,
    private val syncManager: SyncManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SourcesUiState())
    val uiState: StateFlow<SourcesUiState> = _uiState.asStateFlow()

    private val activeAccountIdFlow: Flow<String> = accountDao.getAll()
        .map { accounts ->
            val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
            active?.localAccountId ?: "default_account"
        }
        .distinctUntilChanged()

    private val activeAccount = accountDao.getAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private var initialDiscoveryTriggered = false

    val sources: StateFlow<List<SourceEntity>> = activeAccountIdFlow
        .flatMapLatest { accountId ->
            sourceDao.getAll(accountId)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    init {
        viewModelScope.launch {
            // Ensure account record exists if TDLib session was already authenticated before DB persistence fix
            val existingAccounts = accountDao.getAll().firstOrNull() ?: emptyList()
            if (existingAccounts.isEmpty() && clientManager.getActiveClient("default_account") != null) {
                accountDao.upsert(
                    AccountEntity(
                        localAccountId = "default_account",
                        telegramUserId = 0L,
                        alias = "Telegram Account",
                        active = true,
                        authState = "Authorized",
                        tdlibDataPath = "tdlib/default_account",
                        createdAt = System.currentTimeMillis(),
                    )
                )
            }
        }

        viewModelScope.launch {
            activeAccountIdFlow.collect { accId ->
                _uiState.value = _uiState.value.copy(activeAccountId = accId)
                if (!initialDiscoveryTriggered) {
                    val existing = sourceDao.getAllList(accId)
                    if (existing.isEmpty() && !_uiState.value.isDiscovering) {
                        initialDiscoveryTriggered = true
                        startDiscovery(accId)
                    } else if (existing.isNotEmpty()) {
                        initialDiscoveryTriggered = true
                    }
                }
            }
        }
    }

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

    fun setFilter(filter: SourceFilter) {
        _uiState.value = _uiState.value.copy(filter = filter)
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun toggleSource(chatId: Long, currentEnabled: Boolean) {
        val accountId = _uiState.value.activeAccountId ?: "default_account"
        val newEnabled = !currentEnabled
        viewModelScope.launch {
            sourceDao.updateEnabled(accountId, chatId, newEnabled)
            sourceDao.updateIsNew(accountId, chatId, false)
            if (newEnabled) {
                runCatching { syncManager.syncSource(accountId, chatId) }
            }
        }
    }

    fun toggleSelection(chatId: Long) {
        val current = _uiState.value.selectedIds
        _uiState.value = _uiState.value.copy(
            selectedIds = if (current.contains(chatId)) current - chatId else current + chatId
        )
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(selectedIds = emptySet())
    }

    fun enableSelected(enable: Boolean) {
        val accountId = _uiState.value.activeAccountId ?: "default_account"
        val selected = _uiState.value.selectedIds
        viewModelScope.launch {
            selected.forEach { chatId ->
                sourceDao.updateEnabled(accountId, chatId, enable)
                sourceDao.updateIsNew(accountId, chatId, false)
            }
            clearSelection()
            if (enable) {
                syncManager.triggerSync(accountId)
            }
        }
    }

    fun assignCategoriesToSelected(categoryIds: Set<String>) {
        val accountId = _uiState.value.activeAccountId ?: "default_account"
        val selected = _uiState.value.selectedIds
        viewModelScope.launch {
            selected.forEach { chatId ->
                categoryIds.forEach { catId ->
                    categorySourceDao.insert(
                        CategorySourceEntity(
                            accountId = accountId,
                            categoryId = catId,
                            chatId = chatId,
                        )
                    )
                }
            }
            clearSelection()
        }
    }

    fun createCategory(title: String) {
        val accountId = _uiState.value.activeAccountId ?: "default_account"
        viewModelScope.launch {
            val entity = CategoryEntity(
                categoryId = UUID.randomUUID().toString(),
                accountId = accountId,
                title = title,
                order = (categories.value.maxOfOrNull { it.order } ?: 0) + 1,
                hidden = false,
            )
            categoryDao.insert(entity)
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            categoryDao.deleteById(categoryId)
            categorySourceDao.deleteForCategory(categoryId)
        }
    }

    fun startDiscovery(targetAccountId: String? = null) {
        val accountId = targetAccountId ?: _uiState.value.activeAccountId ?: "default_account"
        _uiState.value = _uiState.value.copy(isDiscovering = true, errorMessage = null)

        viewModelScope.launch {
            // Ensure account exists in DB so all screens can query by activeAccountId
            val existingAccounts = accountDao.getAll().firstOrNull() ?: emptyList()
            if (existingAccounts.none { it.localAccountId == accountId }) {
                accountDao.upsert(
                    AccountEntity(
                        localAccountId = accountId,
                        telegramUserId = 0L,
                        alias = "Telegram Account",
                        active = true,
                        authState = "Authorized",
                        tdlibDataPath = "tdlib/$accountId",
                        createdAt = System.currentTimeMillis(),
                    )
                )
            }

            val existingSourcesMap = sourceDao.getAllList(accountId).associateBy { it.telegramChatId }

            discoveryService.discoverSources(accountId).collect { progress ->
                when (progress) {
                    is DiscoveryProgress.Loading -> {
                        _uiState.value = _uiState.value.copy(discoveryProgressCount = progress.foundCount)
                    }
                    is DiscoveryProgress.Complete -> {
                        val entities = (progress.channels + progress.groups).map { disc ->
                            val prev = existingSourcesMap[disc.chatId]
                            SourceEntity(
                                accountId = accountId,
                                telegramChatId = disc.chatId,
                                kind = disc.kind.name,
                                title = disc.title,
                                username = disc.username ?: prev?.username,
                                avatarRef = disc.avatarPath ?: prev?.avatarRef,
                                description = disc.description ?: prev?.description,
                                enabled = prev?.enabled ?: false,
                                isNew = prev?.isNew ?: true,
                                accessState = "AVAILABLE",
                                lastSyncAt = prev?.lastSyncAt,
                                lastSyncCursor = prev?.lastSyncCursor,
                            )
                        }
                        sourceDao.upsertAll(entities)
                        _uiState.value = _uiState.value.copy(isDiscovering = false)
                    }
                    is DiscoveryProgress.Error -> {
                        _uiState.value = _uiState.value.copy(
                            isDiscovering = false,
                            errorMessage = progress.message,
                        )
                    }
                }
            }
        }
    }
}
