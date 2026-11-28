package com.telegramfeed.feature.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.SourceDao
import com.telegramfeed.core.database.entity.SourceEntity
import com.telegramfeed.core.model.SourceKind
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GroupsListViewModel @Inject constructor(
    private val sourceDao: SourceDao,
    private val accountDao: AccountDao,
) : ViewModel() {

    private val activeAccount = accountDao.getAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val groups: StateFlow<List<SourceEntity>> = activeAccount.flatMapLatest { accounts ->
        val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull()
        if (active != null) {
            sourceDao.getAll(active.localAccountId).map { list ->
                list.filter { it.kind == SourceKind.GROUP.name }
            }
        } else {
            flowOf(emptyList())
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )
}
