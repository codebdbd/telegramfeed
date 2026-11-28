package com.telegramfeed.core.model

// ---------------------------------------------------------------------------
// Draft
// ---------------------------------------------------------------------------

/**
 * A message draft queued for sending or already dispatched.
 *
 * The app supports scheduling / retrying outbound messages; each attempt is
 * tracked through the [DraftStatus] state machine.
 *
 * @property accountId         [Account.localAccountId] sending the message.
 * @property draftId           Stable UUID assigned at creation.
 * @property destinationChatId Telegram chat ID to which the message will be sent.
 * @property replyToMessageId  Telegram message ID being replied to, or null.
 * @property threadId          Telegram thread / topic ID for forum-style groups, or null.
 * @property text              Plain or rich-text body of the draft.
 * @property status            Current state in the send lifecycle.
 * @property lastAttempt       Unix epoch millis of the most recent send attempt, or null.
 * @property remoteMessageId   Telegram message ID assigned after successful delivery,
 *                             or null until the server confirms.
 */
data class Draft(
    val accountId: String,
    val draftId: String,
    val destinationChatId: Long,
    val replyToMessageId: Long?,
    val threadId: Long?,
    val text: String,
    val status: DraftStatus,
    val lastAttempt: Long?,
    val remoteMessageId: Long?,
)

// ---------------------------------------------------------------------------
// DraftStatus
// ---------------------------------------------------------------------------

/** Lifecycle state of a [Draft]. */
enum class DraftStatus {
    /** The draft has been saved locally but not yet submitted for sending. */
    DRAFT,

    /** A send request has been issued and is awaiting a server response. */
    SENDING,

    /** The server confirmed successful delivery; [Draft.remoteMessageId] is set. */
    SENT,

    /** The send attempt failed with a non-retriable error. */
    FAILED,

    /**
     * The app restarted before receiving a delivery confirmation; the final
     * state is unknown and must be reconciled with the server.
     */
    UNKNOWN_OUTCOME,
}
