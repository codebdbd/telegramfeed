package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmark_folders")
data class BookmarkFolderEntity(
    @PrimaryKey val folderId: String,
    val accountId: String,
    val title: String,
    val order: Int,
)
