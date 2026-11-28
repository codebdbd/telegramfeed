package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.DraftEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DraftDao {

    @Upsert
    suspend fun upsert(draft: DraftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(draft: DraftEntity)

    @Query("SELECT * FROM drafts WHERE accountId = :accountId AND destinationChatId = :chatId AND replyToMessageId IS :replyToId LIMIT 1")
    suspend fun getDraft(accountId: String, chatId: Long, replyToId: Long?): DraftEntity?

    @Query("SELECT * FROM drafts WHERE accountId = :accountId AND destinationChatId = :chatId")
    fun getDraftsForChat(accountId: String, chatId: Long): Flow<List<DraftEntity>>

    @Query("SELECT * FROM drafts WHERE accountId = :accountId")
    fun getAllForAccount(accountId: String): Flow<List<DraftEntity>>

    @Delete
    suspend fun delete(draft: DraftEntity)

    @Query("DELETE FROM drafts WHERE draftId = :draftId")
    suspend fun deleteById(draftId: String)

    @Query("DELETE FROM drafts WHERE accountId = :accountId AND destinationChatId = :chatId")
    suspend fun deleteForChat(accountId: String, chatId: Long)
}
