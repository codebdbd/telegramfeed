package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.telegramfeed.core.database.entity.DiagnosticEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DiagnosticEntryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: DiagnosticEntryEntity): Long

    @Query("SELECT * FROM diagnostic_entries ORDER BY timestamp DESC LIMIT :limit")
    fun getRecent(limit: Int): Flow<List<DiagnosticEntryEntity>>

    @Query("SELECT * FROM diagnostic_entries ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentList(limit: Int): List<DiagnosticEntryEntity>

    @Query("DELETE FROM diagnostic_entries WHERE timestamp < :timestamp")
    suspend fun deleteOlderThan(timestamp: Long)

    @Query("DELETE FROM diagnostic_entries")
    suspend fun clearAll()
}
