package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.telegramfeed.core.database.entity.BookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE bookmarkId = :bookmarkId")
    suspend fun delete(bookmarkId: String)

    @Query("DELETE FROM bookmarks WHERE bookmarkId = :bookmarkId")
    suspend fun deleteById(bookmarkId: String)

    @Query("SELECT * FROM bookmarks WHERE accountId = :accountId AND deletedInTelegram = 0 ORDER BY savedAt DESC")
    fun getAll(accountId: String): Flow<List<BookmarkEntity>>

    @Query(
        """
        SELECT b.* FROM bookmarks b
        INNER JOIN bookmark_folder_links l ON b.bookmarkId = l.bookmarkId
        WHERE l.folderId = :folderId AND b.deletedInTelegram = 0
        ORDER BY b.savedAt DESC
        """,
    )
    fun getForFolder(folderId: String): Flow<List<BookmarkEntity>>
}
