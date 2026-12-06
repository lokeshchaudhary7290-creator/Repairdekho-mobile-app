package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = RepairDekhoOrange,
    onPrimary = Color.White,
    primaryContainer = RepairDekhoOrangeLight,
    onPrimaryContainer = RepairDekhoOrangeDark,
    secondary = BrandDarkNavy,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1F5F9),
    onSecondaryContainer = BrandDarkNavy,
    tertiary = BrandGreen,
    onTertiary = Color.White,
    background = ScreenBackground,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = BorderMedium,
)

private val DarkColorScheme = darkColorScheme(
    primary = RepairDekhoOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3B1A0E),
    onPrimaryContainer = Color(0xFFFFDBCF),
    secondary = Color(0xFF94A3B8),
    onSecondary = BrandDarkNavy,
    background = ScreenBackground,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    outline = Color(0xFF334155),
)

@Composable
fun repairDekhoTextFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    disabledTextColor = BrandNavySubtitle,
    errorTextColor = TextPrimary,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    disabledContainerColor = Color(0xFFF8FAFC),
    errorContainerColor = Color.White,
    cursorColor = RepairDekhoOrange,
    errorCursorColor = BrandRed,
    selectionColors = androidx.compose.foundation.text.selection.TextSelectionColors(
        handleColor = RepairDekhoOrange,
        backgroundColor = RepairDekhoOrangeLight
    ),
    focusedBorderColor = RepairDekhoOrange,
    unfocusedBorderColor = Color(0xFFCBD5E1),
    disabledBorderColor = Color(0xFFE2E8F0),
    errorBorderColor = BrandRed,
    focusedLabelColor = RepairDekhoOrange,
    unfocusedLabelColor = TextSecondary,
    disabledLabelColor = TextTertiary,
    errorLabelColor = BrandRed,
    focusedPlaceholderColor = TextTertiary,
    unfocusedPlaceholderColor = TextTertiary,
    disabledPlaceholderColor = Color(0xFFCBD5E1),
    errorPlaceholderColor = TextTertiary,
    focusedLeadingIconColor = RepairDekhoOrange,
    unfocusedLeadingIconColor = TextSecondary,
    disabledLeadingIconColor = TextTertiary,
    errorLeadingIconColor = BrandRed,
    focusedTrailingIconColor = TextSecondary,
    unfocusedTrailingIconColor = TextSecondary,
    disabledTrailingIconColor = TextTertiary,
    errorTrailingIconColor = BrandRed,
    focusedPrefixColor = TextPrimary,
    unfocusedPrefixColor = TextPrimary,
    disabledPrefixColor = TextSecondary,
    errorPrefixColor = TextPrimary,
    focusedSuffixColor = TextPrimary,
    unfocusedSuffixColor = TextPrimary,
    disabledSuffixColor = TextSecondary,
    errorSuffixColor = TextPrimary
)

@Composable
fun RepairDekhoTheme(
    darkTheme: Boolean = false, // Always enforce bright, high-contrast branded styling across all devices
    dynamicColor: Boolean = false, // Preserve brand identity
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            dynamicLightColorScheme(context)
        }
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides TextPrimary,
            content = content
        )
    }
}

// Backward compatibility alias if needed
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) = RepairDekhoTheme(darkTheme = darkTheme, dynamicColor = dynamicColor, content = content)
