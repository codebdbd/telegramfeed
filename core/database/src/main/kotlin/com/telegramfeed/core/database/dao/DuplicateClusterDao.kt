package com.telegramfeed.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.telegramfeed.core.database.entity.ClusterMemberEntity
import com.telegramfeed.core.database.entity.DuplicateClusterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DuplicateClusterDao {

    @Upsert
    suspend fun upsertCluster(cluster: DuplicateClusterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMembers(members: List<ClusterMemberEntity>)

    @Query("SELECT * FROM duplicate_clusters WHERE accountId = :accountId AND exactFingerprint = :fingerprint LIMIT 1")
    suspend fun findClusterByFingerprint(accountId: String, fingerprint: String): DuplicateClusterEntity?

    @Query("SELECT * FROM cluster_members WHERE clusterId = :clusterId")
    suspend fun getMembers(clusterId: String): List<ClusterMemberEntity>

    @Query("SELECT * FROM cluster_members WHERE clusterId = :clusterId")
    fun getMembersFlow(clusterId: String): Flow<List<ClusterMemberEntity>>

    @Query("SELECT clusterId FROM cluster_members WHERE accountId = :accountId AND chatId = :chatId AND messageId = :messageId LIMIT 1")
    suspend fun getClusterIdForMessage(accountId: String, chatId: Long, messageId: Long): String?

    @Query("DELETE FROM cluster_members WHERE clusterId = :clusterId AND accountId = :accountId AND chatId = :chatId AND messageId = :messageId")
    suspend fun removeMember(clusterId: String, accountId: String, chatId: Long, messageId: Long)

    @Query("DELETE FROM duplicate_clusters WHERE clusterId = :clusterId")
    suspend fun deleteCluster(clusterId: String)

    @Query("DELETE FROM cluster_members WHERE clusterId = :clusterId")
    suspend fun deleteMembers(clusterId: String)

    @Transaction
    suspend fun deleteClusterAndMembers(clusterId: String) {
        deleteMembers(clusterId)
        deleteCluster(clusterId)
    }
}
