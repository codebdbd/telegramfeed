package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.SourceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceDao {

    @Upsert
    suspend fun upsert(source: SourceEntity)

    @Upsert
    suspend fun upsertAll(sources: List<SourceEntity>)

    @Query("SELECT * FROM sources WHERE accountId = :accountId ORDER BY title ASC")
    fun getAll(accountId: String): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources WHERE accountId = :accountId ORDER BY title ASC")
    suspend fun getAllList(accountId: String): List<SourceEntity>

    @Query("SELECT * FROM sources WHERE accountId = :accountId AND enabled = 1 ORDER BY title ASC")
    fun getEnabled(accountId: String): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources WHERE accountId = :accountId AND enabled = 1 ORDER BY title ASC")
    suspend fun getEnabledList(accountId: String): List<SourceEntity>

    @Query("UPDATE sources SET enabled = :enabled WHERE accountId = :accountId AND telegramChatId = :chatId")
    suspend fun updateEnabled(accountId: String, chatId: Long, enabled: Boolean)

    @Query("UPDATE sources SET isNew = :isNew WHERE accountId = :accountId AND telegramChatId = :chatId")
    suspend fun updateIsNew(accountId: String, chatId: Long, isNew: Boolean)

    @Query("DELETE FROM sources WHERE accountId = :accountId AND telegramChatId = :chatId")
    suspend fun delete(accountId: String, chatId: Long)
}
