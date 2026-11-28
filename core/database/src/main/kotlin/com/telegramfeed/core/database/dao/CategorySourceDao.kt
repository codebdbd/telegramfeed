package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.telegramfeed.core.database.entity.CategorySourceEntity

@Dao
interface CategorySourceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(link: CategorySourceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(links: List<CategorySourceEntity>)

    @Query("DELETE FROM category_sources WHERE accountId = :accountId AND categoryId = :categoryId AND chatId = :chatId")
    suspend fun delete(accountId: String, categoryId: String, chatId: Long)

    @Query("DELETE FROM category_sources WHERE categoryId = :categoryId")
    suspend fun deleteForCategory(categoryId: String)

    @Query("DELETE FROM category_sources WHERE accountId = :accountId AND categoryId = :categoryId")
    suspend fun deleteAllForCategory(accountId: String, categoryId: String)

    @Query("SELECT chatId FROM category_sources WHERE accountId = :accountId AND categoryId = :categoryId")
    suspend fun getSourcesForCategory(accountId: String, categoryId: String): List<Long>

    @Query("SELECT categoryId FROM category_sources WHERE accountId = :accountId AND chatId = :chatId")
    suspend fun getCategoriesForSource(accountId: String, chatId: Long): List<String>
}
