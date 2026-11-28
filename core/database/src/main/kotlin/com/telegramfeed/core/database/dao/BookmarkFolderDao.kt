package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.BookmarkFolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkFolderDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: BookmarkFolderEntity)

    @Upsert
    suspend fun upsert(folder: BookmarkFolderEntity)

    @Update
    suspend fun update(folder: BookmarkFolderEntity)

    @Delete
    suspend fun delete(folder: BookmarkFolderEntity)

    @Query("DELETE FROM bookmark_folders WHERE folderId = :folderId")
    suspend fun deleteById(folderId: String)

    @Query("SELECT * FROM bookmark_folders WHERE accountId = :accountId ORDER BY `order` ASC")
    fun getAll(accountId: String): Flow<List<BookmarkFolderEntity>>
}
