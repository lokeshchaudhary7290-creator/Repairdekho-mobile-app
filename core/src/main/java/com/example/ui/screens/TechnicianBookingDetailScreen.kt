package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.BookingStatus
import com.example.data.model.PaymentCollectionStatus
import com.example.data.model.RepairBooking
import com.example.data.repository.BookingDetailSyncState
import com.example.ui.components.ServiceCompletionProgressCard
import com.example.ui.components.TechnicianBookedOrderSection
import com.example.ui.components.TechnicianCustomerRequirementsSection
import com.example.ui.components.TechnicianSelectedAccessoriesSection
import com.example.ui.components.isAccessoriesOrder
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors
import com.example.util.ProofPhotoStorageHelper
import com.example.util.SupportContacts
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DetailHeaderStart = Color(0xFF062C24)
private val DetailHeaderEnd = Color(0xFF0F172A)
private val DetailEmerald = Color(0xFF059669)
private val DetailEmeraldDark = Color(0xFF064E3B)

@Composable
fun TechnicianBookingDetailScreen(
    bookingId: String,
    detailState: BookingDetailSyncState,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onRefreshFromFirestore: () -> Unit,
    onAdvanceStatus: (RepairBooking, BookingStatus) -> Unit,
    onSaveNotesAndPayment: (RepairBooking, String, String) -> Unit,
    onAddProofPhoto: (RepairBooking, String) -> Unit,
    onRemoveProofPhoto: (RepairBooking, String) -> Unit,
    onCompleteWithOtp: (RepairBooking, String, String, String) -> Boolean,
    proofPhotoSyncVersion: Int = 0,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBack()
    }

    val headerBooking = (detailState as? BookingDetailSyncState.Ready)?.booking
        ?: (detailState as? BookingDetailSyncState.Error)?.cachedBooking

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("tech_booking_detail_screen"),
        containerColor = Color(0xFFF1F5F9),
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(DetailHeaderStart, DetailHeaderEnd)))
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tech_detail_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to technician jobs",
                            tint = Color.White
                        )
                    }

                    Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                        Text(
                            text = if (headerBooking != null) {
                                "${headerBooking.bookingId} • ${headerBooking.brandName} ${headerBooking.deviceModelName}"
                            } else {
                                "Booking $bookingId"
                            },
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (headerBooking != null) {
                                "${headerBooking.scheduledDate} (${headerBooking.timeSlot})"
                            } else {
                                "Fetching booking details from Firestore..."
                            },
                            color = Color(0xFFA7F3D0),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onRefreshFromFirestore,
                        enabled = !isRefreshing,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tech_detail_refresh_btn")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Sync booking from Firestore",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        when (detailState) {
            BookingDetailSyncState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .testTag("tech_detail_loading"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = DetailEmerald)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Fetching booking details from Firestore...",
                            color = BrandDarkNavy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            is BookingDetailSyncState.Error -> {
                val cached = detailState.cachedBooking
                if (cached != null) {
                    TechnicianBookingDetailBody(
                        booking = cached,
                        isLiveFromFirestore = false,
                        lastSyncedAtMillis = cached.lastSyncedAtMillis,
                        syncBannerMessage = detailState.message,
                        contentPadding = innerPadding,
                        proofPhotoSyncVersion = proofPhotoSyncVersion,
                        onAdvanceStatus = { status -> onAdvanceStatus(cached, status) },
                        onSaveNotesAndPayment = { notes, payment ->
                            onSaveNotesAndPayment(cached, notes, payment)
                        },
                        onAddProofPhoto = { uri -> onAddProofPhoto(cached, uri) },
                        onRemoveProofPhoto = { uri -> onRemoveProofPhoto(cached, uri) },
                        onCompleteWithOtp = { otp, notes, payment ->
                            onCompleteWithOtp(cached, otp, notes, payment)
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(24.dp)
                            .testTag("tech_detail_error"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = BrandRed,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Unable to load booking $bookingId",
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = detailState.message,
                                    color = Color(0xFF475569),
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onRefreshFromFirestore,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DetailEmerald,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("tech_detail_retry_btn")
                                ) {
                                    Text(
                                        text = "Retry Sync",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            is BookingDetailSyncState.Ready -> {
                val booking = detailState.booking
                TechnicianBookingDetailBody(
                    booking = booking,
                    isLiveFromFirestore = detailState.isLiveFromFirestore,
                    lastSyncedAtMillis = detailState.lastSyncedAtMillis,
                    syncBannerMessage = detailState.syncBannerMessage,
                    contentPadding = innerPadding,
                    proofPhotoSyncVersion = proofPhotoSyncVersion,
                    onAdvanceStatus = { status -> onAdvanceStatus(booking, status) },
                    onSaveNotesAndPayment = { notes, payment ->
                        onSaveNotesAndPayment(booking, notes, payment)
                    },
                    onAddProofPhoto = { uri -> onAddProofPhoto(booking, uri) },
                    onRemoveProofPhoto = { uri -> onRemoveProofPhoto(booking, uri) },
                    onCompleteWithOtp = { otp, notes, payment ->
                        onCompleteWithOtp(booking, otp, notes, payment)
                    }
                )
            }
        }
    }
}

@Composable
private fun TechnicianBookingDetailBody(
    booking: RepairBooking,
    isLiveFromFirestore: Boolean,
    lastSyncedAtMillis: Long,
    syncBannerMessage: String?,
    contentPadding: PaddingValues,
    proofPhotoSyncVersion: Int = 0,
    onAdvanceStatus: (BookingStatus) -> Unit,
    onSaveNotesAndPayment: (notes: String, paymentStatus: String) -> Unit,
    onAddProofPhoto: (uri: String) -> Unit,
    onRemoveProofPhoto: (uri: String) -> Unit,
    onCompleteWithOtp: (otp: String, notes: String, paymentStatus: String) -> Boolean
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var notesInput by remember(booking.bookingId, booking.technicianNotes) {
        mutableStateOf(booking.technicianNotes)
    }
    var selectedPaymentStatus by remember(booking.bookingId, booking.paymentCollectionStatus) {
        mutableStateOf(booking.paymentCollectionStatus.ifBlank { PaymentCollectionStatus.PENDING.displayName })
    }
    var otpInput by remember(booking.bookingId) { mutableStateOf("") }
    var otpError by remember(booking.bookingId) { mutableStateOf<String?>(null) }
    var previewPhotoUri by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val storedUri = ProofPhotoStorageHelper.copyPickerUriToInternalStorage(context, uri)
                onAddProofPhoto(storedUri ?: uri.toString())
            }
        }
    }

    val isTerminal = booking.status == BookingStatus.COMPLETED || booking.status == BookingStatus.CANCELLED
    val syncedTimeText = remember(lastSyncedAtMillis) {
        if (lastSyncedAtMillis > 0L) {
            SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(lastSyncedAtMillis))
        } else {
            ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("tech_job_detail_sheet_content"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Firestore / Offline Sync Status Banner
        val effectiveSynced = isLiveFromFirestore && !booking.hasPendingOfflineSync
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (effectiveSynced) Color(0xFFECFDF5) else Color(0xFFFFFBEB),
            border = BorderStroke(
                1.dp,
                if (effectiveSynced) Color(0xFF6EE7B7) else Color(0xFFFCD34D)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tech_detail_sync_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (effectiveSynced) Icons.Default.CloudDone else Icons.Default.OfflinePin,
                        contentDescription = null,
                        tint = if (effectiveSynced) DetailEmerald else Color(0xFFB45309),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = buildString {
                            append(
                                when {
                                    booking.hasPendingOfflineSync -> "Pending Offline Update • Ready to Sync"
                                    isLiveFromFirestore -> "Live Synced from Firestore"
                                    else -> syncBannerMessage ?: "Offline Room Cache Active"
                                }
                            )
                            if (syncedTimeText.isNotBlank()) {
                                append(" • $syncedTimeText")
                            }
                        },
                        color = if (effectiveSynced) DetailEmeraldDark else Color(0xFF92400E),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(booking.status.colorHex).copy(alpha = 0.14f)
                ) {
                    Text(
                        text = booking.status.displayName,
                        color = Color(booking.status.colorHex),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Real-Time Service Completion Progress Bar & Stage Stepper
        ServiceCompletionProgressCard(
            status = booking.status,
            hasPendingOfflineSync = booking.hasPendingOfflineSync,
            cancellationReason = booking.cancellationReason
        )

        // Customer & Doorstep Location Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = booking.customerName,
                            color = BrandDarkNavy,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (booking.alternatePhone.isNotBlank()) {
                                "${booking.customerPhone} • Alt: ${booking.alternatePhone}"
                            } else {
                                booking.customerPhone
                            },
                            color = Color(0xFF475569),
                            fontSize = 12.sp
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFFF2EB)
                    ) {
                        Text(
                            text = "₹${booking.totalAmount}",
                            color = RepairDekhoOrange,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = DetailEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${booking.address}${if (booking.landmark.isNotBlank()) " (Near ${booking.landmark})" else ""}",
                        color = Color(0xFF334155),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { SupportContacts.openDialer(context, booking.customerPhone) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tech_call_customer_btn")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Call", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = {
                            SupportContacts.openWhatsAppToPhone(
                                context = context,
                                phoneNumber = booking.customerPhone,
                                message = "Hi ${booking.customerName}, RepairDekho technician reaching for booking ${booking.bookingId} (${booking.deviceModelName})."
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF16A34A),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tech_whatsapp_customer_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("WhatsApp", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = { SupportContacts.openMapsNavigation(context, booking.address) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandDarkNavy,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tech_navigate_maps_btn")
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Navigate", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        // Booked Repair Services or Accessories Bundle
        TechnicianBookedOrderSection(booking = booking)

        // Dedicated Selected Accessories Section for repair bookings (including hybrid repair + accessories)
        if (!isAccessoriesOrder(booking)) {
            TechnicianSelectedAccessoriesSection(booking = booking)
        }

        // Special Requests, Customer Notes & Fault Details
        TechnicianCustomerRequirementsSection(booking = booking)

        // Technician Doorstep Workflow Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (!isTerminal) {
                    Text(
                        text = "Doorstep Job Stage",
                        color = BrandDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isEnRoute = booking.status == BookingStatus.OUT_FOR_SERVICE
                        val isRepairing = booking.status == BookingStatus.IN_PROGRESS
                        val visitEnabled = booking.status == BookingStatus.ASSIGNED || booking.status == BookingStatus.SCHEDULED
                        val visitContentColor = when {
                            visitEnabled -> Color.White
                            isEnRoute || isRepairing -> Color(0xFF6D28D9)
                            else -> Color(0xFF64748B)
                        }
                        val repairEnabled = booking.status != BookingStatus.IN_PROGRESS
                        val repairContentColor = when {
                            repairEnabled -> Color.White
                            else -> RepairDekhoOrange
                        }

                        Button(
                            onClick = { onAdvanceStatus(BookingStatus.OUT_FOR_SERVICE) },
                            enabled = visitEnabled,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF7C3AED),
                                contentColor = Color.White,
                                disabledContainerColor = if (isEnRoute || isRepairing) Color(0xFFEDE9FE) else Color(0xFFF1F5F9),
                                disabledContentColor = visitContentColor
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tech_stage_enroute_btn")
                        ) {
                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = visitContentColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Visit", color = visitContentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { onAdvanceStatus(BookingStatus.IN_PROGRESS) },
                            enabled = repairEnabled,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RepairDekhoOrange,
                                contentColor = Color.White,
                                disabledContainerColor = if (isRepairing) Color(0xFFFFF2EB) else Color(0xFFF1F5F9),
                                disabledContentColor = repairContentColor
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("tech_stage_inprogress_btn")
                        ) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = repairContentColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Repair", color = repairContentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Diagnostic / Field Notes
                Text(
                    text = "Technician Diagnostic & Parts Notes",
                    color = BrandDarkNavy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    enabled = !isTerminal,
                    label = { Text("Field inspection notes / serial numbers") },
                    placeholder = { Text("e.g. OLED calibrated, water seal applied, TrueTone active") },
                    colors = repairDekhoTextFieldColors(),
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tech_notes_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Proof Photos (Android Photo Picker - Zero Storage Permissions)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Before / After Proof Photos (${booking.proofPhotoUris.size})",
                            color = BrandDarkNavy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Selected via secure Android Photo Picker",
                            color = Color(0xFF64748B),
                            fontSize = 11.sp
                        )
                    }

                    if (!isTerminal) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DetailEmerald),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("tech_add_photo_btn")
                        ) {
                            Icon(
                                Icons.Default.AddAPhoto,
                                contentDescription = "Add proof photo",
                                tint = DetailEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Photo", color = DetailEmerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (booking.proofPhotoUris.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(booking.proofPhotoUris, key = { it }) { uriString ->
                            var loadFailed by remember(uriString, proofPhotoSyncVersion) { mutableStateOf(false) }
                            val model = remember(uriString, proofPhotoSyncVersion) {
                                ProofPhotoStorageHelper.resolveDisplayModel(context, uriString)
                            }
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFECFDF5))
                                    .clickable { previewPhotoUri = uriString }
                                    .testTag("tech_proof_thumb_${uriString.hashCode()}")
                            ) {
                                if (!loadFailed && model != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(model)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Proof photo thumbnail",
                                        contentScale = ContentScale.Crop,
                                        onError = { loadFailed = true },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Default.PhotoLibrary,
                                            contentDescription = "Photo unavailable",
                                            tint = DetailEmeraldDark,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Missing",
                                            color = DetailEmeraldDark,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                if (!isTerminal) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(22.dp)
                                            .clickable { onRemoveProofPhoto(uriString) }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Remove photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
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
                                        text = "Verification Proof Photo",
                                        color = BrandDarkNavy,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(
                                        onClick = { previewPhotoUri = null },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Close preview", tint = BrandDarkNavy)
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
                                            .height(300.dp)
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
                                            text = "Original photo file unavailable on this device",
                                            color = Color(0xFF64748B),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Payment Collection Status Selector
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Payments, contentDescription = null, tint = DetailEmerald, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Payment Collection Status",
                        color = BrandDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                val paymentChoices = listOf(
                    PaymentCollectionStatus.PENDING,
                    PaymentCollectionStatus.CASH_COLLECTED,
                    PaymentCollectionStatus.UPI_COLLECTED
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    paymentChoices.forEach { option ->
                        val isSelected = selectedPaymentStatus == option.displayName
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) DetailEmeraldDark else Color(0xFFF1F5F9),
                            border = BorderStroke(1.dp, if (isSelected) DetailEmerald else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable(enabled = !isTerminal) {
                                    selectedPaymentStatus = option.displayName
                                }
                                .testTag("tech_payment_${option.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = when (option) {
                                        PaymentCollectionStatus.PENDING -> "Pending"
                                        PaymentCollectionStatus.CASH_COLLECTED -> "Cash COD"
                                        PaymentCollectionStatus.UPI_COLLECTED -> "UPI Paid"
                                        PaymentCollectionStatus.PAID_ONLINE -> "Online"
                                    },
                                    color = if (isSelected) Color.White else BrandDarkNavy,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (!isTerminal) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onSaveNotesAndPayment(notesInput, selectedPaymentStatus) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tech_save_progress_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Field Notes & Payment Status", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                    Spacer(modifier = Modifier.height(14.dp))

                    // Handover OTP Verification & Complete Job
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF0FDF4),
                        border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(DetailEmerald, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Customer Handover Verification",
                                        color = DetailEmeraldDark,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Ask customer for the 4-digit OTP on their My Repairs card",
                                        color = Color(0xFF166534),
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = otpInput,
                                onValueChange = { raw ->
                                    otpInput = raw.filter { it.isDigit() }.take(4)
                                    otpError = null
                                },
                                label = { Text("Enter 4-digit Handover OTP") },
                                placeholder = { Text("e.g. 4821") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = repairDekhoTextFieldColors(),
                                textStyle = TextStyle(color = BrandDarkNavy, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tech_otp_input")
                            )

                            otpError?.let { err ->
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = err,
                                    color = BrandRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("tech_otp_error")
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    if (otpInput.length != 4) {
                                        otpError = "Enter the 4-digit customer handover OTP."
                                    } else {
                                        val ok = onCompleteWithOtp(otpInput, notesInput, selectedPaymentStatus)
                                        if (!ok) {
                                            otpError = if (selectedPaymentStatus == PaymentCollectionStatus.PENDING.displayName) {
                                                "Confirm Cash (COD) or UPI payment status first."
                                            } else {
                                                "Handover OTP did not match customer booking."
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DetailEmerald,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("tech_complete_job_btn")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Verify OTP & Complete Job", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (booking.status == BookingStatus.COMPLETED) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (booking.status == BookingStatus.COMPLETED) {
                                "Job Verified & Completed • Payment: ${booking.paymentCollectionStatus}"
                            } else {
                                "Booking Cancelled: ${booking.cancellationReason ?: "Closed"}"
                            },
                            color = if (booking.status == BookingStatus.COMPLETED) BrandGreen else BrandRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
