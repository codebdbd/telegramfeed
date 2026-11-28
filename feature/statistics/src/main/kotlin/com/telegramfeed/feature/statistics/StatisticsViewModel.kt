package com.telegramfeed.feature.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.database.dao.AccountDao
import com.telegramfeed.core.database.dao.MessageDao
import com.telegramfeed.core.database.dao.ReadProgressDao
import com.telegramfeed.core.database.dao.SourceDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class StatsPeriod { DAY, WEEK, MONTH }

data class ChannelStat(
    val title: String,
    val totalReceived: Int,
    val readCount: Int,
    val readRate: Float,
)

data class StatisticsUiState(
    val period: StatsPeriod = StatsPeriod.WEEK,
    val totalReceived: Int = 0,
    val totalRead: Int = 0,
    val totalUnread: Int = 0,
    val readRatePercent: Int = 0,
    val channelStats: List<ChannelStat> = emptyList(),
    val isPartialData: Boolean = false,
)

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val messageDao: MessageDao,
    private val readProgressDao: ReadProgressDao,
    private val sourceDao: SourceDao,
    private val accountDao: AccountDao,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StatisticsUiState())
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    init {
        loadStatistics()
    }

    fun setPeriod(period: StatsPeriod) {
        _uiState.value = _uiState.value.copy(period = period)
        loadStatistics()
    }

    private fun loadStatistics() {
        viewModelScope.launch {
            accountDao.getAll().collect { accounts ->
                val active = accounts.firstOrNull { it.active } ?: accounts.firstOrNull() ?: return@collect
                val accountId = active.localAccountId

                val periodDurationMs = when (_uiState.value.period) {
                    StatsPeriod.DAY -> 24L * 60L * 60L * 1000L
                    StatsPeriod.WEEK -> 7L * 24L * 60L * 60L * 1000L
                    StatsPeriod.MONTH -> 30L * 24L * 60L * 60L * 1000L
                }
                val fromTime = (System.currentTimeMillis() - periodDurationMs) / 1000L

                combine(
                    messageDao.getMessages(accountId, fromTime, Long.MAX_VALUE, 5000),
                    readProgressDao.getAllForAccount(accountId),
                    sourceDao.getAll(accountId),
                ) { messages, readList, sources ->
                    val readSet = readList.filter { it.localRead }.map { "${it.chatId}_${it.messageId}" }.toSet()
                    val sourceMap = sources.associateBy { it.telegramChatId }

                    val total = messages.size
                    val read = messages.count { readSet.contains("${it.chatId}_${it.messageId}") }
                    val unread = total - read
                    val rate = if (total > 0) ((read.toFloat() / total) * 100).toInt() else 0

                    val statsBySource = messages.groupBy { it.chatId }.map { (chatId, msgs) ->
                        val srcTitle = sourceMap[chatId]?.title ?: "Chat #$chatId"
                        val srcRead = msgs.count { readSet.contains("${it.chatId}_${it.messageId}") }
                        ChannelStat(
                            title = srcTitle,
                            totalReceived = msgs.size,
                            readCount = srcRead,
                            readRate = if (msgs.isNotEmpty()) srcRead.toFloat() / msgs.size else 0f,
                        )
                    }.sortedByDescending { it.totalReceived }

                    _uiState.value = _uiState.value.copy(
                        totalReceived = total,
                        totalRead = read,
                        totalUnread = unread,
                        readRatePercent = rate,
                        channelStats = statsBySource,
                        isPartialData = total < 10,
                    )
                }.collect {}
            }
        }
    }
}
