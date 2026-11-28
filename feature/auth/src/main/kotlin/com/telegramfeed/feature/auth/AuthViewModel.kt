package com.telegramfeed.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.telegramfeed.core.model.Account
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Sealed hierarchy representing every possible UI state of the auth flow.
 */
sealed class AuthUiState {
    /** Initial state before any auth step has been started. */
    data object Idle : AuthUiState()

    /** First-run disclaimer about the unofficial Telegram client. */
    data object WelcomeDisclaimer : AuthUiState()

    /** User must enter their phone number. */
    data class WaitPhone(
        val isLoading: Boolean = false,
        val error: String? = null,
    ) : AuthUiState()

    /** User must enter the OTP code sent to their phone. */
    data class WaitCode(
        val phoneNumber: String,
        val codeInfo: String? = null,
        val isLoading: Boolean = false,
        val error: String? = null,
    ) : AuthUiState()

    /** User must enter the two-factor authentication password. */
    data class WaitPassword(
        val hint: String? = null,
        val isLoading: Boolean = false,
        val error: String? = null,
    ) : AuthUiState()

    /** Authentication completed successfully. */
    data object Authorized : AuthUiState()

    /** An unrecoverable error occurred. */
    data class Error(val message: String) : AuthUiState()
}

/**
 * Abstraction over the TDLib authorization state machine.
 * The real implementation lives in core:telegram.
 */
interface AuthorizationManager {
    /** Emits a new [com.telegramfeed.core.model.AuthState] whenever TDLib changes state. */
    val authStateFlow: kotlinx.coroutines.flow.Flow<com.telegramfeed.core.model.AuthState>

    suspend fun setPhoneNumber(phone: String)
    suspend fun checkAuthenticationCode(code: String)
    suspend fun checkAuthenticationPassword(password: String)
    suspend fun reset()
}

/**
 * Repository for persisting/loading [Account] records.
 * The real implementation lives in core:database.
 */
interface AccountRepository {
    suspend fun getActiveAccount(): Account?
    suspend fun upsertAccount(account: Account)
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authorizationManager: AuthorizationManager,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    // The phone number collected in WaitPhone, used by later states
    private var pendingPhone: String = ""

    init {
        // Show the welcome disclaimer on first launch, then sync with TDLib state
        _uiState.value = AuthUiState.WelcomeDisclaimer
        observeAuthState()
    }

    // -------------------------------------------------------------------------
    // Public event handlers
    // -------------------------------------------------------------------------

    /** Called when the user taps "Continue" on the WelcomeDisclaimer screen. */
    fun onDisclaimerAccepted() {
        _uiState.value = AuthUiState.WaitPhone()
    }

    /** Called when the user submits their phone number. */
    fun onPhoneSubmit(phone: String) {
        pendingPhone = phone
        _uiState.value = AuthUiState.WaitPhone(isLoading = true)
        viewModelScope.launch {
            runCatching { authorizationManager.setPhoneNumber(phone) }
                .onFailure { e ->
                    _uiState.value = AuthUiState.WaitPhone(
                        isLoading = false,
                        error = e.message ?: "Unknown error",
                    )
                }
            // Success branch: TDLib will push a new state via authStateFlow
        }
    }

    /** Called when the user submits the OTP code. */
    fun onCodeSubmit(code: String) {
        val current = _uiState.value
        if (current !is AuthUiState.WaitCode) return
        _uiState.value = current.copy(isLoading = true, error = null)
        viewModelScope.launch {
            runCatching { authorizationManager.checkAuthenticationCode(code) }
                .onFailure { e ->
                    _uiState.value = current.copy(
                        isLoading = false,
                        error = e.message ?: "Unknown error",
                    )
                }
        }
    }

    /** Called when the user submits their 2FA password. */
    fun onPasswordSubmit(password: String) {
        val current = _uiState.value
        if (current !is AuthUiState.WaitPassword) return
        _uiState.value = current.copy(isLoading = true, error = null)
        viewModelScope.launch {
            runCatching { authorizationManager.checkAuthenticationPassword(password) }
                .onFailure { e ->
                    _uiState.value = current.copy(
                        isLoading = false,
                        error = e.message ?: "Unknown error",
                    )
                }
        }
    }

    /** Resets the entire auth flow back to phone entry. */
    fun onRetry() {
        viewModelScope.launch {
            runCatching { authorizationManager.reset() }
            pendingPhone = ""
            _uiState.value = AuthUiState.WaitPhone()
        }
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private fun observeAuthState() {
        viewModelScope.launch {
            authorizationManager.authStateFlow.collect { state ->
                if (state is com.telegramfeed.core.model.AuthState.Authorized) {
                    val existing = accountRepository.getActiveAccount()
                    val accountId = existing?.localAccountId ?: "default_account"
                    accountRepository.upsertAccount(
                        Account(
                            localAccountId = accountId,
                            telegramUserId = existing?.telegramUserId ?: 0L,
                            alias = pendingPhone.ifBlank { existing?.alias ?: "Telegram Account" },
                            active = true,
                            authState = com.telegramfeed.core.model.AuthState.Authorized,
                            tdlibDataPath = existing?.tdlibDataPath ?: "tdlib/$accountId",
                            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        )
                    )
                }
                _uiState.value = state.toUiState()
            }
        }
    }

    private fun com.telegramfeed.core.model.AuthState.toUiState(): AuthUiState = when (this) {
        is com.telegramfeed.core.model.AuthState.Unauthenticated -> AuthUiState.WaitPhone()
        is com.telegramfeed.core.model.AuthState.WaitPhoneNumber -> AuthUiState.WaitPhone()
        is com.telegramfeed.core.model.AuthState.WaitCode -> AuthUiState.WaitCode(
            phoneNumber = pendingPhone,
            codeInfo = null,
        )
        is com.telegramfeed.core.model.AuthState.WaitPassword -> AuthUiState.WaitPassword()
        is com.telegramfeed.core.model.AuthState.Authorized -> AuthUiState.Authorized
        else -> AuthUiState.WaitPhone()
    }
}
