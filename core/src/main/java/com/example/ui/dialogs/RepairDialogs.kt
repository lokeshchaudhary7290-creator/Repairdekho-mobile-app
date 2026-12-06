package com.example.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OfferItem
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.RepairDekhoOrange

@Composable
fun SerialGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange)
            ) {
                Text("Got It")
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = RepairDekhoOrange,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "How to Find Model / S/N",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. For Apple iPhone / iPad:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = BrandDarkNavy
                )
                Text(
                    text = "Go to Settings > General > About. Look for Model Name and Model Number (tap once to reveal the 'A' number, e.g. A3106).",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "2. For Samsung / Android Phones:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = BrandDarkNavy
                )
                Text(
                    text = "Go to Settings > About Phone > Model Information. You can also dial *#06# to instantly view device identifiers.",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )
            }
        }
    )
}

@Composable
fun OffersDialog(
    offers: List<OfferItem>,
    onDismiss: () -> Unit,
    onApplyCoupon: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = RepairDekhoOrange)
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocalOffer,
                    contentDescription = null,
                    tint = RepairDekhoOrange,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Exclusive Offers & Coupons",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                offers.forEach { offer ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onApplyCoupon(offer.couponCode) }
                            .testTag("offer_card_${offer.couponCode}"),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFF9F5),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFDBCF))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = offer.discountText,
                                    color = RepairDekhoOrange,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.White,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                                ) {
                                    Text(
                                        text = offer.couponCode,
                                        color = BrandDarkNavy,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = offer.title,
                                color = BrandDarkNavy,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = offer.description,
                                color = Color(0xFF64748B),
                                fontSize = 10.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Min order ₹${offer.minOrderValue}",
                                    color = Color(0xFF64748B),
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = "Apply & Book →",
                                    color = RepairDekhoOrange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun CitySelectorDialog(
    selectedCity: String,
    onSelectCity: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val cities = listOf(
        "Delhi NCR",
        "Mumbai",
        "Bengaluru",
        "Hyderabad",
        "Pune",
        "Chennai",
        "Kolkata",
        "Ahmedabad"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF64748B))
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = RepairDekhoOrange,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Select Service Location",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                cities.forEach { city ->
                    val isSelected = city == selectedCity
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSelectCity(city)
                                onDismiss()
                            },
                        color = if (isSelected) Color(0xFFFFF2EB) else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = city,
                                color = if (isSelected) RepairDekhoOrange else BrandDarkNavy,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = RepairDekhoOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun UnsupportedAreaNoticeDialog(
    detectedPincode: String,
    detectedArea: String,
    authorizedHubs: List<String>,
    onDismiss: () -> Unit,
    onChangePincode: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onChangePincode()
                },
                colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("change_pincode_unsupported_dialog_btn")
            ) {
                Text("Change Address / Pincode", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_unsupported_dialog_btn")
            ) {
                Text("Close", color = Color(0xFF64748B))
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Doorstep Service Unsupported",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = BrandDarkNavy
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "As per policy, doorstep repair bookings are restricted to authorized service zones configured in the Admin Panel.",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFEF2F2),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFECACA)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Detected Pincode: $detectedPincode",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF991B1B),
                            fontSize = 12.sp
                        )
                        if (detectedArea.isNotBlank()) {
                            Text(
                                text = detectedArea,
                                color = Color(0xFFB91C1C),
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                if (authorizedHubs.isNotEmpty()) {
                    Text(
                        text = "Authorized Doorstep Hubs:",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = BrandDarkNavy
                    )
                    Text(
                        text = authorizedHubs.take(4).joinToString("\n") { "• $it" },
                        fontSize = 11.sp,
                        color = Color(0xFF166534),
                        lineHeight = 16.sp
                    )
                }
            }
        }
    )
}
