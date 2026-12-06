package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingStatus
import com.example.data.model.RepairBooking
import com.example.data.repository.BookingDetailSyncState
import com.example.ui.TechnicianViewModel
import com.example.ui.components.ActiveJobDashboardSummaryCard
import com.example.ui.components.buildTechnicianJobSummaryLine
import com.example.ui.components.isAccessoriesOrder
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors

private val SlateHeaderStart = Color(0xFF062C24)
private val SlateHeaderEnd = Color(0xFF0F172A)
private val EmeraldAccent = Color(0xFF10B981)

@Composable
fun TechnicianPanelScreen(
    viewModel: TechnicianViewModel,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenCustomerApp: () -> Unit,
    onExitTechnicianPortal: () -> Unit,
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val assignedBookings by viewModel.assignedBookings.collectAsState()
    val filteredBookings by viewModel.filteredBookings.collectAsState()
    val activeJobForDashboard by viewModel.activeJobForDashboard.collectAsState()
    val selectedBookingId by viewModel.selectedBookingId.collectAsState()
    val showSettingsScreen by viewModel.showSettingsScreen.collectAsState()
    val showSyncHistoryScreen by viewModel.showSyncHistoryScreen.collectAsState()
    val bookingDetailState by viewModel.bookingDetailState.collectAsState()
    val isRefreshingDetail by viewModel.isRefreshingDetail.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedStatusFilter by viewModel.selectedStatusFilter.collectAsState()
    val selectedTechFilter by viewModel.selectedTechFilter.collectAsState()
    val dispatchAlerts by viewModel.dispatchAlerts.collectAsState()
    val feedbackMessage by viewModel.feedbackMessage.collectAsState()
    val fleetTechnicians by viewModel.techniciansFlow.collectAsState()
    val autoPushNotificationsEnabled by viewModel.autoPushNotificationsEnabled.collectAsState()
    val manualForceOfflineSyncEnabled by viewModel.manualForceOfflineSyncEnabled.collectAsState()
    val pendingOfflineSyncCount by viewModel.pendingOfflineSyncCount.collectAsState()
    val isManualSyncing by viewModel.isManualSyncing.collectAsState()
    val lastOfflineSyncMessage by viewModel.lastOfflineSyncMessage.collectAsState()
    val syncHistory by viewModel.syncHistory.collectAsState()
    val proofPhotoSyncVersion by viewModel.proofPhotoSyncVersion.collectAsState()

    val openBookingId = selectedBookingId
    if (openBookingId != null) {
        TechnicianBookingDetailScreen(
            bookingId = openBookingId,
            detailState = bookingDetailState ?: BookingDetailSyncState.Loading,
            isRefreshing = isRefreshingDetail,
            proofPhotoSyncVersion = proofPhotoSyncVersion,
            onBack = { viewModel.closeJobDetail() },
            onRefreshFromFirestore = { viewModel.refreshSelectedBooking() },
            onAdvanceStatus = { booking, targetStatus -> viewModel.updateJobStage(booking, targetStatus) },
            onSaveNotesAndPayment = { booking, notes, payment ->
                viewModel.saveJobDetails(booking, notes, payment)
            },
            onAddProofPhoto = { booking, uri -> viewModel.addProofPhoto(booking, uri) },
            onRemoveProofPhoto = { booking, uri -> viewModel.removeProofPhoto(booking, uri) },
            onCompleteWithOtp = { booking, otp, notes, payment ->
                viewModel.completeJobWithOtp(booking, otp, notes, payment)
            },
            modifier = modifier
        )
        return
    }

    if (showSyncHistoryScreen) {
        TechnicianSyncHistoryScreen(
            technicianName = viewModel.activeTechnicianName,
            syncHistory = syncHistory,
            pendingOfflineSyncCount = pendingOfflineSyncCount,
            isManualSyncing = isManualSyncing,
            onTriggerSyncNow = { viewModel.forceSyncPendingUpdates() },
            onClearHistory = { viewModel.clearSyncHistory() },
            onBack = { viewModel.closeSyncHistory() },
            modifier = modifier
        )
        return
    }

    if (showSettingsScreen) {
        TechnicianSettingsScreen(
            technicianName = viewModel.activeTechnicianName,
            manualForceSyncEnabled = manualForceOfflineSyncEnabled,
            pendingOfflineSyncCount = pendingOfflineSyncCount,
            isManualSyncing = isManualSyncing,
            lastOfflineSyncMessage = lastOfflineSyncMessage,
            autoPushNotificationsEnabled = autoPushNotificationsEnabled,
            hasNotificationPermission = hasNotificationPermission,
            recentAlerts = dispatchAlerts.filter { it.audience == "TECHNICIAN" },
            syncHistoryCount = syncHistory.size,
            latestSyncHistoryItem = syncHistory.firstOrNull(),
            onToggleManualOfflineSync = { enabled -> viewModel.toggleManualOfflineSync(enabled) },
            onForceSyncNow = { viewModel.forceSyncPendingUpdates() },
            onToggleAutoPushNotifications = { enabled -> viewModel.toggleAutoPushNotifications(enabled) },
            onRequestNotificationPermission = onRequestNotificationPermission,
            onOpenSyncHistory = { viewModel.openSyncHistory() },
            onBack = { viewModel.closeSettings() },
            modifier = modifier
        )
        return
    }

    val activeCount = assignedBookings.count {
        it.status != BookingStatus.COMPLETED && it.status != BookingStatus.CANCELLED
    }
    val completedCount = assignedBookings.count { it.status == BookingStatus.COMPLETED }
    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9))
    ) {
        // Dark Emerald Field Tech Command Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(SlateHeaderStart, SlateHeaderEnd)))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(EmeraldAccent.copy(alpha = 0.18f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Engineering,
                                contentDescription = "Field Technician Portal",
                                tint = EmeraldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "REPAIRDEKHO FIELD TECH",
                                color = EmeraldAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = viewModel.activeTechnicianName.ifBlank { "Doorstep Technician" },
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                        IconButton(
                            onClick = { isSearchExpanded = !isSearchExpanded },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tech_toggle_search_btn")
                        ) {
                            Icon(
                                imageVector = if (isSearchExpanded) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = if (isSearchExpanded) "Close job search" else "Search jobs",
                                tint = EmeraldAccent
                            )
                        }
                        IconButton(
                            onClick = { viewModel.openSettings() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tech_settings_btn")
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Technician Settings",
                                    tint = if (pendingOfflineSyncCount > 0) Color(0xFFFBBF24) else Color(0xFFE2E8F0)
                                )
                                if (pendingOfflineSyncCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(RepairDekhoOrange, CircleShape)
                                            .align(Alignment.TopEnd)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onOpenCustomerApp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tech_open_customer_btn")
                        ) {
                            Icon(
                                Icons.Default.Storefront,
                                contentDescription = "Open Customer App",
                                tint = Color(0xFFCBD5E1)
                            )
                        }
                        if (onSignOut != null) {
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("tech_sign_out_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Sign Out Technician",
                                    tint = Color(0xFFFBBF24)
                                )
                            }
                        }
                        IconButton(
                            onClick = onExitTechnicianPortal,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tech_exit_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Exit Technician Portal",
                                tint = Color(0xFFFCA5A5)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Compact inline queue metrics strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TechStatPill(
                        label = "Active",
                        value = "$activeCount",
                        tint = EmeraldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    TechStatPill(
                        label = "Completed",
                        value = "$completedCount",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.weight(1f)
                    )
                    TechStatPill(
                        label = "Alerts",
                        value = "${dispatchAlerts.size}",
                        tint = RepairDekhoOrange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Expandable Job Search Strip (keeps main queue visible above the fold by default)
        AnimatedVisibility(visible = isSearchExpanded || searchQuery.isNotBlank()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChanged(it) },
                placeholder = { Text("Search booking ID, customer, device, accessory or note...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(
                            onClick = { viewModel.onSearchQueryChanged("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                colors = repairDekhoTextFieldColors(),
                textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("tech_search_input")
            )
        }

        // Notification Permission Opt-In Strip if disabled on API 33+
        AnimatedVisibility(visible = !hasNotificationPermission) {
            Surface(
                color = Color(0xFFFEF3C7),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = Color(0xFFB45309),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Enable push alerts for instant new job assignments.",
                            color = Color(0xFF78350F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Button(
                        onClick = onRequestNotificationPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFB45309),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("tech_enable_notifications_btn")
                    ) {
                        Text("Allow", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Action Feedback Banner
        feedbackMessage?.let { msg ->
            Surface(
                color = Color(0xFFECFDF5),
                border = BorderStroke(1.dp, Color(0xFF6EE7B7)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("tech_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg,
                        color = SlateHeaderStart,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.dismissFeedback() },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss message", tint = SlateHeaderStart)
                    }
                }
            }
        }

        // Scrollable Technician Dashboard (Active Job Summary + Filters + Job Queue)
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("tech_jobs_list")
        ) {
            activeJobForDashboard?.let { activeJob ->
                item(key = "active_job_dashboard_summary") {
                    ActiveJobDashboardSummaryCard(
                        booking = activeJob,
                        onOpenFullDetails = { viewModel.openJobDetail(activeJob.bookingId) }
                    )
                }
            }

            // Fleet Lead Roster Switcher (only shown for verified Admins/Supervisors)
            if (viewModel.isFleetLead) {
                item(key = "tech_roster_switcher") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val options = listOf(TechnicianViewModel.ALL_TECH_FILTER) + fleetTechnicians.map { it.name }
                        items(options) { techOption ->
                            val selected = selectedTechFilter == techOption
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) BrandDarkNavy else Color.White,
                                border = BorderStroke(1.dp, if (selected) BrandDarkNavy else Color(0xFFCBD5E1)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { viewModel.onTechFilterChanged(techOption) }
                                    .testTag("tech_roster_filter_$techOption")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(
                                        text = techOption,
                                        color = if (selected) Color.White else BrandDarkNavy,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Status Filter Strip
            item(key = "tech_status_filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val statusFilters: List<BookingStatus?> = listOf(
                        null,
                        BookingStatus.ASSIGNED,
                        BookingStatus.OUT_FOR_SERVICE,
                        BookingStatus.IN_PROGRESS,
                        BookingStatus.COMPLETED
                    )
                    items(statusFilters) { status ->
                        val isSelected = selectedStatusFilter == status
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) EmeraldAccent else Color.White,
                            border = BorderStroke(1.dp, if (isSelected) EmeraldAccent else Color(0xFFCBD5E1)),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { viewModel.onStatusFilterChanged(status) }
                                .testTag("tech_status_chip_${status?.name ?: "ALL"}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    text = status?.displayName ?: "All Jobs",
                                    color = if (isSelected) Color.White else BrandDarkNavy,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (filteredBookings.isEmpty()) {
                item(key = "tech_empty_jobs_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No repair jobs match this view",
                                color = BrandDarkNavy,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "New doorstep assignments from dispatch will appear here in real time.",
                                color = Color(0xFF64748B),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            } else {
                items(filteredBookings, key = { it.bookingId }) { booking ->
                    TechnicianJobCard(
                        booking = booking,
                        onOpenJob = { viewModel.openJobDetail(booking.bookingId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TechStatPill(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                color = tint,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = Color(0xFFCBD5E1),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TechnicianJobCard(
    booking: RepairBooking,
    onOpenJob: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenJob() }
            .testTag("tech_job_card_${booking.bookingId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${booking.bookingId} • ${booking.customerName}",
                        color = BrandDarkNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${booking.brandName} ${booking.deviceModelName}",
                        color = Color(0xFF475569),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(booking.status.colorHex).copy(alpha = 0.12f)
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

            Spacer(modifier = Modifier.height(8.dp))

            // Booked Services / Accessories Summary Pill
            val accessoriesOrder = isAccessoriesOrder(booking)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (accessoriesOrder) Color(0xFFEEF2FF) else Color(0xFFF0FDF4),
                border = BorderStroke(
                    1.dp,
                    if (accessoriesOrder) Color(0xFFC7D2FE) else Color(0xFFBBF7D0)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tech_card_services_${booking.bookingId}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (accessoriesOrder) Icons.Default.ShoppingBag else Icons.Default.Build,
                        contentDescription = null,
                        tint = if (accessoriesOrder) Color(0xFF4338CA) else Color(0xFF059669),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = buildTechnicianJobSummaryLine(booking),
                        color = BrandDarkNavy,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (booking.customerNote.isNotBlank() || booking.issuesDetails.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                val previewText = buildString {
                    if (booking.issuesDetails.isNotBlank()) {
                        append(booking.issuesDetails)
                    }
                    if (booking.customerNote.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append("Note: \"${booking.customerNote}\"")
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tech_card_note_${booking.bookingId}")
                ) {
                    Text(
                        text = previewText,
                        color = Color(0xFF92400E),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${booking.scheduledDate} • ${booking.timeSlot}",
                    color = Color(0xFF334155),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (booking.landmark.isNotBlank()) {
                        "${booking.address} (Near ${booking.landmark})"
                    } else {
                        booking.address
                    },
                    color = Color(0xFF475569),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Collect: ₹${booking.totalAmount}",
                        color = RepairDekhoOrange,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${booking.paymentMethod} • ${booking.paymentCollectionStatus}",
                        color = Color(0xFF64748B),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onOpenJob,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SlateHeaderStart,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tech_manage_job_btn_${booking.bookingId}")
                ) {
                    Text("Manage Job", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
