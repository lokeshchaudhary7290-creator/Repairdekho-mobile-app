package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room database entity for mobile and gadget device models in the RepairDekho catalog.
 * Supports synchronization with remote Firebase backend.
 */
@Entity(
    tableName = "device_models",
    indices = [Index(value = ["brandId"])]
)
data class DeviceModel(
    @PrimaryKey
    val id: String,
    val brandId: String,
    val name: String,
    val modelNumber: String,
    val deviceType: String, // PHONE, TABLET, IPAD, APPLE_WATCH
    val startingPrice: Int,
    val isActive: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis()
)

typealias DeviceModelEntity = DeviceModel
