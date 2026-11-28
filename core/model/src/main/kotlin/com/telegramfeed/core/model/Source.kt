package com.telegramfeed.core.model

/**
 * Represents a Telegram chat (channel or group) that the user has added as a
 * content source to be aggregated by the feed.
 *
 * @property accountId       [Account.localAccountId] that owns this source.
 * @property telegramChatId  Telegram numeric chat ID (may be negative for supergroups).
 * @property kind            Whether this source is a channel or a group.
 * @property title           Display name of the chat as returned by Telegram.
 * @property username        Public @-username, or null for private chats.
 * @property avatarRef       Opaque reference used by the media cache to load the chat photo.
 * @property description     Chat bio / description, or null if unavailable.
 * @property enabled         When false, new messages from this source are silently skipped.
 * @property isNew           True until the user has viewed the source at least once.
 * @property accessState     Reflects whether the account can still read from this chat.
 * @property lastSyncAt      Unix epoch millis of the most recent successful sync, or null.
 * @property lastSyncCursor  Opaque cursor string carried forward between sync passes.
 */
data class Source(
    val accountId: String,
    val telegramChatId: Long,
    val kind: SourceKind,
    val title: String,
    val username: String?,
    val avatarRef: String?,
    val description: String?,
    val enabled: Boolean,
    val isNew: Boolean,
    val accessState: AccessState,
    val lastSyncAt: Long?,
    val lastSyncCursor: String?,
)

/** Distinguishes the two supported Telegram chat types that can act as sources. */
enum class SourceKind {
    /** A broadcast channel — only admins can post. */
    CHANNEL,

    /** A group or supergroup — members can post. */
    GROUP,
}

/**
 * Reflects whether the authorized account currently has access to a source chat.
 */
sealed class AccessState {

    /** The account is a member and can read messages normally. */
    data object Available : AccessState()

    /**
     * The account can see the chat but cannot read its content, e.g. it has
     * been restricted by Telegram for a policy violation.
     *
     * @property reason Human-readable restriction reason returned by Telegram, or null.
     */
    data class Restricted(val reason: String?) : AccessState()

    /** The account is no longer a member or the chat was deleted. */
    data object Lost : AccessState()

    /** Access state has not been verified yet (e.g. freshly imported source). */
    data object Unknown : AccessState()
}
