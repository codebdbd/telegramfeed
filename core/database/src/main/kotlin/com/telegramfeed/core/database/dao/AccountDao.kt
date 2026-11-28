package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    @Upsert
    suspend fun upsert(account: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity)

    @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
    fun getAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE localAccountId = :accountId")
    suspend fun getById(accountId: String): AccountEntity?

    @Delete
    suspend fun delete(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE localAccountId = :accountId")
    suspend fun deleteById(accountId: String)

    @Query("UPDATE accounts SET active = CASE WHEN localAccountId = :accountId THEN 1 ELSE 0 END")
    suspend fun setActive(accountId: String)
}
