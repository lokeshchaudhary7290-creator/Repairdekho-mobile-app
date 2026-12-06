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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.theme.BrandDarkNavy
import com.example.ui.theme.RepairDekhoOrange

/**
 * Reusable Price Lock View:
 * Mandates Location Permission to view any service pricing.
 * When location is denied/missing, displays a Lock badge and "Tap to enable location" button.
 */
@Composable
fun LockedPriceView(
    actualPriceText: String,
    isLocationGranted: Boolean,
    onEnableLocationClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    fontSize: Int = 13,
    textColor: Color = RepairDekhoOrange
) {
    // Location lock removed per user request: prices are always fully unlocked and visible
    Text(
        text = actualPriceText,
        color = textColor,
        fontSize = fontSize.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = modifier
    )
}

/**
 * Notice banner suppressed as location lock requirement has been removed.
 */
@Composable
fun LocationRequiredPriceNoticeBanner(
    onEnableLocationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Suppressed per user request
}
