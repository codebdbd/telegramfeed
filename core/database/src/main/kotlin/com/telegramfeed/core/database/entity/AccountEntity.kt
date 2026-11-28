package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val localAccountId: String,
    val telegramUserId: Long,
    val alias: String?,
    val active: Boolean,
    val authState: String,
    val tdlibDataPath: String,
    val createdAt: Long,
)
