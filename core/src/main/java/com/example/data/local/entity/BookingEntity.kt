package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "repair_bookings")
data class BookingEntity(
    @PrimaryKey
    val bookingId: String,
    val customerName: String,
    val customerPhone: String,
    val alternatePhone: String = "",
    val address: String,
    val landmark: String = "",
    val city: String = "Delhi NCR",
    val deviceModelName: String,
    val brandName: String,
    val issuesSummary: String, // Comma-separated issue titles
    val issuesDetails: String = "", // Detailed problem description per issue
    val customerNote: String = "", // Overall instructions / note
    val scheduledDate: String,
    val timeSlot: String,
    val status: String,
    val isInspectionOnly: Boolean,
    val totalAmount: Int,
    val technicianName: String,
    val technicianPhone: String = "",
    val callCount: Int = 0,
    val lastContactNote: String = "",
    val rating: Int = 0,
    val cancellationReason: String = "",
    val bookingTimestamp: Long = System.currentTimeMillis(),
    val technicianUid: String = "",
    val technicianNotes: String = "",
    val proofPhotoUris: String = "",
    val paymentCollectionStatus: String = "Pending",
    val completionOtp: String = "",
    val paymentMethod: String = "Pay After Service",
    val paymentReference: String = "",
    val completedAtMillis: Long = 0L,
    val warrantyMonths: Int = 6,
    val selectedAccessories: String = "",
    val lastSyncedAtMillis: Long = 0L,
    val hasPendingOfflineSync: Boolean = false,
    val lastLocalModifiedAtMillis: Long = 0L
)
