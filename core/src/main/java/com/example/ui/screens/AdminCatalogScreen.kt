package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.data.local.entity.BrandEntity
import com.example.data.local.entity.RepairService
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.BrandItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceType
import com.example.data.model.OfferItem
import com.example.data.model.RepairIssueItem
import androidx.compose.material.icons.filled.LocalOffer
import com.example.data.repository.CatalogSyncStatus
import com.example.ui.AdminPanelViewModel
import com.example.ui.components.BrandLogoView
import com.example.ui.components.DeviceModelVisual
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors

/**
 * Basic Admin Panel Screen displaying a list of Device Models and Repair Services.
 * Supports full CRUD operations (Create, Read, Update, Delete) and manages
 * real-time data synchronization between the local Room database and remote Firebase backend.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCatalogScreen(
    models: List<DeviceModelItem>,
    services: List<RepairIssueItem>,
    brands: List<BrandItem>,
    syncStatus: CatalogSyncStatus = CatalogSyncStatus.Idle(),
    onTriggerSync: () -> Unit = {},
    viewModel: AdminPanelViewModel? = null,
    onAddModel: (name: String, brandId: String, modelNumber: String, price: Int, deviceType: DeviceType) -> Unit,
    onUpdateModelPrice: (id: String, newPrice: Int) -> Unit,
    onToggleModelActive: (id: String, isActive: Boolean) -> Unit,
    onDeleteModel: (id: String) -> Unit,
    onAddService: (title: String, subtitle: String, tagText: String, warrantyText: String, cost: Int, turnaroundMinutes: Int, iconKey: String) -> Unit,
    onUpdateServiceCost: (id: String, newCost: Int) -> Unit,
    onToggleServiceActive: (id: String, isActive: Boolean) -> Unit,
    onDeleteService: (id: String) -> Unit,
    discountCodes: List<OfferItem> = emptyList(),
    onAddDiscountCode: (code: String, title: String, description: String, amount: Int, minOrder: Int) -> Unit = { _, _, _, _, _ -> },
    onUpdateDiscountCode: (code: String, amount: Int, description: String) -> Unit = { _, _, _ -> },
    onToggleDiscountCodeActive: (code: String, isActive: Boolean) -> Unit = { _, _ -> },
    onDeleteDiscountCode: (code: String) -> Unit = {},
    allBrandEntities: List<BrandEntity> = emptyList(),
    deviceServices: List<AssociatedServiceItem> = emptyList(),
    repairServices: List<RepairService> = emptyList(),
    onAddServiceWithDetails: ((title: String, subtitle: String, tagText: String, warrantyText: String, cost: Int, turnaroundMinutes: Int, iconKey: String, category: String, warrantyMonths: Int) -> Unit)? = null,
    onUpdateServiceDetails: ((issueId: String, title: String, subtitle: String, cost: Int, turnaroundMinutes: Int, warrantyMonths: Int, category: String, tagText: String, iconKey: String, isActive: Boolean) -> Unit)? = null,
    onAddOrUpdateBrand: (brandId: String?, name: String, shortCode: String, brandColorHex: Long, isActive: Boolean) -> Unit = { _, _, _, _, _ -> },
    onToggleBrandActive: (brandId: String, isActive: Boolean) -> Unit = { _, _ -> },
    onDeleteBrand: (brandId: String) -> Unit = {},
    onUpsertDeviceServiceRate: (deviceModelId: String, serviceId: String, cost: Int, isActive: Boolean) -> Unit = { _, _, _, _ -> },
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddEntityFullScreen by remember { mutableStateOf(false) }

    if (showAddEntityFullScreen && viewModel != null) {
        AdminAddCatalogEntityScreen(
            viewModel = viewModel,
            onBackClick = { showAddEntityFullScreen = false }
        )
        return
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0: Models, 1: Services, 2: Coupons, 3: Brands
    var modelSearchQuery by remember { mutableStateOf("") }
    var selectedBrandFilter by remember { mutableStateOf<String?>("all") }
    var serviceSearchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf<String?>("all") }

    // Dialog States
    var showAddModelDialog by remember { mutableStateOf(false) }
    var showAddServiceDialog by remember { mutableStateOf(false) }
    var editModelTarget by remember { mutableStateOf<DeviceModelItem?>(null) }
    var rateModelTarget by remember { mutableStateOf<DeviceModelItem?>(null) }
    var editServiceTarget by remember { mutableStateOf<RepairIssueItem?>(null) }
    var deleteModelConfirmTarget by remember { mutableStateOf<DeviceModelItem?>(null) }
    var deleteServiceConfirmTarget by remember { mutableStateOf<RepairIssueItem?>(null) }
    var showAddBrandDialog by remember { mutableStateOf(false) }
    var editBrandTarget by remember { mutableStateOf<BrandEntity?>(null) }
    var deleteBrandConfirmTarget by remember { mutableStateOf<BrandEntity?>(null) }

    val effectiveBrandEntities = remember(allBrandEntities, brands) {
        if (allBrandEntities.isNotEmpty()) {
            allBrandEntities
        } else {
            brands.mapIndexed { idx, b ->
                BrandEntity(
                    id = b.id,
                    name = b.name,
                    shortCode = b.shortCode,
                    brandColorHex = b.brandColorHex,
                    textColorHex = b.textColorHex,
                    sortOrder = idx,
                    isActive = true
                )
            }
        }
    }

    // Filtered Device Models
    val filteredModels = remember(models, selectedBrandFilter, modelSearchQuery) {
        models.filter { model ->
            val matchesBrand = selectedBrandFilter == null || selectedBrandFilter == "all" || model.brandId.equals(selectedBrandFilter, ignoreCase = true)
            val matchesSearch = modelSearchQuery.isBlank() ||
                    model.name.contains(modelSearchQuery, ignoreCase = true) ||
                    model.modelNumber.contains(modelSearchQuery, ignoreCase = true)
            matchesBrand && matchesSearch
        }
    }

    val repairServiceLookup = remember(repairServices) {
        repairServices.associateBy { it.id }
    }

    val effectiveServices = remember(services, repairServices) {
        if (repairServices.isEmpty()) {
            services
        } else {
            val fromRoomCatalog = repairServices.map { svc ->
                RepairIssueItem(
                    id = svc.id,
                    title = svc.title,
                    subtitle = svc.description,
                    tagText = svc.tagText.ifBlank { "Popular Fix" },
                    warrantyText = if (svc.warrantyMonths > 0) "${svc.warrantyMonths} Months Warranty" else "Standard Service",
                    estimatedCost = svc.cost,
                    turnaroundMinutes = svc.turnaroundMinutes,
                    iconKey = svc.iconKey.ifBlank { svc.category },
                    isActive = svc.isActive
                )
            }
            val roomIds = fromRoomCatalog.map { it.id }.toSet()
            val extraIssues = services.filterNot { roomIds.contains(it.id) }
            fromRoomCatalog + extraIssues
        }
    }

    // Filtered Repair Services
    val filteredServices = remember(effectiveServices, selectedCategoryFilter, serviceSearchQuery, repairServiceLookup) {
        effectiveServices.filter { service ->
            val explicitCat = repairServiceLookup[service.id]?.category
            val matchesCat = selectedCategoryFilter == null || selectedCategoryFilter == "all" ||
                service.iconKey.equals(selectedCategoryFilter, ignoreCase = true) ||
                (explicitCat != null && explicitCat.equals(selectedCategoryFilter, ignoreCase = true))
            val matchesSearch = serviceSearchQuery.isBlank() ||
                service.title.contains(serviceSearchQuery, ignoreCase = true) ||
                service.subtitle.contains(serviceSearchQuery, ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .testTag("admin_catalog_screen")
    ) {
        // 1. Top Bar
        Surface(
            color = Color.White,
            shadowElevation = 2.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0xFFF1F5F9), CircleShape)
                            .testTag("admin_catalog_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = BrandDarkNavy,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Catalog & Backend Sync",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandDarkNavy
                        )
                        Text(
                            text = "Manage Room Database & Remote Firebase Sync",
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (viewModel != null) {
                        Button(
                            onClick = { showAddEntityFullScreen = true },
                            colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("open_add_entity_screen_button")
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("New Entity", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }

                    // Cloud Sync Button
                    val isSyncing = syncStatus is CatalogSyncStatus.Syncing
                    Button(
                        onClick = onTriggerSync,
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("trigger_firebase_sync_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Syncing...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.CloudSync, null, modifier = Modifier.size(15.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync Firebase", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Firebase Sync Status Banner
        FirebaseSyncStatusBanner(
            syncStatus = syncStatus,
            modelsCount = models.size,
            servicesCount = services.size,
            onSyncClick = onTriggerSync
        )

        // 3. Segmented Navigation (Models | Services | Coupons | Brands)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .background(Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item {
                val isModelsSelected = activeTab == 0
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isModelsSelected) Color.White else Color.Transparent,
                    shadowElevation = if (isModelsSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeTab = 0 }
                        .testTag("tab_device_models")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Smartphone,
                            contentDescription = null,
                            tint = if (isModelsSelected) BrandBlue else Color(0xFF64748B),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Models (${models.size})",
                            fontSize = 11.5.sp,
                            fontWeight = if (isModelsSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isModelsSelected) BrandDarkNavy else Color(0xFF64748B)
                        )
                    }
                }
            }

            item {
                val isServicesSelected = activeTab == 1
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isServicesSelected) Color.White else Color.Transparent,
                    shadowElevation = if (isServicesSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeTab = 1 }
                        .testTag("tab_repair_services")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = if (isServicesSelected) BrandBlue else Color(0xFF64748B),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Services (${services.size})",
                            fontSize = 11.5.sp,
                            fontWeight = if (isServicesSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isServicesSelected) BrandDarkNavy else Color(0xFF64748B)
                        )
                    }
                }
            }

            item {
                val isBrandsSelected = activeTab == 3
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isBrandsSelected) Color.White else Color.Transparent,
                    shadowElevation = if (isBrandsSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeTab = 3 }
                        .testTag("tab_device_brands")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.BrandingWatermark,
                            contentDescription = null,
                            tint = if (isBrandsSelected) RepairDekhoOrange else Color(0xFF64748B),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Brands (${effectiveBrandEntities.size})",
                            fontSize = 11.5.sp,
                            fontWeight = if (isBrandsSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isBrandsSelected) BrandDarkNavy else Color(0xFF64748B)
                        )
                    }
                }
            }

            item {
                val isCouponsSelected = activeTab == 2
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isCouponsSelected) Color.White else Color.Transparent,
                    shadowElevation = if (isCouponsSelected) 1.dp else 0.dp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { activeTab = 2 }
                        .testTag("tab_discount_coupons")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = null,
                            tint = if (isCouponsSelected) BrandGreen else Color(0xFF64748B),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Coupons (${discountCodes.size})",
                            fontSize = 11.5.sp,
                            fontWeight = if (isCouponsSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCouponsSelected) BrandDarkNavy else Color(0xFF64748B)
                        )
                    }
                }
            }
        }

        // 4. Content Area
        when (activeTab) {
            0 -> {
                // DEVICE MODELS CATALOG TAB
                DeviceModelsCatalogTab(
                    models = filteredModels,
                    totalCount = models.size,
                    brands = brands,
                    searchQuery = modelSearchQuery,
                    onSearchChange = { modelSearchQuery = it },
                    selectedBrandFilter = selectedBrandFilter,
                    onSelectBrandFilter = { selectedBrandFilter = it },
                    onAddNewModelClick = { showAddModelDialog = true },
                    onEditModelClick = { editModelTarget = it },
                    onEditModelRatesClick = { rateModelTarget = it },
                    onToggleModelActive = onToggleModelActive,
                    onDeleteModelClick = { deleteModelConfirmTarget = it }
                )
            }
            1 -> {
                // REPAIR SERVICES CATALOG TAB
                RepairServicesCatalogTab(
                    services = filteredServices,
                    totalCount = effectiveServices.size,
                    searchQuery = serviceSearchQuery,
                    onSearchChange = { serviceSearchQuery = it },
                    selectedCategory = selectedCategoryFilter,
                    onSelectCategory = { selectedCategoryFilter = it },
                    onAddNewServiceClick = { showAddServiceDialog = true },
                    onEditServiceClick = { editServiceTarget = it },
                    onToggleServiceActive = onToggleServiceActive,
                    onDeleteServiceClick = { deleteServiceConfirmTarget = it }
                )
            }
            2 -> {
                // DISCOUNT COUPONS MANAGEMENT TAB
                AdminCouponsManagementTab(
                    discountCodes = discountCodes,
                    onAddDiscountCode = onAddDiscountCode,
                    onUpdateDiscountCode = onUpdateDiscountCode,
                    onToggleDiscountCodeActive = onToggleDiscountCodeActive,
                    onDeleteDiscountCode = onDeleteDiscountCode
                )
            }
            3 -> {
                // BRANDS MANAGEMENT TAB
                DeviceBrandsCatalogTab(
                    brands = effectiveBrandEntities,
                    onAddBrandClick = { showAddBrandDialog = true },
                    onEditBrandClick = { editBrandTarget = it },
                    onToggleBrandActive = onToggleBrandActive,
                    onDeleteBrandClick = { deleteBrandConfirmTarget = it }
                )
            }
        }
    }

    // Modal: Add New Device Model
    if (showAddModelDialog) {
        AddDeviceModelModal(
            brands = brands,
            onDismiss = { showAddModelDialog = false },
            onConfirm = { name, brandId, modelNum, price, devType ->
                onAddModel(name, brandId, modelNum, price, devType)
                showAddModelDialog = false
            }
        )
    }

    // Modal: Edit Device Model Price
    editModelTarget?.let { target ->
        EditModelPriceModal(
            model = target,
            onDismiss = { editModelTarget = null },
            onSave = { newPrice ->
                onUpdateModelPrice(target.id, newPrice)
                editModelTarget = null
            }
        )
    }

    // Modal: Delete Model Confirmation
    deleteModelConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteModelConfirmTarget = null },
            title = { Text("Delete Model?", color = BrandDarkNavy, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete ${target.name} from Room and remote Firebase backend? This action cannot be undone.", color = Color(0xFF475569)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteModel(target.id)
                        deleteModelConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteModelConfirmTarget = null }) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            }
        )
    }

    // Modal: Add New Repair Service
    if (showAddServiceDialog) {
        AddRepairServiceModal(
            onDismiss = { showAddServiceDialog = false },
            onConfirm = { title, desc, tag, warranty, cost, turnaround, icon, category, warrantyMonths ->
                if (onAddServiceWithDetails != null) {
                    onAddServiceWithDetails(title, desc, tag, warranty, cost, turnaround, icon, category, warrantyMonths)
                } else {
                    onAddService(title, desc, tag, warranty, cost, turnaround, icon)
                }
                showAddServiceDialog = false
            }
        )
    }

    // Modal: Edit Full Repair Service Details
    editServiceTarget?.let { target ->
        val matchedMeta = repairServiceLookup[target.id]
        EditServiceDetailsModal(
            service = target,
            initialCategory = matchedMeta?.category,
            initialWarrantyMonths = matchedMeta?.warrantyMonths,
            onDismiss = { editServiceTarget = null },
            onSave = { title, subtitle, cost, turnaroundMins, warrantyMonths, category, tagText, iconKey, isActive ->
                if (onUpdateServiceDetails != null) {
                    onUpdateServiceDetails(
                        target.id,
                        title,
                        subtitle,
                        cost,
                        turnaroundMins,
                        warrantyMonths,
                        category,
                        tagText,
                        iconKey,
                        isActive
                    )
                } else {
                    onUpdateServiceCost(target.id, cost)
                }
                editServiceTarget = null
            }
        )
    }

    // Modal: Per-Model Service Rates & Availability
    rateModelTarget?.let { targetModel ->
        ModelServiceRatesModal(
            model = targetModel,
            services = effectiveServices,
            deviceServices = deviceServices,
            onDismiss = { rateModelTarget = null },
            onSaveRate = { serviceId, cost, isActive ->
                onUpsertDeviceServiceRate(targetModel.id, serviceId, cost, isActive)
            }
        )
    }

    // Modal: Add / Edit Brand
    if (showAddBrandDialog || editBrandTarget != null) {
        AddEditBrandModal(
            existing = editBrandTarget,
            onDismiss = {
                showAddBrandDialog = false
                editBrandTarget = null
            },
            onSave = { brandId, name, shortCode, colorHex, isActive ->
                onAddOrUpdateBrand(brandId, name, shortCode, colorHex, isActive)
                showAddBrandDialog = false
                editBrandTarget = null
            }
        )
    }

    // Modal: Delete Brand Confirmation
    deleteBrandConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteBrandConfirmTarget = null },
            title = { Text("Delete Brand?", color = BrandDarkNavy, fontWeight = FontWeight.Bold) },
            text = { Text("Delete brand '${target.name}' from Room and Firebase? Existing models under this brand will remain intact unless removed separately.", color = Color(0xFF475569)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBrand(target.id)
                        deleteBrandConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) {
                    Text("Delete Brand", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteBrandConfirmTarget = null }) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            }
        )
    }

    // Modal: Delete Service Confirmation
    deleteServiceConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteServiceConfirmTarget = null },
            title = { Text("Delete Repair Service?", color = BrandDarkNavy, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete '${target.title}' from Room and remote Firebase backend? Customers will no longer be able to book this repair fix.", color = Color(0xFF475569)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteService(target.id)
                        deleteServiceConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) {
                    Text("Delete Service", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteServiceConfirmTarget = null }) {
                    Text("Cancel", color = Color(0xFF64748B))
                }
            }
        )
    }
}

/**
 * Firebase Synchronization Status Banner.
 */
@Composable
fun FirebaseSyncStatusBanner(
    syncStatus: CatalogSyncStatus,
    modelsCount: Int,
    servicesCount: Int,
    onSyncClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = when (syncStatus) {
            is CatalogSyncStatus.Syncing -> Color(0xFFEFF6FF)
            is CatalogSyncStatus.Success -> Color(0xFFECFDF5)
            is CatalogSyncStatus.Error -> Color(0xFFFEF2F2)
            is CatalogSyncStatus.Idle -> Color(0xFFF8FAFC)
        },
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            when (syncStatus) {
                is CatalogSyncStatus.Syncing -> Color(0xFFBFDBFE)
                is CatalogSyncStatus.Success -> Color(0xFFA7F3D0)
                is CatalogSyncStatus.Error -> Color(0xFFFECACA)
                is CatalogSyncStatus.Idle -> Color(0xFFE2E8F0)
            }
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("firebase_sync_status_card")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            when (syncStatus) {
                                is CatalogSyncStatus.Syncing -> Color(0xFFDBEAFE)
                                is CatalogSyncStatus.Success -> Color(0xFFD1FAE5)
                                is CatalogSyncStatus.Error -> Color(0xFFFEE2E2)
                                is CatalogSyncStatus.Idle -> Color(0xFFE2E8F0)
                            },
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when (syncStatus) {
                        is CatalogSyncStatus.Syncing -> CircularProgressIndicator(modifier = Modifier.size(18.dp), color = BrandBlue, strokeWidth = 2.dp)
                        is CatalogSyncStatus.Success -> Icon(Icons.Default.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(20.dp))
                        is CatalogSyncStatus.Error -> Icon(Icons.Default.Warning, null, tint = BrandRed, modifier = Modifier.size(20.dp))
                        is CatalogSyncStatus.Idle -> Icon(Icons.Default.CloudDone, null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when (syncStatus) {
                                is CatalogSyncStatus.Syncing -> "Synchronizing with Firebase..."
                                is CatalogSyncStatus.Success -> "Firebase Remote Backend Synced"
                                is CatalogSyncStatus.Error -> "Sync Interrupted"
                                is CatalogSyncStatus.Idle -> "Local Room DB Active"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandDarkNavy
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color.White
                        ) {
                            Text(
                                text = "Room ↔ Firebase",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandBlue,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = when (syncStatus) {
                            is CatalogSyncStatus.Syncing -> syncStatus.message
                            is CatalogSyncStatus.Success -> "Catalog synced successfully ($modelsCount models, $servicesCount services)"
                            is CatalogSyncStatus.Error -> syncStatus.message
                            is CatalogSyncStatus.Idle -> "Offline-first persistent Room cache ready. Tap sync to refresh."
                        },
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Tab Content: Device Models Catalog List & Actions
 */
@Composable
fun DeviceModelsCatalogTab(
    models: List<DeviceModelItem>,
    totalCount: Int,
    brands: List<BrandItem>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedBrandFilter: String?,
    onSelectBrandFilter: (String) -> Unit,
    onAddNewModelClick: () -> Unit,
    onEditModelClick: (DeviceModelItem) -> Unit,
    onEditModelRatesClick: (DeviceModelItem) -> Unit = {},
    onToggleModelActive: (String, Boolean) -> Unit,
    onDeleteModelClick: (DeviceModelItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search & Add Button Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search models (e.g. S24, iPhone 15...)", fontSize = 13.sp, color = Color(0xFF94A3B8)) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = RepairDekhoOrange, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, null, tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_model_search_input")
                )

                Button(
                    onClick = onAddNewModelClick,
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("admin_add_model_button")
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Model", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Brand Filter Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val isAll = selectedBrandFilter == null || selectedBrandFilter == "all"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isAll) BrandBlue else Color(0xFFF1F5F9),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectBrandFilter("all") }
                            .testTag("admin_filter_brand_all")
                    ) {
                        Text(
                            text = "All ($totalCount)",
                            fontSize = 11.sp,
                            fontWeight = if (isAll) FontWeight.Bold else FontWeight.Medium,
                            color = if (isAll) Color.White else Color(0xFF475569),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                items(brands) { brand ->
                    val isSelected = selectedBrandFilter.equals(brand.id, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) BrandBlue else Color(0xFFF1F5F9),
                        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectBrandFilter(brand.id) }
                            .testTag("admin_filter_brand_${brand.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            BrandLogoView(brand = brand, size = 14.dp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = brand.name,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFF334155)
                            )
                        }
                    }
                }
            }
        }

        // Model List Count Label
        item {
            Text(
                text = "DISPLAYING ${models.size} DEVICE MODELS",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B),
                letterSpacing = 0.5.sp
            )
        }

        // Empty state
        if (models.isEmpty()) {
            item {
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
                        Icon(Icons.Default.Smartphone, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("No Device Models Found", fontWeight = FontWeight.Bold, color = BrandDarkNavy, fontSize = 14.sp)
                        Text("Tap 'Add Model' above to create a new model in Room & Firebase", color = Color(0xFF64748B), fontSize = 11.sp)
                    }
                }
            }
        } else {
            // Models List
            items(models, key = { it.id }) { model ->
                val brand = brands.firstOrNull { it.id.equals(model.brandId, ignoreCase = true) }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_model_card_${model.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left Visual & Info
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            DeviceModelVisual(model = model, width = 42.dp, height = 56.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (brand != null) {
                                        BrandLogoView(brand = brand, size = 14.dp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = model.modelNumber,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF64748B)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (model.isActive) Color(0xFFECFDF5) else Color(0xFFF1F5F9)
                                    ) {
                                        Text(
                                            text = if (model.isActive) "Active" else "Disabled",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (model.isActive) BrandGreen else Color(0xFF94A3B8),
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = model.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandDarkNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Text(
                                    text = "Base Doorstep Price: ₹${model.startingPrice}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RepairDekhoOrange
                                )
                            }
                        }

                        // Right Action Controls (Active Switch, Rates, Edit Price, Delete)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Switch(
                                checked = model.isActive,
                                onCheckedChange = { onToggleModelActive(model.id, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = BrandGreen,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFFCBD5E1)
                                ),
                                modifier = Modifier
                                    .padding(end = 2.dp)
                                    .testTag("switch_model_${model.id}")
                            )

                            IconButton(
                                onClick = { onEditModelRatesClick(model) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFFECFDF5), CircleShape)
                                    .testTag("edit_model_rates_btn_${model.id}")
                            ) {
                                Icon(Icons.Default.AttachMoney, "Service Rates", tint = BrandGreen, modifier = Modifier.size(16.dp))
                            }

                            IconButton(
                                onClick = { onEditModelClick(model) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFFEFF6FF), CircleShape)
                                    .testTag("edit_model_btn_${model.id}")
                            ) {
                                Icon(Icons.Default.Edit, "Edit Price", tint = BrandBlue, modifier = Modifier.size(16.dp))
                            }

                            IconButton(
                                onClick = { onDeleteModelClick(model) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFFFEF2F2), CircleShape)
                                    .testTag("delete_model_btn_${model.id}")
                            ) {
                                Icon(Icons.Default.Delete, "Delete Model", tint = BrandRed, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Tab Content: Repair Services Catalog List & Actions
 */
@Composable
fun RepairServicesCatalogTab(
    services: List<RepairIssueItem>,
    totalCount: Int,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedCategory: String?,
    onSelectCategory: (String) -> Unit,
    onAddNewServiceClick: () -> Unit,
    onEditServiceClick: (RepairIssueItem) -> Unit,
    onToggleServiceActive: (String, Boolean) -> Unit,
    onDeleteServiceClick: (RepairIssueItem) -> Unit
) {
    val categories = listOf(
        "all" to "All Fixes",
        "screen" to "Display / Glass",
        "battery" to "Battery Health",
        "charging" to "Charging Port",
        "camera" to "Camera Lens",
        "speaker" to "Speaker / Mic",
        "water" to "Liquid Damage"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search & Add Button Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search services (e.g. Screen, Battery...)", fontSize = 13.sp, color = Color(0xFF94A3B8)) },
                    leadingIcon = { Icon(Icons.Default.Search, null, tint = RepairDekhoOrange, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Default.Close, null, tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_service_search_input")
                )

                Button(
                    onClick = onAddNewServiceClick,
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("admin_add_service_button")
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Service", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Category Filter Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { (key, label) ->
                    val isSelected = (selectedCategory == null && key == "all") || selectedCategory.equals(key, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) BrandBlue else Color(0xFFF1F5F9),
                        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectCategory(key) }
                            .testTag("admin_service_cat_$key")
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Services List Count Label
        item {
            Text(
                text = "DISPLAYING ${services.size} REPAIR SERVICES",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B),
                letterSpacing = 0.5.sp
            )
        }

        // Empty state
        if (services.isEmpty()) {
            item {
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
                        Icon(Icons.Default.Build, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("No Repair Services Found", fontWeight = FontWeight.Bold, color = BrandDarkNavy, fontSize = 14.sp)
                        Text("Tap 'Add Service' above to add a new doorstep repair fix in Room & Firebase", color = Color(0xFF64748B), fontSize = 11.sp)
                    }
                }
            }
        } else {
            items(services, key = { it.id }) { service ->
                val serviceIcon = when (service.iconKey) {
                    "screen" -> Icons.Default.Smartphone
                    "battery" -> Icons.Default.BatteryChargingFull
                    "charging" -> Icons.Default.Power
                    "camera" -> Icons.Default.CameraAlt
                    "speaker" -> Icons.Default.VolumeUp
                    "water" -> Icons.Default.WaterDrop
                    else -> Icons.Default.Handyman
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_service_card_${service.id}")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(Color(0xFFEFF6FF), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(serviceIcon, null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = service.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandDarkNavy
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (service.isActive) Color(0xFFECFDF5) else Color(0xFFF1F5F9)
                                        ) {
                                            Text(
                                                text = if (service.isActive) "Active" else "Disabled",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (service.isActive) BrandGreen else Color(0xFF94A3B8),
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = service.subtitle,
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Pills
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = Color(0xFFECFDF5)
                                        ) {
                                            Text(
                                                text = service.warrantyText,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandGreen,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = Color(0xFFEFF6FF)
                                        ) {
                                            Text(
                                                text = "${service.turnaroundMinutes} Mins",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandBlue,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Right Active Switch
                            Switch(
                                checked = service.isActive,
                                onCheckedChange = { onToggleServiceActive(service.id, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = BrandGreen,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFFCBD5E1)
                                ),
                                modifier = Modifier.testTag("switch_service_${service.id}")
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Bottom Cost & Edit / Delete row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Cost: ", fontSize = 11.sp, color = Color(0xFF64748B))
                                Text(
                                    text = "₹${service.estimatedCost}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BrandDarkNavy
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("all inclusive", fontSize = 9.sp, color = Color(0xFF94A3B8))
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onEditServiceClick(service) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("edit_service_btn_${service.id}")
                                ) {
                                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Edit Details", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                IconButton(
                                    onClick = { onDeleteServiceClick(service) },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(Color(0xFFFEF2F2), CircleShape)
                                        .testTag("delete_service_btn_${service.id}")
                                ) {
                                    Icon(Icons.Default.Delete, "Delete", tint = BrandRed, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Modal to Add a New Device Model into Room & Firebase
 */
@Composable
fun AddDeviceModelModal(
    brands: List<BrandItem>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, brandId: String, modelNumber: String, price: Int, deviceType: DeviceType) -> Unit
) {
    var modelName by remember { mutableStateOf("") }
    var selectedBrandId by remember { mutableStateOf(brands.firstOrNull()?.id ?: "apple") }
    var modelNumber by remember { mutableStateOf("") }
    var startingPriceText by remember { mutableStateOf("2999") }
    var selectedDeviceType by remember { mutableStateOf(DeviceType.PHONE) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Device Model", color = BrandDarkNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Model Name (e.g. Galaxy S24 FE)") },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("add_model_name_input")
                )

                OutlinedTextField(
                    value = modelNumber,
                    onValueChange = { modelNumber = it },
                    label = { Text("Model Number / Code (e.g. SM-S721B)") },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("add_model_number_input")
                )

                OutlinedTextField(
                    value = startingPriceText,
                    onValueChange = { startingPriceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Base Repair Starting Price (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("add_model_price_input")
                )

                // Brand Picker
                Text("Select Brand:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(brands) { brand ->
                        val isSelected = selectedBrandId.equals(brand.id, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) BrandBlue else Color(0xFFF1F5F9),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedBrandId = brand.id }
                        ) {
                            Text(
                                text = brand.name,
                                fontSize = 11.sp,
                                color = if (isSelected) Color.White else Color(0xFF334155),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                errorMessage?.let {
                    Text(it, color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (modelName.isBlank()) {
                        errorMessage = "Please enter model name"
                        return@Button
                    }
                    val price = startingPriceText.toIntOrNull() ?: 1499
                    onConfirm(modelName.trim(), selectedBrandId, modelNumber.trim(), price, selectedDeviceType)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                modifier = Modifier.testTag("confirm_add_model_button")
            ) {
                Text("Save Model", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF64748B))
            }
        }
    )
}

/**
 * Modal to Edit Model Base Starting Price
 */
@Composable
fun EditModelPriceModal(
    model: DeviceModelItem,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var priceText by remember { mutableStateOf(model.startingPrice.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Price: ${model.name}", color = BrandDarkNavy, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Enter updated base starting repair price for this device model.", fontSize = 12.sp, color = Color(0xFF64748B))
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Starting Price (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_model_price_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toIntOrNull() ?: model.startingPrice
                    onSave(price)
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
            ) {
                Text("Save Price", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF64748B))
            }
        }
    )
}

/**
 * Modal to Add a New Repair Service into Room & Firebase
 */
@Composable
fun AddRepairServiceModal(
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        desc: String,
        tag: String,
        warranty: String,
        cost: Int,
        turnaround: Int,
        icon: String,
        category: String,
        warrantyMonths: Int
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("1499") }
    var warrantyMonthsText by remember { mutableStateOf("6") }
    var warrantyText by remember { mutableStateOf("6 Months Warranty") }
    var turnaroundMinutesText by remember { mutableStateOf("30") }
    var selectedCategory by remember { mutableStateOf("screen") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val categories = listOf(
        "screen" to "Display / OLED Screen",
        "battery" to "Battery Replacement",
        "charging" to "Charging Port",
        "camera" to "Camera Lens",
        "speaker" to "Speaker / Mic",
        "water" to "Liquid Damage"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.92f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text("Add Repair Service", color = BrandDarkNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Service Title", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("add_service_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / Symptoms", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = false,
                    maxLines = 2,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("add_service_desc_input")
                )

                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Estimated Cost (₹)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("add_service_cost_input")
                )

                OutlinedTextField(
                    value = turnaroundMinutesText,
                    onValueChange = { turnaroundMinutesText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Turnaround Time (Mins)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("add_service_mins_input")
                )

                OutlinedTextField(
                    value = warrantyMonthsText,
                    onValueChange = { digits ->
                        val filtered = digits.filter { ch -> ch.isDigit() }.take(2)
                        warrantyMonthsText = filtered
                        val mos = filtered.toIntOrNull()
                        if (mos != null) {
                            warrantyText = if (mos > 0) "$mos Months Warranty" else "Standard Service"
                        }
                    },
                    label = { Text("Warranty Duration (Months)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("add_service_warranty_months_input")
                )

                OutlinedTextField(
                    value = warrantyText,
                    onValueChange = { warrantyText = it },
                    label = { Text("Warranty Label", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("add_service_warranty_input")
                )

                // Category selector
                Text("Service Category:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { (key, label) ->
                        val isSelected = selectedCategory == key
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) BrandBlue else Color(0xFFF1F5F9),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedCategory = key }
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                color = if (isSelected) Color.White else Color(0xFF334155),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                errorMessage?.let {
                    Text(it, color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMessage = "Please enter service title"
                        return@Button
                    }
                    val cost = costText.toIntOrNull() ?: 999
                    val turnaround = turnaroundMinutesText.toIntOrNull() ?: 30
                    val parsedMonths = warrantyMonthsText.toIntOrNull()
                        ?: Regex("\\d+").find(warrantyText)?.value?.toIntOrNull()
                        ?: 6
                    onConfirm(
                        title.trim(),
                        description.trim(),
                        "Genuine Fix",
                        warrantyText.trim().ifBlank { "$parsedMonths Months Warranty" },
                        cost,
                        turnaround,
                        selectedCategory,
                        selectedCategory,
                        parsedMonths.coerceIn(0, 60)
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                modifier = Modifier.testTag("confirm_add_service_button")
            ) {
                Text("Save Service", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF64748B))
            }
        }
    )
}

/**
 * Modal to Edit Full Repair Service Details (keeps testTag edit_service_cost_input for compatibility)
 */
@Composable
fun EditServiceDetailsModal(
    service: RepairIssueItem,
    initialCategory: String? = null,
    initialWarrantyMonths: Int? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        subtitle: String,
        cost: Int,
        turnaroundMinutes: Int,
        warrantyMonths: Int,
        category: String,
        tagText: String,
        iconKey: String,
        isActive: Boolean
    ) -> Unit
) {
    var title by remember(service.id) { mutableStateOf(service.title) }
    var subtitle by remember(service.id) { mutableStateOf(service.subtitle) }
    var costText by remember(service.id) { mutableStateOf(service.estimatedCost.toString()) }
    var turnaroundText by remember(service.id) { mutableStateOf(service.turnaroundMinutes.toString()) }
    val parsedWarranty = remember(service.warrantyText, initialWarrantyMonths) {
        initialWarrantyMonths?.toString() ?: Regex("\\d+").find(service.warrantyText)?.value ?: "6"
    }
    var warrantyMonthsText by remember(service.id) { mutableStateOf(parsedWarranty) }
    var tagText by remember(service.id) { mutableStateOf(service.tagText) }
    var selectedCategory by remember(service.id) {
        mutableStateOf((initialCategory ?: service.iconKey).ifBlank { "screen" })
    }
    var isActive by remember(service.id) { mutableStateOf(service.isActive) }

    val categories = listOf(
        "screen" to "Display",
        "battery" to "Battery",
        "charging" to "Charging",
        "camera" to "Camera",
        "speaker" to "Audio",
        "water" to "Liquid"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.92f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text("Edit Service Details", color = BrandDarkNavy, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Service Title", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_service_title_input")
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Description / Symptoms", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    maxLines = 2,
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_service_subtitle_input")
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Cost (₹)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_service_cost_input")
                )
                OutlinedTextField(
                    value = turnaroundText,
                    onValueChange = { turnaroundText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Turnaround (Mins)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_service_mins_input")
                )
                OutlinedTextField(
                    value = warrantyMonthsText,
                    onValueChange = { warrantyMonthsText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Warranty (Months)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_service_warranty_input")
                )
                OutlinedTextField(
                    value = tagText,
                    onValueChange = { tagText = it },
                    label = { Text("Badge Tag", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_service_tag_input")
                )

                Text("Category:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { (key, label) ->
                        val isSelected = selectedCategory == key
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) BrandBlue else Color(0xFFF1F5F9),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedCategory = key }
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                color = if (isSelected) Color.White else Color(0xFF334155),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active in Customer Catalog", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BrandDarkNavy)
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BrandGreen)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeCost = costText.toIntOrNull() ?: service.estimatedCost
                    val safeMins = turnaroundText.toIntOrNull() ?: service.turnaroundMinutes
                    val safeWarranty = warrantyMonthsText.toIntOrNull() ?: 6
                    onSave(
                        title.trim().ifBlank { service.title },
                        subtitle.trim(),
                        safeCost,
                        safeMins,
                        safeWarranty,
                        selectedCategory,
                        tagText.trim().ifBlank { service.tagText },
                        selectedCategory,
                        isActive
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                modifier = Modifier.testTag("save_edit_service_details_btn")
            ) {
                Text("Save Service", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF64748B))
            }
        }
    )
}

/**
 * Tab Content: Device Brands Management (Create, Edit, Toggle Active, Delete)
 */
@Composable
fun DeviceBrandsCatalogTab(
    brands: List<BrandEntity>,
    onAddBrandClick: () -> Unit,
    onEditBrandClick: (BrandEntity) -> Unit,
    onToggleBrandActive: (String, Boolean) -> Unit,
    onDeleteBrandClick: (BrandEntity) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("BRANDS (${brands.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandDarkNavy)
                    Text("Manage mobile & gadget brands in Room & Firebase", fontSize = 10.sp, color = Color(0xFF64748B))
                }
                Button(
                    onClick = onAddBrandClick,
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("admin_add_brand_button")
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Brand", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(brands, key = { it.id }) { brand ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_brand_card_${brand.id}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color(brand.brandColorHex), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = brand.shortCode.take(3),
                                color = Color(brand.textColorHex),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(brand.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = BrandDarkNavy)
                            Text(
                                text = "ID: ${brand.id} • Code: ${brand.shortCode}",
                                fontSize = 10.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Switch(
                            checked = brand.isActive,
                            onCheckedChange = { onToggleBrandActive(brand.id, it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BrandGreen),
                            modifier = Modifier.testTag("switch_brand_${brand.id}")
                        )
                        IconButton(
                            onClick = { onEditBrandClick(brand) },
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color(0xFFEFF6FF), CircleShape)
                                .testTag("edit_brand_btn_${brand.id}")
                        ) {
                            Icon(Icons.Default.Edit, "Edit Brand", tint = BrandBlue, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = { onDeleteBrandClick(brand) },
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color(0xFFFEF2F2), CircleShape)
                                .testTag("delete_brand_btn_${brand.id}")
                        ) {
                            Icon(Icons.Default.Delete, "Delete Brand", tint = BrandRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
fun AddEditBrandModal(
    existing: BrandEntity?,
    onDismiss: () -> Unit,
    onSave: (brandId: String?, name: String, shortCode: String, colorHex: Long, isActive: Boolean) -> Unit
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var shortCode by remember(existing?.id) { mutableStateOf(existing?.shortCode ?: "") }
    var selectedColorHex by remember(existing?.id) { mutableStateOf(existing?.brandColorHex ?: 0xFF0F172A) }
    var isActive by remember(existing?.id) { mutableStateOf(existing?.isActive ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val colorPresets = listOf(
        0xFF0F172A,
        0xFF1428A0,
        0xFFFF6900,
        0xFFF50514,
        0xFF2E9AFE,
        0xFF059669,
        0xFF7C3AED
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Device Brand" else "Edit Brand: ${existing.name}", color = BrandDarkNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Brand Name (e.g. Motorola)") },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("brand_name_input")
                )
                OutlinedTextField(
                    value = shortCode,
                    onValueChange = { shortCode = it.uppercase().take(6) },
                    label = { Text("Short Code (e.g. MOTO)") },
                    singleLine = true,
                    textStyle = TextStyle(color = BrandDarkNavy, fontWeight = FontWeight.SemiBold),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("brand_shortcode_input")
                )

                Text("Brand Accent Color:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    colorPresets.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(preset))
                                .border(
                                    width = if (selectedColorHex == preset) 3.dp else 1.dp,
                                    color = if (selectedColorHex == preset) RepairDekhoOrange else Color(0xFFCBD5E1),
                                    shape = CircleShape
                                )
                                .clickable { selectedColorHex = preset }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active Brand", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BrandDarkNavy)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }

                errorMsg?.let { Text(it, color = BrandRed, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorMsg = "Brand name is required"
                        return@Button
                    }
                    onSave(
                        existing?.id,
                        name.trim(),
                        shortCode.trim().ifBlank { name.trim().take(3).uppercase() },
                        selectedColorHex,
                        isActive
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                modifier = Modifier.testTag("save_brand_button")
            ) {
                Text("Save Brand", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFF64748B)) }
        }
    )
}

@Composable
fun ModelServiceRatesModal(
    model: DeviceModelItem,
    services: List<RepairIssueItem>,
    deviceServices: List<AssociatedServiceItem>,
    onDismiss: () -> Unit,
    onSaveRate: (serviceId: String, cost: Int, isActive: Boolean) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Service Rates: ${model.name}", color = BrandDarkNavy, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Override per-model repair pricing & availability", color = Color(0xFF64748B), fontSize = 11.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                services.forEach { svc ->
                    val existing = deviceServices.firstOrNull {
                        it.deviceModelId == model.id && it.serviceId == svc.id
                    }
                    var costText by remember(model.id, svc.id, existing?.cost) {
                        mutableStateOf((existing?.cost ?: svc.estimatedCost).toString())
                    }
                    var isEnabled by remember(model.id, svc.id, existing?.isActive) {
                        mutableStateOf(existing?.isActive ?: true)
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = svc.title,
                                    color = BrandDarkNavy,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = isEnabled,
                                    onCheckedChange = { checked ->
                                        isEnabled = checked
                                        val parsedCost = costText.toIntOrNull() ?: svc.estimatedCost
                                        onSaveRate(svc.id, parsedCost, checked)
                                    },
                                    modifier = Modifier.testTag("rate_switch_${model.id}_${svc.id}")
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = costText,
                                    onValueChange = { costText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Price (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                    colors = repairDekhoTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("rate_input_${model.id}_${svc.id}")
                                )
                                Button(
                                    onClick = {
                                        val parsedCost = costText.toIntOrNull() ?: svc.estimatedCost
                                        onSaveRate(svc.id, parsedCost, isEnabled)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("rate_save_${model.id}_${svc.id}")
                                ) {
                                    Text("Apply", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = BrandBlue, fontWeight = FontWeight.Bold)
            }
        }
    )
}

