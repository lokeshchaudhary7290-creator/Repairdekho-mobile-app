package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "customer_reviews")
data class ReviewEntity(
    @PrimaryKey
    val id: String,
    val customerName: String,
    val location: String,
    val deviceModelId: String,
    val deviceModelName: String,
    val brandId: String,
    val serviceId: String,
    val serviceTitle: String,
    val rating: Int,
    val reviewText: String,
    val dateText: String,
    val isVerifiedDoorstep: Boolean = true,
    val turnaroundMinutes: Int = 30,
    val helpfulCount: Int = 14,
    val timestamp: Long = System.currentTimeMillis()
)
