package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "drafts")
data class DraftEntity(
    @PrimaryKey val draftId: String,
    val accountId: String,
    val destinationChatId: Long,
    val replyToMessageId: Long?,
    val threadId: Long?,
    val text: String,
    val status: String,
    val lastAttempt: Long?,
    val remoteMessageId: Long?,
)
