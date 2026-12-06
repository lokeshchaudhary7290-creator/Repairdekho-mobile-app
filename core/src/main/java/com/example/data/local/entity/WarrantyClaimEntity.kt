package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "warranty_claims",
    indices = [
        Index(value = ["bookingId"]),
        Index(value = ["status"])
    ]
)
data class WarrantyClaimEntity(
    @PrimaryKey
    val claimId: String,
    val bookingId: String,
    val userId: String = "",
    val customerName: String,
    val customerPhone: String,
    val deviceModelName: String,
    val brandName: String,
    val issueDescription: String,
    val status: String = "Submitted",
    val resolutionNotes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
