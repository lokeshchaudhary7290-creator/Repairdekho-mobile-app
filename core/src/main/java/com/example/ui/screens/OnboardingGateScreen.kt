package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.R
import com.example.data.local.entity.ServiceableAreaEntity
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors
import com.example.util.InputValidator
import com.example.util.LocationHelper

@Composable
fun OnboardingGateScreen(
    serviceableAreas: List<ServiceableAreaEntity>,
    onOnboardingSuccess: (name: String, phone: String, address: String, pincode: String) -> Unit,
    onAreaUnserviceable: (pincode: String, areaName: String) -> Unit,
    modifier: Modifier = Modifier,
    initialName: String = "",
    initialPhone: String = "",
    userEmail: String = ""
) {
    val context = LocalContext.current

    var customerName by remember(initialName) { mutableStateOf(initialName) }
    var customerPhone by remember(initialPhone) {
        mutableStateOf(
            initialPhone.filter { it.isDigit() }.let { digits ->
                if (digits.length > 10 && digits.startsWith("91")) digits.drop(2).take(10) else digits.take(10)
            }
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Background silent location detection (no fake pincode fallback)
    var autoDetectedPincode by remember { mutableStateOf("") }
    var autoDetectedAddress by remember { mutableStateOf("") }
    var manualPincode by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val loc = LocationHelper.detectLocationSilently(context)
        if (loc.hasPermission && loc.isLocationEnabled && loc.isAddressResolved) {
            autoDetectedPincode = loc.pincode
            autoDetectedAddress = loc.fullAddress
            if (manualPincode.isBlank() && loc.pincode.isNotBlank()) {
                manualPincode = loc.pincode
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // Brand Logo Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_logo_horizontal),
                    contentDescription = "RepairDekho",
                    modifier = Modifier.height(36.dp)
                )
            }
        }

        Text(
            text = "Complete Your Doorstep Profile",
            color = BrandDarkNavy,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            text = if (userEmail.isNotBlank()) {
                "Signed in with Google ($userEmail). Add your mobile number for doorstep technician updates."
            } else {
                "India's Trusted Doorstep Gadget Repair & Service"
            },
            color = Color(0xFF64748B),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color(0xFFFFF2EB), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = RepairDekhoOrange,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Customer Contact Details",
                        color = BrandDarkNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Used only to coordinate your doorstep technician visit and warranty invoice.",
                    color = Color(0xFF64748B),
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Name field
                OutlinedTextField(
                    value = customerName,
                    onValueChange = {
                        customerName = it
                        validationError = null
                    },
                    label = { Text("Your Full Name") },
                    leadingIcon = { Icon(Icons.Default.Person, null, tint = RepairDekhoOrange) },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = BrandDarkNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input"),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Phone field
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { input ->
                        val digitsOnly = input.filter { it.isDigit() }
                        if (digitsOnly.length <= 10) {
                            customerPhone = digitsOnly
                            validationError = null
                        }
                    },
                    label = { Text("Mobile Number (10 digits)") },
                    leadingIcon = { Icon(Icons.Default.Phone, null, tint = RepairDekhoOrange) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = BrandDarkNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    colors = repairDekhoTextFieldColors(),
                    prefix = { Text("+91 ", color = BrandDarkNavy, fontWeight = FontWeight.Bold) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_phone_input"),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Optional Service Pincode Check
                OutlinedTextField(
                    value = manualPincode,
                    onValueChange = { input ->
                        if (input.length <= 6 && input.all { it.isDigit() }) {
                            manualPincode = input
                            validationError = null
                        }
                    },
                    label = { Text("Doorstep Service Pincode (Optional, 6 digits)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = TextStyle(
                        color = BrandDarkNavy,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    colors = repairDekhoTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_pincode_input"),
                    shape = RoundedCornerShape(10.dp)
                )

                if (validationError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = validationError!!,
                        color = Color(0xFFDC2626),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("onboarding_validation_error")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        when {
                            !InputValidator.isValidCustomerName(customerName) -> {
                                validationError = "Please enter your full name (at least 2 letters)."
                            }
                            !InputValidator.isValidIndianMobile(customerPhone) -> {
                                validationError = "Enter a valid 10-digit Indian mobile number starting with 6-9."
                            }
                            manualPincode.isNotBlank() && !InputValidator.isValidPincode(manualPincode) -> {
                                validationError = "Service pincode must be exactly 6 digits (or leave blank)."
                            }
                            else -> {
                                validationError = null
                                val formattedPhone = InputValidator.formatIndianMobile(customerPhone)
                                val cleanPin = manualPincode.trim().ifBlank { autoDetectedPincode.trim() }
                                onOnboardingSuccess(
                                    customerName.trim(),
                                    formattedPhone,
                                    autoDetectedAddress,
                                    cleanPin
                                )
                                if (cleanPin.length == 6 && serviceableAreas.none { it.pincode == cleanPin && it.isActive }) {
                                    onAreaUnserviceable(cleanPin, autoDetectedAddress)
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_onboarding_profile_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Save Profile & Continue", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Security & Service Guarantee Highlights
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, null, tint = BrandGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "100% Genuine Certified OEM Parts",
                        color = BrandDarkNavy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, null, tint = RepairDekhoOrange, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Zero Advance Payment • Pay After Complete Testing",
                        color = BrandDarkNavy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Doorstep Repair at your preferred date and slot",
                        color = BrandDarkNavy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
