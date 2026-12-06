package com.example.data.model

enum class DeviceType(val label: String) {
    PHONE("Phone"),
    TABLET("Tablet"),
    IPAD("iPad"),
    APPLE_WATCH("Apple Watch")
}

data class BrandItem(
    val id: String,
    val name: String,
    val shortCode: String,
    val brandColorHex: Long,
    val textColorHex: Long = 0xFFFFFFFF
)

data class DeviceModelItem(
    val id: String,
    val brandId: String,
    val name: String,
    val modelNumber: String,
    val deviceType: DeviceType = DeviceType.PHONE,
    val startingPrice: Int = 1499,
    val isActive: Boolean = true
)

data class RepairIssueItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val tagText: String = "Tap to fix",
    val warrantyText: String,
    val estimatedCost: Int,
    val turnaroundMinutes: Int,
    val iconKey: String,
    val isActive: Boolean = true
)

data class AccessoryItem(
    val id: String,
    val name: String,
    val price: Int,
    val originalPrice: Int,
    val badge: String,
    val category: String,
    val rating: Float = 4.8f,
    val reviewsCount: Int = 1240,
    val iconKey: String
)

enum class BookingStatus(val displayName: String, val colorHex: Long) {
    SCHEDULED("Scheduled", 0xFFFF6F00),
    ASSIGNED("Technician Assigned", 0xFF0284C7),
    OUT_FOR_SERVICE("Out for Doorstep Visit", 0xFF7C3AED),
    IN_PROGRESS("Repair In Progress", 0xFFEAB308),
    COMPLETED("Completed & Tested", 0xFF16A34A),
    CANCELLED("Cancelled", 0xFFDC2626);

    fun completionFraction(): Float = when (this) {
        SCHEDULED -> 0.20f
        ASSIGNED -> 0.40f
        OUT_FOR_SERVICE -> 0.65f
        IN_PROGRESS -> 0.85f
        COMPLETED -> 1.0f
        CANCELLED -> 0.0f
    }

    fun completionPercentage(): Int = (completionFraction() * 100).toInt()

    fun stageStepNumber(): Int = when (this) {
        SCHEDULED -> 1
        ASSIGNED -> 2
        OUT_FOR_SERVICE -> 3
        IN_PROGRESS -> 4
        COMPLETED -> 5
        CANCELLED -> 0
    }

    companion object {
        fun fromDisplayName(name: String): BookingStatus {
            return entries.firstOrNull { 
                it.displayName.equals(name, ignoreCase = true) || it.name.equals(name, ignoreCase = true) 
            } ?: SCHEDULED
        }
    }
}

enum class PaymentCollectionStatus(val displayName: String) {
    PENDING("Pending"),
    CASH_COLLECTED("Cash Collected (COD)"),
    UPI_COLLECTED("UPI Collected"),
    PAID_ONLINE("Paid Online");

    companion object {
        fun fromDisplayName(value: String): PaymentCollectionStatus {
            return entries.firstOrNull {
                it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
            } ?: PENDING
        }
    }
}

enum class PaymentMethodOption(val displayName: String, val subtitle: String) {
    PAY_AFTER_SERVICE(
        displayName = "Pay After Service",
        subtitle = "Zero advance • Pay via Cash or UPI after doorstep testing"
    ),
    UPI_PREPAY(
        displayName = "UPI Prepay",
        subtitle = "Instant UPI checkout via GPay, PhonePe, Paytm or BHIM"
    );

    companion object {
        fun fromDisplayName(value: String): PaymentMethodOption {
            return entries.firstOrNull {
                it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
            } ?: PAY_AFTER_SERVICE
        }
    }
}

enum class WarrantyClaimStatus(val displayName: String, val colorHex: Long) {
    SUBMITTED("Submitted", 0xFFEA580C),
    UNDER_REVIEW("Under Review", 0xFF0284C7),
    APPROVED("Approved - Tech Scheduled", 0xFF7C3AED),
    RESOLVED("Resolved", 0xFF16A34A),
    REJECTED("Rejected", 0xFFDC2626);

    companion object {
        fun fromDisplayName(value: String): WarrantyClaimStatus {
            return entries.firstOrNull {
                it.displayName.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true)
            } ?: SUBMITTED
        }
    }
}

data class WarrantyClaimItem(
    val claimId: String,
    val bookingId: String,
    val userId: String = "",
    val customerName: String,
    val customerPhone: String,
    val deviceModelName: String,
    val brandName: String,
    val issueDescription: String,
    val status: WarrantyClaimStatus = WarrantyClaimStatus.SUBMITTED,
    val resolutionNotes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class TechnicianItem(
    val id: String,
    val name: String,
    val phone: String,
    val rating: Float,
    val specialty: String,
    val completedJobs: Int,
    val uid: String = "",
    val email: String = "",
    val isActive: Boolean = true
)

data class RepairBooking(
    val bookingId: String,
    val customerName: String,
    val customerPhone: String,
    val alternatePhone: String = "",
    val address: String,
    val landmark: String = "",
    val city: String = "Delhi NCR",
    val deviceModelName: String,
    val brandName: String,
    val selectedIssues: List<RepairIssueItem>,
    val issuesSummary: String = "",
    val issuesDetails: String = "",
    val customerNote: String = "",
    val scheduledDate: String,
    val timeSlot: String,
    val status: BookingStatus = BookingStatus.SCHEDULED,
    val isInspectionOnly: Boolean = false,
    val totalAmount: Int = 0,
    val technicianName: String = "Awaiting Assignment",
    val technicianPhone: String = "",
    val callCount: Int = 0,
    val lastContactNote: String = "",
    val rating: Int = 0,
    val cancellationReason: String? = null,
    val bookingTimestamp: Long = System.currentTimeMillis(),
    val technicianUid: String = "",
    val technicianNotes: String = "",
    val proofPhotoUris: List<String> = emptyList(),
    val paymentCollectionStatus: String = PaymentCollectionStatus.PENDING.displayName,
    val completionOtp: String = "",
    val paymentMethod: String = PaymentMethodOption.PAY_AFTER_SERVICE.displayName,
    val paymentReference: String = "",
    val completedAtMillis: Long = 0L,
    val warrantyMonths: Int = 6,
    val selectedAccessories: List<String> = emptyList(),
    val lastSyncedAtMillis: Long = 0L,
    val hasPendingOfflineSync: Boolean = false,
    val lastLocalModifiedAtMillis: Long = 0L
)

data class OfferItem(
    val id: String,
    val title: String,
    val description: String,
    val couponCode: String,
    val discountText: String,
    val discountAmount: Int = 150,
    val minOrderValue: Int = 999,
    val isActive: Boolean = true
)

data class AssociatedServiceItem(
    val id: String,
    val deviceModelId: String,
    val serviceId: String,
    val title: String,
    val subtitle: String,
    val tagText: String,
    val warrantyText: String,
    val cost: Int,
    val turnaroundMinutes: Int,
    val iconKey: String,
    val isActive: Boolean = true
)

sealed class ServiceEligibility {
    data object PermissionRequired : ServiceEligibility()
    data class Checking(val message: String = "Detecting location via Fused Location Provider & verifying doorstep hubs...") : ServiceEligibility()
    data class Eligible(
        val pincode: String,
        val areaName: String,
        val city: String
    ) : ServiceEligibility()
    data class Unsupported(
        val pincode: String,
        val detectedArea: String,
        val authorizedHubs: List<String>
    ) : ServiceEligibility()
}

enum class SyncAttemptStatus(val label: String) {
    SUCCESS("Synced"),
    PARTIAL("Partial"),
    FAILED("Failed");

    companion object {
        fun fromName(value: String): SyncAttemptStatus {
            return entries.firstOrNull {
                it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true)
            } ?: FAILED
        }
    }
}

data class SyncHistoryItem(
    val id: Long = 0L,
    val bookingId: String = "",
    val triggerSource: String,
    val status: SyncAttemptStatus,
    val attemptedCount: Int,
    val syncedCount: Int,
    val failedCount: Int,
    val message: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

enum class SimpleRepairOrderStatus(
    val label: String,
    val stepNumber: Int,
    val colorHex: Long,
    val subtitle: String
) {
    REQUESTED(
        label = "Requested",
        stepNumber = 1,
        colorHex = 0xFFFF6F00,
        subtitle = "Repair request logged and awaiting technician"
    ),
    IN_PROGRESS(
        label = "In Progress",
        stepNumber = 2,
        colorHex = 0xFF0284C7,
        subtitle = "Technician is diagnosing or repairing device"
    ),
    REPAIRED(
        label = "Repaired",
        stepNumber = 3,
        colorHex = 0xFF7C3AED,
        subtitle = "Repair completed & quality checks passed"
    ),
    DELIVERED(
        label = "Delivered",
        stepNumber = 4,
        colorHex = 0xFF16A34A,
        subtitle = "Device delivered & warranty activated"
    ),
    CANCELLED(
        label = "Cancelled",
        stepNumber = 0,
        colorHex = 0xFFDC2626,
        subtitle = "Order cancelled"
    );

    fun nextStage(): SimpleRepairOrderStatus? = when (this) {
        REQUESTED -> IN_PROGRESS
        IN_PROGRESS -> REPAIRED
        REPAIRED -> DELIVERED
        DELIVERED, CANCELLED -> null
    }

    fun toBookingStatus(): BookingStatus = when (this) {
        REQUESTED -> BookingStatus.SCHEDULED
        IN_PROGRESS -> BookingStatus.IN_PROGRESS
        REPAIRED -> BookingStatus.IN_PROGRESS
        DELIVERED -> BookingStatus.COMPLETED
        CANCELLED -> BookingStatus.CANCELLED
    }

    companion object {
        val activeStages: List<SimpleRepairOrderStatus> = listOf(
            REQUESTED,
            IN_PROGRESS,
            REPAIRED,
            DELIVERED
        )

        fun fromLabel(value: String): SimpleRepairOrderStatus {
            return entries.firstOrNull {
                it.label.equals(value.trim(), ignoreCase = true) ||
                    it.name.equals(value.trim(), ignoreCase = true)
            } ?: REQUESTED
        }

        fun fromBookingStatus(status: BookingStatus): SimpleRepairOrderStatus = when (status) {
            BookingStatus.SCHEDULED, BookingStatus.ASSIGNED -> REQUESTED
            BookingStatus.OUT_FOR_SERVICE, BookingStatus.IN_PROGRESS -> IN_PROGRESS
            BookingStatus.COMPLETED -> DELIVERED
            BookingStatus.CANCELLED -> CANCELLED
        }
    }
}

