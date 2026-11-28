package com.telegramfeed.core.database.entity

import androidx.room.Entity

@Entity(
    tableName = "sync_cursors",
    primaryKeys = ["accountId", "sourceId"],
)
data class SyncCursorEntity(
    val accountId: String,
    val sourceId: Long,
    val newestSeenId: Long?,
    val oldestLoadedId: Long?,
    val lastReconciledAt: Long?,
    val status: String,
    val retryAfter: Long?,
)
