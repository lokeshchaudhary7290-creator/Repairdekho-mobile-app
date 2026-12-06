package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AssociatedServiceItem
import com.example.data.model.CustomerReviewItem
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceRepairWikiInfo
import com.example.ui.dialogs.WriteReviewModal
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.RepairDekhoOrange

@Composable
fun ModelSpecificReviewsSection(
    model: DeviceModelItem,
    wikiInfo: DeviceRepairWikiInfo,
    reviews: List<CustomerReviewItem>,
    onUpvoteReview: (String) -> Unit,
    onSubmitReview: (name: String, location: String, modelName: String, serviceTitle: String, rating: Int, text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isFaqExpanded by remember { mutableStateOf(false) }
    var selectedServiceFilter by remember(model.id) { mutableStateOf("All Fixes") }
    var showWriteReviewModal by remember { mutableStateOf(false) }

    val serviceFilters = listOf("All Fixes", "Screen", "Battery", "Camera", "Port")

    val modelReviews = remember(reviews, model.id, model.name, selectedServiceFilter) {
        val cleanModelName = model.name.trim()
        val forThisModel = reviews.filter {
            it.deviceModelId == model.id || it.deviceModelName.trim().equals(cleanModelName, ignoreCase = true)
        }
        when (selectedServiceFilter) {
            "Screen" -> forThisModel.filter {
                it.serviceId.contains("screen", ignoreCase = true) ||
                    it.serviceTitle.contains("screen", ignoreCase = true) ||
                    it.serviceTitle.contains("display", ignoreCase = true)
            }
            "Battery" -> forThisModel.filter {
                it.serviceId.contains("battery", ignoreCase = true) ||
                    it.serviceTitle.contains("battery", ignoreCase = true)
            }
            "Camera" -> forThisModel.filter {
                it.serviceId.contains("camera", ignoreCase = true) ||
                    it.serviceTitle.contains("camera", ignoreCase = true) ||
                    it.serviceTitle.contains("lens", ignoreCase = true)
            }
            "Port" -> forThisModel.filter {
                it.serviceId.contains("charging", ignoreCase = true) ||
                    it.serviceTitle.contains("port", ignoreCase = true) ||
                    it.serviceTitle.contains("charging", ignoreCase = true) ||
                    it.serviceTitle.contains("usb", ignoreCase = true) ||
                    it.serviceTitle.contains("lightning", ignoreCase = true)
            }
            else -> forThisModel
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("model_specific_reviews_section_${model.id}")
    ) {
        // 1. Wikipedia & AI Knowledge Encyclopedia Card (Infobox & Search Authority)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF0F172A)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = "Wikipedia Encyclopedia",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Wikipedia & AI Knowledge",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFEFF6FF)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI SEO Schema",
                                    tint = BrandBlue,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Google AI Schema",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandBlue
                                )
                            }
                        }
                    }

                    // Model rating
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${wikiInfo.aggregateRating} ★",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandDarkNavy
                        )
                        Text(
                            text = " (${wikiInfo.totalReviewsCount}+)",
                            fontSize = 10.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${model.name} Repairability & Diagnostic Specs",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandDarkNavy
                )
                Text(
                    text = "Structured hardware specifications and doorstep calibration protocols",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Wikipedia Style Infobox Table
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF8FAFC),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        WikiSpecRow(label = "Repairability Index", value = wikiInfo.repairabilityScore, isHighlight = true)
                        WikiSpecRow(label = "Display Tech", value = wikiInfo.displayTech)
                        WikiSpecRow(label = "Battery System", value = wikiInfo.batteryTech)
                        WikiSpecRow(label = "OEM Standard", value = wikiInfo.oemStandardCertification)
                        WikiSpecRow(label = "Turnaround", value = wikiInfo.turnaroundAvg)
                        WikiSpecRow(label = "Doorstep Warranty", value = wikiInfo.warrantyTerms)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Encyclopedic Summary Article
                Text(
                    text = wikiInfo.summaryArticle,
                    fontSize = 12.sp,
                    color = Color(0xFF334155),
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Expandable AI Diagnostic FAQ (Schema.org AggregateRating)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isFaqExpanded = !isFaqExpanded }
                        .testTag("toggle_model_faq_${model.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AI Search Diagnostic Q&A Schema (${wikiInfo.seoAiKnowledgeSnippets.size})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BrandDarkNavy
                            )
                        }
                        Icon(
                            imageVector = if (isFaqExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = Color(0xFF64748B),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = isFaqExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        wikiInfo.seoAiKnowledgeSnippets.forEach { faq ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White,
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Q: ${faq.question}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandBlue
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "A: ${faq.answer}",
                                        fontSize = 11.sp,
                                        color = Color(0xFF475569),
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Model-Specific Customer Reviews Header & Filters
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Verified Reviews for ${model.name}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFFECFDF5)
                            ) {
                                Text(
                                    text = "Doorstep Tested",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandGreen,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Customer experiences specifically for ${model.name} fixes",
                            fontSize = 11.sp,
                            color = Color(0xFF64748B)
                        )
                    }

                    Button(
                        onClick = { showWriteReviewModal = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RepairDekhoOrange),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("write_review_model_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Review", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Service Filter Chips for this model
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(serviceFilters) { filter ->
                        val isSelected = selectedServiceFilter == filter
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) BrandDarkNavy else Color(0xFFF1F5F9),
                            border = if (isSelected) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier
                                .clickable { selectedServiceFilter = filter }
                                .testTag("model_review_filter_$filter")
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

                Spacer(modifier = Modifier.height(12.dp))

                // Model Reviews Carousel or Clear Empty State
                if (modelReviews.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("model_reviews_empty_state")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (selectedServiceFilter == "All Fixes") {
                                    "No verified customer reviews for ${model.name} yet."
                                } else {
                                    "No verified $selectedServiceFilter reviews for ${model.name} yet."
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandDarkNavy
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (selectedServiceFilter != "All Fixes") {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFEFF6FF),
                                        modifier = Modifier
                                            .clickable { selectedServiceFilter = "All Fixes" }
                                            .testTag("reset_model_review_filter_btn")
                                    ) {
                                        Text(
                                            text = "Show All Fixes",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandBlue,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFFF2EB),
                                    modifier = Modifier
                                        .clickable { showWriteReviewModal = true }
                                        .testTag("empty_state_write_review_btn")
                                ) {
                                    Text(
                                        text = "Be First to Review",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RepairDekhoOrange,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(modelReviews, key = { it.id }) { review ->
                            ReviewCard(
                                review = review,
                                onUpvote = { onUpvoteReview(review.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showWriteReviewModal) {
        val defaultServiceForFilter = when (selectedServiceFilter) {
            "Battery" -> "Certified High-Health Battery Replacement"
            "Camera" -> "Rear Camera Module & Optical Lens Repair"
            "Port" -> "Original USB Type-C / Lightning Port Repair"
            else -> "OLED Screen & Display Replacement"
        }
        WriteReviewModal(
            defaultModelName = model.name,
            defaultServiceTitle = defaultServiceForFilter,
            onSubmit = { name, location, modelName, serviceTitle, rating, text ->
                onSubmitReview(name, location, modelName, serviceTitle, rating, text)
                showWriteReviewModal = false
            },
            onDismiss = { showWriteReviewModal = false }
        )
    }
}

@Composable
fun WikiSpecRow(
    label: String,
    value: String,
    isHighlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF475569),
            modifier = Modifier.width(110.dp)
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = if (isHighlight) FontWeight.ExtraBold else FontWeight.Normal,
            color = if (isHighlight) BrandGreen else BrandDarkNavy,
            modifier = Modifier.weight(1f)
        )
    }
}
