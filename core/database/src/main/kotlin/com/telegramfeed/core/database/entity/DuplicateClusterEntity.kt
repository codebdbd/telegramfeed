package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "duplicate_clusters")
data class DuplicateClusterEntity(
    @PrimaryKey val clusterId: String,
    val accountId: String,
    val canonicalAccountId: String,
    val canonicalChatId: Long,
    val canonicalMessageId: Long,
    val exactFingerprint: String,
)
