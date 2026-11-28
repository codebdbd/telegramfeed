package com.telegramfeed.core.telegram

import com.telegramfeed.core.model.SourceKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Singleton

data class DiscoveredSource(
    val chatId: Long,
    val kind: SourceKind,
    val title: String,
    val username: String?,
    val memberCount: Int?,
    val description: String?,
    val avatarPath: String?,
)

sealed class DiscoveryProgress {
    data class Loading(val foundCount: Int) : DiscoveryProgress()
    data class Complete(
        val channels: List<DiscoveredSource>,
        val groups: List<DiscoveredSource>,
    ) : DiscoveryProgress()
    data class Error(val message: String) : DiscoveryProgress()
}

@Singleton
class SourceDiscoveryService @Inject constructor(
    private val clientManager: TelegramClientManager,
    private val authorizationManager: AuthorizationManager,
) {

    fun discoverSources(accountId: String): Flow<DiscoveryProgress> = flow {
        val client = clientManager.getActiveClient(accountId) ?: runCatching {
            authorizationManager.ensureClient(accountId)
        }.getOrNull()

        if (client == null) {
            emit(DiscoveryProgress.Error("No active Telegram client for account $accountId"))
            return@flow
        }

        try {
            emit(DiscoveryProgress.Loading(0))
            val channels = mutableListOf<DiscoveredSource>()
            val groups = mutableListOf<DiscoveredSource>()

            // Pre-load main chats from TDLib server into local TDLib cache
            val chatList = TdApi.ChatListMain()
            var loadMore = true
            var batches = 0
            while (loadMore && batches < 5) {
                batches++
                try {
                    client.send(TdApi.LoadChats(chatList, 100))
                } catch (e: TelegramApiException) {
                    // 404 is returned by TDLib when all chats have been loaded
                    loadMore = false
                } catch (_: Exception) {
                    loadMore = false
                }
            }

            // Also pre-load archived chats so channels in Archive are discovered
            val archiveList = TdApi.ChatListArchive()
            try {
                client.send(TdApi.LoadChats(archiveList, 100))
            } catch (_: Exception) {
                // Ignore 404 or empty archive
            }

            // Collect chat IDs from both main and archive chat lists
            val mainChats = (client.send(TdApi.GetChats(chatList, 500)) as? TdApi.Chats)?.chatIds ?: LongArray(0)
            val archiveChats = runCatching {
                (client.send(TdApi.GetChats(archiveList, 500)) as? TdApi.Chats)?.chatIds ?: LongArray(0)
            }.getOrDefault(LongArray(0))

            val allChatIds = (mainChats.toList() + archiveChats.toList()).distinct()

            var count = 0
            for (chatId in allChatIds) {
                val chatObj = runCatching { client.send(TdApi.GetChat(chatId)) }.getOrNull()
                if (chatObj is TdApi.Chat) {
                    val kind = when (val chatType = chatObj.type) {
                        is TdApi.ChatTypeSupergroup -> {
                            if (chatType.isChannel) SourceKind.CHANNEL else SourceKind.GROUP
                        }
                        is TdApi.ChatTypeBasicGroup -> SourceKind.GROUP
                        else -> null
                    }

                    if (kind != null) {
                        count++
                        emit(DiscoveryProgress.Loading(count))

                        var username: String? = null
                        var memberCount: Int? = null
                        if (chatObj.type is TdApi.ChatTypeSupergroup) {
                            val sgId = (chatObj.type as TdApi.ChatTypeSupergroup).supergroupId
                            val sg = runCatching { client.send(TdApi.GetSupergroup(sgId)) }.getOrNull() as? TdApi.Supergroup
                            username = sg?.usernames?.activeUsernames?.firstOrNull()
                            memberCount = sg?.memberCount
                        }

                        val avatarFile = chatObj.photo?.small
                        val avatarPath = avatarFile?.local?.path?.takeIf { it.isNotBlank() } ?: run {
                            if (avatarFile != null) {
                                val downloaded = runCatching {
                                    client.send(TdApi.DownloadFile(avatarFile.id, 1, 0, 0, true)) as? TdApi.File
                                }.getOrNull()
                                downloaded?.local?.path?.takeIf { it.isNotBlank() }
                            } else null
                        }
                        val discovered = DiscoveredSource(
                            chatId = chatObj.id,
                            kind = kind,
                            title = chatObj.title,
                            username = username,
                            memberCount = memberCount,
                            description = null,
                            avatarPath = avatarPath,
                        )
                        if (kind == SourceKind.CHANNEL) {
                            channels.add(discovered)
                        } else {
                            groups.add(discovered)
                        }
                    }
                }
            }

            emit(DiscoveryProgress.Complete(channels = channels, groups = groups))
        } catch (e: Exception) {
            emit(DiscoveryProgress.Error(e.message ?: "Failed to discover sources"))
        }
    }
}
