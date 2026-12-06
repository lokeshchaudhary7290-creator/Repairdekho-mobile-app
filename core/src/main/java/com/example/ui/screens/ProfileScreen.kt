package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors
import androidx.compose.ui.text.TextStyle
import com.example.util.InputValidator
import com.example.util.SupportContacts
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.testTag

@Composable
fun ProfileScreen(
    customerName: String = "",
    customerPhone: String = "",
    customerAddress: String = "",
    userEmail: String = "",
    selectedCity: String,
    onCityClick: () -> Unit,
    onViewMyRepairsClick: () -> Unit,
    onResetOnboarding: (() -> Unit)? = null,
    onUpdateProfile: (name: String, phone: String, address: String) -> Unit = { _, _, _ -> },
    onSignOut: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val displayName = customerName.ifBlank { "Verified Customer" }
    val displayPhone = customerPhone.ifBlank { "Add mobile number" }
    var showEditDialog by remember { mutableStateOf(false) }
    var showWarrantyDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    if (showWarrantyDialog) {
        AlertDialog(
            onDismissRequest = { showWarrantyDialog = false },
            title = {
                Text("6-Month & 1-Year Part Warranty", color = BrandDarkNavy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "• Display & Touch Modules: 6 Months Replacement Warranty against touch unresponsiveness, dead lines, or ghost touch.",
                        color = Color(0xFF334155),
                        fontSize = 12.sp
                    )
                    Text(
                        "• OEM Batteries: 12 Months Warranty against sudden drop, swelling, or charging failure.",
                        color = Color(0xFF334155),
                        fontSize = 12.sp
                    )
                    Text(
                        "• Claim anytime via 'My Repairs' with zero extra doorstep visit charges for verified warranty issues.",
                        color = BrandGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showWarrantyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                    modifier = Modifier.testTag("close_warranty_dialog_button")
                ) {
                    Text("Got It", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = {
                Text("Zero Data Loss Guarantee", color = BrandDarkNavy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "1. Repaired Right In Front Of You: All screen, battery, and charging repairs happen live at your doorstep — your phone never leaves your sight.",
                        color = Color(0xFF334155),
                        fontSize = 12.sp
                    )
                    Text(
                        "2. No Passcode Or Factory Reset Required: Hardware part replacements do not wipe photos, apps, or WhatsApp chats.",
                        color = Color(0xFF334155),
                        fontSize = 12.sp
                    )
                    Text(
                        "3. ESD-Safe Workstation: Certified RepairDekho technicians use anti-static mats & sealed OEM parts.",
                        color = BrandGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                    modifier = Modifier.testTag("close_privacy_dialog_button")
                ) {
                    Text("Understood", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showEditDialog) {
        var editName by remember { mutableStateOf(customerName) }
        var editPhone by remember { mutableStateOf(customerPhone) }
        var editAddress by remember { mutableStateOf(customerAddress) }
        var editError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = {
                Text("Edit Profile & Address", color = BrandDarkNavy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = {
                            editName = it
                            editError = null
                        },
                        label = { Text("Full Name", fontSize = 11.sp) },
                        textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                        colors = repairDekhoTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() || it == '+' || it == ' ' }
                            if (filtered.length <= 15) {
                                editPhone = filtered
                                editError = null
                            }
                        },
                        label = { Text("Phone Number (10-digit mobile)", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                        colors = repairDekhoTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_phone_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editAddress,
                        onValueChange = {
                            editAddress = it
                            editError = null
                        },
                        label = { Text("Doorstep Address", fontSize = 11.sp) },
                        textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                        colors = repairDekhoTextFieldColors(),
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("edit_profile_address_input")
                    )
                    if (editError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = editError!!,
                            color = Color(0xFFDC2626),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("edit_profile_error_text")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            !InputValidator.isValidCustomerName(editName) -> {
                                editError = "Please enter a valid full name (at least 2 letters)."
                            }
                            !InputValidator.isValidIndianMobile(editPhone) -> {
                                editError = "Please enter a valid 10-digit Indian mobile number."
                            }
                            !InputValidator.isValidAddress(editAddress) -> {
                                editError = "Please enter complete doorstep address (at least 6 characters)."
                            }
                            else -> {
                                editError = null
                                onUpdateProfile(
                                    editName.trim(),
                                    InputValidator.formatIndianMobile(editPhone),
                                    editAddress.trim()
                                )
                                showEditDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel", color = Color(0xFF64748B), fontSize = 12.sp)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(horizontal = 14.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "My Profile & Support",
            color = BrandDarkNavy,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(14.dp))

        // User Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color(0xFFFFF2EB), CircleShape)
                        .border(1.5.dp, RepairDekhoOrange, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = RepairDekhoOrange,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        color = BrandDarkNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$displayPhone • ${customerAddress.ifBlank { "NCR Primary Address" }}",
                        color = Color(0xFF64748B),
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFDCFCE7)
                    ) {
                        Text(
                            text = "Verified Customer ✔",
                            color = BrandGreen,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xFFFFF2EB), CircleShape)
                        .testTag("edit_profile_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Profile",
                        tint = RepairDekhoOrange,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Options Group
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                ProfileOptionRow(
                    icon = Icons.Default.Edit,
                    title = "Edit Profile & Address",
                    subtitle = "Update your full name, phone number, and address",
                    onClick = { showEditDialog = true }
                )

                ProfileOptionRow(
                    icon = Icons.Default.Assignment,
                    title = "My Bookings & Invoices",
                    subtitle = "Track ongoing and completed repairs",
                    onClick = onViewMyRepairsClick
                )

                ProfileOptionRow(
                    icon = Icons.Default.LocationOn,
                    title = "Current City: $selectedCity",
                    subtitle = "Doorstep service active in your region",
                    onClick = onCityClick
                )

                ProfileOptionRow(
                    icon = Icons.Default.WorkspacePremium,
                    title = "Active Warranties",
                    subtitle = "6 Months Display & 1 Year Battery covers",
                    onClick = { showWarrantyDialog = true }
                )

                ProfileOptionRow(
                    icon = Icons.Default.Security,
                    title = "Zero Data Loss Guarantee",
                    subtitle = "Learn about our strict technician data privacy protocol",
                    onClick = { showPrivacyDialog = true }
                )

                if (onResetOnboarding != null) {
                    ProfileOptionRow(
                        icon = Icons.Default.Refresh,
                        title = "Reset Onboarding (Test Mode)",
                        subtitle = "Test first-time launch login & permission gate",
                        onClick = onResetOnboarding
                    )
                }

                if (onSignOut != null) {
                    ProfileOptionRow(
                        icon = Icons.AutoMirrored.Filled.Logout,
                        title = "Sign Out",
                        subtitle = if (userEmail.isNotBlank()) "Signed in as $userEmail" else "Sign out of your Google account",
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Help & Support Group
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Help & Instant Assistance",
                    color = BrandDarkNavy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .clickable {
                                SupportContacts.openDialer(context)
                            },
                        color = Color(0xFFFAFAFA)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = null,
                                tint = RepairDekhoOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("Call Support", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandDarkNavy)
                                Text("9 AM - 9 PM", fontSize = 9.sp, color = Color(0xFF64748B))
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .clickable {
                                SupportContacts.openWhatsAppSupport(context)
                            },
                        color = Color(0xFFFAFAFA)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = null,
                                tint = BrandGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandDarkNavy)
                                Text("Instant reply", fontSize = 9.sp, color = Color(0xFF64748B))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
private fun ProfileOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = RepairDekhoOrange,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = BrandDarkNavy,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = Color(0xFF64748B),
                    fontSize = 10.sp
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = Color(0xFFCBD5E1),
            modifier = Modifier.size(16.dp)
        )
    }
}
