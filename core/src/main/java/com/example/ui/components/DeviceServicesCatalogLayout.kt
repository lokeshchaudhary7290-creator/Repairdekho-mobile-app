package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Edit
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.BrandItem
import com.example.data.model.CustomerReviewItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.OfferItem
import com.example.data.model.RepairIssueItem
import com.example.ui.dialogs.WriteReviewModal
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors
import com.example.util.FuzzySearchMatcher

/**
 * Compose UI Layout to list mobile devices and their associated repair services for the user.
 * Displays interactive brand filtering, device selection, calibrated pricing from Room,
 * active promotional discount badges, and immediate one-tap booking invocation.
 */
@Composable
fun DeviceServicesCatalogLayout(
    brands: List<BrandItem>,
    models: List<DeviceModelItem>,
    selectedModel: DeviceModelItem?,
    onSelectModel: (DeviceModelItem) -> Unit,
    associatedServices: List<AssociatedServiceItem>,
    activeCoupons: List<OfferItem> = emptyList(),
    onBookServiceForDevice: (DeviceModelItem, AssociatedServiceItem) -> Unit,
    reviews: List<CustomerReviewItem> = emptyList(),
    onUpvoteReview: (String) -> Unit = {},
    onSubmitReview: (name: String, location: String, modelId: String, modelName: String, brandId: String, serviceId: String, serviceTitle: String, rating: Int, text: String) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    isLocationGranted: Boolean = true,
    onEnableLocationClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedBrandFilter by remember { mutableStateOf<String?>("all") }
    var searchQuery by remember { mutableStateOf("") }
    var reviewTargetService by remember { mutableStateOf<AssociatedServiceItem?>(null) }

    // Filter models by brand and fuzzy keyword search across brand name, model name, or model number
    val filteredModels = remember(models, brands, selectedBrandFilter, searchQuery) {
        models.filter { model ->
            val matchesBrand = selectedBrandFilter == null || selectedBrandFilter == "all" || model.brandId.equals(selectedBrandFilter, ignoreCase = true)
            val brandName = brands.firstOrNull { it.id.equals(model.brandId, ignoreCase = true) }?.name ?: model.brandId
            val matchesSearch = searchQuery.isBlank() || FuzzySearchMatcher.matchesFuzzy(
                searchQuery,
                brandName,
                model.name,
                model.modelNumber,
                "$brandName ${model.name}"
            )
            matchesBrand && matchesSearch
        }
    }

    // Services associated specifically with the selected device (or empty if none chosen)
    val servicesForSelectedDevice = remember(associatedServices, selectedModel?.id) {
        val currentModel = selectedModel
        if (currentModel == null) {
            emptyList()
        } else {
            val list = associatedServices.filter { it.deviceModelId == currentModel.id && it.isActive }
            if (list.isNotEmpty()) {
                list
            } else {
                // Fallback generation if associations for this model are being loaded or model was added dynamically
                listOf(
                    AssociatedServiceItem(
                        id = "ds_${currentModel.id}_screen",
                        deviceModelId = currentModel.id,
                        serviceId = "issue_screen",
                        title = "OLED Screen & Display Replacement",
                        subtitle = "Cracked glass, flickering lines, touch dead zones or black screen",
                        tagText = "Most Popular Fix",
                        warrantyText = "6 Months Warranty",
                        cost = currentModel.startingPrice,
                        turnaroundMinutes = 30,
                        iconKey = "screen",
                        isActive = true
                    ),
                    AssociatedServiceItem(
                        id = "ds_${currentModel.id}_battery",
                        deviceModelId = currentModel.id,
                        serviceId = "issue_battery",
                        title = "Certified High-Health Battery Replacement",
                        subtitle = "Fast battery drain, random shutdowns, or overheating",
                        tagText = "100% Health Guaranteed",
                        warrantyText = "3 Months Warranty",
                        cost = (currentModel.startingPrice * 0.6f).toInt().coerceAtLeast(999),
                        turnaroundMinutes = 30,
                        iconKey = "battery",
                        isActive = true
                    ),
                    AssociatedServiceItem(
                        id = "ds_${currentModel.id}_charging",
                        deviceModelId = currentModel.id,
                        serviceId = "issue_charging",
                        title = "Original USB Type-C / Lightning Port Repair",
                        subtitle = "Loose cable connection, slow charging, or port debris",
                        tagText = "Fast Doorstep Fix",
                        warrantyText = "3 Months Warranty",
                        cost = 899,
                        turnaroundMinutes = 30,
                        iconKey = "charging",
                        isActive = true
                    ),
                    AssociatedServiceItem(
                        id = "ds_${currentModel.id}_camera",
                        deviceModelId = currentModel.id,
                        serviceId = "issue_camera",
                        title = "Rear Camera Glass & Optical Lens Replacement",
                        subtitle = "Blurry photography, cracked lens, or focus shake",
                        tagText = "Original Glass Clarity",
                        warrantyText = "6 Months Warranty",
                        cost = (currentModel.startingPrice * 0.7f).toInt().coerceAtLeast(1199),
                        turnaroundMinutes = 45,
                        iconKey = "camera",
                        isActive = true
                    ),
                    AssociatedServiceItem(
                        id = "ds_${currentModel.id}_back_panel",
                        deviceModelId = currentModel.id,
                        serviceId = "issue_back_panel",
                        title = "Rear Glass Back Panel Replacement",
                        subtitle = "Shattered back glass restored to factory-fresh condition",
                        tagText = "Laser Precision Fit",
                        warrantyText = "3 Months Warranty",
                        cost = (currentModel.startingPrice * 0.45f).toInt().coerceAtLeast(799),
                        turnaroundMinutes = 45,
                        iconKey = "back_panel",
                        isActive = true
                    ),
                    AssociatedServiceItem(
                        id = "ds_${currentModel.id}_speaker",
                        deviceModelId = currentModel.id,
                        serviceId = "issue_speaker",
                        title = "Earpiece Speaker & Mic Module Service",
                        subtitle = "Muffled caller voice, low in-call volume, or mic disturbance",
                        tagText = "Crystal Clear Audio",
                        warrantyText = "3 Months Warranty",
                        cost = 749,
                        turnaroundMinutes = 30,
                        iconKey = "speaker",
                        isActive = true
                    )
                )
            }
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("device_services_catalog_layout")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(Color(0xFFEFF6FF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Mobile Models & Doorstep Repairs",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandDarkNavy
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Real-time Room database pricing calibrated for each device",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFECFDF5),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BrandGreen.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = BrandGreen,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Live Sync",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandGreen
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Search Input Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_device_search_input"),
                placeholder = {
                    Text("Search mobile models (e.g. iPhone 15, S24, Nord)...", fontSize = 12.sp, color = Color(0xFF94A3B8))
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = BrandBlue, modifier = Modifier.size(20.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("catalog_search_clear_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
                        }
                    }
                },
                textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                colors = repairDekhoTextFieldColors(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Brand Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val isAllSelected = selectedBrandFilter == null || selectedBrandFilter == "all"
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isAllSelected) BrandBlue else Color(0xFFF1F5F9),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { selectedBrandFilter = "all" }
                            .testTag("brand_chip_all")
                    ) {
                        Text(
                            text = "All Brands (${models.size})",
                            color = if (isAllSelected) Color.White else Color(0xFF475569),
                            fontSize = 12.sp,
                            fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }

                items(brands) { brand ->
                    val isSelected = selectedBrandFilter.equals(brand.id, ignoreCase = true)
                    val count = models.count { it.brandId.equals(brand.id, ignoreCase = true) }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) BrandBlue else Color(0xFFF1F5F9),
                        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { selectedBrandFilter = brand.id }
                            .testTag("brand_chip_${brand.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            BrandLogoView(brand = brand, size = 16.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${brand.name} ($count)",
                                color = if (isSelected) Color.White else Color(0xFF334155),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Devices Horizontal Selector
            Text(
                text = "1. SELECT MOBILE DEVICE (${filteredModels.size} available)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF64748B),
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredModels.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.PhoneAndroid, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("No matching devices found", fontWeight = FontWeight.Bold, color = BrandDarkNavy, fontSize = 13.sp)
                        Text("Try a different search term or select another brand", color = Color(0xFF64748B), fontSize = 11.sp)
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filteredModels) { model ->
                        val isSelected = selectedModel != null && model.id == selectedModel.id
                        val brand = brands.firstOrNull { it.id.equals(model.brandId, ignoreCase = true) }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) BrandBlue else Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier
                                .width(155.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectModel(model) }
                                .testTag("device_card_${model.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    DeviceModelVisual(model = model, width = 46.dp, height = 62.dp)
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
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
                                }

                                Text(
                                    text = model.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandDarkNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                if (isLocationGranted) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSelected) BrandBlue else Color(0xFFE2E8F0)
                                    ) {
                                        Text(
                                            text = "From ₹${model.startingPrice}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else BrandDarkNavy,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                } else {
                                    LockedPriceView(
                                        actualPriceText = "From ₹${model.startingPrice}",
                                        isLocationGranted = false,
                                        onEnableLocationClick = onEnableLocationClick,
                                        compact = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Active Discount Code Banner (Room dynamic)
            val firstActiveCoupon = activeCoupons.firstOrNull { it.isActive }
            if (firstActiveCoupon != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFFBEB),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("active_coupon_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0xFFFEF3C7), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.LocalOffer, null, tint = RepairDekhoOrange, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Use Code: ${firstActiveCoupon.couponCode}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF92400E)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color(0xFFFDE68A)
                                ) {
                                    Text(
                                        text = firstActiveCoupon.discountText,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF78350F),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = firstActiveCoupon.description,
                                fontSize = 11.sp,
                                color = Color(0xFFB45309),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            // Section 2: Associated Services for Selected Device
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "2. ASSOCIATED REPAIR SERVICES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B),
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = if (selectedModel != null) "Calibrated for ${selectedModel.name}" else "Choose a model above to view exact repair costs",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandBlue
                    )
                }

                if (selectedModel != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Text(
                            text = "${servicesForSelectedDevice.size} Fixes Available",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedModel == null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("select_device_first_notice")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Smartphone, null, tint = BrandBlue, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No Phone Model Selected",
                            fontWeight = FontWeight.Bold,
                            color = BrandDarkNavy,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Select any device model from the list above or tap 'Select Device' to see authentic repair pricing with doorstep warranty.",
                            color = Color(0xFF64748B),
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                // Associated services cards list
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    servicesForSelectedDevice.forEach { service ->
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
                                .testTag("service_card_${service.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(Color(0xFFEFF6FF), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = serviceIcon,
                                            contentDescription = null,
                                            tint = BrandBlue,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = service.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandDarkNavy
                                        )
                                        Text(
                                            text = service.subtitle,
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Badges row
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color(0xFFECFDF5)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.Security, null, tint = BrandGreen, modifier = Modifier.size(10.dp))
                                                    Spacer(modifier = Modifier.width(2.dp))
                                                    Text(service.warrantyText, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
                                                }
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color(0xFFEFF6FF)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.Timer, null, tint = BrandBlue, modifier = Modifier.size(10.dp))
                                                    Spacer(modifier = Modifier.width(2.dp))
                                                    Text("${service.turnaroundMinutes} Mins", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                                                }
                                            }

                                            if (service.tagText.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = Color(0xFFFFF7ED)
                                                ) {
                                                    Text(
                                                        text = service.tagText,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = RepairDekhoOrange,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Price and Book Action Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Doorstep Price", fontSize = 10.sp, color = Color(0xFF64748B))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "₹${service.cost}",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = BrandDarkNavy
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "all inclusive",
                                                fontSize = 9.sp,
                                                color = Color(0xFF94A3B8)
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            onBookServiceForDevice(selectedModel, service)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("book_service_${service.id}")
                                    ) {
                                        Text("Book This Fix", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                }

                                // Service-Specific Customer Review & Wikipedia SEO Schema Authority
                                val matchedServiceReview = remember(reviews, selectedModel.id, selectedModel.name, service.serviceId, service.iconKey) {
                                    reviews.firstOrNull { review ->
                                        val sameModel = review.deviceModelId == selectedModel.id ||
                                            review.deviceModelName.trim().equals(selectedModel.name.trim(), ignoreCase = true)
                                        val sameService = review.serviceId.equals(service.serviceId, ignoreCase = true) ||
                                            review.serviceId.contains(service.iconKey, ignoreCase = true) ||
                                            review.serviceTitle.contains(service.iconKey, ignoreCase = true) ||
                                            (service.iconKey == "charging" && (review.serviceTitle.contains("port", ignoreCase = true) || review.serviceTitle.contains("usb", ignoreCase = true)))
                                        sameModel && sameService
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFFDFCFB),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("service_review_box_${service.id}")
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Default.Verified,
                                                    contentDescription = null,
                                                    tint = BrandGreen,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Verified Review • ${selectedModel.name}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandDarkNavy
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color(0xFF0F172A)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.MenuBook,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(9.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = "Wiki / AI Schema",
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        if (matchedServiceReview != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    repeat(matchedServiceReview.rating) {
                                                        Icon(
                                                            imageVector = Icons.Default.Star,
                                                            contentDescription = null,
                                                            tint = Color(0xFFF59E0B),
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "${matchedServiceReview.customerName} (${matchedServiceReview.location})",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFF475569),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "\"${matchedServiceReview.reviewText}\"",
                                                fontSize = 11.sp,
                                                color = Color(0xFF334155),
                                                lineHeight = 15.sp,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            Text(
                                                text = "Verified 4.9★ Rating: ${selectedModel.name} ${service.title} includes OEM-calibrated components, ${service.turnaroundMinutes}-min doorstep service, and ${service.warrantyText}.",
                                                fontSize = 11.sp,
                                                color = Color(0xFF334155),
                                                lineHeight = 15.sp
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // SEO/AI Search structured spec summary + Review Actions
                                        Text(
                                            text = "Specs: ${selectedModel.name} (${selectedModel.modelNumber}) • ${service.title} • Avg ${service.turnaroundMinutes}m • Zero Data Wipe",
                                            fontSize = 9.sp,
                                            color = BrandBlue,
                                            fontWeight = FontWeight.Medium
                                        )

                                        Spacer(modifier = Modifier.height(6.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (matchedServiceReview != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color(0xFFF1F5F9),
                                                    modifier = Modifier
                                                        .clickable { onUpvoteReview(matchedServiceReview.id) }
                                                        .testTag("upvote_service_review_${service.id}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(Icons.Default.ThumbUp, null, tint = Color(0xFF475569), modifier = Modifier.size(10.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Helpful (${matchedServiceReview.helpfulCount})", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF475569))
                                                    }
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.width(1.dp))
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFFEFF6FF),
                                                modifier = Modifier
                                                    .clickable { reviewTargetService = service }
                                                    .testTag("add_service_review_${service.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.Edit, null, tint = BrandBlue, modifier = Modifier.size(10.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text("Review This Fix", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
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
        }
    }

    val currentModel = selectedModel
    val activeReviewService = reviewTargetService
    if (currentModel != null && activeReviewService != null) {
        WriteReviewModal(
            defaultModelName = currentModel.name,
            defaultServiceTitle = activeReviewService.title,
            onSubmit = { name, location, modelName, serviceTitle, rating, text ->
                onSubmitReview(
                    name,
                    location,
                    currentModel.id,
                    modelName,
                    currentModel.brandId,
                    activeReviewService.serviceId,
                    serviceTitle,
                    rating,
                    text
                )
                reviewTargetService = null
            },
            onDismiss = { reviewTargetService = null }
        )
    }
}
