package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.MobileRepairOrderWithHistory
import com.example.data.local.entity.RepairOrderStatusHistoryEntity
import com.example.data.model.SimpleRepairOrderStatus
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.RepairDekhoOrangeLight
import com.example.ui.theme.ScreenBackground
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Simple Status Tracking View for user repair orders showing the current status
 * (Requested, In Progress, Repaired, Delivered) backed by Room state-change history.
 */
@Composable
fun RepairOrderStatusScreen(
    orders: List<MobileRepairOrderWithHistory>,
    onUpdateOrderStatus: (orderId: String, nextStatus: SimpleRepairOrderStatus, note: String) -> Unit,
    onBookNewRepairClick: () -> Unit,
    onBackClick: () -> Unit,
    allowStageTransition: Boolean = false,
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBackClick()
    }

    var selectedFilter by rememberSaveable { mutableStateOf("ALL") }

    val filteredOrders = remember(orders, selectedFilter) {
        if (selectedFilter == "ALL") {
            orders
        } else {
            orders.filter {
                SimpleRepairOrderStatus.fromLabel(it.order.status).name == selectedFilter
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("order_status_tracking_screen"),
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
                            .testTag("order_status_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Order Status Tracker",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Requested • In Progress • Repaired • Delivered",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onBookNewRepairClick,
                        border = BorderStroke(1.dp, RepairDekhoOrange),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("order_status_new_booking_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New Booking",
                            tint = RepairDekhoOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Book",
                            color = RepairDekhoOrange,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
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
                    .testTag("order_status_list"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "filter_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("order_status_filter_row")
                    ) {
                        item(key = "ALL") {
                            FilterChip(
                                selected = selectedFilter == "ALL",
                                onClick = { selectedFilter = "ALL" },
                                label = {
                                    Text(
                                        text = "All (${orders.size})",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandDarkNavy,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("order_status_filter_chip_ALL")
                            )
                        }
                        items(SimpleRepairOrderStatus.activeStages, key = { it.name }) { stage ->
                            val count = orders.count {
                                SimpleRepairOrderStatus.fromLabel(it.order.status) == stage
                            }
                            FilterChip(
                                selected = selectedFilter == stage.name,
                                onClick = { selectedFilter = stage.name },
                                label = {
                                    Text(
                                        text = "${stage.label} ($count)",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(stage.colorHex),
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("order_status_filter_chip_${stage.name}")
                            )
                        }
                    }
                }

                if (filteredOrders.isEmpty()) {
                    item(key = "empty_orders") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("order_status_empty_state")
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .background(RepairDekhoOrangeLight, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneAndroid,
                                        contentDescription = null,
                                        tint = RepairDekhoOrange,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No Repair Orders in This Stage",
                                    color = BrandDarkNavy,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Book a mobile repair service to track every status update stored in Room.",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = onBookNewRepairClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("order_status_empty_book_btn")
                                ) {
                                    Text("Book Mobile Repair", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(filteredOrders, key = { it.order.orderId }) { bundle ->
                        RepairOrderStatusCard(
                            bundle = bundle,
                            allowStageTransition = allowStageTransition,
                            onUpdateStatus = { nextStatus, note ->
                                onUpdateOrderStatus(bundle.order.orderId, nextStatus, note)
                            }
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

@Composable
private fun RepairOrderStatusCard(
    bundle: MobileRepairOrderWithHistory,
    allowStageTransition: Boolean,
    onUpdateStatus: (SimpleRepairOrderStatus, String) -> Unit
) {
    val order = bundle.order
    val currentStage = SimpleRepairOrderStatus.fromLabel(order.status)
    val nextStage = currentStage.nextStage()
    val sortedHistory = remember(bundle.statusHistory) {
        bundle.statusHistory.sortedBy { it.changedAtMillis }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderSubtle),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_status_card_${order.orderId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: Order ID + Brand/Model + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.orderId,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${order.deviceBrand} ${order.deviceModel}",
                        color = BrandDarkNavy,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(currentStage.colorHex).copy(alpha = 0.14f),
                    modifier = Modifier.testTag("order_status_badge_${order.orderId}")
                ) {
                    Text(
                        text = currentStage.label,
                        color = Color(currentStage.colorHex),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = order.issueDescription,
                color = Color(0xFF334155),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Appointment: ${order.preferredAppointmentTime}",
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // 4-Stage Visual Progress Stepper
            SimpleOrderStatusStepper(
                currentStage = currentStage,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_status_stepper_${order.orderId}")
            )

            // Quick Stage Update CTA (staff/dispatch only) or Read-Only Live Sync Pill (customer)
            if (allowStageTransition && nextStage != null) {
                Button(
                    onClick = {
                        onUpdateStatus(
                            nextStage,
                            "Order moved to ${nextStage.label}"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(nextStage.colorHex)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("order_status_advance_btn_${order.orderId}")
                ) {
                    Text(
                        text = "Mark as ${nextStage.label}",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (!allowStageTransition) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_status_readonly_info_${order.orderId}")
                ) {
                    Text(
                        text = if (currentStage == SimpleRepairOrderStatus.DELIVERED) {
                            "Order completed & delivered • Updated automatically from Technician & Dispatch"
                        } else {
                            "Live status updates automatically from Technician & Dispatch"
                        },
                        color = Color(0xFF475569),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            // Room State-Change Log
            if (sortedHistory.isNotEmpty()) {
                HorizontalDivider(color = BorderSubtle)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = BrandDarkNavy,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Room State Change Log (${sortedHistory.size})",
                        color = BrandDarkNavy,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("order_status_history_${order.orderId}")
                ) {
                    sortedHistory.forEach { event ->
                        StatusHistoryRow(event = event)
                    }
                }
            }
        }
    }
}

@Composable
fun SimpleOrderStatusStepper(
    currentStage: SimpleRepairOrderStatus,
    modifier: Modifier = Modifier
) {
    val stages = SimpleRepairOrderStatus.activeStages
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            stages.forEachIndexed { idx, stage ->
                val isReached = currentStage != SimpleRepairOrderStatus.CANCELLED &&
                    currentStage.stepNumber >= stage.stepNumber
                val isCurrent = currentStage == stage
                val circleColor = when {
                    isCurrent -> Color(stage.colorHex)
                    isReached -> BrandGreen
                    else -> Color(0xFFCBD5E1)
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(circleColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isReached) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "${stage.label} completed",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        } else {
                            Text(
                                text = "${idx + 1}",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stage.label,
                        color = if (isReached) BrandDarkNavy else TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusHistoryRow(event: RepairOrderStatusHistoryEntity) {
    val formatter = remember {
        SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault())
    }
    val stageColor = Color(SimpleRepairOrderStatus.fromLabel(event.newStatus).colorHex)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(8.dp)
                .background(stageColor, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (event.previousStatus.isNotBlank()) {
                        "${event.previousStatus} → ${event.newStatus}"
                    } else {
                        event.newStatus
                    },
                    color = BrandDarkNavy,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatter.format(Date(event.changedAtMillis)),
                    color = TextSecondary,
                    fontSize = 10.sp
                )
            }
            if (event.statusNote.isNotBlank()) {
                Text(
                    text = event.statusNote,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
        }
    }
}
