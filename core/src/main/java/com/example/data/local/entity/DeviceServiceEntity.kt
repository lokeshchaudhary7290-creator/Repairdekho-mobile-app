package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "device_services",
    indices = [
        Index(value = ["deviceModelId"]),
        Index(value = ["serviceId"]),
        Index(value = ["deviceModelId", "serviceId"], unique = true)
    ]
)
data class DeviceServiceEntity(
    @PrimaryKey
    val id: String, // e.g. "ds_ip15pm_screen"
    val deviceModelId: String, // references DeviceModelEntity.id
    val serviceId: String, // references RepairIssueEntity.id
    val serviceTitle: String,
    val serviceSubtitle: String,
    val tagText: String = "Popular Fix",
    val warrantyText: String = "6 Months Warranty",
    val cost: Int, // device-specific repair cost
    val turnaroundMinutes: Int = 30,
    val iconKey: String = "screen",
    val isActive: Boolean = true
)
