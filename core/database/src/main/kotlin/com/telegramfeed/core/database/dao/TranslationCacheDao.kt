package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.TranslationCacheEntity

@Dao
interface TranslationCacheDao {

    @Upsert
    suspend fun upsert(entry: TranslationCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: TranslationCacheEntity)

    @Query("SELECT * FROM translation_cache WHERE accountId = :accountId AND chatId = :chatId AND messageId = :messageId AND targetLang = :targetLang LIMIT 1")
    suspend fun getTranslation(accountId: String, chatId: Long, messageId: Long, targetLang: String): TranslationCacheEntity?

    @Query("DELETE FROM translation_cache WHERE accountId = :accountId AND chatId = :chatId AND messageId = :messageId")
    suspend fun invalidateForMessage(accountId: String, chatId: Long, messageId: Long)

    @Query("DELETE FROM translation_cache WHERE accountId = :accountId")
    suspend fun clearForAccount(accountId: String)
}
