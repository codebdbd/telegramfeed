package com.telegramfeed.core.model

/**
 * Cached result of a machine-translation request for a single message.
 *
 * The cache is keyed on (accountId, messageKey, sourceHash, targetLang) so that
 * a re-translation is triggered automatically when the source text changes.
 *
 * @property accountId      [Account.localAccountId] for which the translation was
 *                          requested (may influence regional model routing).
 * @property messageKey     Composite key of the translated message.
 * @property sourceHash     Hash of the original [FormattedText.text] at translation
 *                          time (e.g. SHA-256). Used to invalidate the cache when
 *                          a message is edited.
 * @property sourceLang     BCP-47 language tag detected or declared for the source
 *                          text (e.g. "uk", "ru", "en").
 * @property targetLang     BCP-47 language tag of the translation output.
 * @property translatedText Plain-text result returned by the translation engine.
 * @property modelInfo      Opaque string identifying the translation model / version
 *                          used (e.g. "mlkit-translate/17.0.2" or "gemini-flash").
 */
data class TranslationCache(
    val accountId: String,
    val messageKey: MessageKey,
    val sourceHash: String,
    val sourceLang: String,
    val targetLang: String,
    val translatedText: String,
    val modelInfo: String,
)
