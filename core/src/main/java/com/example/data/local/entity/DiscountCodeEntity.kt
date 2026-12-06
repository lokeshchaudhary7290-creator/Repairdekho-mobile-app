package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "discount_codes")
data class DiscountCodeEntity(
    @PrimaryKey
    val code: String, // e.g. "REPAIR200"
    val title: String, // e.g. "Flat ₹200 Off on Screen & Battery"
    val description: String, // e.g. "Valid on all doorstep repairs above ₹999"
    val discountAmount: Int, // e.g. 200
    val discountType: String = "FLAT", // FLAT or PERCENTAGE
    val minOrderValue: Int = 999,
    val isActive: Boolean = true,
    val addedTimestamp: Long = System.currentTimeMillis()
)
