package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [Index(value = ["accountId", "order"])],
)
data class CategoryEntity(
    @PrimaryKey val categoryId: String,
    val accountId: String,
    val title: String,
    val order: Int,
    val hidden: Boolean,
)
