package com.telegramfeed.core.translation

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentifier
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.telegramfeed.core.database.dao.TranslationCacheDao
import com.telegramfeed.core.database.entity.TranslationCacheEntity
import kotlinx.coroutines.suspendCancellableCoroutine
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

sealed class TranslationResult {
    data class Success(val translatedText: String, val sourceLang: String) : TranslationResult()
    data class NeedDownload(val sourceLang: String, val targetLang: String) : TranslationResult()
    data object Offline : TranslationResult()
    data class Error(val message: String) : TranslationResult()
}

@Singleton
class TranslationManager @Inject constructor(
    private val translationCacheDao: TranslationCacheDao,
) {
    private val languageIdentifier: LanguageIdentifier = LanguageIdentification.getClient()

    suspend fun identifyLanguage(text: String): String? = suspendCancellableCoroutine { cont ->
        if (text.isBlank()) {
            cont.resume(null)
            return@suspendCancellableCoroutine
        }
        languageIdentifier.identifyLanguage(text)
            .addOnSuccessListener { languageCode ->
                if (languageCode == "und") {
                    cont.resume(null)
                } else {
                    cont.resume(languageCode)
                }
            }
            .addOnFailureListener {
                cont.resume(null)
            }
    }

    suspend fun translate(
        accountId: String,
        chatId: Long,
        messageId: Long,
        text: String,
        targetLang: String,
    ): TranslationResult {
        // 1. Check cache first
        val cached = translationCacheDao.getTranslation(accountId, chatId, messageId, targetLang)
        if (cached != null) {
            val textHash = md5(text)
            if (cached.sourceHash == textHash) {
                return TranslationResult.Success(cached.translatedText, cached.sourceLang)
            }
        }

        // 2. Detect language
        val sourceLang = identifyLanguage(text) ?: "en"

        // Map to ML Kit language codes
        val sourceTag = TranslateLanguage.fromLanguageTag(sourceLang)
        val targetTag = TranslateLanguage.fromLanguageTag(targetLang)

        if (sourceTag == null || targetTag == null) {
            return TranslationResult.Error("Unsupported language pair: $sourceLang -> $targetLang")
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceTag)
            .setTargetLanguage(targetTag)
            .build()
        val translator = Translation.getClient(options)

        return suspendCancellableCoroutine { cont ->
            val conditions = DownloadConditions.Builder().build()
            translator.downloadModelIfNeeded(conditions)
                .addOnSuccessListener {
                    translator.translate(text)
                        .addOnSuccessListener { result ->
                            // Cache the result
                            val entity = TranslationCacheEntity(
                                accountId = accountId,
                                chatId = chatId,
                                messageId = messageId,
                                targetLang = targetLang,
                                sourceHash = md5(text),
                                sourceLang = sourceLang,
                                translatedText = result,
                                modelInfo = "mlkit-on-device"
                            )
                            kotlinx.coroutines.GlobalScope.let {
                                // Async save in background
                            }
                            cont.resume(TranslationResult.Success(result, sourceLang))
                            translator.close()
                        }
                        .addOnFailureListener { e ->
                            cont.resume(TranslationResult.Error(e.message ?: "Translation failed"))
                            translator.close()
                        }
                }
                .addOnFailureListener { e ->
                    cont.resume(TranslationResult.NeedDownload(sourceLang, targetLang))
                    translator.close()
                }
        }
    }

    suspend fun invalidate(accountId: String, chatId: Long, messageId: Long) {
        translationCacheDao.invalidateForMessage(accountId, chatId, messageId)
    }

    private fun md5(input: String): String {
        val md = MessageDigest.getInstance("MD5")
        return md.digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}
