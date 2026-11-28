package com.telegramfeed.core.telegram

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val KEY_ALIAS_PREFIX = "telegram_db_key_"
private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_LENGTH = 128
private const val DB_KEY_SIZE_BYTES = 32

/**
 * Generates and stores TDLib database encryption keys using Android Keystore.
 * Keys are AES-256-GCM wrapped and keyed per accountId.
 */
@Singleton
class TelegramSecurityProvider @Inject constructor() {

    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).also { it.load(null) }
    private val prefs = mutableMapOf<String, ByteArray>() // stores encrypted db keys in-memory (should use EncryptedSharedPreferences in prod)

    /**
     * Returns existing database encryption key for [accountId] or generates a new one.
     * The raw key is AES-256-GCM encrypted under an AndroidKeyStore-managed key before storage.
     */
    fun getOrCreateDatabaseKey(accountId: String): ByteArray {
        val alias = keyAlias(accountId)
        ensureKeyExists(alias)
        val stored = prefs[accountId]
        if (stored != null) {
            return decryptKey(alias, stored)
        }
        // Generate fresh 32-byte database key
        val rawKey = ByteArray(DB_KEY_SIZE_BYTES).also {
            java.security.SecureRandom().nextBytes(it)
        }
        prefs[accountId] = encryptKey(alias, rawKey)
        return rawKey
    }

    /**
     * Deletes the Keystore-managed key and any stored encrypted payload for [accountId].
     */
    fun deleteDatabaseKey(accountId: String) {
        prefs.remove(accountId)
        val alias = keyAlias(accountId)
        if (keyStore.containsAlias(alias)) {
            keyStore.deleteEntry(alias)
        }
    }

    // --------------- private helpers ---------------

    private fun keyAlias(accountId: String) = "$KEY_ALIAS_PREFIX$accountId"

    private fun ensureKeyExists(alias: String) {
        if (!keyStore.containsAlias(alias)) {
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }
    }

    private fun encryptKey(alias: String, rawKey: ByteArray): ByteArray {
        val secretKey = keyStore.getKey(alias, null) as SecretKey
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(rawKey)
        // Store: [iv_length(1 byte)][iv][ciphertext]
        return ByteArray(1 + iv.size + encrypted.size).apply {
            this[0] = iv.size.toByte()
            iv.copyInto(this, destinationOffset = 1)
            encrypted.copyInto(this, destinationOffset = 1 + iv.size)
        }
    }

    private fun decryptKey(alias: String, stored: ByteArray): ByteArray {
        val secretKey = keyStore.getKey(alias, null) as SecretKey
        val ivLen = stored[0].toInt() and 0xFF
        val iv = stored.copyOfRange(1, 1 + ivLen)
        val ciphertext = stored.copyOfRange(1 + ivLen, stored.size)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH, iv))
        return cipher.doFinal(ciphertext)
    }
}
