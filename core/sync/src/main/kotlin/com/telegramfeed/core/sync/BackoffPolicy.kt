package com.telegramfeed.core.sync

import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.pow

class BackoffPolicy(
    private val initialDelayMs: Long = 1000L,
    private val maxDelayMs: Long = 30000L,
    private val factor: Double = 2.0,
) {
    suspend fun <T> executeWithRetry(
        maxRetries: Int = 3,
        block: suspend (attempt: Int) -> T,
    ): Result<T> {
        var currentDelay = initialDelayMs
        for (attempt in 0..maxRetries) {
            try {
                return Result.success(block(attempt))
            } catch (e: Exception) {
                if (attempt == maxRetries) {
                    return Result.failure(e)
                }
                // Check if flood wait
                val floodWaitSeconds = extractFloodWait(e)
                val delayTime = if (floodWaitSeconds != null) {
                    floodWaitSeconds * 1000L
                } else {
                    currentDelay
                }
                delay(delayTime)
                currentDelay = min(maxDelayMs, (currentDelay * factor).toLong())
            }
        }
        return Result.failure(IllegalStateException("Exhausted retries"))
    }

    private fun extractFloodWait(e: Exception): Long? {
        val msg = e.message ?: return null
        if (msg.contains("FLOOD_WAIT_", ignoreCase = true)) {
            val parts = msg.split("_")
            return parts.lastOrNull()?.toLongOrNull()
        }
        return null
    }
}
