package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity representing a user-submitted mobile repair booking order
 * capturing brand, model, issue description, preferred appointment time, and live status.
 */
@Entity(
    tableName = "mobile_repair_orders",
    indices = [
        Index(value = ["status"]),
        Index(value = ["createdAtMillis"])
    ]
)
data class MobileRepairOrderEntity(
    @PrimaryKey
    val orderId: String,
    val bookingId: String = "",
    val deviceBrand: String,
    val deviceModel: String,
    val issueDescription: String,
    val preferredAppointmentTime: String,
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val selectedServiceTitle: String = "",
    val estimatedPrice: Int = 0,
    val status: String = "Requested",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
