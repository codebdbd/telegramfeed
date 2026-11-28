package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.telegramfeed.core.database.entity.SavedLinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedLinkDao {

    @Query("SELECT * FROM saved_links WHERE accountId = :accountId ORDER BY createdAt DESC")
    fun getAll(accountId: String): Flow<List<SavedLinkEntity>>

    @Query("SELECT * FROM saved_links WHERE accountId = :accountId ORDER BY createdAt DESC")
    suspend fun getAllList(accountId: String): List<SavedLinkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(link: SavedLinkEntity): Long

    @Query("DELETE FROM saved_links WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_links WHERE accountId = :accountId AND url = :url")
    suspend fun deleteByUrl(accountId: String, url: String)

    @Query("SELECT COUNT(*) FROM saved_links WHERE accountId = :accountId")
    fun getCount(accountId: String): Flow<Int>
}
