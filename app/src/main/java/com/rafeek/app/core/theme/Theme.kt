package com.rafeek.app.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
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

// Rafeek serene Islamic palette — Dawn teal, warm lantern gold, parchment
val NightTealBg = Color(0xFF0A1416)
val NightTealSurface = Color(0xFF122225)
val NightTealSurfaceHigh = Color(0xFF1A3034)
val NightTealOutline = Color(0xFF284347)

val DawnTeal = Color(0xFF5CC2B0)
val DawnTealContainer = Color(0xFF153E39)
val LanternGold = Color(0xFFE6B86A)
val LanternGoldContainer = Color(0xFF3E3119)
val GentleTerracotta = Color(0xFFDB8A74)
val SoftAmber = Color(0xFFD6A85C)
val MistText = Color(0xFFEDF3F2)
val MutedMist = Color(0xFF9AB0AC)

val ParchmentBg = Color(0xFFF6F2EA)
val SandSurface = Color(0xFFFFFFFF)
val SandSurfaceHigh = Color(0xFFECE6DA)
val SandOutline = Color(0xFFD6CEC0)
val DeepEmerald = Color(0xFF1A5E57)
val DeepEmeraldContainer = Color(0xFFD6EAE6)
val AntiqueGold = Color(0xFFA67827)
val AntiqueGoldContainer = Color(0xFFF3E4C6)
val CharcoalInk = Color(0xFF172524)
val SoftCharcoal = Color(0xFF566B68)

private val RafeekDarkColorScheme = darkColorScheme(
    primary = DawnTeal,
    onPrimary = Color(0xFF06201C),
    primaryContainer = DawnTealContainer,
    onPrimaryContainer = Color(0xFFBDF2E7),
    secondary = LanternGold,
    onSecondary = Color(0xFF261C07),
    secondaryContainer = LanternGoldContainer,
    onSecondaryContainer = Color(0xFFF8E1B4),
    tertiary = GentleTerracotta,
    onTertiary = Color(0xFF2B120C),
    background = NightTealBg,
    onBackground = MistText,
    surface = NightTealSurface,
    onSurface = MistText,
    surfaceVariant = NightTealSurfaceHigh,
    onSurfaceVariant = MutedMist,
    outline = NightTealOutline,
    outlineVariant = Color(0xFF1F363A),
    error = Color(0xFFE58E7E),
    onError = Color(0xFF2D0E09)
)

private val RafeekLightColorScheme = lightColorScheme(
    primary = DeepEmerald,
    onPrimary = Color.White,
    primaryContainer = DeepEmeraldContainer,
    onPrimaryContainer = Color(0xFF0B2F2B),
    secondary = AntiqueGold,
    onSecondary = Color.White,
    secondaryContainer = AntiqueGoldContainer,
    onSecondaryContainer = Color(0xFF3A2707),
    tertiary = Color(0xFFB05841),
    onTertiary = Color.White,
    background = ParchmentBg,
    onBackground = CharcoalInk,
    surface = SandSurface,
    onSurface = CharcoalInk,
    surfaceVariant = SandSurfaceHigh,
    onSurfaceVariant = SoftCharcoal,
    outline = SandOutline,
    outlineVariant = Color(0xFFE4DDD1),
    error = Color(0xFFB33E2E),
    onError = Color.White
)

private val RafeekTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 21.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

private val RafeekShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RafeekTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) RafeekDarkColorScheme else RafeekLightColorScheme,
        typography = RafeekTypography,
        shapes = RafeekShapes,
        content = content
    )
}
