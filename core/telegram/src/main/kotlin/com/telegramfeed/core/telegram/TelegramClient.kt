package com.telegramfeed.core.telegram

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Wraps a single TDLib [Client] for one Telegram account.
 *
 * - [send] suspends until TDLib delivers the response or an error.
 * - [updates] is a hot [SharedFlow] that re-emits every [TdApi.Update] from TDLib.
 * - Call [close] to destroy the underlying TDLib client and cancel internal jobs.
 */
class TelegramClient(
    val accountId: String,
    val tdlibDataPath: String,
    private val encryptionKey: ByteArray,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _updates = MutableSharedFlow<TdApi.Update>(replay = 0, extraBufferCapacity = 256)
    val updates: SharedFlow<TdApi.Update> = _updates.asSharedFlow()

    private val pendingRequests = ConcurrentHashMap<Long, (TdApi.Object) -> Unit>()
    private val requestIdCounter = AtomicLong(0L)

    private val _isAuthenticated = AtomicBoolean(false)
    val isAuthenticated: Boolean get() = _isAuthenticated.get()

    // Channel bridges TDLib's sync callback into coroutine world for initialization acks
    private val initChannel = Channel<Unit>(capacity = 1)

    private val tdClient: Client = Client.create(
        /* updateHandler = */ { update ->
            if (update is TdApi.Update) {
                scope.launch { _updates.emit(update) }
                if (update is TdApi.UpdateAuthorizationState) {
                    _isAuthenticated.set(
                        update.authorizationState is TdApi.AuthorizationStateReady
                    )
                }
            }
        },
        /* updateExceptionHandler = */ { e ->
            // log but don't crash — TDLib may send benign internal errors
            e.printStackTrace()
        },
        /* defaultExceptionHandler = */ null
    )

    // ------------------------------------------------------------------ //
    //  Public API
    // ------------------------------------------------------------------ //

    /**
     * Sends [function] to TDLib and suspends until a response arrives.
     * Throws [TelegramApiException] on TdApi.Error responses.
     */
    suspend fun send(function: TdApi.Function<*>): TdApi.Object =
        suspendCancellableCoroutine { cont ->
            val id = requestIdCounter.incrementAndGet()
            pendingRequests[id] = { result ->
                pendingRequests.remove(id)
                when (result) {
                    is TdApi.Error -> cont.resumeWithException(
                        TelegramApiException(result.code, result.message)
                    )
                    else -> cont.resume(result)
                }
            }
            tdClient.send(function, Client.ResultHandler { result ->
                pendingRequests[id]?.invoke(result)
            })
            cont.invokeOnCancellation { pendingRequests.remove(id) }
        }

    /**
     * Closes this client and releases all TDLib resources.
     */
    fun close() {
        _isAuthenticated.set(false)
        tdClient.send(TdApi.Close(), null)
        initChannel.close()
    }
}

/**
 * Thrown when TDLib returns a [TdApi.Error].
 */
class TelegramApiException(
    val code: Int,
    override val message: String,
) : Exception("TDLib error $code: $message")
