package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.BrandEntity
import com.example.data.local.entity.RepairService
import com.example.data.local.entity.ServiceableAreaEntity
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.BookingStatus
import com.example.data.model.RepairBooking
import com.example.data.model.TechnicianItem
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors

import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.BrandItem
import com.example.data.model.CustomerReviewItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceType
import com.example.data.model.OfferItem
import com.example.data.model.RepairIssueItem
import com.example.data.model.WarrantyClaimItem
import com.example.data.model.WarrantyClaimStatus
import com.example.data.repository.CatalogSyncStatus
import com.example.util.ProofPhotoStorageHelper
import com.example.util.RepairWarrantyHelper
import com.example.util.SupportContacts

@Composable
fun AdminPanelScreen(
    serviceableAreas: List<ServiceableAreaEntity>,
    bookings: List<RepairBooking>,
    technicians: List<TechnicianItem> = emptyList(),
    models: List<DeviceModelItem> = emptyList(),
    issues: List<RepairIssueItem> = emptyList(),
    brands: List<BrandItem> = emptyList(),
    discountCodes: List<OfferItem> = emptyList(),
    syncStatus: CatalogSyncStatus = CatalogSyncStatus.Idle(),
    onTriggerSync: () -> Unit = {},
    viewModel: com.example.ui.AdminPanelViewModel? = null,
    onAddArea: (pincode: String, areaName: String, city: String, minOrder: Int) -> Unit,
    onToggleAreaStatus: (pincode: String, isActive: Boolean) -> Unit,
    onDeleteArea: (pincode: String) -> Unit,
    onUpdateBookingStatus: (bookingId: String, newStatus: BookingStatus, technician: String?) -> Unit,
    onAssignTechnician: (bookingId: String, technician: TechnicianItem) -> Unit = { _, _ -> },
    onLogContact: (bookingId: String, note: String) -> Unit = { _, _ -> },
    onAddModel: (name: String, brandId: String, modelNumber: String, price: Int, deviceType: DeviceType) -> Unit = { _, _, _, _, _ -> },
    onUpdateModelPrice: (id: String, newPrice: Int) -> Unit = { _, _ -> },
    onToggleModelActive: (id: String, isActive: Boolean) -> Unit = { _, _ -> },
    onDeleteModel: (id: String) -> Unit = {},
    onAddService: (title: String, subtitle: String, tagText: String, warrantyText: String, cost: Int, turnaroundMinutes: Int, iconKey: String) -> Unit = { _, _, _, _, _, _, _ -> },
    onUpdateServiceCost: (id: String, newCost: Int) -> Unit = { _, _ -> },
    onToggleServiceActive: (id: String, isActive: Boolean) -> Unit = { _, _ -> },
    onDeleteService: (id: String) -> Unit = {},
    onAddDiscountCode: (code: String, title: String, description: String, amount: Int, minOrder: Int) -> Unit = { _, _, _, _, _ -> },
    onUpdateDiscountCode: (code: String, amount: Int, description: String) -> Unit = { _, _, _ -> },
    onToggleDiscountCodeActive: (code: String, isActive: Boolean) -> Unit = { _, _ -> },
    onDeleteDiscountCode: (code: String) -> Unit = {},
    deepLinkBookingId: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    deviceServices: List<AssociatedServiceItem> = emptyList(),
    allBrandEntities: List<BrandEntity> = emptyList(),
    repairServices: List<RepairService> = emptyList(),
    onAddServiceWithDetails: ((title: String, subtitle: String, tagText: String, warrantyText: String, cost: Int, turnaroundMinutes: Int, iconKey: String, category: String, warrantyMonths: Int) -> Unit)? = null,
    onUpdateServiceDetails: ((issueId: String, title: String, subtitle: String, cost: Int, turnaroundMinutes: Int, warrantyMonths: Int, category: String, tagText: String, iconKey: String, isActive: Boolean) -> Unit)? = null,
    onAddOrUpdateBrand: (brandId: String?, name: String, shortCode: String, brandColorHex: Long, isActive: Boolean) -> Unit = { _, _, _, _, _ -> },
    onToggleBrandActive: (brandId: String, isActive: Boolean) -> Unit = { _, _ -> },
    onDeleteBrand: (brandId: String) -> Unit = {},
    onUpsertDeviceServiceRate: (deviceModelId: String, serviceId: String, cost: Int, isActive: Boolean) -> Unit = { _, _, _, _ -> },
    onAddOrUpdateTechnician: (uid: String, name: String, phone: String, email: String, specialty: String, isActive: Boolean, existingId: String?) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleTechnicianActive: (idOrUid: String, isActive: Boolean) -> Unit = { _, _ -> },
    onDeleteTechnician: (idOrUid: String) -> Unit = {},
    customerReviews: List<CustomerReviewItem> = emptyList(),
    onDeleteReview: (String) -> Unit = {},
    warrantyClaims: List<WarrantyClaimItem> = emptyList(),
    onUpdateWarrantyClaimStatus: (claimId: String, newStatus: WarrantyClaimStatus, resolutionNotes: String) -> Unit = { _, _, _ -> },
    onOpenCustomerApp: () -> Unit = {},
    onExitAdmin: () -> Unit,
    onResetOnboardingForTesting: () -> Unit,
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Areas, 1: Orders, 2: Technicians, 3: Catalog
    var showAddAreaSheet by remember { mutableStateOf(false) }

    // Search and Status Filter for Bookings
    var bookingSearchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf<BookingStatus?>(null) }
    var techAssignTargetBooking by remember { mutableStateOf<RepairBooking?>(null) }
    var selectedDossierBooking by remember { mutableStateOf<RepairBooking?>(null) }
    var selectedDetailBookingId by remember { mutableStateOf<String?>(null) }

    // Fleet Technician CRUD dialog state
    var showAddTechDialog by remember { mutableStateOf(false) }
    var editTechTarget by remember { mutableStateOf<TechnicianItem?>(null) }
    var deleteTechConfirmTarget by remember { mutableStateOf<TechnicianItem?>(null) }

    LaunchedEffect(deepLinkBookingId, bookings) {
        val target = deepLinkBookingId
        if (!target.isNullOrBlank()) {
            selectedTab = 1
            if (bookings.any { it.bookingId == target }) {
                selectedDetailBookingId = target
            }
            onDeepLinkConsumed()
        }
    }

    // If an order detail is open, show the full dedicated detail view
    val proofPhotoSyncVersion = viewModel?.proofPhotoSyncVersion?.collectAsState()?.value ?: 0
    if (selectedDetailBookingId != null) {
        val detailBooking = bookings.find { it.bookingId == selectedDetailBookingId }
        if (detailBooking != null) {
            AdminOrderDetailDetailView(
                booking = detailBooking,
                technicians = technicians,
                proofPhotoSyncVersion = proofPhotoSyncVersion,
                onBack = { selectedDetailBookingId = null },
                onUpdateStatus = { newStatus ->
                    onUpdateBookingStatus(detailBooking.bookingId, newStatus, null)
                },
                onAssignTechClick = {
                    techAssignTargetBooking = detailBooking
                },
                onLogContact = { note ->
                    onLogContact(detailBooking.bookingId, note)
                },
                modifier = modifier
            )

            // Technician select modal for detail view
            techAssignTargetBooking?.let { booking ->
                TechnicianSelectModal(
                    technicians = technicians,
                    currentBooking = booking,
                    onDismiss = { techAssignTargetBooking = null },
                    onSelectTechnician = { tech ->
                        onAssignTechnician(booking.bookingId, tech)
                        techAssignTargetBooking = null
                    }
                )
            }
            return
        } else {
            selectedDetailBookingId = null
        }
    }

    // Form inputs for new area
    var newPincode by remember { mutableStateOf("") }
    var newAreaName by remember { mutableStateOf("") }
    var newCity by remember { mutableStateOf("Delhi NCR") }
    var newMinOrder by remember { mutableStateOf("149") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9))
    ) {
        // ================= ENTERPRISE COMMAND HEADER =================
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF0B1329),
            shadowElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                // Top Meta & Branding Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(RepairDekhoOrange, Color(0xFFD97706))
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "REPAIRDEKHO ENTERPRISE",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFF1E293B)
                                ) {
                                    Text(
                                        text = "OPS HQ",
                                        color = Color(0xFF38BDF8),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Field Operations & Catalog Suite",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // System Health & Cluster Status
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color(0xFF1E293B), RoundedCornerShape(20.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(BrandGreen, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Live Sync Active",
                            color = Color(0xFFE2E8F0),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Enterprise Quick Action Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF1E293B)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Storage, null, tint = BrandGreen, modifier = Modifier.size(11.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Room DB v11 • Delhi-NCR Cluster", color = Color(0xFF94A3B8), fontSize = 10.sp)
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onOpenCustomerApp,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                            modifier = Modifier.testTag("admin_switch_customer_button")
                        ) {
                            Icon(Icons.Default.PhoneAndroid, null, modifier = Modifier.size(13.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Customer App", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Button(
                            onClick = onResetOnboardingForTesting,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                            modifier = Modifier.testTag("admin_reset_testing_button")
                        ) {
                            Text("Reset Gate", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE2E8F0))
                        }

                        if (onSignOut != null) {
                            Button(
                                onClick = onSignOut,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF991B1B)),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                                modifier = Modifier.testTag("admin_sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(13.dp), tint = Color.White)
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Sign Out", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }

                        Button(
                            onClick = onExitAdmin,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                            modifier = Modifier.testTag("admin_exit_button")
                        ) {
                            Icon(Icons.Default.Close, null, modifier = Modifier.size(13.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Exit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        // ================= EXECUTIVE ENTERPRISE KPI TICKER =================
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF0F172A),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Zone Coverage
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedTab = 0 },
                    color = if (selectedTab == 0) Color(0xFF1E293B) else Color(0xFF1E293B).copy(alpha = 0.5f),
                    border = if (selectedTab == 0) androidx.compose.foundation.BorderStroke(1.dp, BrandBlue) else null
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text("ZONES", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), letterSpacing = 0.5.sp)
                        Text("${serviceableAreas.count { it.isActive }}/${serviceableAreas.size} Active", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = BrandGreen)
                        Text("100% SLA Coverage", fontSize = 8.sp, color = Color(0xFF64748B))
                    }
                }

                // Dispatched Orders
                val totalRevenue = bookings.sumOf { it.totalAmount }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedTab = 1 },
                    color = if (selectedTab == 1) Color(0xFF1E293B) else Color(0xFF1E293B).copy(alpha = 0.5f),
                    border = if (selectedTab == 1) androidx.compose.foundation.BorderStroke(1.dp, BrandBlue) else null
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text("ORDERS", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), letterSpacing = 0.5.sp)
                        Text("${bookings.size} In Pipeline", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF38BDF8))
                        Text("₹$totalRevenue GMV", fontSize = 8.sp, color = Color(0xFF64748B))
                    }
                }

                // Technicians
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedTab = 2 },
                    color = if (selectedTab == 2) Color(0xFF1E293B) else Color(0xFF1E293B).copy(alpha = 0.5f),
                    border = if (selectedTab == 2) androidx.compose.foundation.BorderStroke(1.dp, BrandBlue) else null
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text("FLEET", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), letterSpacing = 0.5.sp)
                        Text("${technicians.size} Techs", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFA78BFA))
                        Text("4.85★ Verified", fontSize = 8.sp, color = Color(0xFF64748B))
                    }
                }

                // Catalog Readiness
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedTab = 3 },
                    color = if (selectedTab == 3) Color(0xFF1E293B) else Color(0xFF1E293B).copy(alpha = 0.5f),
                    border = if (selectedTab == 3) androidx.compose.foundation.BorderStroke(1.dp, BrandBlue) else null
                ) {
                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                        Text("CATALOG", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), letterSpacing = 0.5.sp)
                        Text("${models.size}M / ${issues.size}S", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = RepairDekhoOrange)
                        Text("${discountCodes.count { it.isActive }} Active Offers", fontSize = 8.sp, color = Color(0xFF64748B))
                    }
                }
            }
        }

        // ================= ENTERPRISE SEGMENTED DOCK (2 ROWS x 3 TABS) =================
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Tab 0: Areas
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = 0 }
                            .minimumInteractiveComponentSize()
                            .testTag("admin_tab_areas"),
                        color = if (selectedTab == 0) BrandDarkNavy else Color(0xFFF8FAFC),
                        border = if (selectedTab == 0) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = if (selectedTab == 0) Color.White else Color(0xFF64748B),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Zones (${serviceableAreas.size})",
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == 0) Color.White else Color(0xFF334155)
                            )
                        }
                    }

                    // Tab 1: Orders
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = 1 }
                            .minimumInteractiveComponentSize()
                            .testTag("admin_tab_orders"),
                        color = if (selectedTab == 1) BrandDarkNavy else Color(0xFFF8FAFC),
                        border = if (selectedTab == 1) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = if (selectedTab == 1) Color.White else Color(0xFF64748B),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Orders (${bookings.size})",
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == 1) Color.White else Color(0xFF334155)
                            )
                        }
                    }

                    // Tab 2: Techs
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = 2 }
                            .minimumInteractiveComponentSize()
                            .testTag("admin_tab_techs"),
                        color = if (selectedTab == 2) BrandDarkNavy else Color(0xFFF8FAFC),
                        border = if (selectedTab == 2) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Engineering,
                                contentDescription = null,
                                tint = if (selectedTab == 2) Color.White else Color(0xFF64748B),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Fleet (${technicians.size})",
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == 2) Color.White else Color(0xFF334155)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Tab 3: Catalog
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = 3 }
                            .minimumInteractiveComponentSize()
                            .testTag("admin_tab_catalog"),
                        color = if (selectedTab == 3) BrandDarkNavy else Color(0xFFF8FAFC),
                        border = if (selectedTab == 3) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = if (selectedTab == 3) Color.White else Color(0xFF64748B),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Catalog (${models.size})",
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == 3) Color.White else Color(0xFF334155)
                            )
                        }
                    }

                    // Tab 4: Reviews
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = 4 }
                            .minimumInteractiveComponentSize()
                            .testTag("admin_tab_reviews"),
                        color = if (selectedTab == 4) BrandDarkNavy else Color(0xFFF8FAFC),
                        border = if (selectedTab == 4) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.RateReview,
                                contentDescription = null,
                                tint = if (selectedTab == 4) Color.White else Color(0xFF64748B),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Reviews (${customerReviews.size})",
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == 4) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == 4) Color.White else Color(0xFF334155)
                            )
                        }
                    }

                    // Tab 5: Warranty Claims
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedTab = 5 }
                            .minimumInteractiveComponentSize()
                            .testTag("admin_tab_claims"),
                        color = if (selectedTab == 5) BrandDarkNavy else Color(0xFFF8FAFC),
                        border = if (selectedTab == 5) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (selectedTab == 5) Color.White else Color(0xFF64748B),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Claims (${warrantyClaims.size})",
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == 5) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == 5) Color.White else Color(0xFF334155)
                            )
                        }
                    }
                }
            }
        }

        when (selectedTab) {
            // TAB 0: PINCODE & SERVICEABLE AREA MANAGEMENT
            0 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    // Summary cards
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Active Zones", color = Color(0xFF64748B), fontSize = 10.sp)
                                    Text(
                                        text = "${serviceableAreas.count { it.isActive }} of ${serviceableAreas.size}",
                                        color = BrandGreen,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Min Diagnostic", color = Color(0xFF64748B), fontSize = 10.sp)
                                    Text(
                                        text = "₹149",
                                        color = RepairDekhoOrange,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Button(
                                onClick = { showAddAreaSheet = true },
                                modifier = Modifier.weight(1.2f),
                                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("+ Add Zone", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(10.dp)) }

                    // Add Zone Form Form Modal
                    if (showAddAreaSheet) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, RepairDekhoOrange),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        "Add New Serviceable Pincode",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = BrandDarkNavy
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedTextField(
                                        value = newPincode,
                                        onValueChange = { if (it.length <= 6) newPincode = it },
                                        label = { Text("6-Digit Pincode") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                        colors = repairDekhoTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    OutlinedTextField(
                                        value = newAreaName,
                                        onValueChange = { newAreaName = it },
                                        label = { Text("Area / Locality Name") },
                                        textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                        colors = repairDekhoTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    OutlinedTextField(
                                        value = newCity,
                                        onValueChange = { newCity = it },
                                        label = { Text("City (e.g. Delhi NCR)") },
                                        textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                        colors = repairDekhoTextFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = { showAddAreaSheet = false }) {
                                            Text("Cancel")
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                if (newPincode.isNotBlank() && newAreaName.isNotBlank()) {
                                                    onAddArea(
                                                        newPincode,
                                                        newAreaName,
                                                        newCity,
                                                        newMinOrder.toIntOrNull() ?: 149
                                                    )
                                                    newPincode = ""
                                                    newAreaName = ""
                                                    showAddAreaSheet = false
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange)
                                        ) {
                                            Text("Save Pincode")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Pincode items
                    items(serviceableAreas, key = { it.pincode }) { area ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = if (area.isActive) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = area.pincode,
                                                color = if (area.isActive) BrandGreen else BrandRed,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = area.areaName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = BrandDarkNavy,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${area.city} • Min: ₹${area.minOrderValue}",
                                        color = Color(0xFF64748B),
                                        fontSize = 11.sp
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = area.isActive,
                                        onCheckedChange = { onToggleAreaStatus(area.pincode, it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = BrandGreen
                                        )
                                    )
                                    IconButton(onClick = { onDeleteArea(area.pincode) }) {
                                        Icon(Icons.Default.Delete, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(60.dp)) }
                }
            }

            // TAB 1: LIVE BOOKINGS & DISPATCH CONTROLLER
            1 -> {
                val filteredBookings = bookings.filter { booking ->
                    val matchesQuery = bookingSearchQuery.isBlank() ||
                            booking.bookingId.contains(bookingSearchQuery, ignoreCase = true) ||
                            booking.customerName.contains(bookingSearchQuery, ignoreCase = true) ||
                            booking.customerPhone.contains(bookingSearchQuery, ignoreCase = true)

                    val matchesStatus = selectedStatusFilter == null || booking.status == selectedStatusFilter

                    matchesQuery && matchesStatus
                }

                val totalRevenue = bookings.filter { it.status == BookingStatus.COMPLETED }.sumOf { it.totalAmount }
                val activeRepairs = bookings.count { it.status == BookingStatus.IN_PROGRESS || it.status == BookingStatus.OUT_FOR_SERVICE }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                ) {
                    // Analytics & Revenue KPI Cards
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Total Revenue", color = Color(0xFF64748B), fontSize = 10.sp)
                                    Text("₹$totalRevenue", color = BrandGreen, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Active Visits", color = Color(0xFF64748B), fontSize = 10.sp)
                                    Text("$activeRepairs", color = RepairDekhoOrange, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Total Orders", color = Color(0xFF64748B), fontSize = 10.sp)
                                    Text("${bookings.size}", color = BrandBlue, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(10.dp)) }

                    // Search Field
                    item {
                        OutlinedTextField(
                            value = bookingSearchQuery,
                            onValueChange = { bookingSearchQuery = it },
                            placeholder = { Text("Search by ID, Customer Name, or Phone...", fontSize = 12.sp, color = Color(0xFF94A3B8)) },
                            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFF64748B)) },
                            trailingIcon = {
                                if (bookingSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { bookingSearchQuery = "" }) {
                                        Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }

                    // Status Filter Chips
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selectedStatusFilter == null) BrandDarkNavy else Color.White,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                    modifier = Modifier.clickable { selectedStatusFilter = null }
                                ) {
                                    Text(
                                        text = "All (${bookings.size})",
                                        color = if (selectedStatusFilter == null) Color.White else BrandDarkNavy,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            items(BookingStatus.entries, key = { it.name }) { status ->
                                val count = bookings.count { it.status == status }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selectedStatusFilter == status) Color(status.colorHex) else Color.White,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                    modifier = Modifier.clickable { selectedStatusFilter = status }
                                ) {
                                    Text(
                                        text = "${status.displayName} ($count)",
                                        color = if (selectedStatusFilter == status) Color.White else Color(status.colorHex),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(10.dp)) }

                    if (filteredBookings.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No bookings matching filter", color = Color(0xFF94A3B8), fontSize = 13.sp)
                            }
                        }
                    } else {
                        items(filteredBookings, key = { it.bookingId }) { booking ->
                            AdminBookingActionCard(
                                booking = booking,
                                onUpdateStatus = { newStatus ->
                                    onUpdateBookingStatus(booking.bookingId, newStatus, null)
                                },
                                onAssignTechClick = {
                                    techAssignTargetBooking = booking
                                },
                                onOpenDossierClick = {
                                    selectedDetailBookingId = booking.bookingId
                                },
                                onLogContact = { note ->
                                    onLogContact(booking.bookingId, note)
                                }
                            )
                        }
                    }

                    item { Spacer(modifier = Modifier.height(60.dp)) }
                }
            }

            // TAB 2: TECHNICIANS ROSTER (Dynamic Fleet CRUD backed by /technicians)
            2 -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0F172A),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Doorstep Technician Fleet (${technicians.size})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Firestore-synced field engineers & dispatch roster", color = Color(0xFF94A3B8), fontSize = 10.sp)
                                }
                                Button(
                                    onClick = { showAddTechDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_add_tech_button")
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(15.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Tech", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }

                    items(technicians, key = { it.id }) { tech ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_tech_card_${tech.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(
                                                    if (tech.isActive) Color(0xFFEFF6FF) else Color(0xFFF1F5F9),
                                                    CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Engineering,
                                                null,
                                                tint = if (tech.isActive) BrandBlue else Color(0xFF94A3B8),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(tech.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BrandDarkNavy)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                val isClaimed = tech.uid.isNotBlank() && !tech.uid.startsWith("t_")
                                                val badgeLabel = when {
                                                    !tech.isActive -> "Inactive"
                                                    isClaimed -> "Active • Linked"
                                                    tech.email.isNotBlank() -> "Invite Sent"
                                                    else -> "Active"
                                                }
                                                val badgeBg = when {
                                                    !tech.isActive -> Color(0xFFF1F5F9)
                                                    isClaimed -> Color(0xFFECFDF5)
                                                    tech.email.isNotBlank() -> Color(0xFFFEF3C7)
                                                    else -> Color(0xFFECFDF5)
                                                }
                                                val badgeFg = when {
                                                    !tech.isActive -> Color(0xFF64748B)
                                                    isClaimed -> BrandGreen
                                                    tech.email.isNotBlank() -> Color(0xFFB45309)
                                                    else -> BrandGreen
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = badgeBg
                                                ) {
                                                    Text(
                                                        text = badgeLabel,
                                                        color = badgeFg,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                            Text(tech.specialty, color = Color(0xFF64748B), fontSize = 10.sp)
                                            if (tech.email.isNotBlank()) {
                                                Text(tech.email, color = Color(0xFF2563EB), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Star, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(11.dp))
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text("${tech.rating} • ${tech.completedJobs} Repairs • ${tech.phone}", fontSize = 10.sp, color = Color(0xFF475569))
                                            }
                                        }
                                    }

                                    Switch(
                                        checked = tech.isActive,
                                        onCheckedChange = { checked ->
                                            onToggleTechnicianActive(tech.id.ifBlank { tech.uid }, checked)
                                        },
                                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BrandGreen),
                                        modifier = Modifier.testTag("admin_toggle_tech_${tech.id}")
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            SupportContacts.openDialer(context, tech.phone)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Call, null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Call", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    OutlinedButton(
                                        onClick = { editTechTarget = tech },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_edit_tech_${tech.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                                    }

                                    IconButton(
                                        onClick = { deleteTechConfirmTarget = tech },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(Color(0xFFFEF2F2), CircleShape)
                                            .testTag("admin_delete_tech_${tech.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, "Delete Technician", tint = BrandRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(60.dp)) }
                }
            }

            // TAB 3: DYNAMIC CATALOG (MODELS, SERVICES, BRANDS, COUPONS) - Room DB & Remote Firebase Sync
            3 -> {
                AdminCatalogScreen(
                    models = models,
                    services = issues,
                    brands = brands,
                    syncStatus = syncStatus,
                    onTriggerSync = onTriggerSync,
                    viewModel = viewModel,
                    onAddModel = onAddModel,
                    onUpdateModelPrice = onUpdateModelPrice,
                    onToggleModelActive = onToggleModelActive,
                    onDeleteModel = onDeleteModel,
                    onAddService = onAddService,
                    onUpdateServiceCost = onUpdateServiceCost,
                    onToggleServiceActive = onToggleServiceActive,
                    onDeleteService = onDeleteService,
                    discountCodes = discountCodes,
                    onAddDiscountCode = onAddDiscountCode,
                    onUpdateDiscountCode = onUpdateDiscountCode,
                    onToggleDiscountCodeActive = onToggleDiscountCodeActive,
                    onDeleteDiscountCode = onDeleteDiscountCode,
                    allBrandEntities = allBrandEntities,
                    deviceServices = deviceServices,
                    repairServices = repairServices,
                    onAddServiceWithDetails = onAddServiceWithDetails,
                    onUpdateServiceDetails = onUpdateServiceDetails,
                    onAddOrUpdateBrand = onAddOrUpdateBrand,
                    onToggleBrandActive = onToggleBrandActive,
                    onDeleteBrand = onDeleteBrand,
                    onUpsertDeviceServiceRate = onUpsertDeviceServiceRate,
                    onBackClick = { selectedTab = 0 }
                )
            }

            // TAB 4: REVIEWS & SEO TRUST AUDIT
            4 -> {
                AdminReviewsTab(
                    reviews = customerReviews,
                    onDeleteReview = onDeleteReview,
                    onBackClick = { selectedTab = 0 }
                )
            }

            // TAB 5: WARRANTY CLAIMS MANAGEMENT
            5 -> {
                AdminWarrantyClaimsTab(
                    claims = warrantyClaims,
                    onUpdateClaimStatus = onUpdateWarrantyClaimStatus
                )
            }
        }
    }

    // Add / Edit Technician Modal
    if (showAddTechDialog || editTechTarget != null) {
        AddEditTechnicianDialog(
            existing = editTechTarget,
            onDismiss = {
                showAddTechDialog = false
                editTechTarget = null
            },
            onSave = { uid, name, phone, email, specialty, isActive, existingId ->
                onAddOrUpdateTechnician(uid, name, phone, email, specialty, isActive, existingId)
                showAddTechDialog = false
                editTechTarget = null
            }
        )
    }

    // Delete Technician Confirmation
    deleteTechConfirmTarget?.let { tech ->
        AlertDialog(
            onDismissRequest = { deleteTechConfirmTarget = null },
            title = { Text("Remove Technician?", color = BrandDarkNavy, fontWeight = FontWeight.Bold) },
            text = { Text("Remove ${tech.name} from the dispatch roster and Firestore /technicians?", color = Color(0xFF475569)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTechnician(tech.id.ifBlank { tech.uid })
                        deleteTechConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTechConfirmTarget = null }) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            }
        )
    }

    // Assign Technician Modal
    techAssignTargetBooking?.let { booking ->
        TechnicianSelectModal(
            technicians = technicians,
            currentBooking = booking,
            onDismiss = { techAssignTargetBooking = null },
            onSelectTechnician = { tech ->
                onAssignTechnician(booking.bookingId, tech)
                techAssignTargetBooking = null
            }
        )
    }

    // Customer Profile & Order Dossier Modal
    selectedDossierBooking?.let { dossierBooking ->
        val liveBooking = bookings.find { it.bookingId == dossierBooking.bookingId } ?: dossierBooking
        CustomerProfileDossierDialog(
            booking = liveBooking,
            onDismiss = { selectedDossierBooking = null },
            onLogContact = { note ->
                onLogContact(liveBooking.bookingId, note)
            }
        )
    }
}

@Composable
private fun AddEditTechnicianDialog(
    existing: TechnicianItem?,
    onDismiss: () -> Unit,
    onSave: (uid: String, name: String, phone: String, email: String, specialty: String, isActive: Boolean, existingId: String?) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var phone by remember(existing?.id) { mutableStateOf(existing?.phone ?: "") }
    var email by remember(existing?.id) { mutableStateOf(existing?.email ?: "") }
    var uid by remember(existing?.id) { mutableStateOf(existing?.uid ?: "") }
    var specialty by remember(existing?.id) { mutableStateOf(existing?.specialty ?: "") }
    var isActive by remember(existing?.id) { mutableStateOf(existing?.isActive ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Add Field Technician" else "Edit Technician",
                color = BrandDarkNavy,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Full Name") },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("tech_form_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text("Phone (+91...)") },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("tech_form_phone_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = { Text("Technician Gmail (Required for Tech App)") },
                    placeholder = { Text("tech.name@gmail.com") },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("tech_form_email_input")
                )
                Text(
                    text = "Only this separate Gmail ID can sign in to RepairDekho Tech.",
                    fontSize = 10.sp,
                    color = Color(0xFF64748B)
                )
                OutlinedTextField(
                    value = uid,
                    onValueChange = { uid = it },
                    label = { Text("Firebase Auth UID (auto-linked on first login)") },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("tech_form_uid_input")
                )
                OutlinedTextField(
                    value = specialty,
                    onValueChange = { specialty = it },
                    label = { Text("Specialty (e.g. OLED & Battery L3)") },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("tech_form_specialty_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active on Dispatch Roster", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BrandDarkNavy)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
                errorMsg?.let { Text(it, color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanEmail = email.trim().lowercase()
                    if (name.isBlank() || phone.isBlank()) {
                        errorMsg = "Name and phone number are required"
                        return@Button
                    }
                    if (cleanEmail.isBlank() || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                        errorMsg = "Enter a valid Technician Gmail address"
                        return@Button
                    }
                    onSave(
                        uid.trim(),
                        name.trim(),
                        phone.trim(),
                        cleanEmail,
                        specialty.trim().ifBlank { "Doorstep Repair Specialist" },
                        isActive,
                        existing?.id
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                modifier = Modifier.testTag("tech_form_save_button")
            ) {
                Text("Save Technician", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFF64748B)) }
        }
    )
}

@Composable
private fun AdminBookingActionCard(
    booking: RepairBooking,
    onUpdateStatus: (BookingStatus) -> Unit,
    onAssignTechClick: () -> Unit,
    onOpenDossierClick: () -> Unit,
    onLogContact: (note: String) -> Unit
) {
    val context = LocalContext.current
    var showStatusMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header Row: ID + Price + Status Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = booking.bookingId,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = BrandDarkNavy
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "₹${booking.totalAmount}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = RepairDekhoOrange
                        )
                    }
                    Text(
                        text = "📱 ${booking.brandName} ${booking.deviceModelName}",
                        fontWeight = FontWeight.Bold,
                        color = BrandDarkNavy,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "${booking.paymentMethod} • ${booking.paymentCollectionStatus}${if (booking.paymentReference.isNotBlank()) " (${booking.paymentReference.take(18)})" else ""}",
                        fontWeight = FontWeight.SemiBold,
                        color = if (booking.paymentCollectionStatus.contains("Pending", ignoreCase = true)) {
                            Color(0xFF64748B)
                        } else {
                            BrandGreen
                        },
                        fontSize = 10.sp
                    )
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(booking.status.colorHex).copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(booking.status.colorHex)),
                        modifier = Modifier.clickable { showStatusMenu = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = booking.status.displayName,
                                color = Color(booking.status.colorHex),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.Edit, null, tint = Color(booking.status.colorHex), modifier = Modifier.size(11.dp))
                        }
                    }

                    DropdownMenu(
                        expanded = showStatusMenu,
                        onDismissRequest = { showStatusMenu = false }
                    ) {
                        BookingStatus.entries.forEach { status ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        status.displayName,
                                        color = Color(status.colorHex),
                                        fontWeight = if (status == booking.status) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onUpdateStatus(status)
                                    showStatusMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // What Customer Actually Ordered (Services & Issues list)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFF8FAFC),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text(
                        text = "🛠️ Services Booked (${booking.selectedIssues.size}):",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color(0xFF334155)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    booking.selectedIssues.forEach { issue ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = issue.title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandDarkNavy
                                )
                            }
                            Text(
                                text = "₹${issue.estimatedCost} • ${issue.warrantyText}",
                                fontSize = 10.sp,
                                color = Color(0xFF64748B),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Per-Service Problem descriptions if entered by customer
                    if (booking.issuesDetails.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider(color = Color(0xFFE2E8F0))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Customer's Issue Details:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = BrandBlue
                        )
                        Text(
                            text = booking.issuesDetails,
                            fontSize = 10.sp,
                            color = Color(0xFF475569),
                            lineHeight = 13.sp
                        )
                    }
                }
            }

            // Customer Note Banner (if any)
            if (booking.customerNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFFEF3C7),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "📝 Note: ",
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Color(0xFF92400E)
                        )
                        Text(
                            text = "\"${booking.customerNote}\"",
                            fontSize = 10.sp,
                            color = Color(0xFF78350F)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(6.dp))

            // Customer Identity & Contact details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "👤 ${booking.customerName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = BrandDarkNavy
                    )
                    Text(
                        text = "📞 Login Phone: ${booking.customerPhone}",
                        color = Color(0xFF334155),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (booking.alternatePhone.isNotBlank()) {
                        Text(
                            text = "📱 Alt Phone: ${booking.alternatePhone}",
                            color = Color(0xFF64748B),
                            fontSize = 10.sp
                        )
                    }
                    Text(
                        text = "📍 ${booking.address}${if (booking.landmark.isNotBlank()) " (Near ${booking.landmark})" else ""}",
                        color = Color(0xFF64748B),
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "📅 ${booking.scheduledDate} • ${booking.timeSlot}",
                        color = Color(0xFF475569),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Quick Action Buttons: Call, WhatsApp, Maps
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Call
                    IconButton(
                        onClick = {
                            onLogContact("Outgoing call initiated to customer ${booking.customerPhone}")
                            SupportContacts.openDialer(context, booking.customerPhone)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Call, null, tint = BrandGreen, modifier = Modifier.size(18.dp))
                    }

                    // WhatsApp
                    IconButton(
                        onClick = {
                            onLogContact("WhatsApp chat opened with customer ${booking.customerPhone}")
                            SupportContacts.openWhatsAppToPhone(
                                context = context,
                                phoneNumber = booking.customerPhone,
                                message = "Hello ${booking.customerName}, this is RepairDekho Admin regarding your repair order ${booking.bookingId} for ${booking.brandName} ${booking.deviceModelName}."
                            )
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, null, tint = Color(0xFF25D366), modifier = Modifier.size(18.dp))
                    }

                    // Maps Navigate
                    IconButton(
                        onClick = {
                            SupportContacts.openMapsNavigation(context, booking.address)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Directions, null, tint = BrandBlue, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Customer Communication Tracker Badge
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFEEF2FF),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFC7D2FE)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📞 Contact Count: ${booking.callCount} times",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3730A3)
                    )
                    if (booking.lastContactNote.isNotBlank()) {
                        Text(
                            text = "Last: ${booking.lastContactNote}",
                            fontSize = 9.sp,
                            color = Color(0xFF4338CA),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }

            // Customer Rating or Cancellation Reason if any
            if (booking.rating > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Customer Rating: ${booking.rating} / 5 Stars",
                        color = Color(0xFFD97706),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            booking.cancellationReason?.let { reason ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Cancellation Reason: $reason",
                    color = BrandRed,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Assigned Technician bar & Assign Button
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFFF8FAFC),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Assigned Technician", color = Color(0xFF64748B), fontSize = 9.sp)
                        Text(booking.technicianName, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = BrandDarkNavy)
                    }

                    OutlinedButton(
                        onClick = onAssignTechClick,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.Engineering, null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Assign / Change", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Open Full Customer Profile & Order Dossier
            Button(
                onClick = onOpenDossierClick,
                colors = ButtonDefaults.buttonColors(containerColor = BrandDarkNavy),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp)
            ) {
                Text(
                    text = "📋 View Full Customer Profile & Order Dossier",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

// Modal: Full Customer Profile Dossier & Communications Tracker
@Composable
private fun CustomerProfileDossierDialog(
    booking: RepairBooking,
    onDismiss: () -> Unit,
    onLogContact: (note: String) -> Unit
) {
    val context = LocalContext.current
    var contactNoteInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Customer Profile & Dossier",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = BrandDarkNavy
                    )
                    Text(
                        text = "Booking Ref: ${booking.bookingId}",
                        fontSize = 11.sp,
                        color = RepairDekhoOrange,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, null, tint = Color(0xFF64748B))
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Section 1: Customer Identity & Contacts
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "👤 Customer Contact Profile",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Text("Name: ${booking.customerName}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Login Mobile: ${booking.customerPhone}", fontSize = 11.sp, color = Color(0xFF1E293B))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            onLogContact("Called primary phone ${booking.customerPhone}")
                                            SupportContacts.openDialer(context, booking.customerPhone)
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("Call", fontSize = 9.sp)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onLogContact("WhatsApp message to ${booking.customerPhone}")
                                            SupportContacts.openWhatsAppToPhone(
                                                context = context,
                                                phoneNumber = booking.customerPhone,
                                                message = "Hello ${booking.customerName}, this is RepairDekho Admin regarding booking ${booking.bookingId}"
                                            )
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("WA", fontSize = 9.sp, color = BrandGreen)
                                    }
                                }
                            }

                            if (booking.alternatePhone.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Alternate Phone: ${booking.alternatePhone}", fontSize = 11.sp, color = Color(0xFF475569))
                                    OutlinedButton(
                                        onClick = {
                                            onLogContact("Called alternate phone ${booking.alternatePhone}")
                                            SupportContacts.openDialer(context, booking.alternatePhone)
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("Call Alt", fontSize = 9.sp)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Service Address: ${booking.address}", fontSize = 11.sp, color = Color(0xFF334155))
                            if (booking.landmark.isNotBlank()) {
                                Text("Nearby Landmark: ${booking.landmark}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = BrandBlue)
                            }
                        }
                    }
                }

                // Section 2: Order Details & What Customer Ordered
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "📱 Device & Services Booked",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Device: ${booking.brandName} ${booking.deviceModelName}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = RepairDekhoOrange
                            )
                            Text("Scheduled: ${booking.scheduledDate} at ${booking.timeSlot}", fontSize = 11.sp, color = Color(0xFF475569))
                            Spacer(modifier = Modifier.height(6.dp))

                            booking.selectedIssues.forEach { issue ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("• ${issue.title}", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = BrandDarkNavy)
                                    Text("₹${issue.estimatedCost} (${issue.warrantyText})", fontSize = 10.sp, color = Color(0xFF64748B))
                                }
                            }

                            if (booking.issuesDetails.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Detailed Issues Description:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = BrandBlue
                                )
                                Text(
                                    text = booking.issuesDetails,
                                    fontSize = 10.sp,
                                    color = Color(0xFF334155)
                                )
                            }

                            if (booking.customerNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Customer Special Note / Instructions:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = Color(0xFF92400E)
                                )
                                Text(
                                    text = "\"${booking.customerNote}\"",
                                    fontSize = 10.sp,
                                    color = Color(0xFF78350F)
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(color = Color(0xFFCBD5E1))
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Estimated Amount:", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text("₹${booking.totalAmount} (Pay after repair)", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = BrandGreen)
                            }
                        }
                    }
                }

                // Section 3: Communications & Call Tracker Logger
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFEFF6FF),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBFDBFE)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📞 Communications Tracker",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = BrandBlue
                                )
                                Surface(
                                    color = BrandBlue,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "${booking.callCount} Contacts Logged",
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Last Activity: ${booking.lastContactNote.ifEmpty { "No prior communication logs recorded" }}",
                                fontSize = 10.sp,
                                color = Color(0xFF1E3A8A)
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Quick Log Pre-sets:", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF475569))

                            // Quick preset chips
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                val presets = listOf(
                                    "Spoke to customer, confirmed slot",
                                    "Sent WhatsApp estimate",
                                    "Confirmed landmark & gate",
                                    "Customer requested callback"
                                )
                                items(presets, key = { it }) { preset ->
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color.White,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF93C5FD)),
                                        modifier = Modifier.clickable {
                                            contactNoteInput = preset
                                        }
                                    ) {
                                        Text(
                                            text = preset,
                                            fontSize = 9.sp,
                                            color = BrandBlue,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = contactNoteInput,
                                onValueChange = { contactNoteInput = it },
                                placeholder = { Text("Enter call or WhatsApp log note...", fontSize = 11.sp, color = Color(0xFF94A3B8)) },
                                textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                colors = repairDekhoTextFieldColors(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Button(
                                onClick = {
                                    if (contactNoteInput.isNotBlank()) {
                                        onLogContact(contactNoteInput.trim())
                                        contactNoteInput = ""
                                    }
                                },
                                enabled = contactNoteInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save & Log Communication Update", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = BrandDarkNavy)
            ) {
                Text("Close Dossier")
            }
        }
    )
}

// Modal: Select Technician from Roster
@Composable
private fun TechnicianSelectModal(
    technicians: List<TechnicianItem>,
    currentBooking: RepairBooking,
    onDismiss: () -> Unit,
    onSelectTechnician: (TechnicianItem) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Assign Certified Technician", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column {
                Text(
                    text = "Assign technician for ${currentBooking.bookingId} (${currentBooking.deviceModelName})",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
                Spacer(modifier = Modifier.height(10.dp))

                technicians.forEach { tech ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onSelectTechnician(tech) },
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(tech.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandDarkNavy)
                                Text(tech.specialty, color = Color(0xFF64748B), fontSize = 10.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(11.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text("${tech.rating} (${tech.completedJobs} repairs)", fontSize = 10.sp)
                                }
                            }
                            Icon(Icons.Default.Check, null, tint = BrandGreen, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// Dedicated Full-Screen Detail View: Full Customer Profile, Itemized Order Breakdown & Contact Logs
@Composable
fun AdminOrderDetailDetailView(
    booking: RepairBooking,
    technicians: List<TechnicianItem>,
    onBack: () -> Unit,
    onUpdateStatus: (BookingStatus) -> Unit,
    onAssignTechClick: () -> Unit,
    onLogContact: (note: String) -> Unit,
    proofPhotoSyncVersion: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showStatusMenu by remember { mutableStateOf(false) }
    var contactNoteInput by remember { mutableStateOf("") }
    var previewPhotoUri by remember { mutableStateOf<String?>(null) }

    BackHandler {
        onBack()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9))
    ) {
        // Sticky Header Bar with Back Button, Order ID, and Status Dropdown
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BrandDarkNavy,
            shadowElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Orders",
                                tint = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = booking.bookingId,
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "₹${booking.totalAmount}",
                                    color = RepairDekhoOrange,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "📱 ${booking.brandName} ${booking.deviceModelName}",
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Status Dropdown
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(booking.status.colorHex).copy(alpha = 0.25f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(booking.status.colorHex)),
                            modifier = Modifier.clickable { showStatusMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = booking.status.displayName,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Default.Edit, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }

                        DropdownMenu(
                            expanded = showStatusMenu,
                            onDismissRequest = { showStatusMenu = false }
                        ) {
                            BookingStatus.entries.forEach { status ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            status.displayName,
                                            color = Color(status.colorHex),
                                            fontWeight = if (status == booking.status) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        onUpdateStatus(status)
                                        showStatusMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scrollable Body
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 1: Customer Identity & Profile
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color(0xFFEFF6FF), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, null, tint = BrandBlue, modifier = Modifier.size(22.dp))
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = booking.customerName,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = BrandDarkNavy
                                    )
                                    Text(
                                        text = "Customer Account & Contact Profile",
                                        color = Color(0xFF64748B),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Primary Phone
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Login Mobile Number", color = Color(0xFF64748B), fontSize = 10.sp)
                                Text(booking.customerPhone, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BrandDarkNavy)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        onLogContact("Outgoing call placed to ${booking.customerPhone}")
                                        SupportContacts.openDialer(context, booking.customerPhone)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.Call, null, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Call", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        onLogContact("WhatsApp chat opened with ${booking.customerPhone}")
                                        SupportContacts.openWhatsAppToPhone(
                                            context = context,
                                            phoneNumber = booking.customerPhone,
                                            message = "Hello ${booking.customerName}, this is RepairDekho Admin regarding booking ${booking.bookingId}"
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, null, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("WA", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Alternate Phone (if any)
                        if (booking.alternatePhone.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Alternate / WhatsApp Number", color = Color(0xFF64748B), fontSize = 10.sp)
                                    Text(booking.alternatePhone, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = BrandDarkNavy)
                                }

                                OutlinedButton(
                                    onClick = {
                                        onLogContact("Called alternate phone ${booking.alternatePhone}")
                                        SupportContacts.openDialer(context, booking.alternatePhone)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.Call, null, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Call Alt", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0xFFF1F5F9))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Address & Landmark
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Doorstep Service Address", color = Color(0xFF64748B), fontSize = 10.sp)
                                Text(booking.address, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = BrandDarkNavy)

                                if (booking.landmark.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(0xFFEFF6FF),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBFDBFE))
                                    ) {
                                        Text(
                                            text = "📍 Nearby Landmark: ${booking.landmark}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandBlue,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    SupportContacts.openMapsNavigation(context, booking.address)
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Default.Directions, null, tint = BrandBlue, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            // Card 2: What Customer Actually Ordered (Itemized Services & Fault Descriptions)
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🛠️ Services & Issues Ordered (${booking.selectedIssues.size})",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = BrandDarkNavy
                            )
                            Surface(
                                color = if (booking.paymentCollectionStatus.contains("Pending", ignoreCase = true)) {
                                    Color(0xFFFFF2EB)
                                } else {
                                    Color(0xFFDCFCE7)
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${booking.paymentMethod} • ${booking.paymentCollectionStatus}",
                                    color = if (booking.paymentCollectionStatus.contains("Pending", ignoreCase = true)) {
                                        RepairDekhoOrange
                                    } else {
                                        BrandGreen
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (booking.paymentReference.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Payment Reference: ${booking.paymentReference}",
                                color = BrandBlue,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (booking.isInspectionOnly) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF8FAFC),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Doorstep Diagnostic Inspection", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandDarkNavy)
                                        Text("Complete hardware testing & exact quotation before repair", fontSize = 10.sp, color = Color(0xFF64748B))
                                    }
                                    Text("₹149", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = RepairDekhoOrange)
                                }
                            }
                        } else {
                            booking.selectedIssues.forEach { issue ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Column {
                                                Text(issue.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandDarkNavy)
                                                Text("${issue.warrantyText} • ${issue.turnaroundMinutes} Mins fix", fontSize = 10.sp, color = BrandGreen, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        Text("₹${issue.estimatedCost}", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = RepairDekhoOrange)
                                    }
                                }
                            }
                        }

                        // Per-service fault descriptions provided by customer
                        if (booking.issuesDetails.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFF0FDF4),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBBF7D0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "🔍 Customer's Reported Fault Descriptions:",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color(0xFF166534)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = booking.issuesDetails,
                                        fontSize = 11.sp,
                                        color = Color(0xFF14532D),
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }

                        // Customer's special instructions / note
                        if (booking.customerNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFEF3C7),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "📝 Special Instructions from Customer:",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color(0xFF92400E)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "\"${booking.customerNote}\"",
                                        fontSize = 11.sp,
                                        color = Color(0xFF78350F),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0xFFE2E8F0))
                        Spacer(modifier = Modifier.height(8.dp))

                        // Total Estimated Amount
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total Estimated Bill:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandDarkNavy)
                            Text("₹${booking.totalAmount}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = RepairDekhoOrange)
                        }
                    }
                }
            }

            // Card 3: Communication & Call History Tracker
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📞 Communication & Call Tracker",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = BrandDarkNavy
                            )
                            Surface(
                                color = BrandBlue,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${booking.callCount} Contacts Logged",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF8FAFC),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Latest Activity / Note:", color = Color(0xFF64748B), fontSize = 10.sp)
                                Text(
                                    text = booking.lastContactNote.ifEmpty { "No prior communication logs recorded yet" },
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = Color(0xFF1E293B)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Log Call or WhatsApp Update:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = BrandDarkNavy)
                        Spacer(modifier = Modifier.height(6.dp))

                        // Quick pre-set chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val presets = listOf(
                                "Spoke to customer, confirmed slot",
                                "Sent WhatsApp quote & ETA",
                                "Confirmed landmark & gate",
                                "Customer requested callback",
                                "Parts availability discussed"
                            )
                            items(presets, key = { it }) { preset ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFEFF6FF),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBFDBFE)),
                                    modifier = Modifier.clickable { contactNoteInput = preset }
                                ) {
                                    Text(
                                        text = preset,
                                        fontSize = 10.sp,
                                        color = BrandBlue,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = contactNoteInput,
                            onValueChange = { contactNoteInput = it },
                            placeholder = { Text("Type call notes, WhatsApp conversation summary...", fontSize = 11.sp, color = Color(0xFF94A3B8)) },
                            textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                if (contactNoteInput.isNotBlank()) {
                                    onLogContact(contactNoteInput.trim())
                                    contactNoteInput = ""
                                }
                            },
                            enabled = contactNoteInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save & Log Communication Update", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Card 4: Doorstep Technician Assignment & Schedule
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "👨‍🔧 Doorstep Technician & Schedule",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = BrandDarkNavy
                            )
                            Text(
                                text = "📅 ${booking.scheduledDate} (${booking.timeSlot})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF475569)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFF8FAFC),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(Color(0xFFEFF6FF), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Engineering, null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(booking.technicianName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandDarkNavy)
                                        Text("Certified Doorstep Specialist", fontSize = 10.sp, color = Color(0xFF64748B))
                                    }
                                }

                                OutlinedButton(
                                    onClick = onAssignTechClick,
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Default.Engineering, null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Assign / Change", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Card 5: Technician Inspection Notes & Verification Proof Photos
            if (booking.technicianNotes.isNotBlank() || booking.proofPhotoUris.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_proof_photos_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Technician Inspection & Verification Photos",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = BrandDarkNavy
                            )
                            if (booking.technicianNotes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = booking.technicianNotes,
                                        color = Color(0xFF334155),
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            if (booking.proofPhotoUris.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Proof Photos (${booking.proofPhotoUris.size})",
                                    color = BrandBlue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                                contentDescription = "Admin verification proof photo",
                                                contentScale = ContentScale.Crop,
                                                onError = { loadFailed = true },
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFFE2E8F0))
                                                    .clickable { previewPhotoUri = uriString }
                                                    .testTag("admin_proof_thumb_${uriString.hashCode()}")
                                            )
                                        } else {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFEFF6FF),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBFDBFE))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        Icons.Default.PhotoLibrary,
                                                        contentDescription = null,
                                                        tint = BrandBlue,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "Synced photo reference",
                                                        color = BrandBlue,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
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

            item { Spacer(modifier = Modifier.height(40.dp)) }
        }
    }
}

@Composable
private fun AdminWarrantyClaimsTab(
    claims: List<WarrantyClaimItem>,
    onUpdateClaimStatus: (claimId: String, newStatus: WarrantyClaimStatus, resolutionNotes: String) -> Unit
) {
    var statusFilter by remember { mutableStateOf<WarrantyClaimStatus?>(null) }
    var editingClaim by remember { mutableStateOf<WarrantyClaimItem?>(null) }

    val filteredClaims = remember(claims, statusFilter) {
        if (statusFilter == null) claims else claims.filter { it.status == statusFilter }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .testTag("admin_claims_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "claims_header") {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0F172A),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Doorstep Warranty Claims",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Review recurring fault claims, assign review status & record resolution notes",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RepairDekhoOrange
                    ) {
                        Text(
                            text = "${claims.size} Total",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        item(key = "claims_filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "all_claims_chip") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (statusFilter == null) BrandDarkNavy else Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier
                            .clickable { statusFilter = null }
                            .minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "All (${claims.size})",
                            color = if (statusFilter == null) Color.White else BrandDarkNavy,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
                items(WarrantyClaimStatus.entries, key = { it.name }) { status ->
                    val count = claims.count { it.status == status }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (statusFilter == status) Color(status.colorHex) else Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier
                            .clickable { statusFilter = status }
                            .minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "${status.displayName} ($count)",
                            color = if (statusFilter == status) Color.White else Color(status.colorHex),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (filteredClaims.isEmpty()) {
            item(key = "claims_empty") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No warranty claims matching filter",
                            color = Color(0xFF64748B),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            items(filteredClaims, key = { it.claimId }) { claim ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_claim_card_${claim.claimId}")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${claim.claimId} • Order ${claim.bookingId}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    color = BrandDarkNavy
                                )
                                Text(
                                    text = "${claim.brandName} ${claim.deviceModelName} • Logged ${RepairWarrantyHelper.formatDate(claim.createdAtMillis)}",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(claim.status.colorHex).copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = claim.status.displayName,
                                    color = Color(claim.status.colorHex),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Customer: ${claim.customerName} (${claim.customerPhone})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandDarkNavy
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = claim.issueDescription,
                            fontSize = 11.sp,
                            color = Color(0xFF334155)
                        )
                        if (claim.resolutionNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFEFF6FF),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Resolution Notes: ${claim.resolutionNotes}",
                                    color = BrandBlue,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { editingClaim = claim },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandDarkNavy),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("admin_claim_update_${claim.claimId}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Update Status & Resolution Notes", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item(key = "claims_bottom_spacer") {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }

    editingClaim?.let { claim ->
        var selectedStatus by remember(claim.claimId) { mutableStateOf(claim.status) }
        var resolutionNotes by remember(claim.claimId) { mutableStateOf(claim.resolutionNotes) }

        AlertDialog(
            onDismissRequest = { editingClaim = null },
            title = {
                Text(
                    text = "Update Claim ${claim.claimId}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = BrandDarkNavy
                )
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "${claim.brandName} ${claim.deviceModelName} (${claim.bookingId})",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Claim Status", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandDarkNavy)
                    Spacer(modifier = Modifier.height(4.dp))
                    WarrantyClaimStatus.entries.forEach { statusOption ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedStatus == statusOption) Color(statusOption.colorHex).copy(alpha = 0.14f) else Color(0xFFF8FAFC),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selectedStatus == statusOption) Color(statusOption.colorHex) else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clickable { selectedStatus = statusOption }
                                .testTag("admin_claim_status_option_${statusOption.name}")
                        ) {
                            Text(
                                text = statusOption.displayName,
                                color = Color(statusOption.colorHex),
                                fontSize = 11.sp,
                                fontWeight = if (selectedStatus == statusOption) FontWeight.ExtraBold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = resolutionNotes,
                        onValueChange = { resolutionNotes = it },
                        label = { Text("Resolution / Dispatch Notes") },
                        placeholder = { Text("e.g. Approved doorstep screen re-calibration") },
                        textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp),
                        colors = repairDekhoTextFieldColors(),
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_claim_notes_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateClaimStatus(claim.claimId, selectedStatus, resolutionNotes)
                        editingClaim = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_claim_save_button")
                ) {
                    Text("Save Update", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingClaim = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
