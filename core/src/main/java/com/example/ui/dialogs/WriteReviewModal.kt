package com.example.ui.dialogs

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors

@Composable
fun WriteReviewModal(
    defaultModelName: String = "iPhone 15 Pro",
    defaultServiceTitle: String = "OLED Screen & Display Replacement",
    onSubmit: (name: String, location: String, modelName: String, serviceTitle: String, rating: Int, text: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("Noida Sector 62") }
    var modelName by remember(defaultModelName) { mutableStateOf(defaultModelName) }
    var serviceTitle by remember(defaultServiceTitle) { mutableStateOf(defaultServiceTitle) }
    var rating by remember { mutableIntStateOf(5) }
    var reviewText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val quickServicePresets = listOf(
        "OLED Screen" to "OLED Screen & Display Replacement",
        "Battery" to "Certified High-Health Battery Replacement",
        "Charging Port" to "Original USB Type-C / Lightning Port Repair",
        "Camera" to "Rear Camera Module & Optical Lens Repair",
        "Back Glass" to "Laser Back Glass Panel Replacement",
        "Speaker / Mic" to "Earpiece Speaker & Mic Module Service"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 20.dp)
                .testTag("write_review_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0xFFEFF6FF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.RateReview,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Rate Your Repair",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandDarkNavy
                            )
                            Text(
                                text = "Help other customers discover verified doorstep repairs",
                                fontSize = 11.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_review_dialog_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF64748B))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Star Rating Selector
                Text(
                    text = "Overall Doorstep Experience",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandDarkNavy
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..5) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Star $i",
                            tint = if (i <= rating) Color(0xFFF59E0B) else Color(0xFFCBD5E1),
                            modifier = Modifier
                                .size(32.dp)
                                .clickable { rating = i }
                                .testTag("star_rating_$i")
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (rating) {
                            5 -> "Excellent (5.0)"
                            4 -> "Very Good (4.0)"
                            3 -> "Good (3.0)"
                            2 -> "Fair (2.0)"
                            else -> "Poor (1.0)"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFD97706)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Customer Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your Name") },
                    placeholder = { Text("e.g. Vikram Malhotra") },
                    colors = repairDekhoTextFieldColors(),
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_name_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Location / City
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Your Area & City") },
                    placeholder = { Text("e.g. DLF Cyber City, Gurugram") },
                    colors = repairDekhoTextFieldColors(),
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_location_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Device Model Name
                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Device Model") },
                    placeholder = { Text("e.g. iPhone 15 Pro, Galaxy S24 Ultra") },
                    colors = repairDekhoTextFieldColors(),
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_model_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Quick Select Service Category",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF64748B)
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(quickServicePresets) { (label, fullTitle) ->
                        val isSelected = serviceTitle.equals(fullTitle, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) Color(0xFFFFF2EB) else Color(0xFFF1F5F9),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0)
                            ),
                            modifier = Modifier
                                .clickable { serviceTitle = fullTitle }
                                .testTag("review_service_preset_$label")
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) RepairDekhoOrange else BrandDarkNavy,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Service Repaired
                OutlinedTextField(
                    value = serviceTitle,
                    onValueChange = { serviceTitle = it },
                    label = { Text("Repair Service") },
                    placeholder = { Text("e.g. OLED Display, Battery Swap") },
                    colors = repairDekhoTextFieldColors(),
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_service_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Review Feedback Text
                OutlinedTextField(
                    value = reviewText,
                    onValueChange = { reviewText = it },
                    label = { Text("Your Doorstep Review") },
                    placeholder = { Text("Describe the technician's punctuality, repair turnaround, part quality, and testing...") },
                    colors = repairDekhoTextFieldColors(),
                    textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_text_input")
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage ?: "",
                        color = Color(0xFFDC2626),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_review_button")
                    ) {
                        Text("Cancel", color = Color(0xFF64748B))
                    }

                    Button(
                        onClick = {
                            if (reviewText.isBlank()) {
                                errorMessage = "Please write a brief description of your repair experience."
                            } else {
                                onSubmit(
                                    name.ifBlank { "Verified Customer" },
                                    location.ifBlank { "Delhi NCR" },
                                    modelName.ifBlank { "Smartphone" },
                                    serviceTitle.ifBlank { "Doorstep Repair" },
                                    rating,
                                    reviewText
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("submit_review_button")
                    ) {
                        Text("Submit Review", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
