package com.example.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val city: String = "Delhi NCR",
    val pincode: String = "",
    @get:PropertyName("isOnboarded")
    @field:PropertyName("isOnboarded")
    val isOnboarded: Boolean = false,
    val savedCartItemIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreBooking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val alternatePhone: String = "",
    val address: String = "",
    val landmark: String = "",
    val city: String = "Delhi NCR",
    val deviceModelName: String = "",
    val brandName: String = "",
    val issuesSummary: String = "",
    val issuesDetails: String = "",
    val customerNote: String = "",
    val scheduledDate: String = "",
    val timeSlot: String = "",
    val status: String = "Scheduled",
    @get:PropertyName("isInspectionOnly")
    @field:PropertyName("isInspectionOnly")
    val isInspectionOnly: Boolean = false,
    val totalAmount: Long = 0L,
    val technicianName: String = "Awaiting Assignment",
    val technicianPhone: String = "",
    val technicianUid: String = "",
    val technicianNotes: String = "",
    val proofPhotoUris: String = "",
    val paymentCollectionStatus: String = "Pending",
    val completionOtp: String = "",
    val callCount: Long = 0L,
    val lastContactNote: String = "",
    val rating: Long = 0L,
    val cancellationReason: String = "",
    val paymentMethod: String = "Pay After Service",
    val paymentReference: String = "",
    val completedAtMillis: Long = 0L,
    val warrantyMonths: Long = 6L,
    val selectedAccessories: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreOrderStatusHistory(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val userId: String = "",
    val technicianUid: String = "",
    val technicianName: String = "",
    val previousStatus: String = "",
    val newStatus: String = "",
    val statusNote: String = "",
    val updatedBy: String = "",
    val changedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreBookingProofPhoto(
    @DocumentId val id: String = "",
    val photoId: String = "",
    val bookingId: String = "",
    val userId: String = "",
    val technicianUid: String = "",
    val mimeType: String = "image/jpeg",
    val imageBase64: String = "",
    val capturedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreWarrantyClaim(
    @DocumentId val id: String = "",
    val claimId: String = "",
    val bookingId: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deviceModelName: String = "",
    val brandName: String = "",
    val issueDescription: String = "",
    val status: String = "Submitted",
    val resolutionNotes: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreTechnician(
    @DocumentId val id: String = "",
    val uid: String = "",
    val techId: String = "",
    val inviteId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val specialty: String = "",
    val rating: Double = 4.8,
    val completedJobs: Long = 0L,
    @get:PropertyName("isActive")
    @field:PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreTechnicianInvite(
    @DocumentId val id: String = "",
    val inviteId: String = "",
    val techId: String = "",
    val emailLower: String = "",
    val name: String = "",
    val phone: String = "",
    val specialty: String = "",
    val rating: Double = 4.8,
    val completedJobs: Long = 0L,
    @get:PropertyName("isActive")
    @field:PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val location: String = "",
    val deviceModelId: String = "",
    val deviceModelName: String = "",
    val brandId: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val rating: Long = 5L,
    val reviewText: String = "",
    val dateText: String = "Just now",
    @get:PropertyName("isVerifiedDoorstep")
    @field:PropertyName("isVerifiedDoorstep")
    val isVerifiedDoorstep: Boolean = true,
    val turnaroundMinutes: Long = 30L,
    val helpfulCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreServiceableArea(
    @DocumentId val id: String = "",
    val pincode: String = "",
    val areaName: String = "",
    val city: String = "",
    @get:PropertyName("isActive")
    @field:PropertyName("isActive")
    val isActive: Boolean = true,
    val minOrderValue: Long = 149L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreDiscountCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val discountAmount: Long = 0L,
    val discountType: String = "FLAT",
    val minOrderValue: Long = 499L,
    @get:PropertyName("isActive")
    @field:PropertyName("isActive")
    val isActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
