package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity storing an immutable log of state transitions (e.g., Requested -> In Progress -> Repaired -> Delivered)
 * for each user repair order.
 */
@Entity(
    tableName = "repair_order_status_history",
    indices = [
        Index(value = ["orderId"]),
        Index(value = ["changedAtMillis"])
    ]
)
data class RepairOrderStatusHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val orderId: String,
    val previousStatus: String,
    val newStatus: String,
    val statusNote: String = "",
    val updatedBy: String = "System",
    val changedAtMillis: Long = System.currentTimeMillis()
)
