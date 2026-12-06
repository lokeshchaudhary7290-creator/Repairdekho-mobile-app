package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandLightBlue
import com.example.ui.theme.BrandLightGreen
import com.example.ui.theme.BrandLightRed
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.RepairDekhoOrangeBorder
import com.example.ui.theme.RepairDekhoOrangeLight
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.ui.theme.repairDekhoTextFieldColors
import com.example.util.BookingScheduleHelper
import com.example.util.RepairPaymentHelper

fun resolveRepairServiceCost(
    service: RepairService,
    selectedModel: DeviceModelItem?,
    deviceServices: List<AssociatedServiceItem>
): Int {
    if (selectedModel != null) {
        val exactMatch = deviceServices.firstOrNull {
            it.isActive && it.deviceModelId == selectedModel.id && it.serviceId == service.id
        }
        if (exactMatch != null) return exactMatch.cost
    }
    return service.cost
}

fun serviceIconForKey(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "broken_screen", "screen" -> Icons.Default.PhoneIphone
    "battery" -> Icons.Default.BatteryChargingFull
    "charging" -> Icons.Default.ElectricalServices
    "camera" -> Icons.Default.CameraAlt
    "speaker" -> Icons.Default.VolumeUp
    else -> Icons.Default.Build
}

@Composable
fun SubmitRequestSectionCard(
    title: String,
    badgeText: String? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = BrandDarkNavy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = RepairDekhoOrangeLight,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, RepairDekhoOrangeBorder)
                    ) {
                        Text(
                            text = badgeText,
                            color = RepairDekhoOrange,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun SubmitRequestDeviceModelHeader(
    brands: List<BrandItem>,
    allActiveModelsCount: Int,
    selectedBrandFilter: String,
    onBrandFilterChange: (String) -> Unit,
    selectedTypeFilter: DeviceType?,
    onTypeFilterChange: (DeviceType?) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedModel: DeviceModelItem?,
    hasMatchingModels: Boolean
) {
    SubmitRequestSectionCard(
        title = stringResource(R.string.select_device_model_title),
        badgeText = "$allActiveModelsCount in Room DB"
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = "Search device model or number (e.g. iPhone 15, SM-S928B)",
                    color = TextTertiary,
                    fontSize = 12.sp
                )
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search device model", tint = RepairDekhoOrange)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            colors = repairDekhoTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("request_model_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item {
                val isAllSelected = selectedBrandFilter == "all"
                FilterChip(
                    selected = isAllSelected,
                    onClick = { onBrandFilterChange("all") },
                    label = { Text("All Brands", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RepairDekhoOrangeLight,
                        selectedLabelColor = RepairDekhoOrange
                    ),
                    modifier = Modifier.testTag("request_brand_chip_all")
                )
            }
            items(brands, key = { it.id }) { brand ->
                val isSelected = selectedBrandFilter.equals(brand.id, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onBrandFilterChange(brand.id) },
                    label = { Text(brand.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RepairDekhoOrangeLight,
                        selectedLabelColor = RepairDekhoOrange
                    ),
                    modifier = Modifier.testTag("request_brand_chip_${brand.id}")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedTypeFilter == null,
                    onClick = { onTypeFilterChange(null) },
                    label = { Text("All Types", fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandLightBlue,
                        selectedLabelColor = BrandBlue
                    ),
                    modifier = Modifier.testTag("request_type_chip_all")
                )
            }
            items(DeviceType.entries) { type ->
                FilterChip(
                    selected = selectedTypeFilter == type,
                    onClick = { onTypeFilterChange(type) },
                    label = { Text(type.label, fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandLightBlue,
                        selectedLabelColor = BrandBlue
                    ),
                    modifier = Modifier.testTag("request_type_chip_${type.name.lowercase()}")
                )
            }
        }

        if (selectedModel != null) {
            val brandName = brands.firstOrNull { it.id == selectedModel.brandId }?.name
                ?: selectedModel.brandId.replaceFirstChar { it.uppercase() }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = BrandLightGreen,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_selected_model_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Selected Device: $brandName ${selectedModel.name}",
                            color = BrandDarkNavy,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedModel.modelNumber} • ${selectedModel.deviceType.label} • Base fix from ₹${selectedModel.startingPrice}",
                            color = Color(0xFF166534),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        if (!hasMatchingModels) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No device models match \"$searchQuery\". Try clearing filters or searching another model.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }
    }
}

@Composable
fun DeviceModelCardItem(
    model: DeviceModelItem,
    brandName: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) RepairDekhoOrange else BorderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .minimumInteractiveComponentSize()
            .testTag("request_model_card_${model.id}"),
        color = if (isSelected) RepairDekhoOrangeLight else Color.White
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DeviceModelVisual(model = model, width = 34.dp, height = 46.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$brandName ${model.name}",
                    color = if (isSelected) RepairDekhoOrange else BrandDarkNavy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${model.modelNumber} • ${model.deviceType.label}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "From ₹${model.startingPrice}",
                    color = BrandDarkNavy,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (isSelected) {
                    Text(
                        text = "Selected",
                        color = RepairDekhoOrange,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SubmitRequestServiceHeaderCard(
    servicesCount: Int,
    isInspectionOnly: Boolean,
    onToggleInspection: () -> Unit
) {
    SubmitRequestSectionCard(
        title = stringResource(R.string.specify_service_required_title),
        badgeText = "$servicesCount Room Services"
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(
                    width = if (isInspectionOnly) 1.5.dp else 1.dp,
                    color = if (isInspectionOnly) RepairDekhoOrange else BorderSubtle,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { onToggleInspection() }
                .minimumInteractiveComponentSize()
                .testTag("request_inspection_toggle"),
            color = if (isInspectionOnly) RepairDekhoOrangeLight else Color(0xFFF8FAFC)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Not sure? Book Doorstep Diagnosis (₹149)",
                        color = BrandDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Engineer inspects your device on-site and confirms exact estimate before repair",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .border(1.5.dp, if (isInspectionOnly) RepairDekhoOrange else TextTertiary, CircleShape)
                        .background(if (isInspectionOnly) RepairDekhoOrange else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isInspectionOnly) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        if (!isInspectionOnly) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Select one or more repair services below:",
                color = BrandDarkNavy,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun RepairServiceCardItem(
    service: RepairService,
    resolvedCost: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) RepairDekhoOrange else BorderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .minimumInteractiveComponentSize()
            .testTag("request_service_card_${service.id}"),
        color = if (isSelected) RepairDekhoOrangeLight else Color.White
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        if (isSelected) RepairDekhoOrange else RepairDekhoOrangeLight,
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = serviceIconForKey(service.iconKey),
                    contentDescription = null,
                    tint = if (isSelected) Color.White else RepairDekhoOrange,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = service.title,
                    color = BrandDarkNavy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = service.description,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${service.warrantyMonths} Months Warranty • ${service.turnaroundMinutes} mins",
                    color = BrandGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹$resolvedCost",
                    color = RepairDekhoOrange,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = if (isSelected) "Added" else "Select",
                    color = if (isSelected) RepairDekhoOrange else TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CustomServiceSpecificationCard(
    customServiceSpecification: String,
    onCustomServiceSpecificationChange: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            OutlinedTextField(
                value = customServiceSpecification,
                onValueChange = onCustomServiceSpecificationChange,
                label = { Text(stringResource(R.string.custom_service_details_label), fontSize = 12.sp) },
                placeholder = {
                    Text(
                        text = "Describe symptoms or specify custom service (e.g. Green line on screen, power button stuck)",
                        color = TextTertiary,
                        fontSize = 12.sp
                    )
                },
                textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                colors = repairDekhoTextFieldColors(),
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_custom_service_input")
            )
        }
    }
}

@Composable
fun SubmitRequestScheduleAndPaymentSection(
    customerName: String,
    onCustomerNameChange: (String) -> Unit,
    customerPhone: String,
    onCustomerPhoneChange: (String) -> Unit,
    customerAddress: String,
    onCustomerAddressChange: (String) -> Unit,
    customerPincode: String,
    onCustomerPincodeChange: (String) -> Unit,
    landmark: String,
    onLandmarkChange: (String) -> Unit,
    serviceableAreas: List<ServiceableAreaEntity>,
    availableDates: List<String>,
    selectedDate: String,
    onSelectDate: (String) -> Unit,
    selectedSlot: String,
    onSelectSlot: (String) -> Unit,
    activeCoupons: List<OfferItem>,
    enteredCouponCode: String,
    onEnteredCouponCodeChange: (String) -> Unit,
    appliedCoupon: OfferItem?,
    onApplyCoupon: () -> Unit,
    onRemoveCoupon: () -> Unit,
    couponErrorMessage: String?,
    selectedPaymentMethod: PaymentMethodOption,
    onSelectPaymentMethod: (PaymentMethodOption) -> Unit,
    upiTxnRef: String,
    onUpiTxnRefChange: (String) -> Unit,
    paymentStatusMessage: String?,
    onLaunchUpiApp: () -> Unit
) {
    SubmitRequestSectionCard(title = "3. Doorstep Details & Schedule") {
        OutlinedTextField(
            value = customerName,
            onValueChange = onCustomerNameChange,
            label = { Text("Full Name", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = RepairDekhoOrange) },
            singleLine = true,
            textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            colors = repairDekhoTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("request_name_input")
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = customerPhone,
            onValueChange = { input ->
                val filtered = input.filter { it.isDigit() || it == '+' || it == ' ' }
                if (filtered.length <= 15) onCustomerPhoneChange(filtered)
            },
            label = { Text("Mobile Number (10 digits)", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = RepairDekhoOrange) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            colors = repairDekhoTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("request_phone_input")
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = customerAddress,
            onValueChange = onCustomerAddressChange,
            label = { Text("Doorstep Address", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Home, contentDescription = null, tint = RepairDekhoOrange) },
            singleLine = true,
            textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            colors = repairDekhoTextFieldColors(),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("request_address_input")
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = customerPincode,
                onValueChange = { input ->
                    if (input.length <= 6 && input.all { it.isDigit() }) onCustomerPincodeChange(input)
                },
                label = { Text("Pincode", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = RepairDekhoOrange) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                colors = repairDekhoTextFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("request_pincode_input")
            )
            OutlinedTextField(
                value = landmark,
                onValueChange = onLandmarkChange,
                label = { Text("Landmark (Optional)", fontSize = 12.sp) },
                singleLine = true,
                textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                colors = repairDekhoTextFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("request_landmark_input")
            )
        }

        if (customerPincode.length == 6) {
            val matchedArea = serviceableAreas.firstOrNull { it.pincode == customerPincode && it.isActive }
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = if (matchedArea != null) BrandLightGreen else BrandLightRed,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, if (matchedArea != null) Color(0xFF86EFAC) else Color(0xFFFECACA)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (matchedArea != null) Icons.Default.CheckCircle else Icons.Default.Close,
                        contentDescription = null,
                        tint = if (matchedArea != null) BrandGreen else BrandRed,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (matchedArea != null) {
                            "Serviceable: ${matchedArea.areaName}, ${matchedArea.city} ($customerPincode)"
                        } else {
                            "Pincode $customerPincode is currently outside active service hubs."
                        },
                        color = if (matchedArea != null) Color(0xFF166534) else BrandRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = RepairDekhoOrange, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Preferred Date & Time Slot", color = BrandDarkNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(availableDates.indices.toList()) { idx ->
                val dateLabel = availableDates[idx]
                val isSelected = selectedDate == dateLabel
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectDate(dateLabel) },
                    label = { Text(dateLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RepairDekhoOrangeLight,
                        selectedLabelColor = RepairDekhoOrange
                    ),
                    modifier = Modifier.testTag("request_date_chip_$idx")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BookingScheduleHelper.slotOptions.forEachIndexed { idx, slot ->
                val isSelected = selectedSlot == slot
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, if (isSelected) RepairDekhoOrange else BorderSubtle, RoundedCornerShape(8.dp))
                        .clickable { onSelectSlot(slot) }
                        .minimumInteractiveComponentSize()
                        .testTag("request_slot_chip_$idx"),
                    color = if (isSelected) RepairDekhoOrangeLight else Color(0xFFF8FAFC)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
                        Text(
                            text = slot,
                            color = if (isSelected) RepairDekhoOrange else BrandDarkNavy,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = BorderSubtle)
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = RepairDekhoOrange, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Promo Coupon (Optional)", color = BrandDarkNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(6.dp))

        if (appliedCoupon != null) {
            Surface(
                color = BrandLightGreen,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${appliedCoupon.couponCode} applied (-₹${appliedCoupon.discountAmount})",
                        color = Color(0xFF166534),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onRemoveCoupon, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Remove coupon", tint = TextSecondary)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = enteredCouponCode,
                    onValueChange = { onEnteredCouponCodeChange(it.uppercase()) },
                    placeholder = { Text("Code (e.g. REPAIR200)", color = TextTertiary, fontSize = 12.sp) },
                    singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    colors = repairDekhoTextFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("request_coupon_input")
                )
                Button(
                    onClick = onApplyCoupon,
                    enabled = enteredCouponCode.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandDarkNavy),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("request_apply_coupon_btn")
                ) {
                    Text("Apply", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (couponErrorMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(couponErrorMessage, color = BrandRed, fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = BorderSubtle)
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = RepairDekhoOrange, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Payment Method", color = BrandDarkNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(6.dp))

        PaymentMethodOption.entries.forEach { option ->
            val isSelected = selectedPaymentMethod == option
            val tag = if (option == PaymentMethodOption.PAY_AFTER_SERVICE) "request_payment_cod" else "request_payment_upi"
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) RepairDekhoOrange else BorderSubtle,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectPaymentMethod(option) }
                    .minimumInteractiveComponentSize()
                    .testTag(tag),
                color = if (isSelected) RepairDekhoOrangeLight else Color(0xFFF8FAFC)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(option.displayName, color = BrandDarkNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(option.subtitle, color = TextSecondary, fontSize = 10.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .border(1.5.dp, if (isSelected) RepairDekhoOrange else TextTertiary, CircleShape)
                            .background(if (isSelected) RepairDekhoOrange else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                    }
                }
            }
        }

        if (selectedPaymentMethod == PaymentMethodOption.UPI_PREPAY) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BrandLightBlue,
                border = BorderStroke(1.dp, Color(0xFFBAE6FD)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Merchant VPA: ${RepairPaymentHelper.MERCHANT_VPA}",
                        color = BrandDarkNavy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onLaunchUpiApp,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("request_launch_upi_btn")
                    ) {
                        Icon(Icons.Default.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pay via UPI App", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = upiTxnRef,
                        onValueChange = onUpiTxnRefChange,
                        label = { Text("UPI Transaction / UTR Reference", fontSize = 11.sp) },
                        placeholder = { Text("e.g. UTR418293019284", fontSize = 11.sp, color = TextTertiary) },
                        singleLine = true,
                        textStyle = TextStyle(color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        colors = repairDekhoTextFieldColors(),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_upi_ref_input")
                    )
                    if (!paymentStatusMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(paymentStatusMessage, color = BrandBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
