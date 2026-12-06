package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.core.R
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
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.RepairDekhoOrange

@Composable
fun HomeHeader(
    selectedCity: String = "Delhi NCR",
    onCityClick: () -> Unit = {},
    onSupportClick: () -> Unit,
    onOffersClick: () -> Unit,
    onMenuClick: () -> Unit = onSupportClick,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.White,
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Left: Hamburger Menu
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .testTag("menu_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Menu,
                    contentDescription = "Menu",
                    tint = BrandDarkNavy,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Center: Enlarged Brand Logo (No Delhi NCR line, centered)
            Image(
                painter = painterResource(id = R.drawable.img_logo_horizontal),
                contentDescription = "RepairDekho",
                modifier = Modifier
                    .align(Alignment.Center)
                    .height(35.dp)
                    .width(185.dp),
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center
            )

            // Right: Support & Offers Actions
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Support Icon + Text
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSupportClick() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("support_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Headphones,
                        contentDescription = "Support",
                        tint = BrandDarkNavy,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Support",
                        color = BrandDarkNavy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Offers Icon + Badge + Text
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOffersClick() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("offers_button")
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Default.CardGiftcard,
                            contentDescription = "Offers",
                            tint = BrandDarkNavy,
                            modifier = Modifier.size(22.dp)
                        )
                        // Badge with number 2
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(14.dp)
                                .background(RepairDekhoOrange, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "2",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "Offers",
                        color = BrandDarkNavy,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
