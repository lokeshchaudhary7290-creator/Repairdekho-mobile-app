package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.R
import com.example.data.model.DeviceModelItem
import com.example.data.model.DeviceType

@Composable
fun DeviceCategoryImage(
    deviceType: DeviceType,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val imageRes = when (deviceType) {
        DeviceType.PHONE -> R.drawable.img_device_phone
        DeviceType.TABLET -> R.drawable.img_device_tablet
        DeviceType.IPAD -> R.drawable.img_device_ipad
        DeviceType.APPLE_WATCH -> R.drawable.img_device_watch
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = deviceType.label,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun DeviceModelVisual(
    model: DeviceModelItem,
    modifier: Modifier = Modifier,
    width: Dp = 56.dp,
    height: Dp = 74.dp
) {
    val imageRes = when (model.deviceType) {
        DeviceType.PHONE -> R.drawable.img_real_phone_flagship
        DeviceType.TABLET -> R.drawable.img_device_tablet
        DeviceType.IPAD -> R.drawable.img_device_ipad
        DeviceType.APPLE_WATCH -> R.drawable.img_device_watch
    }

    Surface(
        modifier = modifier
            .width(width)
            .height(height),
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = "${model.name} photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
