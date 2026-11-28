package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.telegramfeed.core.database.entity.ReadProgressEntity

@Dao
interface ReadProgressDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: ReadProgressEntity)

    @Query("SELECT * FROM read_progress WHERE accountId = :accountId")
    fun getAllForAccount(accountId: String): kotlinx.coroutines.flow.Flow<List<ReadProgressEntity>>

    @Query("SELECT * FROM read_progress WHERE accountId = :accountId AND chatId = :chatId AND messageId = :messageId")
    suspend fun getForMessage(accountId: String, chatId: Long, messageId: Long): ReadProgressEntity?

    @Query(
        """
        UPDATE read_progress
        SET localRead = 1, viewedAt = :timestamp
        WHERE accountId = :accountId AND viewedAt IS NULL AND EXISTS (
            SELECT 1 FROM messages
            WHERE messages.accountId = read_progress.accountId
              AND messages.chatId = read_progress.chatId
              AND messages.messageId = read_progress.messageId
              AND messages.publishedAt <= :timestamp
        )
        """,
    )
    suspend fun markAllReadBefore(accountId: String, timestamp: Long)

    @Query("DELETE FROM read_progress WHERE accountId = :accountId AND viewedAt IS NOT NULL AND viewedAt < :timestamp")
    suspend fun deleteOlderThan(accountId: String, timestamp: Long)
}
