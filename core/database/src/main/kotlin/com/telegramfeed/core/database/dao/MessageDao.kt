package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.telegramfeed.core.database.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {

    /** INSERT OR REPLACE semantics via OnConflictStrategy.REPLACE */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(messages: List<MessageEntity>)

    @Query(
        """
        SELECT * FROM messages
        WHERE accountId = :accountId
          AND publishedAt >= :fromTime
          AND publishedAt <= :toTime
          AND deletedAt IS NULL
        ORDER BY publishedAt ASC, messageId ASC
        LIMIT :limit
        """,
    )
    fun getMessages(
        accountId: String,
        fromTime: Long,
        toTime: Long,
        limit: Int,
    ): Flow<List<MessageEntity>>

    @Query(
        """
        SELECT m.* FROM messages m
        INNER JOIN sources s ON m.accountId = s.accountId AND m.chatId = s.telegramChatId
        WHERE m.accountId = :accountId
          AND s.enabled = 1
          AND m.deletedAt IS NULL
        ORDER BY m.publishedAt DESC, m.messageId DESC
        LIMIT :limit
        """,
    )
    fun getFeedMessagesDesc(
        accountId: String,
        limit: Int = 1000,
    ): Flow<List<MessageEntity>>

    @Query(
        """
        SELECT m.* FROM messages m
        INNER JOIN sources s ON m.accountId = s.accountId AND m.chatId = s.telegramChatId
        WHERE m.accountId = :accountId
          AND s.enabled = 1
          AND m.deletedAt IS NULL
        ORDER BY m.publishedAt ASC, m.messageId ASC
        LIMIT :limit
        """,
    )
    fun getFeedMessagesAsc(
        accountId: String,
        limit: Int = 1000,
    ): Flow<List<MessageEntity>>

    @Query(
        """
        SELECT m.* FROM messages m
        INNER JOIN sources s ON m.accountId = s.accountId AND m.chatId = s.telegramChatId
        INNER JOIN category_sources cs ON m.accountId = cs.accountId AND m.chatId = cs.chatId
        WHERE m.accountId = :accountId
          AND s.enabled = 1
          AND cs.categoryId = :categoryId
          AND m.deletedAt IS NULL
        ORDER BY m.publishedAt DESC, m.messageId DESC
        LIMIT :limit
        """,
    )
    fun getFeedMessagesForCategoryDesc(
        accountId: String,
        categoryId: String,
        limit: Int = 1000,
    ): Flow<List<MessageEntity>>

    @Query(
        """
        SELECT m.* FROM messages m
        INNER JOIN sources s ON m.accountId = s.accountId AND m.chatId = s.telegramChatId
        INNER JOIN category_sources cs ON m.accountId = cs.accountId AND m.chatId = cs.chatId
        WHERE m.accountId = :accountId
          AND s.enabled = 1
          AND cs.categoryId = :categoryId
          AND m.deletedAt IS NULL
        ORDER BY m.publishedAt ASC, m.messageId ASC
        LIMIT :limit
        """,
    )
    fun getFeedMessagesForCategoryAsc(
        accountId: String,
        categoryId: String,
        limit: Int = 1000,
    ): Flow<List<MessageEntity>>

    @Query(
        """
        SELECT * FROM messages
        WHERE accountId = :accountId AND chatId = :chatId AND deletedAt IS NULL
        ORDER BY publishedAt DESC, messageId DESC
        """,
    )
    fun getForSource(accountId: String, chatId: Long): Flow<List<MessageEntity>>

    @Query(
        """
        SELECT m.* FROM messages m
        INNER JOIN bookmarks b ON m.accountId = b.accountId AND m.chatId = b.chatId AND m.messageId = b.messageId
        WHERE m.accountId = :accountId
          AND b.deletedInTelegram = 0
          AND m.deletedAt IS NULL
        ORDER BY b.savedAt DESC
        """,
    )
    fun getBookmarkedMessages(accountId: String): Flow<List<MessageEntity>>

    @Query("UPDATE messages SET deletedAt = :deletedAt WHERE accountId = :accountId AND chatId = :chatId AND messageId = :messageId")
    suspend fun markDeleted(accountId: String, chatId: Long, messageId: Long, deletedAt: Long)

    /**
     * FTS search — returns matching MessageEntity rows via the content table.
     * The query uses the standard MATCH syntax: `searchFts("keyword*")`.
     */
    @Query(
        """
        SELECT messages.* FROM messages
        INNER JOIN messages_fts ON messages.rowid = messages_fts.rowid
        WHERE messages_fts MATCH :query
          AND messages.deletedAt IS NULL
        ORDER BY messages.publishedAt DESC
        """,
    )
    suspend fun searchFts(query: String): List<MessageEntity>

    @Query(
        """
        SELECT COUNT(*) FROM messages
        WHERE accountId = :accountId AND deletedAt IS NULL
          AND messageId NOT IN (
              SELECT messageId FROM read_progress
              WHERE accountId = :accountId AND localRead = 1
          )
        """,
    )
    suspend fun getUnreadCount(accountId: String): Int
}
