package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "repair_issues")
data class RepairIssueEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val subtitle: String,
    val tagText: String = "Tap to fix",
    val warrantyText: String,
    val estimatedCost: Int,
    val turnaroundMinutes: Int,
    val iconKey: String,
    val isActive: Boolean = true
)
