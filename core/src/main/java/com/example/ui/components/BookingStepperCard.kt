package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DeviceModelItem
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.RepairDekhoOrangeDark

@Composable
fun BookingStepperCard(
    brandName: String,
    selectedModel: DeviceModelItem?,
    selectedIssuesCount: Int,
    onChangeModelClick: () -> Unit,
    onStartRepairClick: () -> Unit,
    onBookInspectionClick: () -> Unit,
    isLocationGranted: Boolean = false,
    onEnableLocationClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = "Get Your Mobile Repaired",
                color = BrandDarkNavy,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Book a repair in 4 simple steps",
                color = Color(0xFF64748B),
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Selected Model bar with "Change / Choose" button
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFFF9F5),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFE8DC))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = RepairDekhoOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedModel != null) "$brandName ${selectedModel.name}" else "No Device Selected",
                            color = BrandDarkNavy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = if (selectedModel != null) "Change" else "Choose",
                        color = RepairDekhoOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onChangeModelClick() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("change_model_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4 Step Progress Flow
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val step1Done = true
                val step2Done = selectedIssuesCount > 0

                StepItem(
                    stepNumber = "1",
                    label = "Select your\nmodel",
                    isActive = true,
                    isDone = step1Done
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color(0xFFCBD5E1),
                    modifier = Modifier.size(16.dp)
                )

                StepItem(
                    stepNumber = "2",
                    label = "Select your\nissue",
                    isActive = step2Done,
                    isDone = step2Done
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color(0xFFCBD5E1),
                    modifier = Modifier.size(16.dp)
                )

                StepItem(
                    stepNumber = "3",
                    label = "Choose\nservice",
                    isActive = false,
                    isDone = false
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color(0xFFCBD5E1),
                    modifier = Modifier.size(16.dp)
                )

                StepItem(
                    stepNumber = "4",
                    label = "Book\ntechnician",
                    isActive = false,
                    isDone = false
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Big Orange Button: "Start Repair ->"
            Button(
                onClick = onStartRepairClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_repair_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RepairDekhoOrange,
                    contentColor = Color.White
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Start Repair",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sub text: "or Book for ₹149 inspection" or "Price Locked"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (isLocationGranted) onBookInspectionClick() else onEnableLocationClick()
                    }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLocationGranted) {
                    Text(
                        text = buildAnnotatedString {
                            append("or Book for ")
                            withStyle(
                                style = SpanStyle(
                                    color = RepairDekhoOrange,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            ) {
                                append("₹149 inspection")
                            }
                        },
                        color = BrandDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "or Book Doorstep Diagnosis • ",
                            color = BrandDarkNavy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        LockedPriceView(
                            actualPriceText = "₹149",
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

@Composable
private fun StepItem(
    stepNumber: String,
    label: String,
    isActive: Boolean,
    isDone: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(68.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(
                    color = if (isActive) Color(0xFFFFF2EB) else Color(0xFFF1F5F9),
                    shape = CircleShape
                )
                .border(
                    width = 1.dp,
                    color = if (isActive) RepairDekhoOrange else Color(0xFFE2E8F0),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                color = if (isActive) RepairDekhoOrange else Color(0xFF64748B),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = label,
            color = if (isActive) BrandDarkNavy else Color(0xFF94A3B8),
            fontSize = 9.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            lineHeight = 11.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
