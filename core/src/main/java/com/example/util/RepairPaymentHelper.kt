package com.example.util

import android.content.Intent
import android.net.Uri
import java.util.Locale

data class UpiPaymentResult(
    val isSuccess: Boolean,
    val transactionRef: String,
    val statusLabel: String
)

object RepairPaymentHelper {

    const val MERCHANT_VPA = "repairdekho@icici"
    const val MERCHANT_NAME = "RepairDekho Doorstep Care"

    fun buildUpiPaymentUri(
        amountInr: Int,
        bookingRef: String,
        note: String = "RepairDekho Doorstep Repair"
    ): Uri {
        val safeAmount = String.format(Locale.US, "%.2f", amountInr.coerceAtLeast(1).toDouble())
        val txnRef = bookingRef.ifBlank { "RD${System.currentTimeMillis()}" }
        return Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", MERCHANT_VPA)
            .appendQueryParameter("pn", MERCHANT_NAME)
            .appendQueryParameter("tr", txnRef)
            .appendQueryParameter("tn", note.take(60))
            .appendQueryParameter("am", safeAmount)
            .appendQueryParameter("cu", "INR")
            .build()
    }

    fun createUpiPaymentIntent(
        amountInr: Int,
        bookingRef: String,
        note: String = "RepairDekho Doorstep Repair"
    ): Intent {
        val uri = buildUpiPaymentUri(amountInr = amountInr, bookingRef = bookingRef, note = note)
        return Intent(Intent.ACTION_VIEW, uri)
    }

    private val txnRefRegex = Regex("^[A-Za-z0-9\\-_]{6,64}$")

    fun isValidTransactionReference(ref: String): Boolean =
        txnRefRegex.matches(ref.trim())

    fun parseUpiResponse(data: Intent?): UpiPaymentResult {
        val rawResponse = data?.getStringExtra("response").orEmpty()
        if (rawResponse.isBlank()) {
            return UpiPaymentResult(
                isSuccess = false,
                transactionRef = "",
                statusLabel = "CANCELLED"
            )
        }
        val params = rawResponse.split("&")
            .mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else part.substring(0, idx).trim().lowercase(Locale.ROOT) to part.substring(idx + 1).trim()
            }
            .toMap()

        val status = params["status"].orEmpty().uppercase(Locale.ROOT)
        val rawTxnRef = (params["txnref"]
            ?: params["approvalrefno"]
            ?: params["txnid"]
            ?: "").trim()
        val hasValidRef = isValidTransactionReference(rawTxnRef)
        val isSuccess = status == "SUCCESS" && hasValidRef
        val statusLabel = when {
            status == "SUCCESS" && !hasValidRef -> "MISSING_TXN_REF"
            status.isNotBlank() -> status
            else -> "UNKNOWN"
        }
        return UpiPaymentResult(
            isSuccess = isSuccess,
            transactionRef = if (hasValidRef) rawTxnRef else "",
            statusLabel = statusLabel
        )
    }
}
