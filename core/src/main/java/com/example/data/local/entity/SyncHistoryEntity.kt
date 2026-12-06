package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sync_history",
    indices = [Index(value = ["timestampMillis"])]
)
data class SyncHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val bookingId: String = "",
    val triggerSource: String,
    val status: String,
    val attemptedCount: Int,
    val syncedCount: Int,
    val failedCount: Int,
    val message: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
