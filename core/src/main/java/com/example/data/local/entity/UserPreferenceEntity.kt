package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_preferences")
data class UserPreferenceEntity(
    @PrimaryKey
    val id: Int = 1,
    val lastSelectedCategory: String = "PHONE",
    val lastSelectedBrandId: String = "apple",
    val lastSelectedModelId: String = "m_ip15pm",
    val savedName: String = "Nishant Jaat",
    val savedPhone: String = "+91 98765 43210",
    val savedAddress: String = "Flat 402, Lotus Boulevard, Sector 100, Noida",
    val savedCity: String = "Delhi NCR",
    val isOnboarded: Boolean = false,
    val savedPincode: String = "201301",
    val isLocationPermissionGranted: Boolean = false,
    val savedCartItemIds: String = "",
    val autoPushNotificationsEnabled: Boolean = true,
    val manualForceOfflineSyncEnabled: Boolean = false
)
