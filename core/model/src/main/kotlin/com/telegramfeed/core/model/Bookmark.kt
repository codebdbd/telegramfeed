package com.telegramfeed.core.model

// ---------------------------------------------------------------------------
// Bookmark
// ---------------------------------------------------------------------------

/**
 * A message saved by the user for later reference.
 *
 * @property accountId            [Account.localAccountId] that owns this bookmark.
 * @property bookmarkId           Stable UUID assigned at creation.
 * @property messageKey           Composite key identifying the bookmarked message.
 * @property savedTextSnapshot    Plain-text snapshot of the message body captured at
 *                                save time, or null for media-only messages.
 * @property savedAt              Unix epoch millis when the bookmark was created.
 * @property deletedInTelegram    True when the original message has since been deleted
 *                                from Telegram; the snapshot is the only remaining copy.
 */
data class Bookmark(
    val accountId: String,
    val bookmarkId: String,
    val messageKey: MessageKey,
    val savedTextSnapshot: String?,
    val savedAt: Long,
    val deletedInTelegram: Boolean,
)

// ---------------------------------------------------------------------------
// BookmarkFolder
// ---------------------------------------------------------------------------

/**
 * A user-defined folder that groups related [Bookmark]s.
 *
 * @property accountId  [Account.localAccountId] that owns this folder.
 * @property folderId   Stable UUID assigned at creation.
 * @property title      Display name of the folder.
 * @property order      Zero-based sort index among all folders for this account.
 */
data class BookmarkFolder(
    val accountId: String,
    val folderId: String,
    val title: String,
    val order: Int,
)

// ---------------------------------------------------------------------------
// BookmarkFolderLink
// ---------------------------------------------------------------------------

/**
 * Many-to-many join between [BookmarkFolder] and [Bookmark].
 *
 * A bookmark may belong to multiple folders; a folder may contain many bookmarks.
 *
 * @property folderId   UUID of the [BookmarkFolder].
 * @property bookmarkId UUID of the [Bookmark].
 */
data class BookmarkFolderLink(
    val folderId: String,
    val bookmarkId: String,
)
