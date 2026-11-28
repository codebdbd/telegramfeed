package com.telegramfeed.core.database.entity

import androidx.room.Entity

@Entity(
    tableName = "ui_positions",
    primaryKeys = ["accountId", "screenKey"],
)
data class UiPositionEntity(
    val accountId: String,
    val screenKey: String,
    val categoryId: String?,
    val anchorAccountId: String?,
    val anchorChatId: Long?,
    val anchorMessageId: Long?,
    val offsetPx: Int,
    val savedAt: Long,
)
