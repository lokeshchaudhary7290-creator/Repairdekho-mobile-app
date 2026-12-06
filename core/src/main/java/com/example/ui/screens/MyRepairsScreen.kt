package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.util.ProofPhotoStorageHelper
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.BookingStatus
import com.example.data.model.DeviceModelItem
import com.example.data.model.RepairBooking
import com.example.data.model.SimpleRepairOrderStatus
import com.example.data.model.WarrantyClaimItem
import com.example.ui.dialogs.getCalibratedIssueCost
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors
import com.example.util.RepairInvoiceHelper
import com.example.util.RepairWarrantyHelper

@Composable
fun MyRepairsScreen(
    bookings: List<RepairBooking>,
    allModels: List<DeviceModelItem> = emptyList(),
    deviceServices: List<AssociatedServiceItem> = emptyList(),
    warrantyClaims: List<WarrantyClaimItem> = emptyList(),
    focusedBookingId: String? = null,
    onFocusConsumed: () -> Unit = {},
    onBookNewRepairClick: () -> Unit,
    onOpenOrderStatusTracker: () -> Unit = {},
    onRescheduleBooking: (bookingId: String, newDate: String, newSlot: String) -> Unit = { _, _, _ -> },
    onCancelBooking: (bookingId: String, reason: String) -> Unit = { _, _ -> },
    onSubmitRating: (bookingId: String, rating: Int, reviewText: String) -> Unit = { _, _, _ -> },
    onSubmitWarrantyClaim: (bookingId: String, issueDescription: String) -> Pair<Boolean, String> = { _, _ -> false to "Unavailable" },
    proofPhotoSyncVersion: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var highlightedBookingId by remember { mutableStateOf<String?>(null) }
    var rescheduleTargetBooking by remember { mutableStateOf<RepairBooking?>(null) }
    var cancelTargetBooking by remember { mutableStateOf<RepairBooking?>(null) }
    var ratingTargetBooking by remember { mutableStateOf<RepairBooking?>(null) }
    var invoiceTargetBooking by remember { mutableStateOf<RepairBooking?>(null) }
    var claimTargetBooking by remember { mutableStateOf<RepairBooking?>(null) }
    var claimFeedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LaunchedEffect(focusedBookingId, bookings) {
        val targetId = focusedBookingId
        if (!targetId.isNullOrBlank()) {
            val idx = bookings.indexOfFirst { it.bookingId == targetId }
            if (idx >= 0) {
                highlightedBookingId = targetId
                listState.animateScrollToItem(idx)
                onFocusConsumed()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(horizontal = 14.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Screen Title Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "My Repairs & Live Tracking",
                    color = BrandDarkNavy,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Realtime technician dispatch and doorstep status",
                    color = Color(0xFF64748B),
                    fontSize = 11.sp
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFFFF2EB),
                modifier = Modifier
                    .clickable { onBookNewRepairClick() }
                    .testTag("new_repair_header_btn")
            ) {
                Text(
                    text = "+ New Repair",
                    color = RepairDekhoOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 24x7 Customer Helpdesk Bar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF0F172A),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFF1E293B), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.HeadsetMic,
                            contentDescription = null,
                            tint = RepairDekhoOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "RepairDekho Support Helpdesk",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Need help with doorstep visit? Instant assistance",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF16A34A),
                        modifier = Modifier.clickable {
                            com.example.util.SupportContacts.openWhatsAppSupport(context)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF2563EB),
                        modifier = Modifier.clickable {
                            com.example.util.SupportContacts.openDialer(context)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Call, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Call", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenOrderStatusTracker() }
                .testTag("my_repairs_open_tracker_btn")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Order Status Tracker & Room History",
                        color = BrandDarkNavy,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Requested • In Progress • Repaired • Delivered",
                        color = Color(0xFF64748B),
                        fontSize = 10.5.sp
                    )
                }
                Text(
                    text = "Open Tracker →",
                    color = RepairDekhoOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        claimFeedbackBanner?.let { (success, message) ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (success) Color(0xFFF0FDF4) else Color(0xFFFEF2F2),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (success) Color(0xFF86EFAC) else Color(0xFFFCA5A5)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("warranty_claim_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message,
                        color = if (success) Color(0xFF166534) else BrandRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { claimFeedbackBanner = null },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss notification",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (bookings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Assignment,
                        contentDescription = null,
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No repair bookings found",
                        color = BrandDarkNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Book a quick doorstep repair or diagnostic inspection",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onBookNewRepairClick,
                        colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange)
                    ) {
                        Text("Book Doorstep Repair")
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(bookings, key = { it.bookingId }) { booking ->
                    val matchingClaims = warrantyClaims.filter { it.bookingId == booking.bookingId }
                    BookingDetailedTrackingCard(
                        booking = booking,
                        matchingClaims = matchingClaims,
                        isHighlighted = booking.bookingId == highlightedBookingId,
                        proofPhotoSyncVersion = proofPhotoSyncVersion,
                        onRescheduleClick = { rescheduleTargetBooking = booking },
                        onCancelClick = { cancelTargetBooking = booking },
                        onRateClick = { ratingTargetBooking = booking },
                        onInvoiceClick = { invoiceTargetBooking = booking }
                    )
                }

                if (warrantyClaims.isNotEmpty()) {
                    item(key = "warranty_claims_header") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Warranty Claims History (${warrantyClaims.size})",
                            color = BrandDarkNavy,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    items(warrantyClaims, key = { "claim_${it.claimId}" }) { claim ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("customer_claim_card_${claim.claimId}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${claim.claimId} • ${claim.bookingId}",
                                        color = BrandDarkNavy,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(claim.status.colorHex).copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = claim.status.displayName,
                                            color = Color(claim.status.colorHex),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${claim.brandName} ${claim.deviceModelName}",
                                    color = Color(0xFF475569),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = claim.issueDescription,
                                    color = Color(0xFF334155),
                                    fontSize = 11.sp
                                )
                                if (claim.resolutionNotes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Hub Resolution: ${claim.resolutionNotes}",
                                        color = BrandBlue,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }

    // Reschedule Dialog
    rescheduleTargetBooking?.let { booking ->
        RescheduleDialog(
            booking = booking,
            onDismiss = { rescheduleTargetBooking = null },
            onConfirmReschedule = { newDate, newSlot ->
                onRescheduleBooking(booking.bookingId, newDate, newSlot)
                rescheduleTargetBooking = null
            }
        )
    }

    // Cancel Dialog
    cancelTargetBooking?.let { booking ->
        CancelBookingDialog(
            booking = booking,
            onDismiss = { cancelTargetBooking = null },
            onConfirmCancel = { reason ->
                onCancelBooking(booking.bookingId, reason)
                cancelTargetBooking = null
            }
        )
    }

    // Rating Dialog
    ratingTargetBooking?.let { booking ->
        RatingReviewDialog(
            booking = booking,
            onDismiss = { ratingTargetBooking = null },
            onSubmit = { stars, feedback ->
                onSubmitRating(booking.bookingId, stars, feedback)
                ratingTargetBooking = null
            }
        )
    }

    // Invoice Bottom Sheet / Dialog
    invoiceTargetBooking?.let { booking ->
        val matchedModel = allModels.firstOrNull {
            it.name.equals(booking.deviceModelName, ignoreCase = true)
        }
        InvoiceWarrantyDialog(
            booking = booking,
            matchedModel = matchedModel,
            deviceServices = deviceServices,
            onDismiss = { invoiceTargetBooking = null },
            onOpenWarrantyClaim = {
                invoiceTargetBooking = null
                claimTargetBooking = booking
            }
        )
    }

    // Warranty Claim Submission Dialog
    claimTargetBooking?.let { booking ->
        WarrantyClaimDialog(
            booking = booking,
            onDismiss = { claimTargetBooking = null },
            onSubmit = { issueDescription ->
                val result = onSubmitWarrantyClaim(booking.bookingId, issueDescription)
                if (result.first) {
                    claimFeedbackBanner = result
                    claimTargetBooking = null
                }
                result
            }
        )
    }
}

@Composable
private fun BookingDetailedTrackingCard(
    booking: RepairBooking,
    matchingClaims: List<WarrantyClaimItem> = emptyList(),
    isHighlighted: Boolean = false,
    proofPhotoSyncVersion: Int = 0,
    onRescheduleClick: () -> Unit,
    onCancelClick: () -> Unit,
    onRateClick: () -> Unit,
    onInvoiceClick: () -> Unit
) {
    val context = LocalContext.current
    var isTimelineExpanded by remember { mutableStateOf(true) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = if (isHighlighted) 2.dp else 1.dp,
                color = if (isHighlighted) RepairDekhoOrange else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("booking_card_${booking.bookingId}"),
        color = Color.White
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Device + Status Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0xFFFFF2EB), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = RepairDekhoOrange,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = booking.bookingId,
                            color = BrandDarkNavy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${booking.brandName} ${booking.deviceModelName}",
                            color = Color(0xFF475569),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(booking.status.colorHex).copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color(booking.status.colorHex), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = booking.status.displayName,
                            color = Color(booking.status.colorHex),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Issues or Diagnostic
            if (booking.isInspectionOnly) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFF1F5F9)
                ) {
                    Text(
                        text = "Standard Doorstep Diagnostic (₹149)",
                        color = BrandDarkNavy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else {
                booking.selectedIssues.forEach { issue ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "• ${issue.title}",
                            color = BrandDarkNavy,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = issue.warrantyText,
                            color = BrandGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (booking.issuesDetails.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Text("Reported Fault Details:", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                        Text(booking.issuesDetails, fontSize = 9.sp, color = Color(0xFF475569))
                    }
                }
            }

            if (booking.customerNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFFEF3C7),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(6.dp)) {
                        Text("Technician Note: ", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E))
                        Text("\"${booking.customerNote}\"", fontSize = 9.sp, color = Color(0xFF78350F))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Date & Location Info
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DateRange, null, tint = Color(0xFF64748B), modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "${booking.scheduledDate} (${booking.timeSlot})",
                    color = Color(0xFF334155),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint = Color(0xFF64748B), modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "${booking.address}${if (booking.landmark.isNotBlank()) " (Near ${booking.landmark})" else ""}",
                    color = Color(0xFF64748B),
                    fontSize = 11.sp,
                    maxLines = 2
                )
            }

            // Cancellation Notice (if cancelled)
            if (booking.status == BookingStatus.CANCELLED) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFEF2F2),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Booking Cancelled",
                            color = BrandRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        booking.cancellationReason?.let { reason ->
                            Text(
                                text = "Reason: $reason",
                                color = Color(0xFF7F1D1D),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                SimpleOrderStatusStepper(
                    currentStage = SimpleRepairOrderStatus.fromBookingStatus(booking.status),
                    modifier = Modifier.fillMaxWidth()
                )
                // Interactive Step-by-Step Live Order Tracker Timeline
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isTimelineExpanded = !isTimelineExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.DirectionsRun, null, tint = RepairDekhoOrange, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Live Doorstep Tracking Milestone",
                                    color = BrandDarkNavy,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (isTimelineExpanded) "Hide" else "View Steps",
                                color = RepairDekhoOrange,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        AnimatedVisibility(visible = isTimelineExpanded) {
                            Column(modifier = Modifier.padding(top = 10.dp, start = 4.dp)) {
                                val currentStep = when (booking.status) {
                                    BookingStatus.SCHEDULED -> 1
                                    BookingStatus.ASSIGNED -> 2
                                    BookingStatus.OUT_FOR_SERVICE -> 3
                                    BookingStatus.IN_PROGRESS -> 4
                                    BookingStatus.COMPLETED -> 5
                                    BookingStatus.CANCELLED -> 0
                                }

                                TimelineStepItem(
                                    stepNumber = 1,
                                    title = "Order Confirmed & Slotted",
                                    subtitle = "Scheduled for ${booking.scheduledDate}",
                                    isCompleted = currentStep >= 1,
                                    isCurrent = currentStep == 1
                                )
                                TimelineStepItem(
                                    stepNumber = 2,
                                    title = "Technician Assigned",
                                    subtitle = "${booking.technicianName} assigned",
                                    isCompleted = currentStep >= 2,
                                    isCurrent = currentStep == 2
                                )
                                TimelineStepItem(
                                    stepNumber = 3,
                                    title = "Out for Doorstep Visit",
                                    subtitle = "En route to ${booking.address.take(24)}...",
                                    isCompleted = currentStep >= 3,
                                    isCurrent = currentStep == 3
                                )
                                TimelineStepItem(
                                    stepNumber = 4,
                                    title = "Repair & Testing in Progress",
                                    subtitle = "Original parts installed in front of you",
                                    isCompleted = currentStep >= 4,
                                    isCurrent = currentStep == 4
                                )
                                TimelineStepItem(
                                    stepNumber = 5,
                                    title = "Completed & Tested",
                                    subtitle = "6 Months Doorstep Warranty Activated",
                                    isCompleted = currentStep >= 5,
                                    isCurrent = currentStep == 5,
                                    isLast = true
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Assigned Technician Card & Amount Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF1F5F9)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Handyman, null, tint = BrandDarkNavy, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = booking.technicianName,
                                    color = BrandDarkNavy,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.Verified, null, tint = BrandBlue, modifier = Modifier.size(12.dp))
                            }
                            Text(
                                text = "Doorstep Certified Technician",
                                color = Color(0xFF64748B),
                                fontSize = 9.sp
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = booking.paymentMethod,
                            color = Color(0xFF64748B),
                            fontSize = 9.sp
                        )
                        Text(
                            text = "₹${booking.totalAmount}",
                            color = RepairDekhoOrange,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = booking.paymentCollectionStatus.ifBlank { "Pending" },
                            color = if (booking.paymentCollectionStatus.contains("Pending", ignoreCase = true)) {
                                Color(0xFF64748B)
                            } else {
                                BrandGreen
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("booking_payment_${booking.bookingId}")
                        )
                        if (booking.paymentReference.isNotBlank()) {
                            Text(
                                text = "Ref: ${booking.paymentReference.take(18)}",
                                color = BrandBlue,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (booking.status == BookingStatus.COMPLETED) {
                val warrantySummary = remember(booking) { RepairWarrantyHelper.summarizeWarranty(booking) }
                if (warrantySummary.warrantyMonths > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (warrantySummary.isEligibleForClaim) Color(0xFFF0FDF4) else Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (warrantySummary.isEligibleForClaim) Color(0xFF86EFAC) else Color(0xFFE2E8F0)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("booking_warranty_${booking.bookingId}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = if (warrantySummary.isEligibleForClaim) BrandGreen else Color(0xFF64748B),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${warrantySummary.warrantyMonths}M Warranty • Valid till ${warrantySummary.expiryDateText}",
                                    color = if (warrantySummary.isEligibleForClaim) Color(0xFF166534) else Color(0xFF475569),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (warrantySummary.isEligibleForClaim) {
                                Text(
                                    text = "${warrantySummary.remainingDays}d left",
                                    color = BrandGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (matchingClaims.isNotEmpty()) {
                val latestClaim = matchingClaims.first()
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(latestClaim.status.colorHex).copy(alpha = 0.1f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(latestClaim.status.colorHex)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Warranty Claim ${latestClaim.claimId}",
                            color = BrandDarkNavy,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = latestClaim.status.displayName,
                            color = Color(latestClaim.status.colorHex),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Handover Completion OTP Badge (for active visits)
            if (booking.completionOtp.isNotBlank() &&
                booking.status != BookingStatus.COMPLETED &&
                booking.status != BookingStatus.CANCELLED
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFECFDF5),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF6EE7B7)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_otp_${booking.bookingId}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Handover Verification OTP",
                                color = Color(0xFF065F46),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Share with technician only after testing device",
                                color = Color(0xFF047857),
                                fontSize = 9.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF059669)
                        ) {
                            Text(
                                text = booking.completionOtp,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Technician Field Notes & Proof Photos summary (when added by field tech)
            if (booking.technicianNotes.isNotBlank() || booking.proofPhotoUris.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_tech_updates_${booking.bookingId}")
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        if (booking.technicianNotes.isNotBlank()) {
                            Text(
                                text = "Field Engineer Inspection Notes",
                                color = BrandDarkNavy,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = booking.technicianNotes,
                                color = Color(0xFF334155),
                                fontSize = 10.sp
                            )
                        }
                        if (booking.proofPhotoUris.isNotEmpty()) {
                            if (booking.technicianNotes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            var previewPhotoUri by remember { mutableStateOf<String?>(null) }
                            Text(
                                text = "Verification Photos (${booking.proofPhotoUris.size})",
                                color = BrandBlue,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(booking.proofPhotoUris, key = { it }) { uriString ->
                                    var loadFailed by remember(uriString, proofPhotoSyncVersion) { mutableStateOf(false) }
                                    val model = remember(uriString, proofPhotoSyncVersion) {
                                        ProofPhotoStorageHelper.resolveDisplayModel(context, uriString)
                                    }
                                    if (!loadFailed && model != null) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(model)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = "Technician verification photo",
                                            contentScale = ContentScale.Crop,
                                            onError = { loadFailed = true },
                                            modifier = Modifier
                                                .size(60.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFE2E8F0))
                                                .clickable { previewPhotoUri = uriString }
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFFEFF6FF),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBFDBFE))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.PhotoLibrary,
                                                    contentDescription = null,
                                                    tint = BrandBlue,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Syncing photo reference...",
                                                    color = BrandBlue,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            previewPhotoUri?.let { targetUri ->
                                var fullLoadFailed by remember(targetUri, proofPhotoSyncVersion) { mutableStateOf(false) }
                                val fullModel = remember(targetUri, proofPhotoSyncVersion) {
                                    ProofPhotoStorageHelper.resolveDisplayModel(context, targetUri)
                                }
                                Dialog(onDismissRequest = { previewPhotoUri = null }) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Repair Proof Photo",
                                                    color = BrandDarkNavy,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                IconButton(
                                                    onClick = { previewPhotoUri = null },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = "Close photo preview", tint = BrandDarkNavy)
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            if (!fullLoadFailed && fullModel != null) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(fullModel)
                                                        .crossfade(true)
                                                        .build(),
                                                    contentDescription = "Full verification proof photo",
                                                    contentScale = ContentScale.Fit,
                                                    onError = { fullLoadFailed = true },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(280.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Color(0xFFF8FAFC))
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(180.dp)
                                                        .background(Color(0xFFF8FAFC), RoundedCornerShape(12.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "Verification photo unavailable on this device",
                                                        color = Color(0xFF64748B),
                                                        fontSize = 12.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (booking.status != BookingStatus.COMPLETED && booking.status != BookingStatus.CANCELLED) {
                    OutlinedButton(
                        onClick = onRescheduleClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text("Reschedule", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onCancelClick,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandRed),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text("Cancel", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }

                    val hasAssignedTechPhone = booking.technicianPhone.isNotBlank()
                    Button(
                        onClick = {
                            if (hasAssignedTechPhone) {
                                com.example.util.SupportContacts.openDialer(context, booking.technicianPhone)
                            }
                        },
                        enabled = hasAssignedTechPhone,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandGreen,
                            disabledContainerColor = Color(0xFFCBD5E1),
                            disabledContentColor = Color(0xFF475569)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Call, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (hasAssignedTechPhone) "Call Tech" else "Tech Pending",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (booking.status == BookingStatus.COMPLETED) {
                    Button(
                        onClick = onInvoiceClick,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandDarkNavy),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.ReceiptLong, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("View Invoice & Warranty", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onRateClick,
                        colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Star, null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (booking.rating > 0) "${booking.rating}★ Rated" else "Rate",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineStepItem(
    stepNumber: Int,
    title: String,
    subtitle: String,
    isCompleted: Boolean,
    isCurrent: Boolean,
    isLast: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(
                        when {
                            isCompleted -> BrandGreen
                            isCurrent -> RepairDekhoOrange
                            else -> Color(0xFFCBD5E1)
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted) {
                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                } else {
                    Text("$stepNumber", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(24.dp)
                        .background(if (isCompleted) BrandGreen else Color(0xFFE2E8F0))
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.padding(bottom = if (isLast) 0.dp else 10.dp)) {
            Text(
                text = title,
                color = if (isCompleted || isCurrent) BrandDarkNavy else Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = Color(0xFF64748B),
                fontSize = 9.sp
            )
        }
    }
}

// Dialog: Reschedule
@Composable
private fun RescheduleDialog(
    booking: RepairBooking,
    onDismiss: () -> Unit,
    onConfirmReschedule: (newDate: String, newSlot: String) -> Unit
) {
    val dateOptions = remember { com.example.util.BookingScheduleHelper.generateBookingDates() }
    val slotOptions = remember { com.example.util.BookingScheduleHelper.slotOptions }

    var selectedDate by remember { mutableStateOf(dateOptions.getOrElse(1) { dateOptions.first() }) }
    var selectedSlot by remember { mutableStateOf(slotOptions.getOrElse(1) { slotOptions.first() }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Reschedule Doorstep Visit", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column {
                Text(
                    text = "Booking: ${booking.bookingId} (${booking.deviceModelName})",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text("Select Preferred Date", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                dateOptions.forEach { date ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { selectedDate = date },
                        color = if (selectedDate == date) Color(0xFFFFF2EB) else Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (selectedDate == date) RepairDekhoOrange else Color(0xFFE2E8F0)
                        )
                    ) {
                        Text(
                            text = date,
                            fontSize = 11.sp,
                            fontWeight = if (selectedDate == date) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedDate == date) RepairDekhoOrange else Color(0xFF334155),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Select Time Slot", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                slotOptions.forEach { slot ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { selectedSlot = slot },
                        color = if (selectedSlot == slot) Color(0xFFFFF2EB) else Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (selectedSlot == slot) RepairDekhoOrange else Color(0xFFE2E8F0)
                        )
                    ) {
                        Text(
                            text = slot,
                            fontSize = 11.sp,
                            fontWeight = if (selectedSlot == slot) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedSlot == slot) RepairDekhoOrange else Color(0xFF334155),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmReschedule(selectedDate, selectedSlot) },
                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange)
            ) {
                Text("Confirm Reschedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// Dialog: Cancel Booking
@Composable
private fun CancelBookingDialog(
    booking: RepairBooking,
    onDismiss: () -> Unit,
    onConfirmCancel: (reason: String) -> Unit
) {
    val reasons = listOf(
        "Changed my mind / Postponing",
        "Got it fixed from another local store",
        "Cost is higher than expected",
        "Need to reschedule for later date",
        "Other reasons"
    )
    var selectedReason by remember { mutableStateOf(reasons[0]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Cancel Repair Booking", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandRed)
        },
        text = {
            Column {
                Text(
                    text = "Are you sure you want to cancel booking ${booking.bookingId}? Please select a reason:",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )
                Spacer(modifier = Modifier.height(10.dp))

                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { selectedReason = reason },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(
                                    if (selectedReason == reason) BrandRed else Color.Transparent,
                                    CircleShape
                                )
                                .border(1.5.dp, if (selectedReason == reason) BrandRed else Color(0xFF94A3B8), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = reason,
                            fontSize = 11.sp,
                            color = BrandDarkNavy,
                            fontWeight = if (selectedReason == reason) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmCancel(selectedReason) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
            ) {
                Text("Yes, Cancel Booking")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep Booking")
            }
        }
    )
}

// Dialog: Rating & Review
@Composable
private fun RatingReviewDialog(
    booking: RepairBooking,
    onDismiss: () -> Unit,
    onSubmit: (stars: Int, feedback: String) -> Unit
) {
    var rating by remember { mutableIntStateOf(if (booking.rating > 0) booking.rating else 5) }
    var feedbackText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Rate Technician & Service", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandDarkNavy)
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "How was your repair experience for ${booking.deviceModelName} with ${booking.technicianName}?",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                imageVector = if (star <= rating) Icons.Default.Star else Icons.Outlined.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= rating) Color(0xFFF59E0B) else Color(0xFFCBD5E1),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (rating) {
                        5 -> "Excellent! Highly satisfied"
                        4 -> "Good service, satisfied"
                        3 -> "Average, can improve"
                        2 -> "Below expectations"
                        else -> "Poor experience"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD97706)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = feedbackText,
                    onValueChange = { feedbackText = it },
                    label = { Text("Share your review (optional)") },
                    placeholder = { Text("e.g. Quick 30-min doorstep fix, genuine part tested on spot") },
                    colors = repairDekhoTextFieldColors(),
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp),
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_rating_feedback_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(rating, feedbackText) },
                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                modifier = Modifier.testTag("submit_order_rating_btn")
            ) {
                Text("Submit Review")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color(0xFF64748B))
            }
        }
    )
}

// Dialog: Digital Invoice & Warranty Card
@Composable
private fun InvoiceWarrantyDialog(
    booking: RepairBooking,
    matchedModel: DeviceModelItem? = null,
    deviceServices: List<AssociatedServiceItem> = emptyList(),
    onDismiss: () -> Unit,
    onOpenWarrantyClaim: () -> Unit = {}
) {
    val context = LocalContext.current
    val gst = remember(booking.totalAmount) {
        RepairInvoiceHelper.calculateInclusiveGst(booking.totalAmount)
    }
    val warrantySummary = remember(booking) {
        RepairWarrantyHelper.summarizeWarranty(booking)
    }
    var invoiceActionStatus by remember { mutableStateOf<String?>(null) }
    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val bytes = RepairInvoiceHelper.generateInvoicePdfBytes(booking, matchedModel, deviceServices)
            val saved = RepairInvoiceHelper.writePdfToUri(context, uri, bytes)
            invoiceActionStatus = if (saved) {
                "GST Invoice PDF saved successfully."
            } else {
                "Unable to save PDF to selected location."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Official GST Tax Invoice", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = BrandDarkNavy)
                    Text("RepairDekho Doorstep Care • SAC ${gst.sacCode}", fontSize = 10.sp, color = Color(0xFF64748B))
                }
                Surface(
                    color = Color(0xFFDCFCE7),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (booking.paymentCollectionStatus.contains("Pending", ignoreCase = true)) {
                            "VERIFIED"
                        } else {
                            "PAID & VERIFIED"
                        },
                        color = BrandGreen,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Spacer(modifier = Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Invoice No:", fontSize = 11.sp, color = Color(0xFF64748B))
                    Text("INV-${booking.bookingId}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Customer:", fontSize = 11.sp, color = Color(0xFF64748B))
                    Text(booking.customerName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Device:", fontSize = 11.sp, color = Color(0xFF64748B))
                    Text("${booking.brandName} ${booking.deviceModelName}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Doorstep Technician:", fontSize = 11.sp, color = Color(0xFF64748B))
                    Text(booking.technicianName, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Payment Mode:", fontSize = 11.sp, color = Color(0xFF64748B))
                    Text("${booking.paymentMethod} (${booking.paymentCollectionStatus})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                if (booking.paymentReference.isNotBlank()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Txn Reference:", fontSize = 11.sp, color = Color(0xFF64748B))
                        Text(booking.paymentReference, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Spacer(modifier = Modifier.height(10.dp))

                Text("Itemized Charges (18% GST Inclusive)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandDarkNavy)
                Spacer(modifier = Modifier.height(6.dp))

                if (booking.isInspectionOnly) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Doorstep Diagnostic Inspection", fontSize = 11.sp)
                        Text("₹149", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (booking.selectedIssues.isEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(booking.issuesDetails.ifBlank { "Doorstep Repair Service" }, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("₹${booking.totalAmount}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    booking.selectedIssues.forEach { issue ->
                        val itemPrice = getCalibratedIssueCost(issue, matchedModel, deviceServices)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(issue.title, fontSize = 11.sp)
                            Text("₹$itemPrice", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Doorstep Visiting & Labor", fontSize = 11.sp, color = Color(0xFF64748B))
                    Text("FREE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = Color(0xFFE2E8F0))
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Taxable Value", fontSize = 10.5.sp, color = Color(0xFF64748B))
                    Text("₹${"%.2f".format(gst.taxableValue)}", fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CGST @ 9%", fontSize = 10.5.sp, color = Color(0xFF64748B))
                    Text("₹${"%.2f".format(gst.cgstAmount)}", fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("SGST @ 9%", fontSize = 10.5.sp, color = Color(0xFF64748B))
                    Text("₹${"%.2f".format(gst.sgstAmount)}", fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Invoice Amount:", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = BrandDarkNavy)
                    Text("₹${gst.grossTotal}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = RepairDekhoOrange)
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Warranty Box
                Surface(
                    color = if (warrantySummary.isEligibleForClaim) Color(0xFFF0FDF4) else Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (warrantySummary.isEligibleForClaim) Color(0xFF86EFAC) else Color(0xFFCBD5E1)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = if (warrantySummary.isEligibleForClaim) BrandGreen else Color(0xFF64748B),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (warrantySummary.warrantyMonths <= 0) {
                                    "Diagnostic Inspection Only"
                                } else {
                                    "${warrantySummary.warrantyMonths} Months Doorstep Warranty"
                                },
                                color = if (warrantySummary.isEligibleForClaim) BrandGreen else BrandDarkNavy,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (warrantySummary.warrantyMonths <= 0) {
                                    "Replacement part warranty applies only to part repairs"
                                } else if (warrantySummary.isCompleted) {
                                    "Valid: ${warrantySummary.startDateText} – ${warrantySummary.expiryDateText} (${warrantySummary.remainingDays} days left)"
                                } else {
                                    warrantySummary.expiryDateText
                                },
                                color = Color(0xFF166534),
                                fontSize = 9.5.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            savePdfLauncher.launch("RepairDekho_Invoice_${booking.bookingId}.pdf")
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("invoice_save_pdf_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Save PDF", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val started = RepairInvoiceHelper.printInvoice(context, booking, matchedModel, deviceServices)
                            if (!started) {
                                invoiceActionStatus = "Print service unavailable on this device."
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("invoice_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Print Invoice", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (warrantySummary.isEligibleForClaim) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onOpenWarrantyClaim,
                        colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("invoice_claim_warranty_button")
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = "Claim Warranty", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Claim Doorstep Warranty", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                invoiceActionStatus?.let { statusText ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = statusText,
                        color = BrandBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = BrandDarkNavy)
            ) {
                Text("Close Invoice")
            }
        }
    )
}

@Composable
private fun WarrantyClaimDialog(
    booking: RepairBooking,
    onDismiss: () -> Unit,
    onSubmit: (issueDescription: String) -> Pair<Boolean, String>
) {
    var issueDescription by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "File Doorstep Warranty Claim",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = BrandDarkNavy
            )
        },
        text = {
            Column {
                Text(
                    text = "Booking ${booking.bookingId} • ${booking.brandName} ${booking.deviceModelName}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF475569)
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = issueDescription,
                    onValueChange = {
                        issueDescription = it
                        errorMessage = null
                    },
                    label = { Text("Describe the recurring issue") },
                    placeholder = { Text("e.g. Touch sensitivity drops near top edge after repair") },
                    colors = repairDekhoTextFieldColors(),
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp),
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("warranty_claim_issue_input")
                )
                errorMessage?.let { err ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = err,
                        color = BrandRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = issueDescription.trim()
                    if (trimmed.length < 5) {
                        errorMessage = "Please enter at least 5 characters describing the issue."
                        return@Button
                    }
                    val (ok, msg) = onSubmit(trimmed)
                    if (!ok) {
                        errorMessage = msg
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("submit_warranty_claim_btn")
            ) {
                Text("Submit Claim", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
