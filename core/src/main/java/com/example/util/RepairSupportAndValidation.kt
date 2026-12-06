package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.util.Calendar

object BookingScheduleHelper {
    const val DEFAULT_BOOKING_SLOT = "2 PM - 4 PM"
    val slotOptions: List<String> = listOf("10 AM - 12 PM", DEFAULT_BOOKING_SLOT, "5 PM - 7 PM")

    private val monthNames = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val dayNames = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    fun generateBookingDates(baseCalendar: Calendar = Calendar.getInstance()): List<String> {
        val calendar = baseCalendar.clone() as Calendar
        val dates = mutableListOf<String>()
        for (i in 0..3) {
            val monthName = monthNames[calendar.get(Calendar.MONTH)]
            val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
            val dayOfWeek = dayNames[(calendar.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            val label = when (i) {
                0 -> "Today ($monthName $dayOfMonth)"
                1 -> "Tomorrow ($monthName $dayOfMonth)"
                else -> "$dayOfWeek ($monthName $dayOfMonth)"
            }
            dates.add(label)
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return dates
    }

    fun defaultTomorrowDate(baseCalendar: Calendar = Calendar.getInstance()): String {
        val dates = generateBookingDates(baseCalendar)
        return dates.getOrElse(1) { dates.firstOrNull() ?: "Tomorrow" }
    }

    fun resolveDateSelection(initialDate: String, availableDates: List<String>): String {
        val trimmed = initialDate.trim()
        return if (trimmed.isNotBlank() && availableDates.contains(trimmed)) {
            trimmed
        } else {
            availableDates.getOrElse(1) { availableDates.firstOrNull() ?: "Tomorrow" }
        }
    }

    fun resolveSlotSelection(initialSlot: String): String {
        val trimmed = initialSlot.trim()
        return when {
            slotOptions.contains(trimmed) -> trimmed
            trimmed == "2:00 PM - 4:00 PM" -> DEFAULT_BOOKING_SLOT
            else -> DEFAULT_BOOKING_SLOT
        }
    }
}

object InputValidator {
    private val indianMobileRegex = Regex("^[6-9]\\d{9}$")
    private val pincodeRegex = Regex("^\\d{6}$")
    private val otp4Regex = Regex("^\\d{4}$")

    fun extractDigits(input: String): String = input.filter { it.isDigit() }

    fun normalizeIndianMobile10(input: String): String? {
        val digits = extractDigits(input)
        val normalized = when {
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            else -> digits
        }
        return if (indianMobileRegex.matches(normalized)) normalized else null
    }

    fun formatIndianMobile(input: String): String {
        val tenDigits = normalizeIndianMobile10(input) ?: return input.trim()
        return "+91 ${tenDigits.substring(0, 5)} ${tenDigits.substring(5)}"
    }

    fun isValidIndianMobile(input: String): Boolean = normalizeIndianMobile10(input) != null

    fun isValidPincode(input: String): Boolean = pincodeRegex.matches(input.trim())

    fun isValidCustomerName(input: String): Boolean {
        val trimmed = input.trim()
        return trimmed.length >= 2 && trimmed.any { it.isLetter() }
    }

    fun isValidAddress(input: String): Boolean = input.trim().length >= 6

    fun isValidOtp(input: String): Boolean = otp4Regex.matches(input.trim())
}

object SupportContacts {
    const val HELPLINE_NUMBER_RAW = "+919999988888"
    const val HELPLINE_NUMBER_DISPLAY = "+91 99999 88888"
    const val WHATSAPP_NUMBER_DIGITS = "919999988888"

    fun openDialer(
        context: Context,
        phoneNumber: String = HELPLINE_NUMBER_RAW,
        noAppMessage: String = "No phone dialer app available ($HELPLINE_NUMBER_DISPLAY)"
    ): Boolean {
        val sanitized = phoneNumber.filter { it.isDigit() || it == '+' }.ifBlank { HELPLINE_NUMBER_RAW }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized")).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                Toast.makeText(context, noAppMessage, Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
            }
            false
        }
    }

    fun openWhatsAppSupport(
        context: Context,
        message: String = "Hello RepairDekho Support"
    ): Boolean = openWhatsAppToPhone(context, WHATSAPP_NUMBER_DIGITS, message)

    fun openWhatsAppToPhone(
        context: Context,
        phoneNumber: String = WHATSAPP_NUMBER_DIGITS,
        message: String = "Hello from RepairDekho Technician"
    ): Boolean {
        val rawDigits = phoneNumber.filter { it.isDigit() }
        val waDigits = when {
            rawDigits.length == 10 -> "91$rawDigits"
            rawDigits.isNotBlank() -> rawDigits
            else -> WHATSAPP_NUMBER_DIGITS
        }
        val uri = Uri.parse("https://wa.me/$waDigits?text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                Toast.makeText(
                    context,
                    "WhatsApp or browser not available. Helpline: $HELPLINE_NUMBER_DISPLAY",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (_: Exception) {
            }
            false
        }
    }

    fun openMapsNavigation(
        context: Context,
        address: String
    ): Boolean {
        val cleanAddress = address.trim()
        if (cleanAddress.isBlank()) return false
        val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(cleanAddress)}")
        val intent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://maps.google.com/?q=${Uri.encode(cleanAddress)}")
                ).apply {
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
                true
            } catch (_: Exception) {
                try {
                    Toast.makeText(
                        context,
                        "No maps app available to navigate to $cleanAddress",
                        Toast.LENGTH_SHORT
                    ).show()
                } catch (_: Exception) {
                }
                false
            }
        }
    }
}
