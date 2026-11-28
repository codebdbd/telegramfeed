package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.Fts4

@Fts4(contentEntity = MessageEntity::class)
@Entity(tableName = "messages_fts")
data class MessageFtsEntity(
    /** Mirrored from MessageEntity.formattedText for full-text search */
    val formattedText: String,
)
