package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.CustomerReviewItem
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.RepairDekhoOrange
import com.example.ui.theme.repairDekhoTextFieldColors

@Composable
fun AdminReviewsTab(
    reviews: List<CustomerReviewItem>,
    onDeleteReview: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var reviewToDelete by remember { mutableStateOf<CustomerReviewItem?>(null) }

    val filters = listOf("All", "5 Star", "Screen", "Battery", "Camera", "Delhi NCR", "Gurugram", "Noida")

    val filteredReviews = remember(reviews, searchQuery, selectedFilter) {
        reviews.filter { review ->
            val matchesSearch = searchQuery.isBlank() ||
                    review.customerName.contains(searchQuery, ignoreCase = true) ||
                    review.deviceModelName.contains(searchQuery, ignoreCase = true) ||
                    review.location.contains(searchQuery, ignoreCase = true) ||
                    review.reviewText.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedFilter) {
                "5 Star" -> review.rating == 5
                "Screen" -> review.serviceTitle.contains("screen", ignoreCase = true) || review.serviceId.contains("screen", ignoreCase = true)
                "Battery" -> review.serviceTitle.contains("battery", ignoreCase = true) || review.serviceId.contains("battery", ignoreCase = true)
                "Camera" -> review.serviceTitle.contains("camera", ignoreCase = true) || review.serviceId.contains("camera", ignoreCase = true)
                "Delhi NCR" -> review.location.contains("Delhi", ignoreCase = true)
                "Gurugram" -> review.location.contains("Gurugram", ignoreCase = true)
                "Noida" -> review.location.contains("Noida", ignoreCase = true)
                else -> true
            }

            matchesSearch && matchesFilter
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
            .padding(14.dp)
            .testTag("admin_reviews_tab")
    ) {
        // Summary & Metric Cards
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFF1E293B), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.RateReview, null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Customer Reviews & Trust Audit", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Real-time Room DB moderation & SEO schema authority", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF1E293B)
                        ) {
                            Text(
                                text = "${reviews.size} Total Reviews",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF38BDF8),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Metrics Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricBadge(label = "Average Rating", value = "4.9 ★", valueColor = Color(0xFFF59E0B))
                        MetricBadge(label = "5-Star Ratio", value = "96.4%", valueColor = BrandGreen)
                        MetricBadge(label = "Verified Visits", value = "18,450+", valueColor = BrandBlue)
                        MetricBadge(label = "SEO Schema", value = "Indexed", valueColor = RepairDekhoOrange)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by Customer, Model, or City...") },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Color(0xFF64748B)) },
                colors = repairDekhoTextFieldColors(),
                textStyle = TextStyle(color = BrandDarkNavy, fontSize = 13.sp),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_review_search_input")
            )
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }

        // Filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { filter ->
                    val isSelected = selectedFilter == filter
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) BrandDarkNavy else Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) BrandDarkNavy else Color(0xFFE2E8F0)),
                        modifier = Modifier.clickable { selectedFilter = filter }
                    ) {
                        Text(
                            text = filter,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }

        // Reviews list
        items(filteredReviews) { review ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .testTag("admin_review_item_${review.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Top row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFFEFF6FF), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(review.customerName.take(1).uppercase(), fontWeight = FontWeight.Bold, color = BrandBlue, fontSize = 13.sp)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(review.customerName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrandDarkNavy)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(13.dp))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOn, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(10.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(review.location, fontSize = 10.sp, color = Color(0xFF64748B))
                                }
                            }
                        }

                        // Rating + Delete Action
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(review.rating) {
                                Icon(Icons.Default.Star, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(12.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = { reviewToDelete = review },
                                modifier = Modifier.size(28.dp).testTag("delete_review_${review.id}")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Review", tint = BrandRed, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Tags: Device + Service + Turnaround
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFF1F5F9)) {
                            Text("📱 ${review.deviceModelName}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BrandDarkNavy, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFEFF6FF)) {
                            Text(review.serviceTitle, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = BrandBlue, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFECFDF5)) {
                            Text("⏱️ ${review.turnaroundMinutes}m Doorstep", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BrandGreen, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "\"${review.reviewText}\"",
                        fontSize = 12.sp,
                        color = Color(0xFF334155),
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(review.dateText, fontSize = 10.sp, color = Color(0xFF94A3B8))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ThumbUp, null, tint = Color(0xFF64748B), modifier = Modifier.size(10.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("${review.helpfulCount} helpful votes", fontSize = 10.sp, color = Color(0xFF64748B))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(50.dp)) }
    }

    // Delete Confirmation Dialog
    reviewToDelete?.let { review ->
        AlertDialog(
            onDismissRequest = { reviewToDelete = null },
            title = { Text("Remove Review?", fontWeight = FontWeight.Bold, color = BrandDarkNavy) },
            text = { Text("Are you sure you want to permanently delete this customer review by ${review.customerName} for ${review.deviceModelName} from the Room database?", color = Color(0xFF475569)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteReview(review.id)
                        reviewToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("confirm_delete_review_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { reviewToDelete = null },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun MetricBadge(label: String, value: String, valueColor: Color) {
    Column {
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = valueColor)
        Text(label, fontSize = 9.sp, color = Color(0xFF94A3B8))
    }
}
