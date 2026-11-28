package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.MediaCacheEntity

@Dao
interface MediaCacheDao {

    @Upsert
    suspend fun upsert(entry: MediaCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MediaCacheEntity)

    @Query("SELECT * FROM media_cache WHERE telegramFileRef = :fileRef LIMIT 1")
    suspend fun getByFileRef(fileRef: String): MediaCacheEntity?

    @Query("SELECT * FROM media_cache WHERE accountId = :accountId ORDER BY lastAccess ASC LIMIT :limit")
    suspend fun getLruEntries(accountId: String, limit: Int): List<MediaCacheEntity>

    @Query("SELECT COALESCE(SUM(bytes), 0) FROM media_cache WHERE accountId = :accountId")
    suspend fun getTotalBytes(accountId: String): Long

    @Query("UPDATE media_cache SET lastAccess = :timestamp WHERE telegramFileRef = :fileRef")
    suspend fun updateAccessTime(fileRef: String, timestamp: Long)

    @Delete
    suspend fun delete(entry: MediaCacheEntity)

    @Query("DELETE FROM media_cache WHERE telegramFileRef = :fileRef")
    suspend fun deleteByFileRef(fileRef: String)

    @Query("DELETE FROM media_cache WHERE accountId = :accountId AND protected_ = 0")
    suspend fun clearUnprotected(accountId: String)
}
