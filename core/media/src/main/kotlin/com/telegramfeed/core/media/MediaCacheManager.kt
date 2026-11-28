package com.telegramfeed.core.media

import com.telegramfeed.core.database.dao.MediaCacheDao
import com.telegramfeed.core.database.entity.MediaCacheEntity
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaCacheManager @Inject constructor(
    private val mediaCacheDao: MediaCacheDao,
) {

    suspend fun recordCachedFile(
        accountId: String,
        fileRef: String,
        localPath: String,
        sizeBytes: Long,
        isProtected: Boolean,
    ) {
        val entity = MediaCacheEntity(
            telegramFileRef = fileRef,
            accountId = accountId,
            localPath = localPath,
            bytes = sizeBytes,
            lastAccess = System.currentTimeMillis(),
            protected_ = isProtected,
            cachedAt = System.currentTimeMillis(),
        )
        mediaCacheDao.upsert(entity)
    }

    suspend fun touchFile(fileRef: String) {
        mediaCacheDao.updateAccessTime(fileRef, System.currentTimeMillis())
    }

    suspend fun trimCacheToLimit(accountId: String, limitBytes: Long) {
        var currentBytes = mediaCacheDao.getTotalBytes(accountId)
        if (currentBytes <= limitBytes) return

        val entries = mediaCacheDao.getLruEntries(accountId, 50)
        for (entry in entries) {
            if (entry.protected_) continue

            val file = File(entry.localPath)
            if (file.exists()) {
                file.delete()
            }
            mediaCacheDao.deleteByFileRef(entry.telegramFileRef)
            currentBytes -= entry.bytes
            if (currentBytes <= limitBytes) break
        }
    }

    suspend fun clearCache(accountId: String) {
        val entries = mediaCacheDao.getLruEntries(accountId, 1000)
        for (entry in entries) {
            if (!entry.protected_) {
                File(entry.localPath).delete()
            }
        }
        mediaCacheDao.clearUnprotected(accountId)
    }

    suspend fun getTotalCacheSize(accountId: String): Long {
        return mediaCacheDao.getTotalBytes(accountId)
    }
}
