package com.telegramfeed.core.database.entity

import androidx.room.Entity

@Entity(
    tableName = "read_progress",
    primaryKeys = ["accountId", "chatId", "messageId"],
)
data class ReadProgressEntity(
    val accountId: String,
    val chatId: Long,
    val messageId: Long,
    val localRead: Boolean,
    val viewedAt: Long?,
    val manualOverride: Boolean,
    val anchorOffset: Int?,
)
