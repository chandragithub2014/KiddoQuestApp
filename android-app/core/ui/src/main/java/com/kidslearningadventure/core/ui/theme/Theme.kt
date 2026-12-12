package com.kidslearningadventure.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AdventureColorScheme = lightColorScheme(
    primary = AdventureColors.OceanBlue,
    onPrimary = Color.White,
    primaryContainer = AdventureColors.SkyMid,
    onPrimaryContainer = AdventureColors.InkDark,
    secondary = AdventureColors.LeafGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF8DF),
    onSecondaryContainer = AdventureColors.InkDark,
    tertiary = AdventureColors.Tangerine,
    onTertiary = Color.White,
    background = AdventureColors.SkyBottom,
    onBackground = AdventureColors.InkDark,
    surface = AdventureColors.CreamCard,
    onSurface = AdventureColors.InkDark,
    surfaceVariant = AdventureColors.SoftSurface,
    onSurfaceVariant = AdventureColors.InkMuted,
    outline = AdventureColors.CardBorder,
    error = AdventureColors.BerryCoral,
    onError = Color.White,
)

val AdventureTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
    ),
)

val AdventureShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun KidsLearningAdventureTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AdventureColorScheme,
        typography = AdventureTypography,
        shapes = AdventureShapes,
        content = content,
    )
}
