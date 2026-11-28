package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "filter_rules")
data class FilterRuleEntity(
    @PrimaryKey val ruleId: String,
    val accountId: String,
    val scope: String,
    val kind: String,
    val pattern: String,
    val enabled: Boolean,
)
