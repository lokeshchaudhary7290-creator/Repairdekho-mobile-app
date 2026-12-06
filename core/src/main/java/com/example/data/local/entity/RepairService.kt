package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

/**
 * Room database entity for repair services (Screen replacement, Battery service, Charging port, etc.)
 * in the catalog management system. Supports bi-directional synchronization with remote Firebase backend.
 */
@Entity(tableName = "repair_services")
data class RepairService(
    @PrimaryKey
    val id: String, // e.g. "service_screen_replacement"
    val title: String,
    val description: String,
    val cost: Int,
    val turnaroundMinutes: Int = 30,
    val warrantyMonths: Int = 6,
    val category: String = "general", // screen, battery, charging, camera, speaker, general
    val tagText: String = "Genuine Fix",
    val iconKey: String = "build",
    val isActive: Boolean = true,
    val lastUpdated: Long = System.currentTimeMillis()
) {
    @Ignore
    constructor(
        id: String,
        serviceName: String,
        description: String,
        estimatedPrice: Int,
        repairCategory: String
    ) : this(
        id = id,
        title = serviceName,
        description = description,
        cost = estimatedPrice,
        category = repairCategory,
        iconKey = repairCategory.ifBlank { "build" }
    )

    val serviceName: String
        get() = title

    val estimatedPrice: Int
        get() = cost

    val repairCategory: String
        get() = category
}

typealias RepairServiceEntity = RepairService
