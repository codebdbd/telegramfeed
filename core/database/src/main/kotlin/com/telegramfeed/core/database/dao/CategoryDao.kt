package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity)

    @Upsert
    suspend fun upsert(category: CategoryEntity)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE categoryId = :categoryId")
    suspend fun deleteById(categoryId: String)

    @Query("SELECT * FROM categories WHERE accountId = :accountId ORDER BY `order` ASC")
    fun getCategoriesForAccount(accountId: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE accountId = :accountId ORDER BY `order` ASC")
    suspend fun getCategoriesList(accountId: String): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE categoryId = :categoryId")
    suspend fun getById(categoryId: String): CategoryEntity?
}
