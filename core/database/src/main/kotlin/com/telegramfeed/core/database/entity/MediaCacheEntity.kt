package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "media_cache",
    indices = [Index(value = ["accountId", "lastAccess"])],
)
data class MediaCacheEntity(
    @PrimaryKey val telegramFileRef: String,
    val accountId: String,
    val localPath: String,
    val bytes: Long,
    val lastAccess: Long,
    val protected_: Boolean,
    val cachedAt: Long,
)
