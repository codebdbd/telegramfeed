package com.telegramfeed.core.model

/**
 * Represents a local Telegram account managed by the app.
 *
 * @property localAccountId  Stable UUID assigned by the app on account creation.
 * @property telegramUserId  Telegram user ID returned by TDLib after authorization.
 * @property alias           Optional human-readable label chosen by the user.
 * @property active          Whether this account is currently the foreground account.
 * @property authState       Current TDLib authorization state.
 * @property tdlibDataPath   Absolute path to the TDLib data directory for this account.
 * @property createdAt       Unix epoch millis when the account was first registered locally.
 */
data class Account(
    val localAccountId: String,
    val telegramUserId: Long,
    val alias: String?,
    val active: Boolean,
    val authState: AuthState,
    val tdlibDataPath: String,
    val createdAt: Long,
)

/**
 * Maps the TDLib authorization state machine to a sealed hierarchy so that
 * UI and sync layers can branch exhaustively without string comparisons.
 */
sealed class AuthState {

    /** TDLib client created but no phone number submitted yet. */
    data object Unauthenticated : AuthState()

    /** TDLib is waiting for the user to supply a phone number. */
    data object WaitPhoneNumber : AuthState()

    /** Phone number accepted; waiting for the SMS / call verification code. */
    data object WaitCode : AuthState()

    /** Two-step verification password required. */
    data object WaitPassword : AuthState()

    /** Account is fully authenticated and ready for requests. */
    data object Authorized : AuthState()

    /** A logout has been initiated; account is being torn down. */
    data object LoggingOut : AuthState()

    /** TDLib client is closed; session is no longer usable. */
    data object Closed : AuthState()
}
