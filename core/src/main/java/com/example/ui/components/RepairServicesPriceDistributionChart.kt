package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RepairIssueItem
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.RepairDekhoOrange

/**
 * Custom native Jetpack Compose bar chart visualizing the price distribution
 * of current repair services in the Admin Dashboard.
 * Groups services into distinct price tiers with animated bars and breakdown stats.
 */
data class PriceBucket(
    val label: String,
    val rangeText: String,
    val minCost: Int,
    val maxCost: Int,
    val services: List<RepairIssueItem>,
    val barColor: Color
)

@Composable
fun RepairServicesPriceDistributionChart(
    services: List<RepairIssueItem>,
    modifier: Modifier = Modifier
) {
    if (services.isEmpty()) return

    val activeServices = remember(services) { services.filter { it.isActive } }
    val displayServices = if (activeServices.isNotEmpty()) activeServices else services

    // Buckets
    val buckets = remember(displayServices) {
        listOf(
            PriceBucket(
                label = "Budget",
                rangeText = "< ₹1,000",
                minCost = 0,
                maxCost = 999,
                services = displayServices.filter { it.estimatedCost < 1000 },
                barColor = Color(0xFF10B981) // Emerald Green
            ),
            PriceBucket(
                label = "Mid-Tier",
                rangeText = "₹1k - ₹1.8k",
                minCost = 1000,
                maxCost = 1799,
                services = displayServices.filter { it.estimatedCost in 1000..1799 },
                barColor = BrandBlue // Royal Blue
            ),
            PriceBucket(
                label = "Premium",
                rangeText = "₹1.8k - ₹2.5k",
                minCost = 1800,
                maxCost = 2499,
                services = displayServices.filter { it.estimatedCost in 1800..2499 },
                barColor = RepairDekhoOrange // Vivid Orange
            ),
            PriceBucket(
                label = "Flagship",
                rangeText = "₹2.5k+",
                minCost = 2500,
                maxCost = Int.MAX_VALUE,
                services = displayServices.filter { it.estimatedCost >= 2500 },
                barColor = Color(0xFF8B5CF6) // Purple
            )
        )
    }

    val maxCount = remember(buckets) {
        buckets.maxOfOrNull { it.services.size }?.coerceAtLeast(1) ?: 1
    }

    val avgCost = remember(displayServices) {
        if (displayServices.isNotEmpty()) displayServices.sumOf { it.estimatedCost } / displayServices.size else 0
    }
    val minCost = remember(displayServices) {
        displayServices.minOfOrNull { it.estimatedCost } ?: 0
    }
    val maxCost = remember(displayServices) {
        displayServices.maxOfOrNull { it.estimatedCost } ?: 0
    }

    var selectedBucketIndex by remember { mutableStateOf<Int?>(null) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("repair_services_price_distribution_chart")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color(0xFFEFF6FF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = "Price Distribution",
                            tint = BrandBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Repair Rates Price Distribution",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = BrandDarkNavy
                        )
                        Text(
                            text = "Distribution across ${displayServices.size} repair fixes in database",
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFF1F5F9)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.TrendingUp, null, tint = BrandGreen, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Avg ₹$avgCost",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandDarkNavy
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Key Price Summary Metric Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Text("Min Fix", fontSize = 9.sp, color = Color(0xFF64748B))
                        Text("₹$minCost", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandGreen)
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Text("Average", fontSize = 9.sp, color = Color(0xFF64748B))
                        Text("₹$avgCost", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Text("Max Fix", fontSize = 9.sp, color = Color(0xFF64748B))
                        Text("₹$maxCost", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RepairDekhoOrange)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bar Chart Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .background(Color(0xFFFAFAFA), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    buckets.forEachIndexed { index, bucket ->
                        val isSelected = selectedBucketIndex == index
                        val ratio = if (maxCount > 0) bucket.services.size.toFloat() / maxCount.toFloat() else 0f
                        val animatedRatio by animateFloatAsState(
                            targetValue = ratio,
                            animationSpec = tween(durationMillis = 500),
                            label = "bar_ratio"
                        )
                        val barHeight = (80 * animatedRatio).coerceAtLeast(8f).dp

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    selectedBucketIndex = if (selectedBucketIndex == index) null else index
                                }
                                .padding(horizontal = 4.dp)
                                .testTag("price_bar_$index")
                        ) {
                            // Count Label above bar
                            Text(
                                text = "${bucket.services.size}",
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                color = if (isSelected) bucket.barColor else Color(0xFF475569)
                            )

                            Spacer(modifier = Modifier.height(3.dp))

                            // Vertical Bar
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(barHeight)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                bucket.barColor,
                                                bucket.barColor.copy(alpha = if (isSelected) 0.9f else 0.65f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 0.dp,
                                        color = if (isSelected) BrandDarkNavy else Color.Transparent,
                                        shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                    )
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Range label below bar
                            Text(
                                text = bucket.rangeText,
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) BrandDarkNavy else Color(0xFF64748B),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = bucket.label,
                                fontSize = 8.sp,
                                color = Color(0xFF94A3B8),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Detailed Services in Selected Tier Preview
            selectedBucketIndex?.let { index ->
                val selected = buckets.getOrNull(index)
                if (selected != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = selected.barColor.copy(alpha = 0.08f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, selected.barColor.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selected.label} Services (${selected.rangeText})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = BrandDarkNavy
                                )
                                Text(
                                    text = "${selected.services.size} items",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = selected.barColor
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            if (selected.services.isEmpty()) {
                                Text(
                                    text = "No repair services in this price tier.",
                                    fontSize = 10.sp,
                                    color = Color(0xFF64748B)
                                )
                            } else {
                                selected.services.forEach { s ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "• ${s.title}",
                                            fontSize = 10.sp,
                                            color = Color(0xFF334155),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "₹${s.estimatedCost}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandDarkNavy
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
