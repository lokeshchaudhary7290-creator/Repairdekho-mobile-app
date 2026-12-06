package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BrandItem
import com.example.data.model.DeviceModelItem
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandLightRed
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.ScreenBackground
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.repairDekhoTextFieldColors
import com.example.util.BookingScheduleHelper

private val quickCommonIssues = listOf(
    "Cracked Screen / Display",
    "Fast Battery Drain",
    "Charging Port Loose",
    "Blurry Camera Lens",
    "Speaker / Mic Issue",
    "Water Damage Diagnosis"
)

/**
 * Jetpack Compose form to book a mobile repair service, capturing device brand,
 * device model, issue description, preferred appointment time, and contact info,
 * persisted into Room via [onConfirmBooking].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookMobileRepairScreen(
    brands: List<BrandItem>,
    models: List<DeviceModelItem>,
    initialBrand: String = "",
    initialModel: String = "",
    initialIssueDescription: String = "",
    initialServiceTitle: String = "",
    initialEstimatedPrice: Int = 0,
    savedCustomerName: String = "",
    savedCustomerPhone: String = "",
    savedCustomerAddress: String = "",
    onBackClick: () -> Unit,
    onConfirmBooking: (
        deviceBrand: String,
        deviceModel: String,
        issueDescription: String,
        preferredAppointmentTime: String,
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        selectedServiceTitle: String,
        estimatedPrice: Int
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBackClick()
    }

    val activeModels = remember(models) { models.filter { it.isActive } }
    val dateOptions = remember { BookingScheduleHelper.generateBookingDates() }
    val slotOptions = remember { BookingScheduleHelper.slotOptions }

    var deviceBrand by rememberSaveable(initialBrand) {
        mutableStateOf(initialBrand.ifBlank { brands.firstOrNull()?.name ?: "" })
    }
    var deviceModel by rememberSaveable(initialModel) {
        mutableStateOf(initialModel)
    }
    var issueDescription by rememberSaveable(initialIssueDescription) {
        mutableStateOf(initialIssueDescription)
    }
    var selectedDate by rememberSaveable {
        mutableStateOf(dateOptions.firstOrNull() ?: BookingScheduleHelper.defaultTomorrowDate())
    }
    var selectedSlot by rememberSaveable {
        mutableStateOf(slotOptions.firstOrNull() ?: BookingScheduleHelper.DEFAULT_BOOKING_SLOT)
    }
    var preferredAppointmentTime by rememberSaveable {
        mutableStateOf("$selectedDate • $selectedSlot")
    }
    var customerName by rememberSaveable(savedCustomerName) {
        mutableStateOf(savedCustomerName)
    }
    var customerPhone by rememberSaveable(savedCustomerPhone) {
        mutableStateOf(savedCustomerPhone)
    }
    var customerAddress by rememberSaveable(savedCustomerAddress) {
        mutableStateOf(savedCustomerAddress)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val matchingBrandId = remember(deviceBrand, brands) {
        brands.firstOrNull {
            it.name.equals(deviceBrand.trim(), ignoreCase = true) ||
                it.id.equals(deviceBrand.trim(), ignoreCase = true)
        }?.id
    }
    val modelsForBrand = remember(activeModels, matchingBrandId) {
        if (matchingBrandId != null) {
            activeModels.filter { it.brandId.equals(matchingBrandId, ignoreCase = true) }
        } else {
            activeModels.take(12)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("book_mobile_repair_screen"),
        containerColor = ScreenBackground,
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(BrandDarkNavy, Color(0xFF1E293B))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("book_repair_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Book Mobile Repair",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Device brand, model, issue & appointment slot",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .testTag("book_repair_form_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Device Brand & Model Card
                item(key = "device_section") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderSubtle),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = null,
                                    tint = RepairDekhoOrange,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "1. Device Brand & Model",
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            if (brands.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("book_repair_brand_row")
                                ) {
                                    items(brands, key = { it.id }) { brand ->
                                        val isSelected = deviceBrand.equals(brand.name, ignoreCase = true)
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                deviceBrand = brand.name
                                                val firstForBrand = activeModels.firstOrNull {
                                                    it.brandId.equals(brand.id, ignoreCase = true)
                                                }
                                                if (firstForBrand != null && deviceModel.isBlank()) {
                                                    deviceModel = firstForBrand.name
                                                }
                                                validationError = null
                                            },
                                            label = {
                                                Text(
                                                    text = brand.name,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = Color(brand.brandColorHex),
                                                selectedLabelColor = Color(brand.textColorHex)
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("book_repair_brand_chip_${brand.id}")
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = deviceBrand,
                                onValueChange = {
                                    deviceBrand = it
                                    validationError = null
                                },
                                label = { Text("Device Brand") },
                                placeholder = { Text("e.g. Apple, Samsung, OnePlus") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = repairDekhoTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("book_repair_brand_input")
                            )

                            if (modelsForBrand.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.testTag("book_repair_model_row")
                                ) {
                                    items(modelsForBrand, key = { it.id }) { model ->
                                        val isSelected = deviceModel.equals(model.name, ignoreCase = true)
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                deviceModel = model.name
                                                if (deviceBrand.isBlank()) {
                                                    deviceBrand = brands.firstOrNull {
                                                        it.id.equals(model.brandId, ignoreCase = true)
                                                    }?.name ?: model.brandId
                                                }
                                                validationError = null
                                            },
                                            label = {
                                                Text(
                                                    text = model.name,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RepairDekhoOrange,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("book_repair_model_chip_${model.id}")
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = deviceModel,
                                onValueChange = {
                                    deviceModel = it
                                    validationError = null
                                },
                                label = { Text("Device Model") },
                                placeholder = { Text("e.g. iPhone 15 Pro, Galaxy S24 Ultra") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = repairDekhoTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("book_repair_model_input")
                            )
                        }
                    }
                }

                // 2. Issue Description
                item(key = "issue_section") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderSubtle),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = RepairDekhoOrange,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "2. Issue Description",
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                quickCommonIssues.forEachIndexed { idx, quickIssue ->
                                    val selected = issueDescription.contains(quickIssue, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            issueDescription = if (issueDescription.isBlank()) {
                                                quickIssue
                                            } else if (!selected) {
                                                "${issueDescription.trim()}, $quickIssue"
                                            } else {
                                                issueDescription
                                            }
                                            validationError = null
                                        },
                                        label = { Text(quickIssue, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF059669),
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("book_repair_quick_issue_$idx")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = issueDescription,
                                onValueChange = {
                                    issueDescription = it
                                    validationError = null
                                },
                                label = { Text("Describe the Device Problem") },
                                placeholder = { Text("e.g. Cracked OLED glass, touch unresponsive on right edge") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(12.dp),
                                colors = repairDekhoTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("book_repair_issue_input")
                            )
                        }
                    }
                }

                // 3. Preferred Appointment Time
                item(key = "appointment_section") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderSubtle),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = RepairDekhoOrange,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "3. Preferred Appointment Time",
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(dateOptions.size) { index ->
                                    val dateOption = dateOptions[index]
                                    val isSelected = selectedDate == dateOption
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedDate = dateOption
                                            preferredAppointmentTime = "$dateOption • $selectedSlot"
                                            validationError = null
                                        },
                                        label = { Text(dateOption, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = BrandDarkNavy,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("book_repair_date_chip_$index")
                                    )
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(slotOptions.size) { index ->
                                    val slotOption = slotOptions[index]
                                    val isSelected = selectedSlot == slotOption
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedSlot = slotOption
                                            preferredAppointmentTime = "$selectedDate • $slotOption"
                                            validationError = null
                                        },
                                        label = { Text(slotOption, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RepairDekhoOrange,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("book_repair_slot_chip_$index")
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = preferredAppointmentTime,
                                onValueChange = {
                                    preferredAppointmentTime = it
                                    validationError = null
                                },
                                label = { Text("Preferred Appointment Date & Time") },
                                placeholder = { Text("e.g. Tomorrow • 10 AM - 12 PM") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = repairDekhoTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("book_repair_appointment_input")
                            )
                        }
                    }
                }

                // 4. Customer Contact
                item(key = "contact_section") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderSubtle),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "4. Contact & Doorstep Location",
                                color = BrandDarkNavy,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            OutlinedTextField(
                                value = customerName,
                                onValueChange = { customerName = it },
                                label = { Text("Customer Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = repairDekhoTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("book_repair_name_input")
                            )
                            OutlinedTextField(
                                value = customerPhone,
                                onValueChange = { customerPhone = it },
                                label = { Text("Mobile Number") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = repairDekhoTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("book_repair_phone_input")
                            )
                            OutlinedTextField(
                                value = customerAddress,
                                onValueChange = { customerAddress = it },
                                label = { Text("Pickup / Doorstep Address") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = repairDekhoTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("book_repair_address_input")
                            )
                        }
                    }
                }

                if (validationError != null) {
                    item(key = "error_banner") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BrandLightRed,
                            border = BorderStroke(1.dp, Color(0xFFFECACA)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("book_repair_error_banner")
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

                item(key = "submit_cta") {
                    Button(
                        onClick = {
                            when {
                                deviceBrand.isBlank() -> {
                                    validationError = "Please select or enter your device brand."
                                }
                                deviceModel.isBlank() -> {
                                    validationError = "Please select or enter your device model."
                                }
                                issueDescription.trim().length < 4 -> {
                                    validationError = "Please describe the device issue (at least 4 characters)."
                                }
                                preferredAppointmentTime.isBlank() -> {
                                    validationError = "Please select or enter your preferred appointment time."
                                }
                                else -> {
                                    validationError = null
                                    onConfirmBooking(
                                        deviceBrand.trim(),
                                        deviceModel.trim(),
                                        issueDescription.trim(),
                                        preferredAppointmentTime.trim(),
                                        customerName.trim(),
                                        customerPhone.trim(),
                                        customerAddress.trim(),
                                        initialServiceTitle,
                                        initialEstimatedPrice
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("book_repair_submit_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Confirm Mobile Repair Booking",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}
