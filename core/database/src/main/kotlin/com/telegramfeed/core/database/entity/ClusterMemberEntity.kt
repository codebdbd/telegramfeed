package com.telegramfeed.core.database.entity

import androidx.room.Entity

@Entity(
    tableName = "cluster_members",
    primaryKeys = ["clusterId", "accountId", "chatId", "messageId"],
)
data class ClusterMemberEntity(
    val clusterId: String,
    val accountId: String,
    val chatId: Long,
    val messageId: Long,
)
