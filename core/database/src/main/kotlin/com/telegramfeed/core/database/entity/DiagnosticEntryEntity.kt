package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diagnostic_entries")
data class DiagnosticEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val component: String,
    val severity: String,
    val sanitizedCode: String,
    val sanitizedMessage: String,
)
