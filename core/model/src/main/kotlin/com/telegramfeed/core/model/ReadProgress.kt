package com.telegramfeed.core.model

// ---------------------------------------------------------------------------
// ReadProgress
// ---------------------------------------------------------------------------

/**
 * Tracks whether the user has read a specific message.
 *
 * @property accountId      [Account.localAccountId] that owns this read state.
 * @property messageKey     Composite key identifying the message.
 * @property localRead      True when the user has scrolled past or tapped the message.
 * @property viewedAt       Unix epoch millis when the message was first viewed, or null.
 * @property manualOverride True when the read state was set explicitly by the user
 *                          (e.g. "mark all as read") rather than by scroll tracking.
 * @property anchorOffset   Scroll offset within the message at the time of last view,
 *                          in pixels, or null for messages that fit fully on screen.
 */
data class ReadProgress(
    val accountId: String,
    val messageKey: MessageKey,
    val localRead: Boolean,
    val viewedAt: Long?,
    val manualOverride: Boolean,
    val anchorOffset: Int?,
)

// ---------------------------------------------------------------------------
// UiPosition
// ---------------------------------------------------------------------------

/**
 * Persists the last-known scroll position of a feed screen so the app can
 * restore the user's exact place after process death or navigation.
 *
 * @property accountId        [Account.localAccountId] for which the position is saved.
 * @property screenKey        Opaque string identifying the screen / destination
 *                            (e.g. "feed:all", "feed:category:uuid").
 * @property categoryId       UUID of the active [Category], or null for the global feed.
 * @property anchorMessageKey [MessageKey] of the topmost fully-visible message at
 *                            save time, or null if no messages were visible.
 * @property offsetPx         Pixel offset of the anchor message's top edge relative
 *                            to the top of the viewport (can be negative if partially
 *                            scrolled above the fold).
 * @property savedAt          Unix epoch millis when this position was last persisted.
 */
data class UiPosition(
    val accountId: String,
    val screenKey: String,
    val categoryId: String?,
    val anchorMessageKey: MessageKey?,
    val offsetPx: Int,
    val savedAt: Long,
)
