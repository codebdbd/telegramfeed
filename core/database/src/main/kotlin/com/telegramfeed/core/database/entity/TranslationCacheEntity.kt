package com.telegramfeed.core.database.entity

import androidx.room.Entity

@Entity(
    tableName = "translation_cache",
    primaryKeys = ["accountId", "chatId", "messageId", "targetLang"],
)
data class TranslationCacheEntity(
    val accountId: String,
    val chatId: Long,
    val messageId: Long,
    val targetLang: String,
    val sourceHash: String,
    val sourceLang: String,
    val translatedText: String,
    val modelInfo: String,
)
