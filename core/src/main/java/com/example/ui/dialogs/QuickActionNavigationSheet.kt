package com.example.ui.dialogs

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.R
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.RepairDekhoOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionNavigationSheet(
    selectedCity: String,
    onDismiss: () -> Unit,
    onBookRepair: () -> Unit,
    onViewMyRepairs: () -> Unit,
    onViewAccessories: () -> Unit,
    onOpenOffers: () -> Unit,
    onSelectCity: () -> Unit,
    onOpenProfile: () -> Unit,
    onBrowseServices: () -> Unit = {},
    onOpenBookRepairForm: () -> Unit = {},
    onOpenOrderTracker: () -> Unit = {}
) {
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .background(Color(0xFFCBD5E1), RoundedCornerShape(2.dp))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
        ) {
            // Header with Logo and Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_logo_horizontal),
                    contentDescription = "RepairDekho",
                    modifier = Modifier
                        .height(28.dp)
                        .width(150.dp),
                    contentScale = ContentScale.Fit
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("quick_menu_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = BrandDarkNavy)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Navigation actions
            QuickMenuItem(
                icon = Icons.Default.Build,
                iconColor = RepairDekhoOrange,
                title = "Book Doorstep Mobile Repair",
                subtitle = "Select device, issue, coupon, slot & payment in one flow",
                onClick = {
                    onDismiss()
                    onBookRepair()
                },
                testTag = "quick_menu_book_repair"
            )

            QuickMenuItem(
                icon = Icons.Default.Category,
                iconColor = Color(0xFF059669),
                title = "Services Catalog by Brand",
                subtitle = "Browse mobile fixes organized by brand & model",
                onClick = {
                    onDismiss()
                    onBrowseServices()
                },
                testTag = "quick_menu_services_catalog"
            )

            QuickMenuItem(
                icon = Icons.Default.TrackChanges,
                iconColor = Color(0xFF7C3AED),
                title = "Live Order Status Tracker",
                subtitle = "Track Requested, In Progress, Repaired & Delivered",
                onClick = {
                    onDismiss()
                    onOpenOrderTracker()
                },
                testTag = "quick_menu_order_tracker"
            )

            QuickMenuItem(
                icon = Icons.Default.Assignment,
                iconColor = BrandBlue,
                title = "My Repairs & Order Tracking",
                subtitle = "Track live technician status, invoices & warranty",
                onClick = {
                    onDismiss()
                    onViewMyRepairs()
                },
                testTag = "quick_menu_my_repairs"
            )

            QuickMenuItem(
                icon = Icons.Default.ShoppingBag,
                iconColor = Color(0xFF8B5CF6),
                title = "Genuine Accessories",
                subtitle = "Fast chargers, shockproof cases & lens protectors",
                onClick = {
                    onDismiss()
                    onViewAccessories()
                },
                testTag = "quick_menu_accessories"
            )

            QuickMenuItem(
                icon = Icons.Default.LocalOffer,
                iconColor = BrandGreen,
                title = "Exclusive Offers & Coupons",
                subtitle = "Use code REPAIR200 for flat ₹200 off",
                onClick = {
                    onDismiss()
                    onOpenOffers()
                },
                testTag = "quick_menu_offers"
            )

            QuickMenuItem(
                icon = Icons.Default.LocationOn,
                iconColor = Color(0xFFEF4444),
                title = "Service City",
                subtitle = "Current: $selectedCity (Doorstep coverage active)",
                onClick = {
                    onDismiss()
                    onSelectCity()
                },
                testTag = "quick_menu_city"
            )

            QuickMenuItem(
                icon = Icons.Default.SupportAgent,
                iconColor = Color(0xFF0EA5E9),
                title = "24/7 Helpline & Support",
                subtitle = "${com.example.util.SupportContacts.HELPLINE_NUMBER_DISPLAY} • Free repair consultation",
                onClick = {
                    onDismiss()
                    com.example.util.SupportContacts.openDialer(context)
                },
                testTag = "quick_menu_helpline"
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuickMenuItem(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(testTag),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(iconColor.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = BrandDarkNavy,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = Color(0xFF64748B),
                    fontSize = 11.sp
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = Color(0xFFCBD5E1),
                modifier = Modifier.size(12.dp)
            )
        }
    }
}
