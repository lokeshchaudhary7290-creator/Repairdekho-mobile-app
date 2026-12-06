package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.RepairBooking
import com.example.ui.dialogs.getCalibratedIssueCost
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream
import kotlin.math.roundToInt

data class GstBreakdown(
    val grossTotal: Int,
    val taxableValue: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val totalGst: Double,
    val sacCode: String = "998714"
)

object RepairInvoiceHelper {

    fun calculateInclusiveGst(grossAmountInr: Int): GstBreakdown {
        val safeGross = grossAmountInr.coerceAtLeast(0)
        val rawTaxable = safeGross / 1.18
        val taxableRounded = (rawTaxable * 100.0).roundToInt() / 100.0
        val totalGst = ((safeGross - taxableRounded) * 100.0).roundToInt() / 100.0
        val cgst = ((totalGst / 2.0) * 100.0).roundToInt() / 100.0
        val sgst = ((totalGst - cgst) * 100.0).roundToInt() / 100.0
        return GstBreakdown(
            grossTotal = safeGross,
            taxableValue = taxableRounded,
            cgstAmount = cgst,
            sgstAmount = sgst,
            totalGst = totalGst
        )
    }

    fun generateInvoicePdfBytes(
        booking: RepairBooking,
        matchedModel: DeviceModelItem? = null,
        deviceServices: List<AssociatedServiceItem> = emptyList()
    ): ByteArray {
        val warrantySummary = RepairWarrantyHelper.summarizeWarranty(booking)
        val gst = calculateInclusiveGst(booking.totalAmount)
        return try {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val accentPaint = Paint().apply {
                color = Color.rgb(255, 87, 34)
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headingPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(51, 65, 85)
                textSize = 10.5f
            }
            val mutedPaint = Paint().apply {
                color = Color.rgb(100, 116, 139)
                textSize = 9.5f
            }
            val linePaint = Paint().apply {
                color = Color.rgb(226, 232, 240)
                strokeWidth = 1.2f
            }

            var y = 52f
            val left = 40f
            val right = 555f

            canvas.drawText("RepairDekho Doorstep Care Pvt. Ltd.", left, y, titlePaint)
            y += 18f
            canvas.drawText("TAX INVOICE • SAC 998714 • GSTIN: 07AAACR9987E1Z5", left, y, accentPaint)
            y += 14f
            canvas.drawText("Delhi-NCR Hub Network • Support: +91 98765 43210 • support@repairdekho.in", left, y, mutedPaint)
            y += 16f
            canvas.drawLine(left, y, right, y, linePaint)
            y += 22f

            canvas.drawText("Invoice Number: INV-${booking.bookingId}", left, y, headingPaint)
            canvas.drawText("Booking Status: ${booking.status.displayName}", 330f, y, bodyPaint)
            y += 16f
            canvas.drawText("Customer: ${booking.customerName}", left, y, bodyPaint)
            canvas.drawText("Phone: ${booking.customerPhone}", 330f, y, bodyPaint)
            y += 16f
            canvas.drawText("Service Address: ${booking.address.take(55)}", left, y, bodyPaint)
            y += 16f
            canvas.drawText("Device: ${booking.brandName} ${booking.deviceModelName}", left, y, bodyPaint)
            canvas.drawText("Technician: ${booking.technicianName}", 330f, y, bodyPaint)
            y += 16f
            canvas.drawText("Payment Mode: ${booking.paymentMethod} (${booking.paymentCollectionStatus})", left, y, bodyPaint)
            if (booking.paymentReference.isNotBlank()) {
                canvas.drawText("Txn Ref: ${booking.paymentReference.take(24)}", 330f, y, bodyPaint)
            }
            y += 20f
            canvas.drawLine(left, y, right, y, linePaint)
            y += 22f

            canvas.drawText("ITEMIZED SERVICES (SAC 998714)", left, y, headingPaint)
            canvas.drawText("AMOUNT (INR)", 475f, y, headingPaint)
            y += 16f

            if (booking.isInspectionOnly) {
                canvas.drawText("• Doorstep Diagnostic Inspection", left, y, bodyPaint)
                canvas.drawText("Rs. 149.00", 480f, y, bodyPaint)
                y += 16f
            } else if (booking.selectedIssues.isEmpty()) {
                canvas.drawText("• ${booking.issuesDetails.ifBlank { "Doorstep Repair Service" }.take(64)}", left, y, bodyPaint)
                canvas.drawText("Rs. ${booking.totalAmount}.00", 480f, y, bodyPaint)
                y += 16f
            } else {
                booking.selectedIssues.forEach { issue ->
                    val price = getCalibratedIssueCost(issue, matchedModel, deviceServices)
                    canvas.drawText("• ${issue.title} (${issue.warrantyText})", left, y, bodyPaint)
                    canvas.drawText("Rs. $price.00", 480f, y, bodyPaint)
                    y += 16f
                }
            }

            canvas.drawText("• Doorstep Visiting & Calibration Labor", left, y, bodyPaint)
            canvas.drawText("FREE", 480f, y, bodyPaint)
            y += 18f
            canvas.drawLine(left, y, right, y, linePaint)
            y += 22f

            canvas.drawText("18% GST INCLUSIVE BREAKDOWN", left, y, headingPaint)
            y += 18f
            canvas.drawText("Taxable Service Value", left, y, bodyPaint)
            canvas.drawText("Rs. ${"%.2f".format(gst.taxableValue)}", 475f, y, bodyPaint)
            y += 16f
            canvas.drawText("CGST @ 9%", left, y, bodyPaint)
            canvas.drawText("Rs. ${"%.2f".format(gst.cgstAmount)}", 475f, y, bodyPaint)
            y += 16f
            canvas.drawText("SGST @ 9%", left, y, bodyPaint)
            canvas.drawText("Rs. ${"%.2f".format(gst.sgstAmount)}", 475f, y, bodyPaint)
            y += 16f
            canvas.drawLine(left, y, right, y, linePaint)
            y += 20f
            canvas.drawText("TOTAL INVOICE AMOUNT", left, y, titlePaint.apply { textSize = 14f })
            canvas.drawText("Rs. ${gst.grossTotal}.00", 470f, y, titlePaint)
            y += 28f

            canvas.drawText("WARRANTY COVERAGE", left, y, headingPaint)
            y += 16f
            val warrantyLine = if (warrantySummary.warrantyMonths <= 0) {
                "Diagnostic inspection only (no replacement part warranty applicable)."
            } else if (warrantySummary.isCompleted) {
                "${warrantySummary.warrantyMonths} Months Doorstep Warranty • Valid from ${warrantySummary.startDateText} until ${warrantySummary.expiryDateText}"
            } else {
                "${warrantySummary.warrantyMonths} Months Doorstep Warranty • Activates upon OTP-verified repair completion"
            }
            canvas.drawText(warrantyLine, left, y, bodyPaint)
            y += 26f
            canvas.drawText("This is a computer-generated GST tax invoice & digital warranty certificate.", left, y, mutedPaint)

            document.finishPage(page)
            val out = ByteArrayOutputStream()
            document.writeTo(out)
            document.close()
            out.toByteArray()
        } catch (_: Throwable) {
            buildFallbackPdfBytes(booking, gst, warrantySummary, matchedModel, deviceServices)
        }
    }

    private fun buildFallbackPdfBytes(
        booking: RepairBooking,
        gst: GstBreakdown,
        warrantySummary: WarrantySummary,
        matchedModel: DeviceModelItem?,
        deviceServices: List<AssociatedServiceItem>
    ): ByteArray {
        val lines = mutableListOf(
            "RepairDekho Doorstep Care Pvt. Ltd.",
            "TAX INVOICE | SAC ${gst.sacCode} | GSTIN: 07AAACR9987E1Z5",
            "Invoice: INV-${booking.bookingId} | Status: ${booking.status.displayName}",
            "Customer: ${booking.customerName} (${booking.customerPhone})",
            "Device: ${booking.brandName} ${booking.deviceModelName}",
            "Payment: ${booking.paymentMethod} (${booking.paymentCollectionStatus})"
        )
        if (booking.paymentReference.isNotBlank()) {
            lines.add("Transaction Ref: ${booking.paymentReference}")
        }
        if (booking.isInspectionOnly) {
            lines.add("Doorstep Diagnostic Inspection: Rs. 149.00")
        } else if (booking.selectedIssues.isEmpty()) {
            lines.add("${booking.issuesDetails.ifBlank { "Doorstep Repair Service" }}: Rs. ${booking.totalAmount}.00")
        } else {
            booking.selectedIssues.forEach { issue ->
                val price = getCalibratedIssueCost(issue, matchedModel, deviceServices)
                lines.add("${issue.title} (${issue.warrantyText}): Rs. $price.00")
            }
        }
        lines.add("Taxable Value: Rs. ${"%.2f".format(gst.taxableValue)}")
        lines.add("CGST @ 9%: Rs. ${"%.2f".format(gst.cgstAmount)} | SGST @ 9%: Rs. ${"%.2f".format(gst.sgstAmount)}")
        lines.add("Total Invoice Amount: Rs. ${gst.grossTotal}.00")
        lines.add(
            if (warrantySummary.warrantyMonths <= 0) "Warranty: Inspection Only"
            else "Warranty: ${warrantySummary.warrantyMonths}M (${warrantySummary.startDateText} - ${warrantySummary.expiryDateText})"
        )

        val streamContent = buildString {
            append("BT\n/F1 11 Tf\n40 790 Td\n16 TL\n")
            lines.forEachIndexed { idx, line ->
                val escaped = line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
                if (idx == 0) append("($escaped) Tj\n") else append("T* ($escaped) Tj\n")
            }
            append("ET")
        }
        val streamBytes = streamContent.toByteArray(Charsets.US_ASCII)
        val header = "%PDF-1.4\n"
        val obj1 = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n"
        val obj2 = "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n"
        val obj3 = "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n"
        val obj4 = "4 0 obj\n<< /Length ${streamBytes.size} >>\nstream\n$streamContent\nendstream\nendobj\n"
        val obj5 = "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"

        val off1 = header.length
        val off2 = off1 + obj1.length
        val off3 = off2 + obj2.length
        val off4 = off3 + obj3.length
        val off5 = off4 + obj4.length
        val xrefStart = off5 + obj5.length
        val xref = buildString {
            append("xref\n0 6\n0000000000 65535 f \n")
            listOf(off1, off2, off3, off4, off5).forEach { off ->
                append(String.format("%010d 00000 n \n", off))
            }
            append("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        }
        return (header + obj1 + obj2 + obj3 + obj4 + obj5 + xref).toByteArray(Charsets.US_ASCII)
    }

    fun writePdfToUri(
        context: Context,
        uri: Uri,
        pdfBytes: ByteArray
    ): Boolean {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(pdfBytes)
                stream.flush()
            } != null
        } catch (_: Exception) {
            false
        }
    }

    fun printInvoice(
        context: Context,
        booking: RepairBooking,
        matchedModel: DeviceModelItem? = null,
        deviceServices: List<AssociatedServiceItem> = emptyList()
    ): Boolean {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val pdfBytes = generateInvoicePdfBytes(booking, matchedModel, deviceServices)
        val jobName = "RepairDekho_Invoice_${booking.bookingId}"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                try {
                    val fd = destination?.fileDescriptor ?: run {
                        callback?.onWriteFailed("Missing output descriptor")
                        return
                    }
                    FileOutputStream(fd).use { out ->
                        out.write(pdfBytes)
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
        return true
    }
}
