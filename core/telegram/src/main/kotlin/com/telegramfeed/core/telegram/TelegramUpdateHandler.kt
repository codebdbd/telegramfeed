package com.telegramfeed.core.telegram

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class TelegramUpdateHandler @Inject constructor(
    private val authorizationManagerProvider: Provider<AuthorizationManagerImpl>,
    private val connectionStateTracker: ConnectionStateTracker,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun startListening(accountId: String, client: TelegramClient) {
        scope.launch {
            client.updates.collect { update ->
                dispatch(accountId, update)
            }
        }
    }

    private suspend fun dispatch(accountId: String, update: TdApi.Update) {
        when (update) {
            is TdApi.UpdateAuthorizationState -> {
                authorizationManagerProvider.get().onAuthorizationState(accountId, update.authorizationState)
            }

            // Connection
            is TdApi.UpdateConnectionState -> {
                connectionStateTracker.onConnectionStateUpdate(update)
            }

            // Messages — routed to MessageRepository (inject when available)
            is TdApi.UpdateNewMessage -> {
                onNewMessage(accountId, update)
            }
            is TdApi.UpdateMessageEdited -> {
                onMessageEdited(accountId, update)
            }
            is TdApi.UpdateDeleteMessages -> {
                onDeleteMessages(accountId, update)
            }

            // Chat state — SyncCursorRepository
            is TdApi.UpdateChatLastMessage -> {
                onChatLastMessage(accountId, update)
            }

            // Reactions — ReactionRepository
            is TdApi.UpdateMessageReaction -> {
                onMessageReaction(accountId, update)
            }

            // Polls — PollRepository
            is TdApi.UpdatePoll -> {
                onPollUpdate(accountId, update)
            }

            else -> Unit // unhandled updates are intentionally ignored
        }
    }

    // ------------------------------------------------------------------ //
    //  Stubs — replace bodies with actual repository calls
    // ------------------------------------------------------------------ //

    private fun onNewMessage(accountId: String, update: TdApi.UpdateNewMessage) {
        // TODO: messageRepository.upsert(accountId, update.message)
    }

    private fun onMessageEdited(accountId: String, update: TdApi.UpdateMessageEdited) {
        // TODO: messageRepository.markEdited(accountId, update.chatId, update.messageId, update.editDate)
    }

    private fun onDeleteMessages(accountId: String, update: TdApi.UpdateDeleteMessages) {
        // TODO: messageRepository.markDeleted(accountId, update.chatId, update.messageIds.toList())
    }

    private fun onChatLastMessage(accountId: String, update: TdApi.UpdateChatLastMessage) {
        // TODO: syncCursorRepository.updateCursor(accountId, update.chatId, update.lastMessage?.id)
    }

    private fun onMessageReaction(accountId: String, update: TdApi.UpdateMessageReaction) {
        // TODO: reactionRepository.upsert(accountId, update)
    }

    private fun onPollUpdate(accountId: String, update: TdApi.UpdatePoll) {
        // TODO: pollRepository.upsert(accountId, update.poll)
    }
}
