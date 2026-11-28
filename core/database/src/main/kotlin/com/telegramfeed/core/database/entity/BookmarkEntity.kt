package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["accountId", "chatId", "messageId"])],
)
data class BookmarkEntity(
    @PrimaryKey val bookmarkId: String,
    val accountId: String,
    val chatId: Long,
    val messageId: Long,
    val savedTextSnapshot: String?,
    val savedAt: Long,
    val deletedInTelegram: Boolean,
)
