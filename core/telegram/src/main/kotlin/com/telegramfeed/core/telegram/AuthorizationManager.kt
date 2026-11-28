package com.telegramfeed.core.telegram

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.drinkless.tdlib.TdApi
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Represents each step of the TDLib authorization state machine.
 */
sealed class AuthStep {
    object Idle : AuthStep()
    object WaitPhone : AuthStep()
    data class WaitCode(val codeInfo: TdApi.AuthenticationCodeInfo? = null) : AuthStep()
    object WaitPassword : AuthStep()
    object Authorized : AuthStep()
    data class Error(val message: String) : AuthStep()
}

/**
 * Drives the TDLib authorization state machine for a single account.
 */
interface AuthorizationManager {
    val state: StateFlow<AuthStep>

    /**
     * Ensures that a [TelegramClient] for [accountId] is created and listening for updates.
     */
    suspend fun ensureClient(accountId: String): TelegramClient

    /**
     * Initiates authorization for [accountId]; observes [TdApi.UpdateAuthorizationState]
     * and handles WaitTdlibParameters automatically.
     */
    suspend fun startAuth(accountId: String)

    suspend fun submitPhone(phone: String)
    suspend fun submitCode(code: String)
    suspend fun submitPassword(password: String)
    suspend fun logOut(accountId: String)
}

@Singleton
class AuthorizationManagerImpl @Inject constructor(
    private val clientManager: TelegramClientManager,
    private val updateHandler: TelegramUpdateHandler,
    @ApplicationContext private val context: Context,
) : AuthorizationManager {

    private val _state = MutableStateFlow<AuthStep>(AuthStep.Idle)
    override val state: StateFlow<AuthStep> = _state.asStateFlow()

    @Volatile private var currentAccountId: String? = "default_account"

    override suspend fun ensureClient(accountId: String): TelegramClient {
        val active = clientManager.getActiveClient(accountId)
        if (active != null) return active
        val dataPath = File(context.filesDir, "tdlib/$accountId").absolutePath
        val newClient = clientManager.getOrCreateClient(accountId, dataPath)
        updateHandler.startListening(accountId, newClient)
        return newClient
    }

    override suspend fun startAuth(accountId: String) {
        currentAccountId = accountId
        _state.value = AuthStep.Idle
        ensureClient(accountId)
    }

    suspend fun onAuthorizationState(accountId: String, authState: TdApi.AuthorizationState) {
        val client = clientManager.getActiveClient(accountId) ?: return

        when (authState) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> {
                val params = TdlibParameters.create(accountId, client.tdlibDataPath)
                try {
                    client.send(params)
                } catch (e: Exception) {
                    _state.value = AuthStep.Error(e.message ?: "TDLib parameter error")
                }
            }

            is TdApi.AuthorizationStateWaitPhoneNumber -> {
                _state.value = AuthStep.WaitPhone
            }

            is TdApi.AuthorizationStateWaitCode -> {
                _state.value = AuthStep.WaitCode(authState.codeInfo)
            }

            is TdApi.AuthorizationStateWaitPassword -> {
                _state.value = AuthStep.WaitPassword
            }

            is TdApi.AuthorizationStateReady -> {
                _state.value = AuthStep.Authorized
            }

            is TdApi.AuthorizationStateLoggingOut,
            is TdApi.AuthorizationStateClosed,
            is TdApi.AuthorizationStateClosing -> {
                _state.value = AuthStep.Idle
                currentAccountId = null
            }

            else -> Unit // other states ignored
        }
    }

    override suspend fun submitPhone(phone: String) {
        val accountId = currentAccountId ?: "default_account"
        val client = ensureClient(accountId)
        val res = client.send(TdApi.SetAuthenticationPhoneNumber(phone, null))
        if (res is TdApi.Error) {
            _state.value = AuthStep.Error(res.message)
            throw TelegramApiException(res.code, res.message)
        }
    }

    override suspend fun submitCode(code: String) {
        val accountId = currentAccountId ?: "default_account"
        val client = ensureClient(accountId)
        val res = client.send(TdApi.CheckAuthenticationCode(code))
        if (res is TdApi.Error) {
            _state.value = AuthStep.Error(res.message)
            throw TelegramApiException(res.code, res.message)
        }
    }

    override suspend fun submitPassword(password: String) {
        val accountId = currentAccountId ?: "default_account"
        val client = ensureClient(accountId)
        val res = client.send(TdApi.CheckAuthenticationPassword(password))
        if (res is TdApi.Error) {
            _state.value = AuthStep.Error(res.message)
            throw TelegramApiException(res.code, res.message)
        }
    }

    override suspend fun logOut(accountId: String) {
        val client = clientManager.getActiveClient(accountId) ?: return
        try {
            client.send(TdApi.LogOut())
        } catch (_: TelegramApiException) {
            // ignore — client will transition to Closed via UpdateAuthorizationState
        } finally {
            clientManager.closeClient(accountId)
            if (currentAccountId == accountId) {
                currentAccountId = null
                _state.value = AuthStep.Idle
            }
        }
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private fun activeClient(): TelegramClient? {
        val id = currentAccountId ?: return null
        return clientManager.getActiveClient(id)
    }
}
