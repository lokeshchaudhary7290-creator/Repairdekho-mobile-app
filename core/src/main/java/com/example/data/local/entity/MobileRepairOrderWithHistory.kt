package com.example.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Relational Room projection pairing a mobile repair order with all persisted status transition events.
 */
data class MobileRepairOrderWithHistory(
    @Embedded
    val order: MobileRepairOrderEntity,
    @Relation(
        parentColumn = "orderId",
        entityColumn = "orderId"
    )
    val statusHistory: List<RepairOrderStatusHistoryEntity>
)
