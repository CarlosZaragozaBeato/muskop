package com.muskop.android.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

private val LightColors = lightColorScheme(
    primary = Color(0xFFAD5F00),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF27364A),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    primaryContainer = Color(0xFFFBE4BD),
    onPrimaryContainer = Color(0xFF3A2200),
    secondaryContainer = Color(0xFFDDE5EF),
    onSecondaryContainer = Color(0xFF172334),
    surfaceVariant = Color(0xFFEBEFF4),
    onSurfaceVariant = Color(0xFF57677C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF0F3F6),
    surfaceContainerHigh = Color(0xFFE8EDF3),
    surfaceContainerHighest = Color(0xFFE1E7EE),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD9E0E8),
    surfaceTint = Color.Transparent,
    outline = Color(0xFF747A83),
    outlineVariant = Color(0xFFE2E8F0),
    inverseSurface = Color(0xFF192333),
    inverseOnSurface = Color(0xFFF8F5EF),
    inversePrimary = Color(0xFFF59E0B),
    tertiary = Color(0xFF27364A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDE5EF),
    onTertiaryContainer = Color(0xFF172334),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF59E0B),
    onPrimary = Color(0xFF241700),
    secondary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFF0F172A),
    background = Color(0xFF0B0F17),
    surface = Color(0xFF111821),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC),
    primaryContainer = Color(0xFF4C3508),
    onPrimaryContainer = Color(0xFFFFE7B0),
    secondaryContainer = Color(0xFF263448),
    onSecondaryContainer = Color(0xFFE5ECF5),
    surfaceVariant = Color(0xFF202936),
    onSurfaceVariant = Color(0xFFA5B2C5),
    surfaceContainerLowest = Color(0xFF090D13),
    surfaceContainerLow = Color(0xFF192333),
    surfaceContainer = Color(0xFF1E293B),
    surfaceContainerHigh = Color(0xFF202A38),
    surfaceContainerHighest = Color(0xFF293545),
    surfaceBright = Color(0xFF313E50),
    surfaceDim = Color(0xFF0B0F17),
    surfaceTint = Color.Transparent,
    outline = Color(0xFF8B96A5),
    outlineVariant = Color(0xFF334155),
    inverseSurface = Color(0xFFF8FAFC),
    inverseOnSurface = Color(0xFF0F172A),
    inversePrimary = Color(0xFF925000),
    tertiary = Color(0xFFDDE7F4),
    onTertiary = Color(0xFF162132),
    tertiaryContainer = Color(0xFF263448),
    onTertiaryContainer = Color(0xFFE5ECF5),
)

private val MuskopTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    displayMedium = TextStyle(
        fontFeatureSettings = "tnum",
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        lineHeight = 44.sp,
    ),
)

private val MuskopShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun MuskopTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (androidx.compose.foundation.isSystemInDarkTheme()) DarkColors else LightColors,
        typography = MuskopTypography,
        shapes = MuskopShapes,
        content = content,
    )
}
