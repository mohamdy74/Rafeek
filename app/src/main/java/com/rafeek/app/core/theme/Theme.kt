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

// Refined serene Islamic palette — deeper night contrast, richer emerald-teal & lantern gold
val NightTealBg = Color(0xFF081113)
val NightTealSurface = Color(0xFF101F22)
val NightTealSurfaceHigh = Color(0xFF172C30)
val NightTealOutline = Color(0xFF233B40)

val DawnTeal = Color(0xFF63CCB9)
val DawnTealContainer = Color(0xFF123B36)
val LanternGold = Color(0xFFEBC074)
val LanternGoldContainer = Color(0xFF3A2E17)
val GentleTerracotta = Color(0xFFE0917B)
val MistText = Color(0xFFF0F5F4)
val MutedMist = Color(0xFF9EB5B1)

val ParchmentBg = Color(0xFFF6F2EA)
val SandSurface = Color(0xFFFFFFFF)
val SandSurfaceHigh = Color(0xFFECE6DA)
val SandOutline = Color(0xFFD6CEC0)
val DeepEmerald = Color(0xFF175C54)
val DeepEmeraldContainer = Color(0xFFD4E9E4)
val AntiqueGold = Color(0xFFA67827)
val AntiqueGoldContainer = Color(0xFFF3E4C6)
val CharcoalInk = Color(0xFF162423)
val SoftCharcoal = Color(0xFF536966)

private val RafeekDarkColorScheme = darkColorScheme(
    primary = DawnTeal,
    onPrimary = Color(0xFF04201C),
    primaryContainer = DawnTealContainer,
    onPrimaryContainer = Color(0xFFC7F5EC),
    secondary = LanternGold,
    onSecondary = Color(0xFF261C07),
    secondaryContainer = LanternGoldContainer,
    onSecondaryContainer = Color(0xFFF9E4BC),
    tertiary = GentleTerracotta,
    onTertiary = Color(0xFF2B120C),
    background = NightTealBg,
    onBackground = MistText,
    surface = NightTealSurface,
    onSurface = MistText,
    surfaceVariant = NightTealSurfaceHigh,
    onSurfaceVariant = MutedMist,
    outline = NightTealOutline,
    outlineVariant = Color(0xFF1A2F33),
    error = Color(0xFFE88D7D),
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
        fontSize = 27.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.5.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 23.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    )
)

private val RafeekShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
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
