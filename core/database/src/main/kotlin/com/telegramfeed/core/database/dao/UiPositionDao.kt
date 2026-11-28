package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.UiPositionEntity

@Dao
interface UiPositionDao {

    @Upsert
    suspend fun upsert(position: UiPositionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(position: UiPositionEntity)

    @Query("SELECT * FROM ui_positions WHERE accountId = :accountId AND screenKey = :screenKey LIMIT 1")
    suspend fun getPosition(accountId: String, screenKey: String): UiPositionEntity?

    @Query("DELETE FROM ui_positions WHERE accountId = :accountId AND screenKey = :screenKey")
    suspend fun delete(accountId: String, screenKey: String)

    @Query("DELETE FROM ui_positions WHERE accountId = :accountId")
    suspend fun deleteAllForAccount(accountId: String)
}
