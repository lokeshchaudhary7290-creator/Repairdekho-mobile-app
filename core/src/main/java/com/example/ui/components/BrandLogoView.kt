package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BrandItem

@Composable
fun BrandLogoView(
    brand: BrandItem,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    when (brand.id.lowercase()) {
        "apple" -> {
            // Apple Official Black Badge with clean Apple Icon
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF000000)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "",
                    color = Color.White,
                    fontSize = (size.value * 0.58f).sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        "samsung" -> {
            // Samsung Official Deep Blue with crisp SAMSUNG lettering
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0C2074)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SAMSUNG",
                    color = Color.White,
                    fontSize = (size.value * 0.22f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    fontFamily = FontFamily.SansSerif
                )
            }
        }

        "oneplus" -> {
            // OnePlus Official Red Badge with White 1+
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFEB0028))
                    .border(1.dp, Color(0xFFB3001F), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "1+",
                    color = Color.White,
                    fontSize = (size.value * 0.45f).sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif
                )
            }
        }

        "xiaomi" -> {
            // Xiaomi Official Vibrant Orange Square with white 'mi'
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFFF6900)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "mi",
                    color = Color.White,
                    fontSize = (size.value * 0.46f).sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif
                )
            }
        }

        "vivo" -> {
            // Vivo Royal Blue Badge with lowercase 'vivo'
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0037BD)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "vivo",
                    color = Color.White,
                    fontSize = (size.value * 0.35f).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif
                )
            }
        }

        "oppo" -> {
            // Oppo Forest Green Badge with clean 'OPPO'
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF048A43)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "OPPO",
                    color = Color.White,
                    fontSize = (size.value * 0.27f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.SansSerif
                )
            }
        }

        "realme" -> {
            // Realme Canary Yellow Badge with black 'realme'
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFFFC915)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "realme",
                    color = Color(0xFF1E1E1E),
                    fontSize = (size.value * 0.25f).sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif
                )
            }
        }

        "google" -> {
            // Google Official 4-Color 'G' Logo on White Disc
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, Color(0xFFE2E8F0), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .size(size * 0.65f)
                        .padding(2.dp)
                ) {
                    val stroke = this.size.width * 0.24f
                    val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
                    val topLeft = Offset(stroke / 2, stroke / 2)

                    // Blue Right/Top Arc & Center Crossbar
                    drawArc(
                        color = Color(0xFF4285F4),
                        startAngle = -45f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    // Green Bottom Arc
                    drawArc(
                        color = Color(0xFF34A853),
                        startAngle = 45f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    // Yellow Left Bottom Arc
                    drawArc(
                        color = Color(0xFFFBBC05),
                        startAngle = 135f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    // Red Top Arc
                    drawArc(
                        color = Color(0xFFEA4335),
                        startAngle = 225f,
                        sweepAngle = 90f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }

        else -> {
            // Fallback Brand Logo
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(brand.brandColorHex)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = brand.name.take(3).uppercase(),
                    color = Color(brand.textColorHex),
                    fontSize = (size.value * 0.28f).sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
