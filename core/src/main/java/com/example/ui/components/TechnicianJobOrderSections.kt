package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.model.BookingStatus
import com.example.data.model.RepairBooking
import com.example.data.repository.BookingSyncRepository
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandLightBlue
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange

private val OrderEmerald = Color(0xFF059669)
private val OrderEmeraldDark = Color(0xFF064E3B)

fun isAccessoriesOrder(booking: RepairBooking): Boolean {
    return booking.brandName.equals("Genuine Accessories", ignoreCase = true) ||
        (booking.selectedAccessories.isNotEmpty() && booking.selectedIssues.isEmpty() && !booking.isInspectionOnly) ||
        booking.issuesDetails.contains("Accessories Ordered:", ignoreCase = true) ||
        booking.customerNote.contains("Accessories delivery:", ignoreCase = true) ||
        booking.issuesSummary.contains("Accessories", ignoreCase = true)
}

fun extractOrderedAccessories(booking: RepairBooking): List<String> {
    if (booking.selectedAccessories.isNotEmpty()) {
        return booking.selectedAccessories
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    return BookingSyncRepository.extractAccessoriesFromLegacyText(
        issuesDetails = booking.issuesDetails,
        customerNote = booking.customerNote
    )
}

fun buildTechnicianJobSummaryLine(booking: RepairBooking): String {
    if (isAccessoriesOrder(booking)) {
        val items = extractOrderedAccessories(booking)
        return if (items.isNotEmpty()) {
            "Accessories: ${items.joinToString(", ")}"
        } else {
            "Accessories Order (${booking.deviceModelName})"
        }
    }
    if (booking.isInspectionOnly) {
        return "Service: Doorstep Diagnostic Inspection"
    }
    if (booking.selectedIssues.isNotEmpty()) {
        return "Services: ${booking.selectedIssues.joinToString(", ") { it.title }}"
    }
    if (booking.issuesSummary.isNotBlank()) {
        return "Services: ${booking.issuesSummary}"
    }
    if (booking.issuesDetails.isNotBlank()) {
        return "Details: ${booking.issuesDetails}"
    }
    return "Doorstep Repair Service"
}

@Composable
fun TechnicianBookedOrderSection(
    booking: RepairBooking,
    modifier: Modifier = Modifier
) {
    val accessoriesOrder = isAccessoriesOrder(booking)
    val orderedAccessories = extractOrderedAccessories(booking)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tech_booked_services_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (accessoriesOrder) Icons.Default.ShoppingBag else Icons.Default.Build,
                        contentDescription = null,
                        tint = if (accessoriesOrder) Color(0xFF4338CA) else OrderEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            accessoriesOrder -> "Accessories Ordered (${orderedAccessories.size.coerceAtLeast(1)})"
                            booking.isInspectionOnly -> "Booked Service (Inspection)"
                            booking.selectedIssues.isNotEmpty() -> "Booked Services (${booking.selectedIssues.size})"
                            else -> "Booked Service"
                        },
                        color = BrandDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                val badgeText = when {
                    accessoriesOrder -> "Accessories"
                    booking.isInspectionOnly -> "Inspection"
                    booking.warrantyMonths > 0 -> "${booking.warrantyMonths}M Warranty"
                    else -> "Doorstep"
                }
                val badgeBg = when {
                    accessoriesOrder -> Color(0xFFEEF2FF)
                    booking.isInspectionOnly -> BrandLightBlue
                    else -> Color(0xFFECFDF5)
                }
                val badgeFg = when {
                    accessoriesOrder -> Color(0xFF4338CA)
                    booking.isInspectionOnly -> BrandBlue
                    else -> OrderEmeraldDark
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeText,
                        color = badgeFg,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            when {
                accessoriesOrder && orderedAccessories.isNotEmpty() -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("tech_selected_accessories_card")
                    ) {
                        orderedAccessories.forEach { itemName ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE0E7FF)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF4338CA),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = itemName,
                                        color = BrandDarkNavy,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                booking.isInspectionOnly -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Doorstep Diagnostic Inspection",
                                    color = BrandDarkNavy,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Full hardware check & exact estimate before repair",
                                    color = Color(0xFF64748B),
                                    fontSize = 10.5.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "₹${booking.totalAmount}",
                                color = RepairDekhoOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                booking.selectedIssues.isNotEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        booking.selectedIssues.forEach { issue ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = BrandGreen,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = issue.title,
                                                color = BrandDarkNavy,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${issue.warrantyText} • ${issue.turnaroundMinutes} mins",
                                                color = OrderEmerald,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    if (issue.estimatedCost > 0) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "₹${issue.estimatedCost}",
                                            color = RepairDekhoOrange,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = booking.issuesSummary.ifBlank {
                                    booking.issuesDetails.ifBlank { "Doorstep Repair Service" }
                                },
                                color = BrandDarkNavy,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "₹${booking.totalAmount}",
                                color = RepairDekhoOrange,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TechnicianCustomerRequirementsSection(
    booking: RepairBooking,
    modifier: Modifier = Modifier
) {
    val accessoriesOrder = isAccessoriesOrder(booking)
    val hasDetails = booking.issuesDetails.isNotBlank()
    val hasNote = booking.customerNote.isNotBlank()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tech_customer_requirements_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Notes,
                    contentDescription = null,
                    tint = Color(0xFFB45309),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Customer Notes & Requirements",
                    color = BrandDarkNavy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RequirementMetaChip(
                    label = "Mode: ${booking.paymentMethod}",
                    containerColor = Color(0xFFEFF6FF),
                    contentColor = BrandBlue
                )
                if (booking.paymentReference.isNotBlank()) {
                    RequirementMetaChip(
                        label = "Ref: ${booking.paymentReference}",
                        containerColor = Color(0xFFECFDF5),
                        contentColor = OrderEmeraldDark
                    )
                }
                if (booking.alternatePhone.isNotBlank()) {
                    RequirementMetaChip(
                        label = "Alt: ${booking.alternatePhone}",
                        containerColor = Color(0xFFF1F5F9),
                        contentColor = BrandDarkNavy
                    )
                }
            }

            if (hasDetails) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF0FDF4),
                    border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tech_issues_details_box")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (accessoriesOrder) "Order & Demand Details" else "Customer Fault / Service Details",
                            color = Color(0xFF166534),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = booking.issuesDetails,
                            color = Color(0xFF14532D),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (hasNote) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tech_customer_note_box")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Customer Note / Special Instructions",
                            color = Color(0xFF92400E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "\"${booking.customerNote}\"",
                            color = Color(0xFF78350F),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (!hasDetails && !hasNote) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("tech_no_customer_notes_hint")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "No extra fault notes or special instructions added by customer.",
                        color = Color(0xFF64748B),
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun RequirementMetaChip(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun TechnicianSelectedAccessoriesSection(
    booking: RepairBooking,
    modifier: Modifier = Modifier
) {
    val selectedAccessories = extractOrderedAccessories(booking)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE0E7FF)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tech_selected_accessories_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ShoppingBag,
                        contentDescription = null,
                        tint = Color(0xFF4338CA),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Selected Accessories (${selectedAccessories.size})",
                        color = BrandDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFEEF2FF)
                ) {
                    Text(
                        text = if (selectedAccessories.isEmpty()) "None" else "Carry Along",
                        color = Color(0xFF4338CA),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (selectedAccessories.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("tech_no_accessories_hint")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "No extra accessories selected for this visit.",
                        color = Color(0xFF64748B),
                        fontSize = 11.5.sp
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    selectedAccessories.forEach { accessoryName ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFE0E7FF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF4338CA),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = accessoryName,
                                    color = BrandDarkNavy,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveJobDashboardSummaryCard(
    booking: RepairBooking,
    onOpenFullDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accessoriesOrder = isAccessoriesOrder(booking)
    val orderedAccessories = extractOrderedAccessories(booking)
    val primaryServiceText = when {
        accessoriesOrder && orderedAccessories.isNotEmpty() ->
            "Primary Order: ${orderedAccessories.first()}" +
                if (orderedAccessories.size > 1) " (+${orderedAccessories.size - 1} more)" else ""
        accessoriesOrder -> "Primary Order: Genuine Accessories (${booking.deviceModelName})"
        booking.isInspectionOnly -> "Primary Service: Doorstep Diagnostic Inspection"
        booking.selectedIssues.isNotEmpty() ->
            "Primary Service: ${booking.selectedIssues.first().title}" +
                if (booking.selectedIssues.size > 1) " (+${booking.selectedIssues.size - 1} more)" else ""
        booking.issuesSummary.isNotBlank() -> "Primary Service: ${booking.issuesSummary}"
        else -> "Primary Service: Doorstep Repair"
    }

    val importantNote = booking.customerNote.trim().ifBlank { booking.issuesDetails.trim() }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFECFDF5),
        border = BorderStroke(1.5.dp, Color(0xFF10B981)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("tech_active_job_summary_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = OrderEmeraldDark
                    ) {
                        Text(
                            text = "ACTIVE JOB",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(booking.status.colorHex).copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = booking.status.displayName,
                            color = Color(booking.status.colorHex),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (booking.lastSyncedAtMillis > 0L) Icons.Default.CloudDone else Icons.Default.OfflinePin,
                        contentDescription = null,
                        tint = OrderEmerald,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (booking.lastSyncedAtMillis > 0L) "Offline Ready" else "Queued",
                        color = OrderEmeraldDark,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = OrderEmeraldDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = booking.customerName,
                            color = BrandDarkNavy,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("tech_active_job_customer_name")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "• ₹${booking.totalAmount}",
                            color = RepairDekhoOrange,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = primaryServiceText,
                        color = OrderEmeraldDark,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("tech_active_job_primary_service")
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = Color(0xFF475569),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${booking.bookingId} • ${booking.deviceModelName} • ${booking.timeSlot}",
                            color = Color(0xFF334155),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onOpenFullDetails,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrderEmeraldDark,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("tech_active_job_open_details_btn")
                ) {
                    Text(
                        text = "View Details",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            if (importantNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFFBEB), RoundedCornerShape(7.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Special Note: $importantNote",
                        color = Color(0xFF92400E),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("tech_active_job_notes_preview")
                    )
                }
            }
        }
    }
}

private data class ServiceProgressStageStep(
    val stepNumber: Int,
    val shortLabel: String,
    val status: BookingStatus
)

private val ACTIVE_SERVICE_STAGES = listOf(
    ServiceProgressStageStep(1, "Scheduled", BookingStatus.SCHEDULED),
    ServiceProgressStageStep(2, "Assigned", BookingStatus.ASSIGNED),
    ServiceProgressStageStep(3, "En Route", BookingStatus.OUT_FOR_SERVICE),
    ServiceProgressStageStep(4, "Repairing", BookingStatus.IN_PROGRESS),
    ServiceProgressStageStep(5, "Done", BookingStatus.COMPLETED)
)

@Composable
fun ServiceCompletionProgressCard(
    status: BookingStatus,
    hasPendingOfflineSync: Boolean = false,
    cancellationReason: String? = null,
    modifier: Modifier = Modifier
) {
    val isCancelled = status == BookingStatus.CANCELLED
    val targetFraction = status.completionFraction()
    val animatedProgress = animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "service_completion_progress"
    ).value

    val targetAccent = when (status) {
        BookingStatus.SCHEDULED -> RepairDekhoOrange
        BookingStatus.ASSIGNED -> BrandBlue
        BookingStatus.OUT_FOR_SERVICE -> Color(0xFF7C3AED)
        BookingStatus.IN_PROGRESS -> Color(0xFFD97706)
        BookingStatus.COMPLETED -> OrderEmerald
        BookingStatus.CANCELLED -> BrandRed
    }
    val animatedAccent = animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 350),
        label = "service_completion_accent"
    ).value

    val stageHint = when (status) {
        BookingStatus.SCHEDULED -> "Step 1 of 5 • Booking confirmed; tap 'Start Visit' when departing"
        BookingStatus.ASSIGNED -> "Step 2 of 5 • Assigned to technician; tap 'Start Visit' when en route"
        BookingStatus.OUT_FOR_SERVICE -> "Step 3 of 5 • En route to customer doorstep; tap 'Start Repair' on arrival"
        BookingStatus.IN_PROGRESS -> "Step 4 of 5 • Repair in progress; verify 4-digit OTP after testing"
        BookingStatus.COMPLETED -> "Step 5 of 5 • Handover OTP verified and repair completed"
        BookingStatus.CANCELLED -> cancellationReason?.takeIf { it.isNotBlank() } ?: "This doorstep job was cancelled"
    }

    val currentStepNumber = status.stageStepNumber()
    val percentageLabel = if (isCancelled) "Cancelled" else "${status.completionPercentage()}%"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, animatedAccent.copy(alpha = 0.35f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("tech_job_progress_card")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.TrackChanges,
                        contentDescription = null,
                        tint = animatedAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Service Completion Progress",
                        color = BrandDarkNavy,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = animatedAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = percentageLabel,
                        color = animatedAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("tech_job_progress_percentage")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isCancelled) {
                        "Stage: Cancelled"
                    } else {
                        "Stage $currentStepNumber/5 • ${status.displayName}"
                    },
                    color = animatedAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tech_job_progress_stage_label")
                )

                if (hasPendingOfflineSync) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFFFEF3C7),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Pending Sync",
                                color = Color(0xFF92400E),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = animatedAccent,
                trackColor = if (isCancelled) Color(0xFFFEE2E2) else Color(0xFFE2E8F0),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .testTag("tech_job_progress_bar")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                ACTIVE_SERVICE_STAGES.forEach { step ->
                    val isDone = !isCancelled && currentStepNumber >= step.stepNumber
                    val isCurrent = !isCancelled && currentStepNumber == step.stepNumber
                    val stepCircleBg = when {
                        isCancelled -> Color(0xFFFEE2E2)
                        isDone -> animatedAccent
                        else -> Color(0xFFF1F5F9)
                    }
                    val stepBorder = when {
                        isCancelled -> Color(0xFFFCA5A5)
                        isCurrent -> animatedAccent
                        isDone -> animatedAccent
                        else -> Color(0xFFCBD5E1)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(22.dp)
                                .background(stepCircleBg, CircleShape)
                                .border(
                                    width = if (isCurrent) 2.dp else 1.dp,
                                    color = stepBorder,
                                    shape = CircleShape
                                )
                        ) {
                            if (isDone && step.stepNumber < currentStepNumber || status == BookingStatus.COMPLETED) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = step.shortLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Text(
                                    text = "${step.stepNumber}",
                                    color = when {
                                        isCancelled -> BrandRed
                                        isDone -> Color.White
                                        else -> Color(0xFF64748B)
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = step.shortLabel,
                            color = when {
                                isCurrent -> animatedAccent
                                isDone -> BrandDarkNavy
                                else -> Color(0xFF64748B)
                            },
                            fontSize = 9.5.sp,
                            fontWeight = if (isCurrent || isDone) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stageHint,
                color = Color(0xFF475569),
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
        }
    }
}
