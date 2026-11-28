package com.telegramfeed.core.sync

import com.telegramfeed.core.database.dao.SyncCursorDao
import com.telegramfeed.core.database.entity.SyncCursorEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncCursorManager @Inject constructor(
    private val syncCursorDao: SyncCursorDao,
) {
    suspend fun getCursor(accountId: String, sourceId: Long): SyncCursorEntity? {
        return syncCursorDao.getCursor(accountId, sourceId)
    }

    suspend fun updateNewestSeen(accountId: String, sourceId: Long, newestId: Long) {
        val existing = syncCursorDao.getCursor(accountId, sourceId)
        val entity = existing?.copy(
            newestSeenId = maxOf(existing.newestSeenId ?: 0L, newestId),
            lastReconciledAt = System.currentTimeMillis(),
            status = "IDLE"
        ) ?: SyncCursorEntity(
            accountId = accountId,
            sourceId = sourceId,
            newestSeenId = newestId,
            oldestLoadedId = null,
            lastReconciledAt = System.currentTimeMillis(),
            status = "IDLE",
            retryAfter = null
        )
        syncCursorDao.upsert(entity)
    }

    suspend fun updateOldestLoaded(accountId: String, sourceId: Long, oldestId: Long) {
        val existing = syncCursorDao.getCursor(accountId, sourceId)
        val currentOldest = existing?.oldestLoadedId
        val newOldest = if (currentOldest == null || currentOldest == 0L) oldestId else minOf(currentOldest, oldestId)
        val entity = existing?.copy(
            oldestLoadedId = newOldest,
            lastReconciledAt = System.currentTimeMillis()
        ) ?: SyncCursorEntity(
            accountId = accountId,
            sourceId = sourceId,
            newestSeenId = null,
            oldestLoadedId = newOldest,
            lastReconciledAt = System.currentTimeMillis(),
            status = "IDLE",
            retryAfter = null
        )
        syncCursorDao.upsert(entity)
    }

    suspend fun recordError(accountId: String, sourceId: Long, status: String, retryAfter: Long? = null) {
        syncCursorDao.updateStatus(accountId, sourceId, status, retryAfter)
    }
}
