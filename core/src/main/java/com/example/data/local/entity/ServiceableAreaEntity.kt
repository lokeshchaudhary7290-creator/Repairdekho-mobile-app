package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "serviceable_areas")
data class ServiceableAreaEntity(
    @PrimaryKey
    val pincode: String,
    val areaName: String,
    val city: String,
    val isActive: Boolean = true,
    val minOrderValue: Int = 149,
    val addedTimestamp: Long = System.currentTimeMillis()
)
