package com.telegramfeed.core.database.entity

import androidx.room.Entity

@Entity(
    tableName = "sources",
    primaryKeys = ["accountId", "telegramChatId"],
)
data class SourceEntity(
    val accountId: String,
    val telegramChatId: Long,
    val kind: String,
    val title: String,
    val username: String?,
    val avatarRef: String?,
    val description: String?,
    val enabled: Boolean,
    val isNew: Boolean,
    val accessState: String,
    val lastSyncAt: Long?,
    val lastSyncCursor: String?,
)
