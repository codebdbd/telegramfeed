package com.telegramfeed.core.telegram

import org.drinkless.tdlib.TdApi
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class FetchedMessage(
    val messageId: Long,
    val chatId: Long,
    val senderName: String?,
    val date: Long,
    val text: String,
    val mediaUrls: List<String>,
    val forwardOrigin: String?,
    val replyToMessageId: Long?,
    val isPinned: Boolean,
    val rawContent: TdApi.MessageContent,
    /** Non-zero for messages that belong to one album (grouped photos/videos). */
    val mediaAlbumId: Long = 0L,
)

@Singleton
class MessageFetcher @Inject constructor(
    private val clientManager: TelegramClientManager,
    private val authorizationManager: AuthorizationManager,
) {
    private val userNameCache = ConcurrentHashMap<Long, String>()
    private val chatTitleCache = ConcurrentHashMap<Long, String>()

    private suspend fun resolveSenderName(client: TelegramClient, sender: TdApi.MessageSender?): String? {
        return when (sender) {
            is TdApi.MessageSenderUser -> {
                userNameCache[sender.userId]?.let { return it }
                val user = runCatching { client.send(TdApi.GetUser(sender.userId)) as? TdApi.User }.getOrNull()
                val name = user?.let {
                    listOfNotNull(
                        it.firstName.takeIf { s -> s.isNotBlank() },
                        it.lastName.takeIf { s -> s.isNotBlank() },
                    ).joinToString(" ").ifBlank {
                        it.usernames?.activeUsernames?.firstOrNull()?.let { u -> "@$u" }
                    }
                }?.takeIf { it.isNotBlank() }
                if (name != null) userNameCache[sender.userId] = name
                name
            }
            is TdApi.MessageSenderChat -> {
                chatTitleCache[sender.chatId]?.let { return it }
                val chat = runCatching { client.send(TdApi.GetChat(sender.chatId)) as? TdApi.Chat }.getOrNull()
                val title = chat?.title?.takeIf { it.isNotBlank() }
                if (title != null) chatTitleCache[sender.chatId] = title
                title
            }
            else -> null
        }
    }

    private suspend fun getClient(accountId: String): TelegramClient? {
        return clientManager.getActiveClient(accountId) ?: runCatching {
            authorizationManager.ensureClient(accountId)
        }.getOrNull()
    }

    suspend fun fetchChatHistory(
        accountId: String,
        chatId: Long,
        fromMessageId: Long = 0,
        offset: Int = 0,
        limit: Int = 50,
    ): List<FetchedMessage> {
        val client = getClient(accountId) ?: return emptyList()

        val collected = mutableListOf<TdApi.Message>()
        var currentFromId = fromMessageId
        var attempts = 0

        // TDLib's GetChatHistory may return only 1 cached message (the chat's lastMessage)
        // on the first call, and fetches older messages from the server on subsequent calls
        // using the last returned message's ID as fromMessageId.
        while (collected.size < limit && attempts < 10) {
            attempts++
            val remaining = (limit - collected.size).coerceAtLeast(1)
            val response = runCatching {
                client.send(
                    TdApi.GetChatHistory(chatId, currentFromId, if (attempts == 1) offset else 0, remaining, false)
                )
            }.getOrNull()

            if (response !is TdApi.Messages || response.messages.isEmpty()) break

            val batch = response.messages.filterNotNull()
            if (batch.isEmpty()) break

            for (msg in batch) {
                if (collected.none { it.id == msg.id }) {
                    collected.add(msg)
                }
            }

            val oldestInBatch = batch.last().id
            if (oldestInBatch == currentFromId || oldestInBatch == 0L) break
            currentFromId = oldestInBatch
        }

        return collected.map { msg ->
            parseMessage(client, msg)
        }
    }

    suspend fun fetchMessageThreadHistory(
        accountId: String,
        chatId: Long,
        messageId: Long,
        fromMessageId: Long = 0,
        offset: Int = 0,
        limit: Int = 50,
    ): List<FetchedMessage> {
        val client = getClient(accountId) ?: return emptyList()

        val response = client.send(
            TdApi.GetMessageThreadHistory(chatId, messageId, fromMessageId, offset, limit)
        )

        if (response !is TdApi.Messages) return emptyList()

        return response.messages.mapNotNull { msg ->
            if (msg == null) return@mapNotNull null
            parseMessage(client, msg)
        }
    }

    suspend fun searchMessages(
        accountId: String,
        query: String,
        chatId: Long? = null,
        limit: Int = 50,
    ): List<FetchedMessage> {
        val client = getClient(accountId) ?: return emptyList()

        val messages = if (chatId != null) {
            val response = client.send(
                TdApi.SearchChatMessages().apply {
                    this.chatId = chatId
                    this.query = query
                    this.limit = limit
                }
            )
            (response as? TdApi.FoundChatMessages)?.messages ?: emptyArray()
        } else {
            val response = client.send(
                TdApi.SearchMessages().apply {
                    this.chatList = TdApi.ChatListMain()
                    this.query = query
                    this.limit = limit
                }
            )
            (response as? TdApi.FoundMessages)?.messages ?: emptyArray()
        }

        return messages.mapNotNull { msg ->
            if (msg == null) return@mapNotNull null
            parseMessage(client, msg)
        }
    }

    private suspend fun parseMessage(client: TelegramClient, msg: TdApi.Message): FetchedMessage {
        var text = ""
        val mediaUrls = mutableListOf<String>()

        suspend fun resolveFilePath(file: TdApi.File?): String? {
            if (file == null) return null
            val existing = file.local?.path?.takeIf { it.isNotBlank() }
            if (existing != null) return existing
            val downloaded = runCatching {
                client.send(TdApi.DownloadFile(file.id, 1, 0, 0, true)) as? TdApi.File
            }.getOrNull()
            return downloaded?.local?.path?.takeIf { it.isNotBlank() }
        }

        when (val content = msg.content) {
            is TdApi.MessageText -> {
                text = content.text.text
            }
            is TdApi.MessagePhoto -> {
                text = content.caption.text
                // Pick a medium/large photo size (up to 1280px width) for fast downloading & sharp display
                val bestSize = content.photo.sizes
                    .filter { it.width <= 1280 }
                    .maxByOrNull { it.width }
                    ?: content.photo.sizes.maxByOrNull { it.width }
                resolveFilePath(bestSize?.photo)?.let { mediaUrls.add("photo:$it") }
            }
            is TdApi.MessageVideo -> {
                text = content.caption.text
                val thumbPath = resolveFilePath(content.video.thumbnail?.file)
                val videoFile = content.video.video
                // Check if video is already downloaded, or download small videos (< 20 MB) / start background download
                val localVideoPath = videoFile?.local?.path?.takeIf { it.isNotBlank() } ?: run {
                    if (videoFile != null) {
                        val syncDownload = videoFile.expectedSize in 1..(20 * 1024 * 1024)
                        val downloaded = runCatching {
                            client.send(TdApi.DownloadFile(videoFile.id, 1, 0, 0, syncDownload)) as? TdApi.File
                        }.getOrNull()
                        downloaded?.local?.path?.takeIf { it.isNotBlank() }
                    } else null
                }
                if (localVideoPath != null) {
                    mediaUrls.add("video:$localVideoPath|${thumbPath.orEmpty()}")
                } else if (thumbPath != null) {
                    mediaUrls.add("videothumb:$thumbPath")
                }
            }
            is TdApi.MessageDocument -> {
                text = content.caption.text.ifBlank { "📄 ${content.document.fileName}" }
                resolveFilePath(content.document.thumbnail?.file)?.let { mediaUrls.add("photo:$it") }
            }
            is TdApi.MessageAnimation -> {
                text = content.caption.text
                val animFile = content.animation.animation
                val animPath = resolveFilePath(animFile)
                val thumbPath = resolveFilePath(content.animation.thumbnail?.file)
                if (animPath != null) {
                    mediaUrls.add("video:$animPath|${thumbPath.orEmpty()}")
                } else if (thumbPath != null) {
                    mediaUrls.add("photo:$thumbPath")
                }
            }
            is TdApi.MessageVideoNote -> {
                val videoPath = resolveFilePath(content.videoNote.video)
                val thumbPath = resolveFilePath(content.videoNote.thumbnail?.file)
                if (videoPath != null) {
                    mediaUrls.add("video:$videoPath|${thumbPath.orEmpty()}")
                } else if (thumbPath != null) {
                    mediaUrls.add("videothumb:$thumbPath")
                }
            }
            is TdApi.MessageAudio -> {
                text = content.caption.text.ifBlank { "🎵 ${content.audio.performer} — ${content.audio.title}" }
            }
            is TdApi.MessageVoiceNote -> {
                text = content.caption.text.ifBlank { "🎤 Голосовое сообщение (${content.voiceNote.duration} сек.)" }
            }
            is TdApi.MessagePoll -> {
                val options = content.poll.options.joinToString("\n") { " • ${it.text.text}" }
                text = "📊 ${content.poll.question.text}\n$options"
            }
            is TdApi.MessageSticker -> {
                text = content.sticker.emoji
            }
            is TdApi.MessageAnimatedEmoji -> {
                text = content.emoji
            }
            else -> {
                text = ""
            }
        }

        val forwardOrigin = when (val origin = msg.forwardInfo?.origin) {
            is TdApi.MessageOriginChannel -> origin.authorSignature.ifBlank { "Channel" }
            is TdApi.MessageOriginUser -> "User"
            is TdApi.MessageOriginChat -> origin.authorSignature.ifBlank { "Chat" }
            is TdApi.MessageOriginHiddenUser -> origin.senderName
            else -> null
        }

        val replyToId = when (val reply = msg.replyTo) {
            is TdApi.MessageReplyToMessage -> reply.messageId
            else -> null
        }

        val senderName = resolveSenderName(client, msg.senderId)

        return FetchedMessage(
            messageId = msg.id,
            chatId = msg.chatId,
            senderName = senderName,
            date = msg.date.toLong(),
            text = text,
            mediaUrls = mediaUrls,
            forwardOrigin = forwardOrigin,
            replyToMessageId = replyToId,
            isPinned = msg.isPinned,
            rawContent = msg.content,
            mediaAlbumId = msg.mediaAlbumId,
        )
    }
}
