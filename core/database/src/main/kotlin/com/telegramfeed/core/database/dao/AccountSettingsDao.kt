package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.AccountSettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountSettingsDao {

    @Upsert
    suspend fun upsert(settings: AccountSettingsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(settings: AccountSettingsEntity)

    @Query("SELECT * FROM account_settings WHERE accountId = :accountId LIMIT 1")
    fun getSettingsFlow(accountId: String): Flow<AccountSettingsEntity?>

    @Query("SELECT * FROM account_settings WHERE accountId = :accountId LIMIT 1")
    suspend fun getSettings(accountId: String): AccountSettingsEntity?

    @Query("DELETE FROM account_settings WHERE accountId = :accountId")
    suspend fun delete(accountId: String)
}
