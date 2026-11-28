package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_links",
    indices = [
        Index(value = ["accountId", "createdAt"]),
        Index(value = ["url"]),
    ],
)
data class SavedLinkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val accountId: String,
    val provider: String,
    val url: String,
    val benefit: String,
    val createdAt: Long = System.currentTimeMillis(),
    val sourceChatId: Long? = null,
    val sourceMessageId: Long? = null,
) {
    /**
     * Formats this record as a single line:
     * Название провайдера <TAB> Ссылка <TAB> Что дает
     */
    fun toFormattedLine(delimiter: String = "\t"): String {
        val cleanBenefit = benefit.replace("\r", " ").replace("\n", " ").trim()
        val cleanProvider = provider.replace("\r", " ").replace("\n", " ").trim()
        val cleanUrl = url.trim()
        return "$cleanProvider$delimiter$cleanUrl$delimiter$cleanBenefit"
    }
}
