package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Normalized Room entity representing a mobile/gadget brand in the RepairDekho catalog.
 */
@Entity(
    tableName = "device_brands",
    indices = [Index(value = ["sortOrder"])]
)
data class BrandEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val shortCode: String,
    val brandColorHex: Long,
    val textColorHex: Long = 0xFFFFFFFF,
    val sortOrder: Int = 0,
    val isActive: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis()
)
