package com.telegramfeed.core.telegram

import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages the lifecycle of [TelegramClient] instances — one per authenticated account.
 */
interface TelegramClientManager {
    /** Returns an existing client or creates and initialises a new one for [accountId]. */
    fun getOrCreateClient(accountId: String, tdlibDataPath: String): TelegramClient

    /** Gracefully closes and removes the client for [accountId]. */
    fun closeClient(accountId: String)

    /** Returns the active client for [accountId], or null if none exists. */
    fun getActiveClient(accountId: String): TelegramClient?

    /** Closes every active client. Should be called on process termination. */
    fun closeAll()
}

@Singleton
class TelegramClientManagerImpl @Inject constructor(
    private val security: TelegramSecurityProvider,
) : TelegramClientManager {

    // All access is guarded by the monitor of `clients` via `synchronized`
    private val clients = ConcurrentHashMap<String, TelegramClient>()
    private val lock = Any()

    override fun getOrCreateClient(accountId: String, tdlibDataPath: String): TelegramClient {
        // Fast path — already running
        clients[accountId]?.let { return it }

        return synchronized(lock) {
            // Double-checked under the lock
            clients[accountId] ?: run {
                // Ensure the data directory exists before TDLib tries to open it
                File(tdlibDataPath).mkdirs()
                val encKey = security.getOrCreateDatabaseKey(accountId)
                val client = TelegramClient(
                    accountId = accountId,
                    tdlibDataPath = tdlibDataPath,
                    encryptionKey = encKey,
                )
                clients[accountId] = client
                client
            }
        }
    }

    override fun closeClient(accountId: String) {
        synchronized(lock) {
            clients.remove(accountId)
        }?.close()
    }

    override fun getActiveClient(accountId: String): TelegramClient? = clients[accountId]

    override fun closeAll() {
        synchronized(lock) {
            val snapshot = clients.values.toList()
            clients.clear()
            snapshot
        }.forEach { it.close() }
    }
}
