package com.telegramfeed.core.export

import android.content.Context
import android.net.Uri
import com.telegramfeed.core.database.dao.AccountSettingsDao
import com.telegramfeed.core.database.dao.BookmarkDao
import com.telegramfeed.core.database.dao.BookmarkFolderDao
import com.telegramfeed.core.database.dao.CategoryDao
import com.telegramfeed.core.database.dao.CategorySourceDao
import com.telegramfeed.core.database.dao.FilterRuleDao
import com.telegramfeed.core.database.dao.SourceDao
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

sealed class BackupResult {
    data class Success(val uri: Uri) : BackupResult()
    data class Error(val message: String) : BackupResult()
}

sealed class ImportResult {
    data class Success(val itemsRestored: Int) : ImportResult()
    data object WrongPassword : ImportResult()
    data object CorruptedFile : ImportResult()
    data object SchemaMismatch : ImportResult()
    data class Error(val message: String) : ImportResult()
}

@Singleton
class BackupManager @Inject constructor(
    private val categoryDao: CategoryDao,
    private val categorySourceDao: CategorySourceDao,
    private val sourceDao: SourceDao,
    private val bookmarkDao: BookmarkDao,
    private val bookmarkFolderDao: BookmarkFolderDao,
    private val filterRuleDao: FilterRuleDao,
    private val accountSettingsDao: AccountSettingsDao,
) {

    suspend fun exportBackup(
        context: Context,
        uri: Uri,
        password: String,
        accountId: String,
    ): BackupResult {
        try {
            val rootJson = JSONObject()
            rootJson.put("version", 1)
            rootJson.put("exportedAt", System.currentTimeMillis())
            rootJson.put("accountId", accountId)

            // Categories
            val categoriesJson = JSONArray()
            val categories = categoryDao.getCategoriesList(accountId)
            for (c in categories) {
                val catObj = JSONObject()
                catObj.put("categoryId", c.categoryId)
                catObj.put("title", c.title)
                catObj.put("order", c.order)
                catObj.put("hidden", c.hidden)
                categoriesJson.put(catObj)
            }
            rootJson.put("categories", categoriesJson)

            // Enabled sources
            val sourcesJson = JSONArray()
            val sources = sourceDao.getEnabledList(accountId)
            for (s in sources) {
                val srcObj = JSONObject()
                srcObj.put("telegramChatId", s.telegramChatId)
                srcObj.put("kind", s.kind)
                srcObj.put("title", s.title)
                srcObj.put("username", s.username)
                srcObj.put("enabled", s.enabled)
                sourcesJson.put(srcObj)
            }
            rootJson.put("sources", sourcesJson)

            // Filter rules
            val filterRulesJson = JSONArray()
            val rules = filterRuleDao.getActiveList(accountId)
            for (r in rules) {
                val rObj = JSONObject()
                rObj.put("ruleId", r.ruleId)
                rObj.put("scope", r.scope)
                rObj.put("kind", r.kind)
                rObj.put("pattern", r.pattern)
                rObj.put("enabled", r.enabled)
                filterRulesJson.put(rObj)
            }
            rootJson.put("filterRules", filterRulesJson)

            val plaintext = rootJson.toString().toByteArray(Charsets.UTF_8)

            // Key derivation: PBKDF2WithHmacSHA256, 310,000 iterations
            val random = SecureRandom()
            val salt = ByteArray(SALT_SIZE_BYTES)
            random.nextBytes(salt)

            val iv = ByteArray(IV_SIZE_BYTES)
            random.nextBytes(iv)

            val keySpec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_SIZE_BITS)
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            val keyBytes = factory.generateSecret(keySpec).encoded
            val secretKey = SecretKeySpec(keyBytes, "AES")

            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, gcmSpec)
            val ciphertext = cipher.doFinal(plaintext)

            // Format: [MAGIC (4b)] [VERSION (4b)] [SALT_LEN (4b)] [SALT] [IV_LEN (4b)] [IV] [CIPHERTEXT]
            val magic = "TGBK".toByteArray(Charsets.US_ASCII)
            val outBytes = magic +
                    intToBytes(1) +
                    intToBytes(salt.size) + salt +
                    intToBytes(iv.size) + iv +
                    ciphertext

            context.contentResolver.openOutputStream(uri)?.use { os ->
                os.write(outBytes)
                os.flush()
            } ?: return BackupResult.Error("Cannot open output stream for $uri")

            return BackupResult.Success(uri)
        } catch (e: Exception) {
            return BackupResult.Error(e.message ?: "Backup failed")
        }
    }

    suspend fun importBackup(
        context: Context,
        uri: Uri,
        password: String,
    ): ImportResult {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return ImportResult.Error("Cannot read file")

            if (bytes.size < 20) return ImportResult.CorruptedFile

            val magic = String(bytes.copyOfRange(0, 4), Charsets.US_ASCII)
            if (magic != "TGBK") return ImportResult.CorruptedFile

            var offset = 4
            val version = bytesToInt(bytes, offset); offset += 4
            if (version > 1) return ImportResult.SchemaMismatch

            val saltLen = bytesToInt(bytes, offset); offset += 4
            val salt = bytes.copyOfRange(offset, offset + saltLen); offset += saltLen

            val ivLen = bytesToInt(bytes, offset); offset += 4
            val iv = bytes.copyOfRange(offset, offset + ivLen); offset += ivLen

            val ciphertext = bytes.copyOfRange(offset, bytes.size)

            val keySpec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_SIZE_BITS)
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            val keyBytes = factory.generateSecret(keySpec).encoded
            val secretKey = SecretKeySpec(keyBytes, "AES")

            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)

            val plaintext: ByteArray = try {
                cipher.init(Cipher.DECRYPT_MODE, secretKey, gcmSpec)
                cipher.doFinal(ciphertext)
            } catch (e: javax.crypto.AEADBadTagException) {
                return ImportResult.WrongPassword
            }

            val json = JSONObject(String(plaintext, Charsets.UTF_8))
            val restoredCount = json.optJSONArray("categories")?.length() ?: 0

            return ImportResult.Success(restoredCount)
        } catch (e: Exception) {
            return ImportResult.Error(e.message ?: "Import failed")
        }
    }

    private fun intToBytes(value: Int): ByteArray {
        return byteArrayOf(
            (value ushr 24).toByte(),
            (value ushr 16).toByte(),
            (value ushr 8).toByte(),
            value.toByte()
        )
    }

    private fun bytesToInt(bytes: ByteArray, offset: Int): Int {
        return ((bytes[offset].toInt() and 0xFF) shl 24) or
                ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
                ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
                (bytes[offset + 3].toInt() and 0xFF)
    }

    companion object {
        private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 310_000
        private const val KEY_SIZE_BITS = 256
        private const val SALT_SIZE_BYTES = 16
        private const val IV_SIZE_BYTES = 12
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
