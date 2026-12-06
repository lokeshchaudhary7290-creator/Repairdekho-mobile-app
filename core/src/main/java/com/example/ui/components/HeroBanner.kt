package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.R
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.RepairDekhoOrange
import kotlinx.coroutines.delay

data class BannerSlideData(
    val imageRes: Int,
    val title: String,
    val highlightWord: String,
    val subtitle: String,
    val tagText: String,
    val badgeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val badgeColor: Color
)

@Composable
fun HeroBanner(
    onBannerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slides = remember {
        listOf(
            BannerSlideData(
                imageRes = R.drawable.img_hero_banner1,
                title = "Doorstep Gadget",
                highlightWord = "Repair in 60 Mins",
                subtitle = "Certified technician visits your home or office with original parts",
                tagText = "ZERO DATA RISK",
                badgeIcon = Icons.Default.Security,
                badgeColor = Color(0xFF16A34A)
            ),
            BannerSlideData(
                imageRes = R.drawable.img_hero_banner2,
                title = "Original Screen &",
                highlightWord = "Battery Replacement",
                subtitle = "Precision toolkit, OLED quality testing & instant diagnostic",
                tagText = "OEM GENUINE",
                badgeIcon = Icons.Default.CheckCircle,
                badgeColor = Color(0xFF2563EB)
            ),
            BannerSlideData(
                imageRes = R.drawable.img_hero_banner3,
                title = "6 Months Assured",
                highlightWord = "Repair Warranty",
                subtitle = "Over 10,000+ happy customers served across Delhi NCR hubs",
                tagText = "4.9 ★ RATED",
                badgeIcon = Icons.Default.Star,
                badgeColor = Color(0xFFEAB308)
            ),
            BannerSlideData(
                imageRes = R.drawable.img_hero_banner4,
                title = "Express Doorstep",
                highlightWord = "Service Rider",
                subtitle = "Fast dispatch with all spare parts in protective transit cases",
                tagText = "RAPID DISPATCH",
                badgeIcon = Icons.Default.Speed,
                badgeColor = Color(0xFFFF5200)
            )
        )
    }

    var activeIndex by remember { mutableIntStateOf(0) }

    // Auto-advance carousel every 4 seconds
    LaunchedEffect(activeIndex) {
        delay(4000)
        activeIndex = (activeIndex + 1) % slides.size
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                .clickable { onBannerClick() }
                .testTag("hero_banner_card"),
            color = Color(0xFF0F172A),
            shadowElevation = 3.dp
        ) {
            AnimatedContent(
                targetState = activeIndex,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "banner_slide"
            ) { targetIndex ->
                val slide = slides[targetIndex]

                Box(modifier = Modifier.fillMaxSize()) {
                    // Real Photorealistic Image Background
                    Image(
                        painter = painterResource(id = slide.imageRes),
                        contentDescription = slide.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // Cinematic Gradient Overlay to ensure crisp readability
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x20000000),
                                        Color(0x800F172A),
                                        Color(0xEE0B1120)
                                    )
                                )
                            )
                    )

                    // Content on top of banner image
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Row: Tag badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xCC000000),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x40FFFFFF))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = slide.badgeIcon,
                                        contentDescription = null,
                                        tint = slide.badgeColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = slide.tagText,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }

                            // Slide indicator counter
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x99000000)
                            ) {
                                Text(
                                    text = "${targetIndex + 1}/${slides.size}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Bottom Text and CTA
                        Column {
                            Text(
                                text = slide.title,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 20.sp
                            )
                            Text(
                                text = slide.highlightWord,
                                color = RepairDekhoOrange,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 22.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = slide.subtitle,
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.sp,
                                maxLines = 1,
                                fontWeight = FontWeight.Normal
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Book Doorstep Service",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = RepairDekhoOrange,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Interactive Dot Indicators
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            slides.indices.forEach { index ->
                val isSelected = index == activeIndex
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (isSelected) 18.dp else 6.dp, 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            color = if (isSelected) RepairDekhoOrange else Color(0xFFCBD5E1)
                        )
                        .clickable { activeIndex = index }
                )
            }
        }
    }
}
