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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.PhoneIphone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.RepairIssueItem
import com.example.ui.dialogs.getCalibratedIssueCost
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.RepairDekhoOrange

@Composable
fun ProblemChecklistSection(
    issues: List<RepairIssueItem>,
    selectedIssueIds: Set<String>,
    onToggleIssue: (String) -> Unit,
    selectedModel: DeviceModelItem? = null,
    associatedServices: List<AssociatedServiceItem> = emptyList(),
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
            // Header with circled "3"
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(Color(0xFFFFF2EB), CircleShape)
                        .border(1.dp, Color(0xFFFFDBCF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "3",
                        color = RepairDekhoOrange,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "What's Wrong With Your Phone?",
                    color = BrandDarkNavy,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "Select your problem (Doorstep technician ready)",
                color = Color(0xFF64748B),
                fontSize = 11.sp
            )

            if (!isLocationGranted) {
                Spacer(modifier = Modifier.height(10.dp))
                LocationRequiredPriceNoticeBanner(
                    onEnableLocationClick = onEnableLocationClick
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6 Problem Cards in 2 Columns
            val chunked = issues.chunked(2)
            chunked.forEach { rowIssues ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowIssues.forEach { issue ->
                        val isSelected = selectedIssueIds.contains(issue.id)
                        val (iconColor, bgColor, iconVec) = when (issue.iconKey) {
                            "broken_screen" -> Triple(BrandRed, Color(0xFFFFF1F2), Icons.Default.PhoneIphone)
                            "battery" -> Triple(BrandGreen, Color(0xFFF0FDF4), Icons.Default.BatteryChargingFull)
                            "charging" -> Triple(BrandBlue, Color(0xFFEFF6FF), Icons.Default.ElectricalServices)
                            "water_damage" -> Triple(BrandPurple, Color(0xFFFAF5FF), Icons.Default.Build)
                            "speaker" -> Triple(BrandYellow, Color(0xFFFEFCE8), Icons.Default.VolumeUp)
                            else -> Triple(BrandCyan, Color(0xFFECFEFF), Icons.Default.CameraAlt)
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) RepairDekhoOrange else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onToggleIssue(issue.id) }
                                .testTag("issue_card_${issue.id}"),
                            color = if (isSelected) Color(0xFFFFF8F5) else Color(0xFFFAFAFA)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp)
                            ) {
                                // Top row: Icon + "Tap to fix" / "Selected ✔" badge
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(bgColor, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconVec,
                                            contentDescription = null,
                                            tint = iconColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) RepairDekhoOrange else Color(0xFFEFF6FF),
                                        border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBFDBFE))
                                    ) {
                                        Text(
                                            text = if (isSelected) "Selected ✔" else "Tap to fix",
                                            color = if (isSelected) Color.White else BrandBlue,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = issue.title,
                                    color = BrandDarkNavy,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 16.sp,
                                    minLines = 2
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = issue.subtitle,
                                    color = Color(0xFF64748B),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                val displayCost = getCalibratedIssueCost(issue, selectedModel, associatedServices)
                                LockedPriceView(
                                    actualPriceText = "₹$displayCost",
                                    isLocationGranted = isLocationGranted,
                                    onEnableLocationClick = onEnableLocationClick,
                                    compact = true
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(6.dp))

            // No Surprise Billing Guarantee Banner Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF8FAFC),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = RepairDekhoOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "No Surprise Billing Guarantee",
                            color = BrandDarkNavy,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Exact pricing will be shared upfront based on your model. Repair begins only after your approval. Pay only after full satisfaction and testing!",
                        color = Color(0xFF475569),
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = BrandGreen,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Model-wise Exact Rate",
                                color = BrandGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = BrandGreen,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Pay After Full Testing",
                                color = BrandGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
