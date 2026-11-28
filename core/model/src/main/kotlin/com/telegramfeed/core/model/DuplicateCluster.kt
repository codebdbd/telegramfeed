package com.telegramfeed.core.model

// ---------------------------------------------------------------------------
// MessageKey — shared stable identifier used across several domain models
// ---------------------------------------------------------------------------

/**
 * Composite primary key that uniquely identifies a single Telegram message
 * within the app's local storage.
 *
 * @property accountId  [Account.localAccountId] that received the message.
 * @property chatId     Telegram chat ID of the originating source.
 * @property messageId  Telegram message ID (unique within [chatId]).
 */
data class MessageKey(
    val accountId: String,
    val chatId: Long,
    val messageId: Long,
)

// ---------------------------------------------------------------------------
// DuplicateCluster
// ---------------------------------------------------------------------------

/**
 * Groups a set of messages that have been detected as duplicates of each other.
 *
 * The app deduplicates content that is forwarded across multiple tracked
 * channels; each such group is recorded as a [DuplicateCluster].
 *
 * @property accountId            [Account.localAccountId] under which detection ran.
 * @property clusterId            Stable UUID for this cluster, assigned at creation.
 * @property canonicalMessageKey  [MessageKey] of the message designated as the
 *                                "original" copy to display in the feed.
 * @property exactFingerprint     Hash of the message body used for exact-match
 *                                deduplication (e.g. SHA-256 of normalized text).
 */
data class DuplicateCluster(
    val accountId: String,
    val clusterId: String,
    val canonicalMessageKey: MessageKey,
    val exactFingerprint: String,
)

// ---------------------------------------------------------------------------
// ClusterMember
// ---------------------------------------------------------------------------

/**
 * Associates a single message with a [DuplicateCluster].
 *
 * This is the join entity between [DuplicateCluster] and individual messages.
 *
 * @property clusterId  UUID of the owning [DuplicateCluster].
 * @property accountId  [Account.localAccountId] of the member message.
 * @property chatId     Telegram chat ID of the member message.
 * @property messageId  Telegram message ID of the member message.
 */
data class ClusterMember(
    val clusterId: String,
    val accountId: String,
    val chatId: Long,
    val messageId: Long,
)
