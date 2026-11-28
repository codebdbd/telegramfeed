package com.telegramfeed.core.model

/**
 * User-configurable settings per account or app-wide.
 */
data class AccountSettings(
    val accountId: String,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val displayDensity: DisplayDensity = DisplayDensity.NORMAL,
    val autoDownloadOnWifi: Boolean = true,
    val autoDownloadOnMobile: Boolean = false,
    val retentionDays: Int? = 90,
    val cacheLimitBytes: Long? = 1024L * 1024L * 1024L, // 1 GB default
    val biometricLockEnabled: Boolean = false,
    val linkPreviewEnabled: Boolean = true,
    val targetTranslationLanguage: String? = null,
    val readFiltersEnabled: Boolean = true,
)

enum class AppLanguage {
    SYSTEM,
    UK,
    RU,
    EN,
}

enum class DisplayDensity {
    COMPACT,
    NORMAL,
    COMFORTABLE,
}
