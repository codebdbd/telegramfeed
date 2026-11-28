package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "messages",
    primaryKeys = ["accountId", "chatId", "messageId"],
    indices = [
        Index(value = ["accountId", "chatId", "publishedAt", "messageId"]),
        Index(value = ["accountId", "publishedAt"]),
    ],
)
data class MessageEntity(
    val accountId: String,
    val chatId: Long,
    val messageId: Long,
    val publishedAt: Long,
    val editedAt: Long?,
    val kind: String,
    /** JSON-encoded FormattedText */
    val formattedText: String,
    /** JSON-encoded list of MediaRef */
    val mediaRefs: String,
    /** JSON-encoded ForwardedOrigin, nullable */
    val forwardedOrigin: String?,
    val pinned: Boolean,
    val deletedAt: Long?,
    val cacheState: String,
)
