package com.telegramfeed.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "account_settings")
data class AccountSettingsEntity(
    @PrimaryKey val accountId: String,
    val language: String,
    val displayDensity: String,
    val autoDownloadOnWifi: Boolean,
    val autoDownloadOnMobile: Boolean,
    val retentionDays: Int?,
    val cacheLimitBytes: Long?,
    val biometricLockEnabled: Boolean,
    val linkPreviewEnabled: Boolean,
    val targetTranslationLanguage: String?,
    val readFiltersEnabled: Boolean,
)
