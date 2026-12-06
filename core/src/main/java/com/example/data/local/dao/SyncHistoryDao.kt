package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.SyncHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncHistoryDao {

    @Query("SELECT * FROM sync_history ORDER BY timestampMillis DESC, id DESC")
    fun observeSyncHistory(): Flow<List<SyncHistoryEntity>>

    @Query("SELECT * FROM sync_history ORDER BY timestampMillis DESC, id DESC")
    suspend fun getSyncHistoryOnce(): List<SyncHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncAttempt(entry: SyncHistoryEntity): Long

    @Query("DELETE FROM sync_history")
    suspend fun clearSyncHistory()
}
