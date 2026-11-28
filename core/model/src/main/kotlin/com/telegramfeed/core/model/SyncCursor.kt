package com.telegramfeed.core.model

// ---------------------------------------------------------------------------
// SyncCursor
// ---------------------------------------------------------------------------

/**
 * Tracks the pagination / reconciliation state of a background sync pass for
 * a single [Source].
 *
 * @property accountId          [Account.localAccountId] performing the sync.
 * @property sourceId           [Source.telegramChatId] being synced.
 * @property newestSeenId       Telegram message ID of the most recent message fetched
 *                              in the forward direction, or null before the first sync.
 * @property oldestLoadedId     Telegram message ID of the oldest message fetched in the
 *                              backward (history) direction, or null before any history
 *                              load.
 * @property lastReconciledAt   Unix epoch millis of the most recent completed
 *                              reconciliation pass, or null.
 * @property status             Current sync lifecycle state.
 * @property retryAfter         Unix epoch millis before which the sync engine must not
 *                              retry after a rate-limit or transient failure, or null.
 */
data class SyncCursor(
    val accountId: String,
    val sourceId: Long,
    val newestSeenId: Long?,
    val oldestLoadedId: Long?,
    val lastReconciledAt: Long?,
    val status: SyncStatus,
    val retryAfter: Long?,
)

// ---------------------------------------------------------------------------
// SyncStatus
// ---------------------------------------------------------------------------

/** Lifecycle state of a [SyncCursor]. */
enum class SyncStatus {
    /** No sync has been attempted yet for this source. */
    IDLE,

    /** A forward (new messages) sync is currently in progress. */
    SYNCING_FORWARD,

    /** A backward (history) sync is currently in progress. */
    SYNCING_BACKWARD,

    /** The most recent sync completed successfully. */
    SUCCESS,

    /** The most recent sync failed with a transient error; will be retried. */
    TRANSIENT_ERROR,

    /** The source is rate-limited; sync is paused until [SyncCursor.retryAfter]. */
    RATE_LIMITED,

    /**
     * The source has become permanently inaccessible (e.g. account banned, chat
     * deleted). No automatic retries will occur.
     */
    PERMANENTLY_FAILED,

    /** The sync was cancelled (e.g. user removed the source mid-sync). */
    CANCELLED,
}
