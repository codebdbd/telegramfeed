package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.SyncCursorEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncCursorDao {

    @Upsert
    suspend fun upsert(cursor: SyncCursorEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(cursor: SyncCursorEntity)

    @Query("SELECT * FROM sync_cursors WHERE accountId = :accountId AND sourceId = :sourceId LIMIT 1")
    suspend fun getCursor(accountId: String, sourceId: Long): SyncCursorEntity?

    @Query("SELECT * FROM sync_cursors WHERE accountId = :accountId")
    fun getAllForAccount(accountId: String): Flow<List<SyncCursorEntity>>

    @Query("SELECT * FROM sync_cursors WHERE accountId = :accountId")
    suspend fun getAllList(accountId: String): List<SyncCursorEntity>

    @Query("UPDATE sync_cursors SET status = :status, retryAfter = :retryAfter WHERE accountId = :accountId AND sourceId = :sourceId")
    suspend fun updateStatus(accountId: String, sourceId: Long, status: String, retryAfter: Long?)

    @Query("DELETE FROM sync_cursors WHERE accountId = :accountId AND sourceId = :sourceId")
    suspend fun delete(accountId: String, sourceId: Long)

    @Query("DELETE FROM sync_cursors WHERE accountId = :accountId")
    suspend fun deleteAllForAccount(accountId: String)
}
