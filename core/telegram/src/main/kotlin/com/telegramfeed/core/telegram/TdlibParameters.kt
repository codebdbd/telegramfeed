package com.telegramfeed.core.telegram

import android.os.Build
import org.drinkless.tdlib.TdApi
import java.util.Locale

/**
 * Builds TdApi.SetTdlibParameters for a given account.
 * API credentials must be supplied via BuildConfig at compile time.
 */
object TdlibParameters {

    fun create(accountId: String, dataPath: String): TdApi.SetTdlibParameters {
        return TdApi.SetTdlibParameters().apply {
            useTestDc = false
            databaseDirectory = dataPath
            filesDirectory = "$dataPath/files"
            databaseEncryptionKey = ByteArray(0)
            useFileDatabase = true
            useChatInfoDatabase = true
            useMessageDatabase = true
            useSecretChats = false
            apiId = BuildConfig.TELEGRAM_API_ID
            apiHash = BuildConfig.TELEGRAM_API_HASH
            systemLanguageCode = Locale.getDefault().language.ifEmpty { "en" }
            deviceModel = Build.MODEL
            systemVersion = Build.VERSION.RELEASE ?: ""
            applicationVersion = "0.1.0"
        }
    }
}
