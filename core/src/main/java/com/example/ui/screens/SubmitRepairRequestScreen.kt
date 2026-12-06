package com.example.ui.screens

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.R
import com.example.data.local.entity.RepairService
import com.example.data.local.entity.ServiceableAreaEntity
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.BrandItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceType
import com.example.data.model.OfferItem
import com.example.data.model.PaymentMethodOption
import com.example.data.model.RepairIssueItem
import com.example.ui.components.CustomServiceSpecificationCard
import com.example.ui.components.DeviceModelCardItem
import com.example.ui.components.RepairServiceCardItem
import com.example.ui.components.SubmitRequestDeviceModelHeader
import com.example.ui.components.SubmitRequestScheduleAndPaymentSection
import com.example.ui.components.SubmitRequestSectionCard
import com.example.ui.components.SubmitRequestServiceHeaderCard
import com.example.ui.components.resolveRepairServiceCost
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandLightRed
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.RepairDekhoOrangeBorder
import com.example.ui.theme.RepairDekhoOrangeLight
import com.example.ui.theme.ScreenBackground
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.util.BookingScheduleHelper
import com.example.util.InputValidator
import com.example.util.RepairPaymentHelper

@Composable
fun SubmitRepairRequestScreen(
    brands: List<BrandItem>,
    allModels: List<DeviceModelItem>,
    roomServices: List<RepairService>,
    fallbackIssues: List<RepairIssueItem> = emptyList(),
    deviceServices: List<AssociatedServiceItem> = emptyList(),
    discountCodes: List<OfferItem> = emptyList(),
    serviceableAreas: List<ServiceableAreaEntity> = emptyList(),
    initialSelectedModel: DeviceModelItem? = null,
    initialSelectedServiceIds: Set<String> = emptySet(),
    initialIsInspection: Boolean = false,
    initialCouponCode: String? = null,
    savedCustomerName: String = "",
    savedCustomerPhone: String = "",
    savedAddress: String = "",
    savedPincode: String = "",
    onBackClick: () -> Unit,
    onSubmitRequest: (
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
        landmark: String,
        issuesDetails: String,
        customPrice: Int?,
        appliedCouponCode: String?,
        discountAmount: Int,
        paymentMethod: String,
        paymentReference: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeModels = remember(allModels) { allModels.filter { it.isActive } }
    val activeRoomServices = remember(roomServices, fallbackIssues) {
        val fromRoom = roomServices.filter { it.isActive }
        if (fromRoom.isNotEmpty()) {
            fromRoom
        } else {
            fallbackIssues.filter { it.isActive }.map { issue ->
                RepairService(
                    id = issue.id,
                    title = issue.title,
                    description = issue.subtitle,
                    cost = issue.estimatedCost,
                    turnaroundMinutes = issue.turnaroundMinutes,
                    warrantyMonths = 6,
                    category = issue.iconKey,
                    tagText = issue.tagText,
                    iconKey = issue.iconKey,
                    isActive = issue.isActive
                )
            }
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedBrandFilter by remember { mutableStateOf("all") }
    var selectedTypeFilter by remember { mutableStateOf<DeviceType?>(null) }
    var selectedModel by remember(initialSelectedModel) {
        mutableStateOf(
            initialSelectedModel?.takeIf { m -> activeModels.any { it.id == m.id } }
                ?: activeModels.firstOrNull()
        )
    }
    LaunchedEffect(activeModels, initialSelectedModel) {
        val current = selectedModel
        if (current == null) {
            selectedModel = initialSelectedModel?.takeIf { m -> activeModels.any { it.id == m.id } }
                ?: activeModels.firstOrNull()
        } else {
            activeModels.firstOrNull { it.id == current.id }?.let { refreshed ->
                if (refreshed != current) selectedModel = refreshed
            }
        }
    }

    var isInspectionOnly by remember(initialIsInspection) { mutableStateOf(initialIsInspection) }
    var selectedServiceIds by remember(initialSelectedServiceIds) {
        val validInitial = initialSelectedServiceIds.filter { id ->
            activeRoomServices.any { it.id == id }
        }.toSet()
        mutableStateOf(validInitial)
    }
    var customServiceSpecification by remember { mutableStateOf("") }

    var customerName by remember { mutableStateOf(savedCustomerName) }
    var customerPhone by remember { mutableStateOf(savedCustomerPhone) }
    var customerAddress by remember { mutableStateOf(savedAddress) }
    var customerPincode by remember {
        mutableStateOf(
            savedPincode.ifBlank { Regex("\\b\\d{6}\\b").find(savedAddress)?.value ?: "" }
        )
    }
    var landmark by remember { mutableStateOf("") }

    val availableDates = remember { BookingScheduleHelper.generateBookingDates() }
    var selectedDate by remember(availableDates) {
        mutableStateOf(BookingScheduleHelper.defaultTomorrowDate())
    }
    var selectedSlot by remember { mutableStateOf(BookingScheduleHelper.DEFAULT_BOOKING_SLOT) }

    val activeCoupons = remember(discountCodes) { discountCodes.filter { it.isActive } }
    var enteredCouponCode by remember(initialCouponCode) { mutableStateOf(initialCouponCode.orEmpty()) }
    var appliedCoupon by remember(initialCouponCode, activeCoupons) {
        val prefilled = initialCouponCode?.trim()?.takeIf { it.isNotBlank() }?.let { code ->
            activeCoupons.firstOrNull { it.couponCode.equals(code, ignoreCase = true) }
        }
        mutableStateOf(prefilled)
    }
    var couponErrorMessage by remember { mutableStateOf<String?>(null) }

    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethodOption.PAY_AFTER_SERVICE) }
    var upiTxnRef by remember { mutableStateOf("") }
    var paymentStatusMessage by remember { mutableStateOf<String?>(null) }
    val pendingOrderRef = remember { "RD${System.currentTimeMillis() % 1000000}" }
    val upiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val parsed = RepairPaymentHelper.parseUpiResponse(result.data)
        if (parsed.isSuccess) {
            upiTxnRef = parsed.transactionRef
            paymentStatusMessage = "UPI payment confirmed (${parsed.transactionRef})"
        } else {
            paymentStatusMessage = "UPI status: ${parsed.statusLabel}. Enter a valid 6+ char UTR below or switch to Pay After Service."
        }
    }

    var validationError by remember { mutableStateOf<String?>(null) }

    val filteredModels = remember(activeModels, searchQuery, selectedBrandFilter, selectedTypeFilter) {
        activeModels.filter { model ->
            val brandMatch = selectedBrandFilter == "all" ||
                model.brandId.equals(selectedBrandFilter, ignoreCase = true)
            val typeMatch = selectedTypeFilter == null || model.deviceType == selectedTypeFilter
            val queryMatch = searchQuery.isBlank() ||
                model.name.contains(searchQuery, ignoreCase = true) ||
                model.modelNumber.contains(searchQuery, ignoreCase = true) ||
                model.brandId.contains(searchQuery, ignoreCase = true)
            brandMatch && typeMatch && queryMatch
        }
    }
    val modelsToShow = remember(filteredModels, searchQuery, selectedBrandFilter, selectedTypeFilter) {
        val displayLimit = if (searchQuery.isNotBlank() || selectedBrandFilter != "all" || selectedTypeFilter != null) {
            filteredModels.size
        } else {
            filteredModels.size.coerceAtMost(8)
        }
        filteredModels.take(displayLimit)
    }

    val selectedServices = remember(activeRoomServices, selectedServiceIds, isInspectionOnly) {
        if (isInspectionOnly) emptyList()
        else activeRoomServices.filter { selectedServiceIds.contains(it.id) }
    }

    val baseRepairCost = remember(selectedServices, selectedModel, deviceServices, isInspectionOnly, customServiceSpecification) {
        when {
            isInspectionOnly -> 149
            selectedServices.isNotEmpty() -> selectedServices.sumOf {
                resolveRepairServiceCost(it, selectedModel, deviceServices)
            }
            customServiceSpecification.isNotBlank() -> (selectedModel?.startingPrice ?: 499).coerceAtLeast(499)
            else -> 0
        }
    }

    val discountAmount = remember(appliedCoupon, baseRepairCost) {
        val coupon = appliedCoupon
        if (coupon != null && baseRepairCost >= coupon.minOrderValue) coupon.discountAmount else 0
    }
    val finalPayableAmount = (baseRepairCost - discountAmount).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBackground)
    ) {
        // Sticky Header Bar
        Surface(
            color = SurfaceCard,
            shadowElevation = 2.dp,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("submit_request_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = BrandDarkNavy
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.submit_repair_request_title),
                            color = BrandDarkNavy,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = stringResource(R.string.submit_repair_request_subtitle),
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    color = RepairDekhoOrangeLight,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RepairDekhoOrangeBorder)
                ) {
                    Text(
                        text = "Est. ₹$finalPayableAmount",
                        color = RepairDekhoOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Scrollable Request Form Content (Adaptive max width for tablets/foldables)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .testTag("submit_repair_request_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    SubmitRequestDeviceModelHeader(
                        brands = brands,
                        allActiveModelsCount = activeModels.size,
                        selectedBrandFilter = selectedBrandFilter,
                        onBrandFilterChange = { selectedBrandFilter = it },
                        selectedTypeFilter = selectedTypeFilter,
                        onTypeFilterChange = { selectedTypeFilter = it },
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        selectedModel = selectedModel,
                        hasMatchingModels = filteredModels.isNotEmpty()
                    )
                }

                items(modelsToShow, key = { "model_${it.id}" }) { model ->
                    val brandName = brands.firstOrNull { it.id == model.brandId }?.name
                        ?: model.brandId.replaceFirstChar { it.uppercase() }
                    DeviceModelCardItem(
                        model = model,
                        brandName = brandName,
                        isSelected = selectedModel?.id == model.id,
                        onClick = {
                            selectedModel = model
                            validationError = null
                        }
                    )
                }

                if (filteredModels.size > modelsToShow.size) {
                    item {
                        Text(
                            text = "Showing ${modelsToShow.size} of ${filteredModels.size} models — use Search or Brand filter to see all.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                item {
                    SubmitRequestServiceHeaderCard(
                        servicesCount = activeRoomServices.size,
                        isInspectionOnly = isInspectionOnly,
                        onToggleInspection = {
                            isInspectionOnly = !isInspectionOnly
                            validationError = null
                        }
                    )
                }

                if (!isInspectionOnly) {
                    items(activeRoomServices, key = { "service_${it.id}" }) { service ->
                        val resolvedCost = resolveRepairServiceCost(service, selectedModel, deviceServices)
                        RepairServiceCardItem(
                            service = service,
                            resolvedCost = resolvedCost,
                            isSelected = selectedServiceIds.contains(service.id),
                            onClick = {
                                selectedServiceIds = if (selectedServiceIds.contains(service.id)) {
                                    selectedServiceIds - service.id
                                } else {
                                    selectedServiceIds + service.id
                                }
                                validationError = null
                            }
                        )
                    }
                }

                item {
                    CustomServiceSpecificationCard(
                        customServiceSpecification = customServiceSpecification,
                        onCustomServiceSpecificationChange = {
                            customServiceSpecification = it
                            validationError = null
                        }
                    )
                }

                item {
                    SubmitRequestScheduleAndPaymentSection(
                        customerName = customerName,
                        onCustomerNameChange = {
                            customerName = it
                            validationError = null
                        },
                        customerPhone = customerPhone,
                        onCustomerPhoneChange = {
                            customerPhone = it
                            validationError = null
                        },
                        customerAddress = customerAddress,
                        onCustomerAddressChange = {
                            customerAddress = it
                            validationError = null
                        },
                        customerPincode = customerPincode,
                        onCustomerPincodeChange = {
                            customerPincode = it
                            validationError = null
                        },
                        landmark = landmark,
                        onLandmarkChange = { landmark = it },
                        serviceableAreas = serviceableAreas,
                        availableDates = availableDates,
                        selectedDate = selectedDate,
                        onSelectDate = { selectedDate = it },
                        selectedSlot = selectedSlot,
                        onSelectSlot = { selectedSlot = it },
                        activeCoupons = activeCoupons,
                        enteredCouponCode = enteredCouponCode,
                        onEnteredCouponCodeChange = {
                            enteredCouponCode = it
                            couponErrorMessage = null
                        },
                        appliedCoupon = appliedCoupon,
                        onApplyCoupon = {
                            val cleanCode = enteredCouponCode.trim()
                            val found = activeCoupons.firstOrNull {
                                it.couponCode.equals(cleanCode, ignoreCase = true)
                            }
                            if (found == null) {
                                couponErrorMessage = "Invalid or inactive coupon code"
                            } else if (baseRepairCost < found.minOrderValue) {
                                couponErrorMessage = "Minimum order ₹${found.minOrderValue} required"
                            } else {
                                appliedCoupon = found
                                couponErrorMessage = null
                            }
                        },
                        onRemoveCoupon = {
                            appliedCoupon = null
                            enteredCouponCode = ""
                            couponErrorMessage = null
                        },
                        couponErrorMessage = couponErrorMessage,
                        selectedPaymentMethod = selectedPaymentMethod,
                        onSelectPaymentMethod = {
                            selectedPaymentMethod = it
                            validationError = null
                        },
                        upiTxnRef = upiTxnRef,
                        onUpiTxnRefChange = {
                            upiTxnRef = it
                            validationError = null
                        },
                        paymentStatusMessage = paymentStatusMessage,
                        onLaunchUpiApp = {
                            val intent = RepairPaymentHelper.createUpiPaymentIntent(
                                amountInr = finalPayableAmount.coerceAtLeast(1),
                                bookingRef = pendingOrderRef,
                                note = "RepairDekho ${selectedModel?.name ?: "Repair"}"
                            )
                            try {
                                upiLauncher.launch(intent)
                            } catch (_: ActivityNotFoundException) {
                                paymentStatusMessage =
                                    "No UPI app installed. Pay ${RepairPaymentHelper.MERCHANT_VPA} and enter UTR ref below."
                            }
                        }
                    )
                }

                item {
                    SubmitRequestSectionCard(title = "4. Request Summary") {
                        val brandLabel = selectedModel?.let { m ->
                            brands.firstOrNull { it.id == m.brandId }?.name
                                ?: m.brandId.replaceFirstChar { it.uppercase() }
                        } ?: ""
                        SummaryRow(
                            label = "Device Model",
                            value = selectedModel?.let { "$brandLabel ${it.name}" } ?: "Not selected"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SummaryRow(
                            label = "Service Required",
                            value = when {
                                isInspectionOnly -> "Doorstep Diagnostic Inspection"
                                selectedServices.isNotEmpty() -> selectedServices.joinToString(", ") { it.title }
                                customServiceSpecification.isNotBlank() -> customServiceSpecification.trim()
                                else -> "Select service or specify issue"
                            }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Doorstep Visiting Fee", color = TextSecondary, fontSize = 12.sp)
                            Row {
                                Text("₹99", color = TextTertiary, fontSize = 11.sp, textDecoration = TextDecoration.LineThrough)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("FREE", color = BrandGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (discountAmount > 0 && appliedCoupon != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            SummaryRow(
                                label = "Coupon (${appliedCoupon!!.couponCode})",
                                value = "-₹$discountAmount",
                                valueColor = BrandGreen
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = BorderSubtle)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total Estimated Payable", color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Text("₹$finalPayableAmount", color = RepairDekhoOrange, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Original OEM-grade parts & up to 6M doorstep warranty included",
                                color = BrandGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (validationError != null) {
                    item {
                        Surface(
                            color = BrandLightRed,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFECACA)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("request_validation_error")
                        ) {
                            Text(
                                text = validationError!!,
                                color = BrandRed,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            val chosenModel = selectedModel
                            if (chosenModel == null) {
                                validationError = "Please select your device model from the catalog."
                                return@Button
                            }
                            if (!isInspectionOnly && selectedServices.isEmpty() && customServiceSpecification.isBlank()) {
                                validationError = "Please select at least one repair service or specify the required service."
                                return@Button
                            }
                            if (!InputValidator.isValidCustomerName(customerName)) {
                                validationError = "Please enter your full name (at least 2 letters)."
                                return@Button
                            }
                            if (!InputValidator.isValidIndianMobile(customerPhone)) {
                                validationError = "Please enter a valid 10-digit Indian mobile number."
                                return@Button
                            }
                            if (!InputValidator.isValidAddress(customerAddress)) {
                                validationError = "Please enter complete doorstep address (at least 6 characters)."
                                return@Button
                            }
                            if (!InputValidator.isValidPincode(customerPincode)) {
                                validationError = "Please enter a valid 6-digit pincode."
                                return@Button
                            }
                            if (serviceableAreas.isNotEmpty() && !serviceableAreas.any { it.pincode == customerPincode && it.isActive }) {
                                validationError = "Pincode $customerPincode is not currently serviceable."
                                return@Button
                            }
                            if (selectedPaymentMethod == PaymentMethodOption.UPI_PREPAY &&
                                !RepairPaymentHelper.isValidTransactionReference(upiTxnRef)
                            ) {
                                validationError = "Enter your valid 6+ character alphanumeric UPI UTR reference or choose Pay After Service."
                                return@Button
                            }

                            val brandName = brands.firstOrNull { it.id == chosenModel.brandId }?.name
                                ?: chosenModel.brandId.replaceFirstChar { it.uppercase() }
                            val mappedIssues = when {
                                isInspectionOnly -> emptyList()
                                selectedServices.isNotEmpty() -> selectedServices.map { service ->
                                    RepairIssueItem(
                                        id = service.id,
                                        title = service.title,
                                        subtitle = service.description,
                                        tagText = service.tagText,
                                        warrantyText = "${service.warrantyMonths} Months Warranty",
                                        estimatedCost = resolveRepairServiceCost(service, chosenModel, deviceServices),
                                        turnaroundMinutes = service.turnaroundMinutes,
                                        iconKey = service.iconKey,
                                        isActive = service.isActive
                                    )
                                }
                                else -> listOf(
                                    RepairIssueItem(
                                        id = "custom_service_${System.currentTimeMillis()}",
                                        title = customServiceSpecification.trim().take(60),
                                        subtitle = "Custom Service Request",
                                        tagText = "Custom Quote",
                                        warrantyText = "3 Months Warranty",
                                        estimatedCost = baseRepairCost,
                                        turnaroundMinutes = 45,
                                        iconKey = "build",
                                        isActive = true
                                    )
                                )
                            }

                            val cleanAddress = customerAddress.trim()
                            val finalAddress = if (customerPincode.isNotBlank() && !cleanAddress.contains(customerPincode)) {
                                "$cleanAddress, Pincode: $customerPincode"
                            } else {
                                cleanAddress
                            }

                            validationError = null
                            onSubmitRequest(
                                brandName,
                                chosenModel.name,
                                mappedIssues,
                                isInspectionOnly,
                                customerName.trim(),
                                InputValidator.formatIndianMobile(customerPhone),
                                finalAddress,
                                selectedDate,
                                selectedSlot,
                                customServiceSpecification.trim(),
                                landmark.trim(),
                                customServiceSpecification.trim(),
                                baseRepairCost,
                                appliedCoupon?.couponCode,
                                discountAmount,
                                selectedPaymentMethod.displayName,
                                if (selectedPaymentMethod == PaymentMethodOption.UPI_PREPAY) upiTxnRef.trim() else ""
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_repair_request_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${stringResource(R.string.submit_repair_request_cta)} • ₹$finalPayableAmount",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = BrandDarkNavy
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.widthIn(max = 240.dp)
        )
    }
}
