package com.example.util

import com.example.data.model.BookingStatus
import com.example.data.model.RepairBooking
import com.example.data.model.RepairIssueItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class WarrantySummary(
    val warrantyMonths: Int,
    val startDateText: String,
    val expiryDateText: String,
    val isCompleted: Boolean,
    val isEligibleForClaim: Boolean,
    val remainingDays: Int
)

object RepairWarrantyHelper {

    fun parseWarrantyMonthsFromText(warrantyText: String): Int {
        val normalized = warrantyText.trim().lowercase(Locale.ROOT)
        if (normalized.isBlank() || normalized.contains("no warranty")) return 0
        val numberMatch = Regex("(\\d+)").find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return when {
            normalized.contains("year") -> (numberMatch ?: 1) * 12
            normalized.contains("month") -> numberMatch ?: 6
            else -> numberMatch ?: 6
        }.coerceIn(0, 60)
    }

    fun inferWarrantyMonths(
        isInspectionOnly: Boolean,
        issues: List<RepairIssueItem>
    ): Int {
        if (isInspectionOnly) return 0
        if (issues.isEmpty()) return 6
        return issues.maxOfOrNull { parseWarrantyMonthsFromText(it.warrantyText) } ?: 6
    }

    fun resolveEffectiveWarrantyMonths(booking: RepairBooking): Int {
        if (booking.isInspectionOnly) return 0
        if (booking.warrantyMonths > 0) return booking.warrantyMonths
        return inferWarrantyMonths(false, booking.selectedIssues)
    }

    fun calculateExpiryMillis(startMillis: Long, warrantyMonths: Int): Long {
        if (startMillis <= 0L || warrantyMonths <= 0) return 0L
        val cal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            add(Calendar.MONTH, warrantyMonths)
        }
        return cal.timeInMillis
    }

    fun isWithinWarranty(
        booking: RepairBooking,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (booking.status != BookingStatus.COMPLETED) return false
        val months = resolveEffectiveWarrantyMonths(booking)
        if (months <= 0) return false
        val start = booking.completedAtMillis.takeIf { it > 0L } ?: booking.bookingTimestamp
        if (start <= 0L) return false
        val expiry = calculateExpiryMillis(start, months)
        return nowMillis <= expiry
    }

    fun summarizeWarranty(
        booking: RepairBooking,
        nowMillis: Long = System.currentTimeMillis()
    ): WarrantySummary {
        val months = resolveEffectiveWarrantyMonths(booking)
        val isCompleted = booking.status == BookingStatus.COMPLETED
        val start = when {
            booking.completedAtMillis > 0L -> booking.completedAtMillis
            isCompleted && booking.bookingTimestamp > 0L -> booking.bookingTimestamp
            else -> 0L
        }
        if (!isCompleted || start <= 0L || months <= 0) {
            return WarrantySummary(
                warrantyMonths = months,
                startDateText = if (isCompleted) formatDate(start) else "Activates on completion",
                expiryDateText = if (months == 0) "Diagnostic only" else "$months Months from completion",
                isCompleted = isCompleted,
                isEligibleForClaim = false,
                remainingDays = 0
            )
        }
        val expiryMillis = calculateExpiryMillis(start, months)
        val diffMillis = expiryMillis - nowMillis
        val remainingDays = if (diffMillis >= 0L) {
            (diffMillis / (24L * 60L * 60L * 1000L)).toInt()
        } else {
            0
        }
        return WarrantySummary(
            warrantyMonths = months,
            startDateText = formatDate(start),
            expiryDateText = formatDate(expiryMillis),
            isCompleted = true,
            isEligibleForClaim = diffMillis >= 0L,
            remainingDays = remainingDays
        )
    }

    fun formatDate(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(epochMillis))
    }
}
