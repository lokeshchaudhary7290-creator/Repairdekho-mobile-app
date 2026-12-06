package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tablet
import androidx.compose.material.icons.filled.TabletMac
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BrandItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceType
import com.example.ui.components.BrandLogoView
import com.example.ui.components.DeviceCategoryImage
import com.example.ui.components.DeviceModelVisual
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.RepairDekhoOrangeDark
import com.example.ui.theme.repairDekhoTextFieldColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceBrandModelBottomSheet(
    deviceType: DeviceType,
    onSelectDeviceType: (DeviceType) -> Unit,
    brands: List<BrandItem>,
    selectedBrandId: String,
    onSelectBrand: (String) -> Unit,
    allModels: List<DeviceModelItem>,
    selectedModel: DeviceModelItem?,
    onSelectModel: (DeviceModelItem) -> Unit,
    onProceedToBooking: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var localSearchQuery by remember { mutableStateOf("") }

    // Filter models inside bottom sheet based on search and brand
    val filteredModels = remember(localSearchQuery, selectedBrandId, deviceType, allModels) {
        val trimmed = localSearchQuery.trim()
        if (trimmed.isNotBlank()) {
            allModels.filter { model ->
                val brand = brands.firstOrNull { it.id == model.brandId }
                model.name.contains(trimmed, ignoreCase = true) ||
                model.modelNumber.contains(trimmed, ignoreCase = true) ||
                model.brandId.contains(trimmed, ignoreCase = true) ||
                (brand != null && brand.name.contains(trimmed, ignoreCase = true)) ||
                model.deviceType.name.contains(trimmed, ignoreCase = true) ||
                model.deviceType.label.contains(trimmed, ignoreCase = true)
            }
        } else {
            val byBrand = if (selectedBrandId.isNotBlank()) {
                allModels.filter { it.brandId == selectedBrandId }
            } else {
                allModels
            }
            when (deviceType) {
                DeviceType.PHONE -> byBrand.filter { it.deviceType == DeviceType.PHONE }
                DeviceType.TABLET -> byBrand.filter { it.deviceType == DeviceType.TABLET }
                DeviceType.IPAD -> allModels.filter { it.deviceType == DeviceType.IPAD }
                DeviceType.APPLE_WATCH -> allModels.filter { it.deviceType == DeviceType.APPLE_WATCH }
            }
        }
    }

    val currentBrand = brands.firstOrNull { it.id == selectedBrandId } ?: brands.first()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
        ) {
            // Header Bar
            Surface(
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DeviceCategoryImage(
                            deviceType = deviceType,
                            size = 38.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Select ${deviceType.label} Model",
                                color = BrandDarkNavy,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Choose brand & model for doorstep repair",
                                color = Color(0xFF64748B),
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFFF1F5F9), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF475569),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp)
            ) {
                // 1. Device Category Switcher (Phone / Tablet / iPad / Watch)
                item {
                    Text(
                        text = "DEVICE TYPE",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DeviceType.entries.forEach { type ->
                            val isSelected = type == deviceType
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectDeviceType(type) },
                                color = if (isSelected) Color(0xFFFFF7F2) else Color(0xFFFAFAFA)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    val icon = when (type) {
                                        DeviceType.PHONE -> Icons.Default.PhoneIphone
                                        DeviceType.TABLET -> Icons.Default.Tablet
                                        DeviceType.IPAD -> Icons.Default.TabletMac
                                        DeviceType.APPLE_WATCH -> Icons.Default.Watch
                                    }
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) RepairDekhoOrange else Color(0xFF64748B),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = type.label,
                                        color = if (isSelected) RepairDekhoOrange else BrandDarkNavy,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. High-Contrast Search Bar
                item {
                    OutlinedTextField(
                        value = localSearchQuery,
                        onValueChange = { localSearchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sheet_model_search_input"),
                        textStyle = TextStyle(
                            color = Color(0xFF0F172A),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        placeholder = {
                            Text(
                                text = "Search any model (e.g. S24, iPhone 15, iPad...)",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = RepairDekhoOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (localSearchQuery.isNotBlank()) {
                                IconButton(onClick = { localSearchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = repairDekhoTextFieldColors()
                    )
                }

                // 3. Brand Selector with Brand Logos (Apple, Samsung, OnePlus, Xiaomi, Vivo, Oppo, Realme, Google)
                if (localSearchQuery.isBlank()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "POPULAR BRANDS",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "Active: ${currentBrand.name}",
                                color = RepairDekhoOrange,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(brands) { brand ->
                                val isBrandSelected = brand.id == selectedBrandId
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isBrandSelected) 2.dp else 1.dp,
                                            color = if (isBrandSelected) RepairDekhoOrange else Color(0xFFE2E8F0),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { onSelectBrand(brand.id) }
                                        .testTag("sheet_brand_${brand.id}"),
                                    color = if (isBrandSelected) Color(0xFFFFF7F2) else Color.White
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        BrandLogoView(
                                            brand = brand,
                                            size = 36.dp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = brand.name,
                                            color = if (isBrandSelected) RepairDekhoOrange else BrandDarkNavy,
                                            fontSize = 11.sp,
                                            fontWeight = if (isBrandSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Model Selection List / Search Results
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (localSearchQuery.isNotBlank()) {
                                "SEARCH RESULTS (${filteredModels.size})"
                            } else {
                                "${currentBrand.name.uppercase()} MODELS (${filteredModels.size})"
                            },
                            color = BrandDarkNavy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            text = "Tap to choose",
                            color = Color(0xFF64748B),
                            fontSize = 11.sp
                        )
                    }
                }

                if (filteredModels.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No models found matching \"$localSearchQuery\"",
                                    color = Color(0xFF64748B),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Try searching for iPhone 15, S24, OnePlus 12 or select another brand",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                } else {
                    items(filteredModels) { model ->
                        val isSelected = selectedModel != null && model.id == selectedModel.id
                        val modelBrand = brands.firstOrNull { it.id == model.brandId } ?: currentBrand

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    onSelectModel(model)
                                }
                                .testTag("sheet_model_${model.id}"),
                            color = if (isSelected) Color(0xFFFFF9F5) else Color.White
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Crisp Device Model Graphic
                                DeviceModelVisual(
                                    model = model,
                                    width = 44.dp,
                                    height = 58.dp
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        BrandLogoView(
                                            brand = modelBrand,
                                            size = 18.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = model.name,
                                            color = BrandDarkNavy,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = model.modelNumber,
                                        color = Color(0xFF64748B),
                                        fontSize = 11.sp
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Starting at ₹${model.startingPrice}",
                                            color = RepairDekhoOrangeDark,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "• 6M Warranty",
                                            color = BrandGreen,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(RepairDekhoOrange, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .border(1.5.dp, Color(0xFFCBD5E1), CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sticky Bottom Confirmation & Proceed Bar (shown when a model is selected)
            if (selectedModel != null) {
                Surface(
                    color = Color.White,
                    shadowElevation = 8.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "SELECTED DEVICE",
                                        color = BrandGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = BrandGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = selectedModel.name,
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = "From ₹${selectedModel.startingPrice}",
                                color = RepairDekhoOrange,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFF1F5F9),
                                    contentColor = BrandDarkNavy
                                )
                            ) {
                                Text(
                                    text = "Done",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    onDismiss()
                                    onProceedToBooking()
                                },
                                modifier = Modifier
                                    .weight(1.8f)
                                    .height(46.dp)
                                    .testTag("sheet_proceed_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RepairDekhoOrange,
                                    contentColor = Color.White
                                )
                            ) {
                                Text(
                                    text = "Book Repair Now",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
