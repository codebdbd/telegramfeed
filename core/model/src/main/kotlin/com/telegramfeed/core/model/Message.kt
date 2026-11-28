package com.telegramfeed.core.model

// ---------------------------------------------------------------------------
// Core message entity
// ---------------------------------------------------------------------------

/**
 * A single Telegram message captured from a [Source].
 *
 * @property accountId       [Account.localAccountId] that received this message.
 * @property chatId          Telegram chat ID of the originating source.
 * @property messageId       Telegram message ID (unique within a chat).
 * @property publishedAt     Unix epoch millis when the message was originally posted.
 * @property editedAt        Unix epoch millis of the last edit, or null if never edited.
 * @property kind            Structural type of the message (text, photo album, poll, …).
 * @property formattedText   Rich-text body of the message.
 * @property mediaRefs       Ordered list of media attachments (may be empty).
 * @property forwardedOrigin Attribution for forwarded messages, or null for original posts.
 * @property pinned          Whether the message is currently pinned in its chat.
 * @property deletedAt       Unix epoch millis when deletion was detected, or null.
 * @property cacheState      Describes how completely this message is stored locally.
 */
data class Message(
    val accountId: String,
    val chatId: Long,
    val messageId: Long,
    val publishedAt: Long,
    val editedAt: Long?,
    val kind: MessageKind,
    val formattedText: FormattedText,
    val mediaRefs: List<MediaRef>,
    val forwardedOrigin: ForwardedOrigin?,
    val pinned: Boolean,
    val deletedAt: Long?,
    val cacheState: CacheState,
)

// ---------------------------------------------------------------------------
// MessageKind
// ---------------------------------------------------------------------------

/** Structural classification of a [Message]. */
sealed class MessageKind {

    /** A plain or rich-text post with no media. */
    data object Text : MessageKind()

    /** Message contains a single photo. */
    data object Photo : MessageKind()

    /** Message contains a single video clip. */
    data object Video : MessageKind()

    /** Message contains a voice note. */
    data object VoiceNote : MessageKind()

    /** Message contains a round-video (video note). */
    data object VideoNote : MessageKind()

    /** Message contains a document / file attachment. */
    data object Document : MessageKind()

    /** Message is an audio track. */
    data object Audio : MessageKind()

    /** Message contains an animated sticker or static sticker. */
    data object Sticker : MessageKind()

    /** Message contains an animated GIF. */
    data object Animation : MessageKind()

    /** An album (grouped media) message. */
    data object Album : MessageKind()

    /** A native Telegram poll. */
    data object Poll : MessageKind()

    /** A contact card shared inside the chat. */
    data object Contact : MessageKind()

    /** A geographic location point. */
    data object Location : MessageKind()

    /** A service / system message (e.g. chat created, user joined). */
    data object Service : MessageKind()

    /** Any message type not yet handled by the app. */
    data object Unsupported : MessageKind()
}

// ---------------------------------------------------------------------------
// FormattedText
// ---------------------------------------------------------------------------

/**
 * Rich text content of a message, following the TDLib formattedText model.
 *
 * @property text     Raw UTF-16 string.
 * @property entities Styling spans applied to [text].
 */
data class FormattedText(
    val text: String,
    val entities: List<TextEntity> = emptyList(),
)

/**
 * A single Telegram MessageEntity span.
 *
 * @property offset  Character offset (UTF-16 code units) where the span starts.
 * @property length  Number of UTF-16 code units covered by the span.
 * @property type    The semantic type of the entity.
 */
data class TextEntity(
    val offset: Int,
    val length: Int,
    val type: TextEntityType,
)

/** Mirrors the subset of TDLib textEntityType used by this app. */
sealed class TextEntityType {
    data object Bold : TextEntityType()
    data object Italic : TextEntityType()
    data object Underline : TextEntityType()
    data object Strikethrough : TextEntityType()
    data object Code : TextEntityType()
    data object Pre : TextEntityType()
    data class PreCode(val language: String) : TextEntityType()
    data class TextUrl(val url: String) : TextEntityType()
    data class MentionName(val userId: Long) : TextEntityType()
    data object Mention : TextEntityType()
    data object Hashtag : TextEntityType()
    data object Cashtag : TextEntityType()
    data object BotCommand : TextEntityType()
    data object Url : TextEntityType()
    data object EmailAddress : TextEntityType()
    data object PhoneNumber : TextEntityType()
    data object Spoiler : TextEntityType()
    data class CustomEmoji(val customEmojiId: Long) : TextEntityType()
    data object Unknown : TextEntityType()
}

// ---------------------------------------------------------------------------
// MediaRef
// ---------------------------------------------------------------------------

/** An opaque reference to a media attachment associated with a [Message]. */
sealed class MediaRef {

    /**
     * @property fileId       TDLib remote file ID.
     * @property localPath    Cached local file path, or null if not yet downloaded.
     * @property width        Photo width in pixels.
     * @property height       Photo height in pixels.
     * @property caption      Optional caption text.
     */
    data class Photo(
        val fileId: String,
        val localPath: String?,
        val width: Int,
        val height: Int,
        val caption: FormattedText?,
    ) : MediaRef()

    /**
     * @property fileId       TDLib remote file ID.
     * @property localPath    Cached local file path, or null.
     * @property width        Video width in pixels.
     * @property height       Video height in pixels.
     * @property durationSec  Duration in seconds.
     * @property thumbnailRef Optional thumbnail reference.
     * @property caption      Optional caption text.
     */
    data class Video(
        val fileId: String,
        val localPath: String?,
        val width: Int,
        val height: Int,
        val durationSec: Int,
        val thumbnailRef: Photo?,
        val caption: FormattedText?,
    ) : MediaRef()

    /**
     * @property fileId      TDLib remote file ID.
     * @property localPath   Cached local file path, or null.
     * @property durationSec Duration in seconds.
     * @property waveform    Encoded waveform data for rendering, or null.
     */
    data class VoiceNote(
        val fileId: String,
        val localPath: String?,
        val durationSec: Int,
        val waveform: ByteArray?,
    ) : MediaRef() {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is VoiceNote) return false
            return fileId == other.fileId &&
                localPath == other.localPath &&
                durationSec == other.durationSec &&
                waveform.contentEquals(other.waveform ?: ByteArray(0))
        }

        override fun hashCode(): Int {
            var result = fileId.hashCode()
            result = 31 * result + (localPath?.hashCode() ?: 0)
            result = 31 * result + durationSec
            result = 31 * result + (waveform?.contentHashCode() ?: 0)
            return result
        }
    }

    /**
     * @property fileId      TDLib remote file ID.
     * @property localPath   Cached local file path, or null.
     * @property durationSec Duration in seconds.
     */
    data class VideoNote(
        val fileId: String,
        val localPath: String?,
        val durationSec: Int,
    ) : MediaRef()

    /**
     * @property fileId    TDLib remote file ID.
     * @property localPath Cached local file path, or null.
     * @property fileName  Original file name.
     * @property mimeType  MIME type of the document.
     * @property sizeBytes File size in bytes.
     */
    data class Document(
        val fileId: String,
        val localPath: String?,
        val fileName: String,
        val mimeType: String,
        val sizeBytes: Long,
    ) : MediaRef()

    /**
     * @property fileId      TDLib remote file ID.
     * @property localPath   Cached local file path, or null.
     * @property title       Track title.
     * @property performer   Track performer / artist.
     * @property durationSec Duration in seconds.
     */
    data class Audio(
        val fileId: String,
        val localPath: String?,
        val title: String,
        val performer: String,
        val durationSec: Int,
    ) : MediaRef()

    /** A media attachment type not yet modelled by this app. */
    data class Unknown(val rawType: String) : MediaRef()
}

// ---------------------------------------------------------------------------
// ForwardedOrigin
// ---------------------------------------------------------------------------

/** Attribution information for a forwarded message. */
sealed class ForwardedOrigin {

    /**
     * Originally posted by a known Telegram user.
     *
     * @property senderUserId    Telegram user ID of the original sender.
     * @property senderName      Display name of the original sender (may be hidden).
     * @property originalSentAt  Unix epoch millis of the original post.
     */
    data class User(
        val senderUserId: Long,
        val senderName: String,
        val originalSentAt: Long,
    ) : ForwardedOrigin()

    /**
     * Originally posted in a channel.
     *
     * @property chatId          Telegram chat ID of the source channel.
     * @property messageId       Message ID in the source channel.
     * @property chatTitle       Display title of the source channel.
     * @property originalSentAt  Unix epoch millis of the original post.
     */
    data class Channel(
        val chatId: Long,
        val messageId: Long,
        val chatTitle: String,
        val originalSentAt: Long,
    ) : ForwardedOrigin()

    /**
     * Forwarded from a hidden or anonymous sender.
     *
     * @property senderName     The name shown by Telegram for this hidden sender.
     * @property originalSentAt Unix epoch millis of the original post.
     */
    data class HiddenUser(
        val senderName: String,
        val originalSentAt: Long,
    ) : ForwardedOrigin()
}

// ---------------------------------------------------------------------------
// CacheState
// ---------------------------------------------------------------------------

/** Describes how completely a [Message] is stored in the local database. */
sealed class CacheState {

    /** All fields including media are present and up to date. */
    data object Full : CacheState()

    /**
     * Message metadata is present but one or more media files are not yet downloaded.
     *
     * @property pendingFileIds TDLib file IDs still awaiting download.
     */
    data class PartialMedia(val pendingFileIds: List<String>) : CacheState()

    /** Only the message stub (IDs, timestamps) is stored; body not yet fetched. */
    data object Stub : CacheState()

    /**
     * The local copy is known to be stale and needs re-fetching.
     *
     * @property reason Human-readable hint about why the cache was invalidated.
     */
    data class Stale(val reason: String) : CacheState()

    /** The message was deleted from Telegram and only a tombstone remains. */
    data object Deleted : CacheState()
}
