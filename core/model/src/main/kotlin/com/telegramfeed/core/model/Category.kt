package com.telegramfeed.core.model

/**
 * A user-defined logical grouping of [Source]s shown as a tab or section in the feed.
 *
 * @property accountId   [Account.localAccountId] that owns this category.
 * @property categoryId  Stable UUID assigned at creation.
 * @property title       Display label shown in the tab bar.
 * @property order       Zero-based sort index among all categories for this account.
 * @property hidden      When true the category is not shown in the tab bar but still
 *                       receives and stores messages.
 */
data class Category(
    val accountId: String,
    val categoryId: String,
    val title: String,
    val order: Int,
    val hidden: Boolean,
)
