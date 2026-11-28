package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.FilterRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FilterRuleDao {

    @Upsert
    suspend fun upsert(rule: FilterRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: FilterRuleEntity)

    @Query("SELECT * FROM filter_rules WHERE accountId = :accountId")
    fun getAll(accountId: String): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules WHERE accountId = :accountId AND enabled = 1")
    fun getActive(accountId: String): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules WHERE accountId = :accountId AND enabled = 1")
    suspend fun getActiveList(accountId: String): List<FilterRuleEntity>

    @Delete
    suspend fun delete(rule: FilterRuleEntity)

    @Query("DELETE FROM filter_rules WHERE ruleId = :ruleId")
    suspend fun deleteById(ruleId: String)

    @Query("UPDATE filter_rules SET enabled = :enabled WHERE ruleId = :ruleId")
    suspend fun setEnabled(ruleId: String, enabled: Boolean)
}
