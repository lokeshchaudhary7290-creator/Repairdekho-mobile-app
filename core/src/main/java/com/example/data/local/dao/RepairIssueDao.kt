package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.RepairIssueEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RepairIssueDao {
    @Query("SELECT * FROM repair_issues ORDER BY estimatedCost DESC")
    fun getAllIssues(): Flow<List<RepairIssueEntity>>

    @Query("SELECT * FROM repair_issues WHERE isActive = 1 ORDER BY estimatedCost DESC")
    fun getActiveIssues(): Flow<List<RepairIssueEntity>>

    @Query("SELECT COUNT(*) FROM repair_issues")
    suspend fun getIssueCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssue(issue: RepairIssueEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssues(issues: List<RepairIssueEntity>)

    @Query("UPDATE repair_issues SET estimatedCost = :newCost WHERE id = :id")
    suspend fun updateCost(id: String, newCost: Int)

    @Query("UPDATE repair_issues SET title = :title, subtitle = :subtitle, tagText = :tagText, warrantyText = :warrantyText, estimatedCost = :estimatedCost, turnaroundMinutes = :turnaroundMinutes, iconKey = :iconKey, isActive = :isActive WHERE id = :id")
    suspend fun updateIssueDetails(
        id: String,
        title: String,
        subtitle: String,
        tagText: String,
        warrantyText: String,
        estimatedCost: Int,
        turnaroundMinutes: Int,
        iconKey: String,
        isActive: Boolean
    )

    @Query("UPDATE repair_issues SET isActive = :isActive WHERE id = :id")
    suspend fun updateActiveStatus(id: String, isActive: Boolean)

    @Query("DELETE FROM repair_issues WHERE id = :id")
    suspend fun deleteIssueById(id: String)
}
