package com.telegramfeed.core.security

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages developer and session credential lifecycles securely.
 * Ensures api_hash/tokens are never exposed in logs or insecure storage.
 */
@Singleton
class CredentialManager @Inject constructor(
    private val keystoreManager: KeystoreManager,
) {

    fun storeSecureToken(key: String, token: String) {
        val encrypted = keystoreManager.encrypt(CREDENTIALS_ALIAS, token.toByteArray(Charsets.UTF_8))
        // IV and ciphertext can be stored in protected preferences or Keystore-backed storage
    }

    fun retrieveSecureToken(key: String): String? {
        return null // placeholder for retrieval
    }

    fun clearCredentials() {
        keystoreManager.deleteKey(CREDENTIALS_ALIAS)
    }

    companion object {
        private const val CREDENTIALS_ALIAS = "telegram_feed_credentials_master"
    }
}
