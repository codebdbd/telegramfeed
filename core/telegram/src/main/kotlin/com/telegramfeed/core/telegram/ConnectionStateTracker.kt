package com.telegramfeed.core.telegram

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tracks the most-recent [TdApi.UpdateConnectionState] from TDLib.
 */
enum class ConnectionState {
    CONNECTING,
    CONNECTED,
    UPDATING,
    WAITING_FOR_NETWORK,
    CONNECTING_TO_PROXY,
}

@Singleton
class ConnectionStateTracker @Inject constructor() {

    private val _connectionState = MutableStateFlow(ConnectionState.CONNECTING)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    /**
     * Called by [TelegramUpdateHandler] whenever a [TdApi.UpdateConnectionState] arrives.
     */
    fun onConnectionStateUpdate(update: TdApi.UpdateConnectionState) {
        _connectionState.value = when (update.state) {
            is TdApi.ConnectionStateConnecting -> ConnectionState.CONNECTING
            is TdApi.ConnectionStateReady -> ConnectionState.CONNECTED
            is TdApi.ConnectionStateUpdating -> ConnectionState.UPDATING
            is TdApi.ConnectionStateWaitingForNetwork -> ConnectionState.WAITING_FOR_NETWORK
            is TdApi.ConnectionStateConnectingToProxy -> ConnectionState.CONNECTING_TO_PROXY
            else -> ConnectionState.CONNECTING
        }
    }
}
