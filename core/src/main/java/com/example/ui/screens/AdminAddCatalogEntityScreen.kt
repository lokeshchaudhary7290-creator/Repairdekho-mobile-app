package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DeviceType
import com.example.ui.AdminPanelViewModel
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors

/**
 * Dedicated Admin Panel Screen providing TextField components and 'Submit' buttons
 * to add new DeviceModel and RepairService entities to the local Room database and
 * synchronize them with Firebase Firestore.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAddCatalogEntityScreen(
    viewModel: AdminPanelViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedEntityTab by remember { mutableIntStateOf(0) } // 0: Device Model, 1: Repair Service
    val modelForm by viewModel.addModelForm.collectAsState()
    val serviceForm by viewModel.addServiceForm.collectAsState()
    val brands = viewModel.brands

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .testTag("admin_add_catalog_entity_screen")
    ) {
        // 1. Top Navigation Bar
        Surface(
            color = Color.White,
            shadowElevation = 2.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("add_entity_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Admin Panel",
                        tint = BrandDarkNavy
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Catalog Entity",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandDarkNavy
                    )
                    Text(
                        text = "Local Room DB • Firebase Cloud Sync",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandGreen.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BrandGreen.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = BrandGreen,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Auto-Sync",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandGreen
                        )
                    }
                }
            }
        }

        // 2. Segmented Switcher: Device Model vs Repair Service
        Surface(
            color = Color.White,
            modifier = Modifier.fillMaxWidth(),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Device Model Tab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedEntityTab = 0 }
                        .testTag("tab_add_device_model"),
                    color = if (selectedEntityTab == 0) BrandDarkNavy else Color(0xFFF1F5F9),
                    border = if (selectedEntityTab == 0) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Smartphone,
                            contentDescription = null,
                            tint = if (selectedEntityTab == 0) Color.White else Color(0xFF475569),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "New Device Model",
                            fontSize = 12.sp,
                            fontWeight = if (selectedEntityTab == 0) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedEntityTab == 0) Color.White else Color(0xFF334155)
                        )
                    }
                }

                // Repair Service Tab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedEntityTab = 1 }
                        .testTag("tab_add_repair_service"),
                    color = if (selectedEntityTab == 1) BrandDarkNavy else Color(0xFFF1F5F9),
                    border = if (selectedEntityTab == 1) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = if (selectedEntityTab == 1) Color.White else Color(0xFF475569),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "New Repair Service",
                            fontSize = 12.sp,
                            fontWeight = if (selectedEntityTab == 1) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedEntityTab == 1) Color.White else Color(0xFF334155)
                        )
                    }
                }
            }
        }

        // 3. Form Content
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            if (selectedEntityTab == 0) {
                // ==================== DEVICE MODEL FORM ====================
                item {
                    // Success Banner
                    AnimatedVisibility(visible = modelForm.successMessage != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BrandGreen.copy(alpha = 0.1f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BrandGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = modelForm.successMessage ?: "",
                                    color = BrandGreen,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Error Banner
                    AnimatedVisibility(visible = modelForm.errorMessage != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BrandRed.copy(alpha = 0.1f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BrandRed),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, null, tint = BrandRed, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = modelForm.errorMessage ?: "",
                                    color = BrandRed,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Device Model Information",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandDarkNavy
                            )
                            Text(
                                text = "Add a new phone or tablet to the local database & Firestore catalog",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(bottom = 14.dp)
                            )

                            // Brand Selector
                            Text(
                                text = "Brand Manufacturer",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                                    .testTag("model_brand_selector")
                            ) {
                                items(brands) { brand ->
                                    val isSelected = modelForm.brandId.equals(brand.id, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) BrandBlue else Color(0xFFF1F5F9),
                                        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                        modifier = Modifier.clickable { viewModel.updateModelBrandInput(brand.id) }
                                    ) {
                                        Text(
                                            text = brand.name,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else Color(0xFF334155),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            // Model Name TextField
                            Text(
                                text = "Device Model Name *",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = modelForm.name,
                                onValueChange = { viewModel.updateModelNameInput(it) },
                                placeholder = { Text("e.g. iPhone 16 Pro Max, Galaxy S25 Ultra", color = Color(0xFF94A3B8)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("model_name_input"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                textStyle = TextStyle(
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                colors = repairDekhoTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Model Number / Code TextField
                            Text(
                                text = "Model Code / Serial Spec *",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = modelForm.modelNumber,
                                onValueChange = { viewModel.updateModelNumberInput(it) },
                                placeholder = { Text("e.g. A3296, SM-S938B, CPH2661", color = Color(0xFF94A3B8)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("model_number_input"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                textStyle = TextStyle(
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                colors = repairDekhoTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Starting Price TextField
                            Text(
                                text = "Base Repair Starting Price (₹) *",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = modelForm.price,
                                onValueChange = { viewModel.updateModelPriceInput(it) },
                                placeholder = { Text("e.g. 1999", color = Color(0xFF94A3B8)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.CurrencyRupee,
                                        contentDescription = null,
                                        tint = RepairDekhoOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("model_price_input"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                colors = repairDekhoTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Device Type Selection
                            Text(
                                text = "Device Category",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DeviceType.entries.forEach { type ->
                                    val isSelected = modelForm.deviceType == type
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) BrandDarkNavy else Color(0xFFF1F5F9),
                                        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { viewModel.updateModelDeviceType(type) }
                                    ) {
                                        Text(
                                            text = type.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else Color(0xFF334155),
                                            modifier = Modifier.padding(vertical = 7.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Availability Toggle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Active in Repair Catalog",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandDarkNavy
                                    )
                                    Text(
                                        text = "Enable instant doorstep booking for this model",
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                                Switch(
                                    checked = modelForm.isAvailable,
                                    onCheckedChange = { viewModel.updateModelAvailability(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = BrandGreen
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // 'Submit' Button
                            Button(
                                onClick = { viewModel.submitDeviceModel() },
                                enabled = !modelForm.isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("submit_model_button")
                            ) {
                                if (modelForm.isSubmitting) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Saving & Syncing...", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                } else {
                                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Submit Device Model", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            } else {
                // ==================== REPAIR SERVICE FORM ====================
                item {
                    // Success Banner
                    AnimatedVisibility(visible = serviceForm.successMessage != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BrandGreen.copy(alpha = 0.1f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BrandGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = serviceForm.successMessage ?: "",
                                    color = BrandGreen,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Error Banner
                    AnimatedVisibility(visible = serviceForm.errorMessage != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = BrandRed.copy(alpha = 0.1f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BrandRed),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, null, tint = BrandRed, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = serviceForm.errorMessage ?: "",
                                    color = BrandRed,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Repair Service Information",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandDarkNavy
                            )
                            Text(
                                text = "Create a new hardware service entity with pricing and warranty",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(bottom = 14.dp)
                            )

                            // Category Selector
                            Text(
                                text = "Service Category",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val categories = listOf(
                                "screen" to "Screen / Display",
                                "battery" to "Battery",
                                "charging" to "Charging Port",
                                "camera" to "Camera",
                                "speaker" to "Audio / Speaker",
                                "back_panel" to "Back Glass",
                                "general" to "Diagnostic"
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 14.dp)
                                    .testTag("service_category_selector")
                            ) {
                                items(categories) { (key, label) ->
                                    val isSelected = serviceForm.category == key
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) RepairDekhoOrange else Color(0xFFF1F5F9),
                                        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                        modifier = Modifier.clickable { viewModel.updateServiceCategoryInput(key) }
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else Color(0xFF334155),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            // Service Title TextField
                            Text(
                                text = "Service Title *",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = serviceForm.title,
                                onValueChange = { viewModel.updateServiceTitleInput(it) },
                                placeholder = { Text("e.g. OLED Display Replacement, Battery Upgrade", color = Color(0xFF94A3B8)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("service_title_input"),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                textStyle = TextStyle(
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                colors = repairDekhoTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Service Description / Symptoms TextField
                            Text(
                                text = "Service Description & Symptoms *",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = serviceForm.description,
                                onValueChange = { viewModel.updateServiceDescriptionInput(it) },
                                placeholder = { Text("e.g. Cracked outer glass, flickering lines, touch dead zones", color = Color(0xFF94A3B8)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("service_description_input"),
                                maxLines = 3,
                                textStyle = TextStyle(
                                    color = BrandDarkNavy,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                colors = repairDekhoTextFieldColors(),
                                shape = RoundedCornerShape(10.dp)
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Row: Cost & Turnaround Time
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Estimated Cost
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Estimated Cost (₹) *",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandDarkNavy
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = serviceForm.cost,
                                        onValueChange = { viewModel.updateServiceCostInput(it) },
                                        placeholder = { Text("e.g. 2499", color = Color(0xFF94A3B8)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.CurrencyRupee, null, tint = RepairDekhoOrange, modifier = Modifier.size(16.dp))
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("service_cost_input"),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = TextStyle(
                                            color = BrandDarkNavy,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        colors = repairDekhoTextFieldColors(),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }

                                // Turnaround Minutes
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Doorstep Time (Min)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandDarkNavy
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = serviceForm.turnaroundMinutes,
                                        onValueChange = { viewModel.updateServiceTurnaroundInput(it) },
                                        placeholder = { Text("30", color = Color(0xFF94A3B8)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Timer, null, tint = BrandBlue, modifier = Modifier.size(16.dp))
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("service_turnaround_input"),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = TextStyle(
                                            color = BrandDarkNavy,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        colors = repairDekhoTextFieldColors(),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Row: Warranty & Tag
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Warranty Months
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Warranty (Months)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandDarkNavy
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = serviceForm.warrantyMonths,
                                        onValueChange = { viewModel.updateServiceWarrantyInput(it) },
                                        placeholder = { Text("6", color = Color(0xFF94A3B8)) },
                                        leadingIcon = {
                                            Icon(Icons.Default.Verified, null, tint = BrandGreen, modifier = Modifier.size(16.dp))
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("service_warranty_input"),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = TextStyle(
                                            color = BrandDarkNavy,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        colors = repairDekhoTextFieldColors(),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }

                                // Badge Tag Text
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Badge Text",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandDarkNavy
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    OutlinedTextField(
                                        value = serviceForm.tagText,
                                        onValueChange = { viewModel.updateServiceTagInput(it) },
                                        placeholder = { Text("Most Popular", color = Color(0xFF94A3B8)) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("service_tag_input"),
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = BrandDarkNavy,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        colors = repairDekhoTextFieldColors(),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Availability Toggle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Active for Booking",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandDarkNavy
                                    )
                                    Text(
                                        text = "Customer can book this service at doorstep",
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                                Switch(
                                    checked = serviceForm.isAvailable,
                                    onCheckedChange = { viewModel.updateServiceAvailability(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = BrandGreen
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // 'Submit' Button
                            Button(
                                onClick = { viewModel.submitRepairService() },
                                enabled = !serviceForm.isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("submit_service_button")
                            ) {
                                if (serviceForm.isSubmitting) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Saving & Syncing...", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                } else {
                                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Submit Repair Service", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(60.dp)) }
        }
    }
}
