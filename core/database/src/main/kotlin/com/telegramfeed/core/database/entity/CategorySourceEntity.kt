package com.telegramfeed.core.database.entity

import androidx.room.Entity

@Entity(
    tableName = "category_sources",
    primaryKeys = ["accountId", "categoryId", "chatId"],
)
data class CategorySourceEntity(
    val accountId: String,
    val categoryId: String,
    val chatId: Long,
)
