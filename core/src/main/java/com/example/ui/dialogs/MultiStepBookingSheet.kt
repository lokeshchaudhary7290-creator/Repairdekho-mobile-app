package com.example.ui.dialogs

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tablet
import androidx.compose.material.icons.filled.TabletMac
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BrandItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceType
import com.example.data.model.OfferItem
import com.example.data.model.PaymentMethodOption
import com.example.data.model.RepairIssueItem
import com.example.data.local.entity.ServiceableAreaEntity
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandRed
import com.example.ui.components.BrandLogoView
import com.example.ui.components.DeviceModelVisual
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.text.TextStyle
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors
import com.example.util.RepairPaymentHelper

fun getCalibratedIssueCost(
    issue: RepairIssueItem,
    model: DeviceModelItem?,
    deviceServices: List<com.example.data.model.AssociatedServiceItem> = emptyList()
): Int {
    if (model != null) {
        val exactDeviceService = deviceServices.firstOrNull {
            it.isActive && it.deviceModelId == model.id && it.serviceId == issue.id
        }
        if (exactDeviceService != null) return exactDeviceService.cost
    }
    return when {
        model == null -> issue.estimatedCost
        issue.iconKey == "broken_screen" || issue.iconKey == "screen" -> model.startingPrice
        issue.iconKey == "battery" -> (model.startingPrice * 0.6f).toInt().coerceAtLeast(999)
        issue.iconKey == "camera" -> (model.startingPrice * 0.7f).toInt().coerceAtLeast(1199)
        issue.iconKey == "charging" -> 899
        issue.iconKey == "speaker" -> 749
        issue.iconKey == "back_panel" -> (model.startingPrice * 0.45f).toInt().coerceAtLeast(799)
        else -> issue.estimatedCost
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiStepBookingSheet(
    brands: List<BrandItem>,
    allModels: List<DeviceModelItem>,
    issues: List<RepairIssueItem>,
    deviceServices: List<com.example.data.model.AssociatedServiceItem> = emptyList(),
    discountCodes: List<OfferItem> = emptyList(),
    serviceableAreas: List<ServiceableAreaEntity> = emptyList(),
    initialStep: Int = 1,
    onStepChange: (Int) -> Unit = {},
    initialBrandId: String,
    onBrandChange: (String) -> Unit = {},
    initialModel: DeviceModelItem,
    onModelChange: (DeviceModelItem) -> Unit = {},
    initialDeviceType: DeviceType = initialModel.deviceType,
    onDeviceTypeChange: (DeviceType) -> Unit = {},
    initialIssueIds: Set<String>,
    onIssueIdsChange: (Set<String>) -> Unit = {},
    initialIsInspection: Boolean,
    onInspectionChange: (Boolean) -> Unit = {},
    savedCustomerName: String,
    savedCustomerPhone: String,
    savedAddress: String,
    savedPincode: String = "",
    initialCustomerNote: String = "",
    onCustomerNoteChange: (String) -> Unit = {},
    initialAlternatePhone: String = "",
    onAlternatePhoneChange: (String) -> Unit = {},
    initialLandmark: String = "",
    onLandmarkChange: (String) -> Unit = {},
    initialIssueDescriptions: Map<String, String> = emptyMap(),
    onIssueDescriptionsChange: (Map<String, String>) -> Unit = {},
    initialDate: String = "",
    onDateChange: (String) -> Unit = {},
    initialSlot: String = com.example.util.BookingScheduleHelper.DEFAULT_BOOKING_SLOT,
    onSlotChange: (String) -> Unit = {},
    initialCouponCode: String? = null,
    onMinimize: () -> Unit = {},
    onCloseCompletely: () -> Unit,
    onDismiss: () -> Unit = onMinimize,
    onConfirmBooking: (
        brandName: String,
        modelName: String,
        selectedIssues: List<RepairIssueItem>,
        isInspection: Boolean,
        name: String,
        phone: String,
        address: String,
        date: String,
        slot: String,
        customerNote: String,
        alternatePhone: String,
        landmark: String,
        issuesDetails: String,
        customPrice: Int?,
        appliedCouponCode: String?,
        discountAmount: Int,
        paymentMethod: String,
        paymentReference: String
    ) -> Unit
) {
    // Generate real system dates
    val availableDates = remember {
        com.example.util.BookingScheduleHelper.generateBookingDates()
    }

    var currentStep by remember(initialStep) { mutableIntStateOf(initialStep) }

    // Step 1 & 2 state
    val resolvedInitialBrandId = initialBrandId.ifBlank { initialModel.brandId.ifBlank { brands.firstOrNull()?.id ?: "apple" } }
    var selectedDeviceType by remember(initialDeviceType) { mutableStateOf(initialDeviceType) }
    var selectedBrandId by remember(resolvedInitialBrandId) { mutableStateOf(resolvedInitialBrandId) }
    var selectedModel by remember(initialModel) { mutableStateOf(initialModel) }
    var modelSearchQuery by remember { mutableStateOf("") }

    // Step 3 state: selected issues & customer problem descriptions
    var isInspectionOnly by remember(initialIsInspection) { mutableStateOf(initialIsInspection) }
    var selectedIssueIds by remember(initialIssueIds) { mutableStateOf(initialIssueIds.ifEmpty { setOf("issue_screen") }) }
    var issueDescriptions by remember(initialIssueDescriptions) { mutableStateOf(initialIssueDescriptions) }

    // Step 4 state: customer contact, alternate phone, landmark, and notes
    var customerName by remember { mutableStateOf(savedCustomerName) }
    var customerPhone by remember { mutableStateOf(savedCustomerPhone) }
    var alternatePhone by remember(initialAlternatePhone) { mutableStateOf(initialAlternatePhone) }
    var customerAddress by remember { mutableStateOf(savedAddress) }
    var customerPincode by remember {
        mutableStateOf(if (savedPincode.isNotBlank()) savedPincode else (Regex("\\b\\d{6}\\b").find(savedAddress)?.value ?: ""))
    }
    var landmark by remember(initialLandmark) { mutableStateOf(initialLandmark) }
    var customerNote by remember(initialCustomerNote) { mutableStateOf(initialCustomerNote) }
    var selectedDate by remember(initialDate, availableDates) {
        mutableStateOf(com.example.util.BookingScheduleHelper.resolveDateSelection(initialDate, availableDates))
    }
    var selectedSlot by remember(initialSlot) {
        mutableStateOf(com.example.util.BookingScheduleHelper.resolveSlotSelection(initialSlot))
    }

    // Step 5 state: Coupon code application
    val activeDiscountCodes = remember(discountCodes) { discountCodes.filter { it.isActive } }
    var enteredCouponCode by remember(initialCouponCode) { mutableStateOf(initialCouponCode ?: "") }
    var appliedCoupon by remember(initialCouponCode, activeDiscountCodes) {
        mutableStateOf(
            if (!initialCouponCode.isNullOrBlank()) {
                activeDiscountCodes.firstOrNull { it.couponCode.equals(initialCouponCode.trim(), ignoreCase = true) }
            } else null
        )
    }
    var couponErrorMessage by remember { mutableStateOf<String?>(null) }
    var addressServiceabilityError by remember { mutableStateOf<String?>(null) }

    // Step 5 Payment Method & UPI Intent State
    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethodOption.PAY_AFTER_SERVICE) }
    var upiTxnRef by remember { mutableStateOf("") }
    var paymentStatusMessage by remember { mutableStateOf<String?>(null) }
    var paymentValidationError by remember { mutableStateOf<String?>(null) }
    val pendingOrderRef = remember { "RD${System.currentTimeMillis() % 1000000}" }
    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val parsed = RepairPaymentHelper.parseUpiResponse(result.data)
        if (parsed.isSuccess) {
            upiTxnRef = parsed.transactionRef
            paymentValidationError = null
            paymentStatusMessage = "UPI payment confirmed (${parsed.transactionRef})"
        } else {
            paymentStatusMessage = "UPI status: ${parsed.statusLabel}. Enter a valid 6+ char UTR/Ref below if debited, or switch to Pay After Service."
        }
    }

    val activeBrand = brands.firstOrNull { it.id == selectedBrandId } ?: brands.first()
    val filteredModels = allModels.filter { model ->
        val brandMatch = model.brandId == selectedBrandId
        val typeMatch = when (selectedDeviceType) {
            DeviceType.PHONE -> model.deviceType == DeviceType.PHONE
            DeviceType.TABLET -> model.deviceType == DeviceType.TABLET
            DeviceType.IPAD -> model.deviceType == DeviceType.IPAD
            DeviceType.APPLE_WATCH -> model.deviceType == DeviceType.APPLE_WATCH
        }
        val queryMatch = modelSearchQuery.isBlank() ||
                model.name.contains(modelSearchQuery, ignoreCase = true) ||
                model.modelNumber.contains(modelSearchQuery, ignoreCase = true)

        brandMatch && typeMatch && queryMatch
    }

    val selectedIssuesList = if (isInspectionOnly) emptyList() else issues.filter { selectedIssueIds.contains(it.id) }
    val totalCost = if (isInspectionOnly) 149 else selectedIssuesList.sumOf { getCalibratedIssueCost(it, selectedModel, deviceServices) }
    val discountAmount = remember(appliedCoupon, totalCost) {
        val coupon = appliedCoupon
        if (coupon != null && totalCost >= coupon.minOrderValue) {
            coupon.discountAmount
        } else {
            0
        }
    }
    val finalPayableAmount = (totalCost - discountAmount).coerceAtLeast(0)

    val stepTitles = listOf("Select Brand", "Choose Model", "Select Issues", "Doorstep Details", "Order Summary")

    ModalBottomSheet(
        onDismissRequest = {
            onStepChange(currentStep)
            onBrandChange(selectedBrandId)
            onModelChange(selectedModel)
            onDeviceTypeChange(selectedDeviceType)
            onIssueIdsChange(selectedIssueIds)
            onInspectionChange(isInspectionOnly)
            onCustomerNoteChange(customerNote)
            onAlternatePhoneChange(alternatePhone)
            onLandmarkChange(landmark)
            onIssueDescriptionsChange(issueDescriptions)
            onDateChange(selectedDate)
            onSlotChange(selectedSlot)
            onMinimize()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            // Header with Minimize and Close Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Repair Booking Wizard",
                        color = BrandDarkNavy,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Step $currentStep of 5: ${stepTitles[currentStep - 1]}",
                        color = RepairDekhoOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Minimize button (Scroll down / dock to bottom bar)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFF2EB),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFCCB3)),
                        modifier = Modifier
                            .clickable {
                                onStepChange(currentStep)
                                onBrandChange(selectedBrandId)
                                onModelChange(selectedModel)
                                onDeviceTypeChange(selectedDeviceType)
                                onIssueIdsChange(selectedIssueIds)
                                onInspectionChange(isInspectionOnly)
                                onCustomerNoteChange(customerNote)
                                onAlternatePhoneChange(alternatePhone)
                                onLandmarkChange(landmark)
                                onIssueDescriptionsChange(issueDescriptions)
                                onDateChange(selectedDate)
                                onSlotChange(selectedSlot)
                                onMinimize()
                            }
                            .testTag("wizard_minimize_btn")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Minimize to bottom",
                                tint = RepairDekhoOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Minimize",
                                color = RepairDekhoOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Close ('X') button - ONLY way to dismiss & cancel booking completely
                    IconButton(
                        onClick = onCloseCompletely,
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFFF1F5F9), CircleShape)
                            .testTag("wizard_close_completely_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel & Close Booking",
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5-Step Visual Stepper Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (step in 1..5) {
                    val isDone = step < currentStep
                    val isCurrent = step == currentStep

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCurrent -> RepairDekhoOrange
                                        isDone -> BrandGreen
                                        else -> Color(0xFFE2E8F0)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Text(
                                    text = "$step",
                                    color = if (isCurrent) Color.White else Color(0xFF64748B),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = when (step) {
                                1 -> "Brand"
                                2 -> "Model"
                                3 -> "Issues"
                                4 -> "Details"
                                else -> "Summary"
                            },
                            color = if (isCurrent) BrandDarkNavy else Color(0xFF94A3B8),
                            fontSize = 8.5.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        )
                    }

                    if (step < 5) {
                        Box(
                            modifier = Modifier
                                .height(2.dp)
                                .weight(0.4f)
                                .background(if (step < currentStep) BrandGreen else Color(0xFFE2E8F0))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Step Content Scroll Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                when (currentStep) {
                    // STEP 1: SELECT BRAND & DEVICE
                    1 -> {
                        Text(
                            text = "Select Device Type",
                            color = BrandDarkNavy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DeviceType.entries.forEach { type ->
                                val isSelected = type == selectedDeviceType
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedDeviceType = type },
                                    color = if (isSelected) Color(0xFFFFF2EB) else Color(0xFFFAFAFA)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = when (type) {
                                                DeviceType.PHONE -> Icons.Default.PhoneIphone
                                                DeviceType.TABLET -> Icons.Default.Tablet
                                                DeviceType.IPAD -> Icons.Default.TabletMac
                                                DeviceType.APPLE_WATCH -> Icons.Default.Watch
                                            },
                                            contentDescription = null,
                                            tint = if (isSelected) RepairDekhoOrange else Color(0xFF64748B),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = type.label,
                                            fontSize = 10.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) RepairDekhoOrange else BrandDarkNavy
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Tap Brand to Select",
                            color = BrandDarkNavy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val chunkedBrands = brands.chunked(4)
                        chunkedBrands.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { brand ->
                                    val isSelected = brand.id == selectedBrandId
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                selectedBrandId = brand.id
                                                val newAvailable = allModels.filter { it.brandId == brand.id }
                                                if (newAvailable.isNotEmpty()) {
                                                    selectedModel = newAvailable.first()
                                                }
                                            },
                                        color = if (isSelected) Color(0xFFFFF7F2) else Color(0xFFFAFAFA)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            BrandLogoView(
                                                brand = brand,
                                                size = 30.dp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = brand.name,
                                                color = if (isSelected) RepairDekhoOrange else BrandDarkNavy,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // STEP 2: SELECT MODEL
                    2 -> {
                        OutlinedTextField(
                            value = modelSearchQuery,
                            onValueChange = { modelSearchQuery = it },
                            textStyle = TextStyle(
                                color = Color(0xFF0F172A),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            placeholder = { Text("Search model or S/N (e.g. A3106)", color = Color(0xFF94A3B8), fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, null, tint = RepairDekhoOrange) },
                            trailingIcon = {
                                if (modelSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { modelSearchQuery = "" }) {
                                        Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = repairDekhoTextFieldColors()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (filteredModels.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No models found for $modelSearchQuery", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            }
                        } else {
                            val chunkedModels = filteredModels.chunked(2)
                            chunkedModels.forEach { pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { model ->
                                        val isSelected = model.id == selectedModel.id
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .clickable { selectedModel = model },
                                            color = if (isSelected) Color(0xFFFFF2EB) else Color.White
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                DeviceModelVisual(
                                                    model = model,
                                                    width = 28.dp,
                                                    height = 38.dp
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = model.name,
                                                        color = if (isSelected) RepairDekhoOrange else BrandDarkNavy,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = model.modelNumber,
                                                        color = Color(0xFF94A3B8),
                                                        fontSize = 9.sp
                                                    )
                                                }
                                                if (isSelected) {
                                                    Icon(Icons.Default.Check, null, tint = RepairDekhoOrange, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // STEP 3: SELECT ISSUES
                    3 -> {
                        // Diagnostic Option Pill
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (isInspectionOnly) 1.5.dp else 1.dp,
                                    color = if (isInspectionOnly) RepairDekhoOrange else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { isInspectionOnly = !isInspectionOnly },
                            color = if (isInspectionOnly) Color(0xFFFFF7F2) else Color(0xFFFAFAFA)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Need Doorstep Diagnosis Only? (₹149)",
                                        color = BrandDarkNavy,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Technician will diagnose issue & share exact quote before repair",
                                        color = Color(0xFF64748B),
                                        fontSize = 10.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .border(1.5.dp, if (isInspectionOnly) RepairDekhoOrange else Color(0xFFCBD5E1), CircleShape)
                                        .background(if (isInspectionOnly) RepairDekhoOrange else Color.Transparent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isInspectionOnly) {
                                        Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (!isInspectionOnly) {
                            Text(
                                text = "Or Choose Specific Issues:",
                                color = BrandDarkNavy,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            issues.forEach { issue ->
                                val isSelected = selectedIssueIds.contains(issue.id)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0),
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    color = if (isSelected) Color(0xFFFFF9F5) else Color.White
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedIssueIds = if (isSelected) {
                                                        selectedIssueIds - issue.id
                                                    } else {
                                                        selectedIssueIds + issue.id
                                                    }
                                                }
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .background(Color(0xFFFFF2EB), RoundedCornerShape(6.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = when (issue.iconKey) {
                                                            "broken_screen" -> Icons.Default.PhoneIphone
                                                            "battery" -> Icons.Default.BatteryChargingFull
                                                            "charging" -> Icons.Default.ElectricalServices
                                                            "water_damage" -> Icons.Default.Build
                                                            "speaker" -> Icons.Default.VolumeUp
                                                            else -> Icons.Default.CameraAlt
                                                        },
                                                        contentDescription = null,
                                                        tint = RepairDekhoOrange,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column {
                                                    Text(issue.title, color = BrandDarkNavy, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    Text(issue.warrantyText, color = BrandGreen, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }

                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("₹${getCalibratedIssueCost(issue, selectedModel, deviceServices)}", color = RepairDekhoOrange, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                                Text("${issue.turnaroundMinutes}m fix", color = Color(0xFF94A3B8), fontSize = 9.sp)
                                            }
                                        }

                                        // Customer description for this specific service
                                        if (isSelected) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                HorizontalDivider(color = Color(0xFFFFD8BF))
                                                Spacer(modifier = Modifier.height(4.dp))
                                                OutlinedTextField(
                                                    value = issueDescriptions[issue.id] ?: "",
                                                    onValueChange = { desc ->
                                                         issueDescriptions = issueDescriptions + (issue.id to desc)
                                                    },
                                                    placeholder = {
                                                        Text(
                                                            text = "Problem details: (e.g. green line / touch lag / fast battery drain)",
                                                            fontSize = 10.sp,
                                                            color = Color(0xFF94A3B8)
                                                        )
                                                    },
                                                    textStyle = TextStyle(
                                                        color = BrandDarkNavy,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    colors = repairDekhoTextFieldColors(),
                                                    modifier = Modifier.fillMaxWidth(),
                                                    maxLines = 2,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // STEP 4: DOORSTEP DETAILS
                    4 -> {
                        Text(
                            text = "Customer & Location Information",
                            color = BrandDarkNavy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = customerName,
                            onValueChange = {
                                customerName = it
                                addressServiceabilityError = null
                            },
                            label = { Text("Full Name", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.Person, null, tint = RepairDekhoOrange, modifier = Modifier.size(18.dp)) },
                            textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("booking_name_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '+' || it == ' ' }
                                if (filtered.length <= 15) {
                                    customerPhone = filtered
                                    addressServiceabilityError = null
                                }
                            },
                            label = { Text("Phone Number (10-digit mobile)", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.Phone, null, tint = RepairDekhoOrange, modifier = Modifier.size(18.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("booking_phone_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = customerAddress,
                            onValueChange = {
                                customerAddress = it
                                addressServiceabilityError = null
                            },
                            label = { Text("Complete Doorstep Address", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.Home, null, tint = RepairDekhoOrange, modifier = Modifier.size(18.dp)) },
                            textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("booking_address_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = customerPincode,
                            onValueChange = { input ->
                                if (input.length <= 6 && input.all { it.isDigit() }) {
                                    customerPincode = input
                                    addressServiceabilityError = null
                                }
                            },
                            label = { Text("Pincode (6 digits)", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.LocationOn, null, tint = RepairDekhoOrange, modifier = Modifier.size(18.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("booking_pincode_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )

                        if (customerPincode.length == 6) {
                            val matchedArea = serviceableAreas.firstOrNull { it.pincode == customerPincode && it.isActive }
                            Spacer(modifier = Modifier.height(4.dp))
                            if (matchedArea != null) {
                                Surface(
                                    color = Color(0xFFEDFDF5),
                                    shape = RoundedCornerShape(6.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBBF7D0))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "Serviceable Area: ${matchedArea.areaName}, ${matchedArea.city} ($customerPincode) • Express Doorstep Available",
                                            color = Color(0xFF166534),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    color = Color(0xFFFEF2F2),
                                    shape = RoundedCornerShape(6.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFECACA))
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Close, null, tint = Color(0xFFDC2626), modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                "Area Unserviceable ($customerPincode)",
                                                color = Color(0xFF991B1B),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            "Doorstep repair is only provided in limited areas allowed by the Admin Panel. Booking cannot proceed for this pincode.",
                                            color = Color(0xFFB91C1C),
                                            fontSize = 9.sp
                                        )
                                        val activeHubs = serviceableAreas.filter { it.isActive }.take(3).joinToString { "${it.areaName} (${it.pincode})" }
                                        if (activeHubs.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                "Allowed Serviceable Hubs: $activeHubs",
                                                color = Color(0xFF7F1D1D),
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (addressServiceabilityError != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                color = Color(0xFFFEF2F2),
                                shape = RoundedCornerShape(6.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFECACA))
                            ) {
                                Text(
                                    text = addressServiceabilityError!!,
                                    color = Color(0xFFDC2626),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = landmark,
                            onValueChange = { landmark = it },
                            label = { Text("Nearby Landmark / Tower / Gate (Optional)", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.LocationOn, null, tint = RepairDekhoOrange, modifier = Modifier.size(18.dp)) },
                            textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = alternatePhone,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '+' || it == ' ' }
                                if (filtered.length <= 15) {
                                    alternatePhone = filtered
                                    addressServiceabilityError = null
                                }
                            },
                            label = { Text("Alternate Phone / WhatsApp (Optional)", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.PhoneAndroid, null, tint = RepairDekhoOrange, modifier = Modifier.size(18.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("booking_alt_phone_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = customerNote,
                            onValueChange = { customerNote = it },
                            label = { Text("Special Instructions for Technician (Optional)", fontSize = 11.sp) },
                            placeholder = { Text("e.g. Call before arrival, doorbell not working", fontSize = 10.sp) },
                            textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            colors = repairDekhoTextFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2,
                            shape = RoundedCornerShape(8.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Select Preferred Appointment Slot", color = BrandDarkNavy, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            availableDates.forEach { d ->
                                val isSelected = selectedDate == d
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(1.dp, if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                                        .clickable {
                                            selectedDate = d
                                            onDateChange(d)
                                        },
                                    color = if (isSelected) Color(0xFFFFF2EB) else Color(0xFFFAFAFA)
                                ) {
                                    Text(
                                        text = d,
                                        fontSize = 10.sp,
                                        color = if (isSelected) RepairDekhoOrange else BrandDarkNavy,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            com.example.util.BookingScheduleHelper.slotOptions.forEach { slot ->
                                val isSelected = selectedSlot == slot
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(1.dp, if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                                        .clickable {
                                            selectedSlot = slot
                                            onSlotChange(slot)
                                        },
                                    color = if (isSelected) Color(0xFFFFF2EB) else Color(0xFFFAFAFA)
                                ) {
                                    Text(
                                        text = slot,
                                        fontSize = 9.sp,
                                        color = if (isSelected) RepairDekhoOrange else BrandDarkNavy,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // STEP 5: FINAL ORDER & DEVICE DETAILS SUMMARY SCREEN
                    5 -> {
                        Text(
                            text = "Booking Review & Final Summary",
                            color = BrandDarkNavy,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Please verify your device details, selected issues, and estimated cost before confirming.",
                            color = Color(0xFF64748B),
                            fontSize = 10.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 1. Device Details Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(Color(0xFFFFF2EB), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneAndroid,
                                        contentDescription = null,
                                        tint = RepairDekhoOrange,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "DEVICE FOR REPAIR",
                                            color = RepairDekhoOrange,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Default.VerifiedUser, null, tint = BrandGreen, modifier = Modifier.size(12.dp))
                                    }
                                    Text(
                                        text = "${activeBrand.name} ${selectedModel.name}",
                                        color = BrandDarkNavy,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${selectedModel.modelNumber} • ${selectedDeviceType.label}",
                                        color = Color(0xFF64748B),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 2. Selected Issues & Warranty Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SELECTED SERVICES",
                                        color = BrandDarkNavy,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isInspectionOnly) "1 Service" else "${selectedIssuesList.size} Services",
                                        color = Color(0xFF64748B),
                                        fontSize = 10.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (isInspectionOnly) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Doorstep Diagnostic Inspection", color = BrandDarkNavy, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            Text("Technician visits & diagnoses hardware", color = Color(0xFF64748B), fontSize = 9.sp)
                                        }
                                        Text("₹149", color = RepairDekhoOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    selectedIssuesList.forEach { issue ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val calibratedCost = getCalibratedIssueCost(issue, selectedModel, deviceServices)
                                            Column {
                                                Text(issue.title, color = BrandDarkNavy, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                Text("${issue.warrantyText} • ${issue.turnaroundMinutes} Mins", color = BrandGreen, fontSize = 9.sp, fontWeight = FontWeight.Medium)
                                            }
                                            Text("₹$calibratedCost", color = BrandDarkNavy, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 3. Appointment Slot & Address Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "DOORSTEP APPOINTMENT",
                                    color = BrandDarkNavy,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CalendarMonth, null, tint = RepairDekhoOrange, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$selectedDate ($selectedSlot)",
                                        color = BrandDarkNavy,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Home, null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$customerAddress ($customerName, $customerPhone)",
                                        color = Color(0xFF475569),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 4. Promo Coupon Section Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.ReceiptLong, null, tint = RepairDekhoOrange, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "APPLY PROMO / COUPON CODE",
                                            color = BrandDarkNavy,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (appliedCoupon != null) {
                                        Text(
                                            text = "Applied!",
                                            color = BrandGreen,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (appliedCoupon != null) {
                                    Surface(
                                        color = Color(0xFFF0FDF4),
                                        shape = RoundedCornerShape(8.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF86EFAC)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Column {
                                                    Text(
                                                        "${appliedCoupon!!.couponCode} Applied",
                                                        color = Color(0xFF15803D),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        "You saved ₹${appliedCoupon!!.discountAmount} on this repair!",
                                                        color = Color(0xFF166534),
                                                        fontSize = 9.sp
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    appliedCoupon = null
                                                    enteredCouponCode = ""
                                                    couponErrorMessage = null
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Default.Close, "Remove Coupon", tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = enteredCouponCode,
                                            onValueChange = {
                                                enteredCouponCode = it.uppercase()
                                                couponErrorMessage = null
                                            },
                                            placeholder = { Text("Enter coupon (e.g. SAVE100)", fontSize = 11.sp, color = Color(0xFF94A3B8)) },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            textStyle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandDarkNavy),
                                            colors = repairDekhoTextFieldColors()
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                val cleanCode = enteredCouponCode.trim()
                                                val found = activeDiscountCodes.firstOrNull { it.couponCode.equals(cleanCode, ignoreCase = true) }
                                                if (found != null) {
                                                    if (totalCost >= found.minOrderValue) {
                                                        appliedCoupon = found
                                                        couponErrorMessage = null
                                                    } else {
                                                        couponErrorMessage = "Order must be at least ₹${found.minOrderValue} to use this coupon"
                                                    }
                                                } else {
                                                    couponErrorMessage = "Invalid or inactive coupon code"
                                                }
                                            },
                                            enabled = enteredCouponCode.isNotBlank(),
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandDarkNavy),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Apply", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    if (couponErrorMessage != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(couponErrorMessage!!, color = Color(0xFFDC2626), fontSize = 10.sp)
                                    }

                                    if (activeDiscountCodes.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Available Coupons:", color = Color(0xFF64748B), fontSize = 9.sp, fontWeight = FontWeight.Medium)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            activeDiscountCodes.take(3).forEach { offer ->
                                                Surface(
                                                    color = Color(0xFFFFF2EB),
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFDBCF)),
                                                    modifier = Modifier.clickable {
                                                        enteredCouponCode = offer.couponCode
                                                        if (totalCost >= offer.minOrderValue) {
                                                            appliedCoupon = offer
                                                            couponErrorMessage = null
                                                        } else {
                                                            couponErrorMessage = "Min order value ₹${offer.minOrderValue} required"
                                                        }
                                                    }
                                                ) {
                                                    Text(
                                                        text = "${offer.couponCode} (₹${offer.discountAmount} off)",
                                                        color = RepairDekhoOrange,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 5. Payment Method Selection Card (Pay After Service vs UPI Prepay)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AccountBalanceWallet, null, tint = RepairDekhoOrange, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "SELECT PAYMENT METHOD",
                                        color = BrandDarkNavy,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                PaymentMethodOption.entries.forEach { option ->
                                    val isSelected = selectedPaymentMethod == option
                                    val optionTag = if (option == PaymentMethodOption.PAY_AFTER_SERVICE) {
                                        "payment_option_cod"
                                    } else {
                                        "payment_option_upi"
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                selectedPaymentMethod = option
                                                paymentValidationError = null
                                            }
                                            .minimumInteractiveComponentSize()
                                            .testTag(optionTag),
                                        color = if (isSelected) Color(0xFFFFF7F2) else Color(0xFFF8FAFC)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = option.displayName,
                                                    color = BrandDarkNavy,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = option.subtitle,
                                                    color = Color(0xFF64748B),
                                                    fontSize = 9.5.sp
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .border(
                                                        width = 1.5.dp,
                                                        color = if (isSelected) RepairDekhoOrange else Color(0xFFCBD5E1),
                                                        shape = CircleShape
                                                    )
                                                    .background(
                                                        if (isSelected) RepairDekhoOrange else Color.Transparent,
                                                        CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(11.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                if (selectedPaymentMethod == PaymentMethodOption.UPI_PREPAY) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFF0F9FF),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBAE6FD)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "Merchant VPA: ${RepairPaymentHelper.MERCHANT_VPA}",
                                                color = BrandDarkNavy,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Button(
                                                onClick = {
                                                    val intent = RepairPaymentHelper.createUpiPaymentIntent(
                                                        amountInr = finalPayableAmount.coerceAtLeast(1),
                                                        bookingRef = pendingOrderRef,
                                                        note = "RepairDekho ${selectedModel.name}"
                                                    )
                                                    try {
                                                        upiLauncher.launch(intent)
                                                    } catch (_: ActivityNotFoundException) {
                                                        paymentStatusMessage = "No UPI app installed on this device. Pay ${RepairPaymentHelper.MERCHANT_VPA} and enter your 12-digit UPI UTR below, or switch to Pay After Service."
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(42.dp)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("launch_upi_app_button")
                                            ) {
                                                Icon(Icons.Default.CreditCard, null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Pay ₹$finalPayableAmount via UPI App", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))
                                            OutlinedTextField(
                                                value = upiTxnRef,
                                                onValueChange = {
                                                    upiTxnRef = it
                                                    paymentValidationError = null
                                                },
                                                label = { Text("UPI Transaction / UTR Reference", fontSize = 10.sp) },
                                                placeholder = { Text("e.g. UTR418293019284", fontSize = 10.sp, color = Color(0xFF94A3B8)) },
                                                singleLine = true,
                                                textStyle = TextStyle(color = BrandDarkNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                                colors = repairDekhoTextFieldColors(),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("upi_reference_input")
                                            )

                                            if (paymentStatusMessage != null) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = paymentStatusMessage!!,
                                                    color = if (upiTxnRef.isNotBlank()) BrandGreen else BrandBlue,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            if (paymentValidationError != null) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = paymentValidationError!!,
                                                    color = BrandRed,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 6. Cost Breakdown & Payment Guarantee Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFF7F2),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFDBCF))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Estimated Repair Cost", color = Color(0xFF475569), fontSize = 11.sp)
                                    Text("₹$totalCost", color = BrandDarkNavy, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                if (discountAmount > 0 && appliedCoupon != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Coupon Discount (${appliedCoupon!!.couponCode})", color = BrandGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        Text("-₹$discountAmount", color = BrandGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Doorstep Visiting Fee", color = Color(0xFF475569), fontSize = 11.sp)
                                    Row {
                                        Text("₹99", color = Color(0xFF94A3B8), fontSize = 10.sp, textDecoration = TextDecoration.LineThrough)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("FREE", color = BrandGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = Color(0xFFFFE2D4))
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Total Amount Payable", color = BrandDarkNavy, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("₹$finalPayableAmount", color = RepairDekhoOrange, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, null, tint = BrandGreen, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (selectedPaymentMethod == PaymentMethodOption.UPI_PREPAY) {
                                            "UPI Prepay selected • Instant receipt & GST invoice upon booking"
                                        } else {
                                            "Zero advance pay • Pay after complete satisfaction & testing"
                                        },
                                        color = BrandGreen,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Footer Control Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFFAFAFA),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Back Button
                    if (currentStep > 1) {
                        OutlinedButton(
                            onClick = { currentStep -= 1 },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Back", fontSize = 11.sp)
                        }
                    } else {
                        Column {
                            Text("Estimated Total", color = Color(0xFF64748B), fontSize = 9.sp)
                            Text("₹$finalPayableAmount", color = RepairDekhoOrange, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    if (currentStep > 1) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Total", color = Color(0xFF64748B), fontSize = 9.sp)
                            Text("₹$finalPayableAmount", color = RepairDekhoOrange, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    // Next / Confirm Button
                    Button(
                        onClick = {
                            if (currentStep == 4) {
                                if (!com.example.util.InputValidator.isValidCustomerName(customerName)) {
                                    addressServiceabilityError = "Please enter your full name (at least 2 letters)"
                                    return@Button
                                }
                                if (!com.example.util.InputValidator.isValidIndianMobile(customerPhone)) {
                                    addressServiceabilityError = "Please enter a valid 10-digit Indian mobile number"
                                    return@Button
                                }
                                if (!com.example.util.InputValidator.isValidAddress(customerAddress)) {
                                    addressServiceabilityError = "Please enter complete doorstep address (at least 6 characters)"
                                    return@Button
                                }
                                if (!com.example.util.InputValidator.isValidPincode(customerPincode)) {
                                    addressServiceabilityError = "Please enter a valid 6-digit pincode"
                                    return@Button
                                }
                                if (alternatePhone.isNotBlank() && !com.example.util.InputValidator.isValidIndianMobile(alternatePhone)) {
                                    addressServiceabilityError = "Alternate phone must be a valid 10-digit mobile number (or leave blank)"
                                    return@Button
                                }
                                val isServiceable = serviceableAreas.any { it.pincode == customerPincode && it.isActive }
                                if (!isServiceable) {
                                    val activeHubs = serviceableAreas.filter { it.isActive }.take(3).joinToString { "${it.areaName} (${it.pincode})" }
                                    addressServiceabilityError = "Doorstep repair is not available in pincode $customerPincode. Only admin-approved zones are serviceable ($activeHubs)."
                                    return@Button
                                }
                                addressServiceabilityError = null
                                onDateChange(selectedDate)
                                onSlotChange(selectedSlot)
                                currentStep += 1
                            } else if (currentStep < 5) {
                                currentStep += 1
                            } else {
                                if (selectedPaymentMethod == PaymentMethodOption.UPI_PREPAY &&
                                    !RepairPaymentHelper.isValidTransactionReference(upiTxnRef)
                                ) {
                                    paymentValidationError = "Complete UPI payment or enter your valid 6+ character alphanumeric UTR reference (or switch to Pay After Service)."
                                    return@Button
                                }
                                val issuesDetailsFormatted = selectedIssuesList.mapNotNull { issue ->
                                    issueDescriptions[issue.id]?.takeIf { it.isNotBlank() }?.let { desc ->
                                        "${issue.title}: $desc"
                                    }
                                }.joinToString(" | ")

                                val cleanAddress = customerAddress.trim()
                                val finalAddressWithPincode = if (customerPincode.isNotBlank() && !cleanAddress.contains(customerPincode)) {
                                    "$cleanAddress, Pincode: $customerPincode"
                                } else cleanAddress

                                val calibratedIssues = selectedIssuesList.map { issue ->
                                    issue.copy(estimatedCost = getCalibratedIssueCost(issue, selectedModel, deviceServices))
                                }

                                onConfirmBooking(
                                    activeBrand.name,
                                    selectedModel.name,
                                    calibratedIssues,
                                    isInspectionOnly,
                                    customerName.trim(),
                                    com.example.util.InputValidator.formatIndianMobile(customerPhone),
                                    finalAddressWithPincode,
                                    selectedDate,
                                    selectedSlot,
                                    customerNote.trim(),
                                    if (alternatePhone.isNotBlank()) com.example.util.InputValidator.formatIndianMobile(alternatePhone) else "",
                                    landmark.trim(),
                                    issuesDetailsFormatted,
                                    totalCost,
                                    appliedCoupon?.couponCode,
                                    discountAmount,
                                    selectedPaymentMethod.displayName,
                                    if (selectedPaymentMethod == PaymentMethodOption.UPI_PREPAY) upiTxnRef.trim() else ""
                                )
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("wizard_action_button")
                    ) {
                        Text(
                            text = if (currentStep == 5) "Confirm & Book" else if (currentStep == 4) "Review Summary" else "Next Step",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (currentStep == 5) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
