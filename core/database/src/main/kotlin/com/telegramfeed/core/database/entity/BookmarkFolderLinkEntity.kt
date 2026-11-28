package com.telegramfeed.core.database.entity

import androidx.room.Entity

@Entity(
    tableName = "bookmark_folder_links",
    primaryKeys = ["folderId", "bookmarkId"],
)
data class BookmarkFolderLinkEntity(
    val folderId: String,
    val bookmarkId: String,
)
