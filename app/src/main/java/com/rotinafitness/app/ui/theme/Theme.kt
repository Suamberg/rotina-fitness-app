package com.rotinafitness.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// ---------- LAYER 1: PRIMITIVE TOKENS ----------
private object PrimitiveColors {
    // Strength / Primary Emerald-Teal
    val Emerald50 = Color(0xFFECFDF5)
    val Emerald100 = Color(0xFFD1FAE5)
    val Emerald200 = Color(0xFFA7F3D0)
    val Emerald400 = Color(0xFF34D399)
    val Emerald600 = Color(0xFF0A6C58)
    val Emerald700 = Color(0xFF065F46)
    val Emerald800 = Color(0xFF064E3B)
    val Emerald950 = Color(0xFF022C22)

    // Hydration / Ocean Sky
    val Sky50 = Color(0xFFF0F9FF)
    val Sky100 = Color(0xFFE0F2FE)
    val Sky300 = Color(0xFF7DD3FC)
    val Sky400 = Color(0xFF38BDF8)
    val Sky600 = Color(0xFF026AA2)
    val Sky800 = Color(0xFF075985)
    val Sky900 = Color(0xFF0C4A6E)
    val Sky950 = Color(0xFF082F49)

    // Streaks / Alerts / Amber
    val Amber50 = Color(0xFFFFFBEB)
    val Amber100 = Color(0xFFFEF3C7)
    val Amber400 = Color(0xFFFBBF24)
    val Amber600 = Color(0xFFB45309)
    val Amber800 = Color(0xFF92400E)
    val Amber950 = Color(0xFF451A03)

    // Success Green
    val Green100 = Color(0xFFDCFCE7)
    val Green400 = Color(0xFF4ADE80)
    val Green700 = Color(0xFF15803D)
    val Green900 = Color(0xFF14532D)
    val Green950 = Color(0xFF052E16)

    // Error Red
    val Red100 = Color(0xFFFEE2E2)
    val Red400 = Color(0xFFF87171)
    val Red700 = Color(0xFFB91C1C)
    val Red900 = Color(0xFF7F1D1D)
    val Red950 = Color(0xFF450A0A)

    // Neutral Sage-Slate (Light)
    val NeutralLightBg = Color(0xFFF3F6F4)
    val NeutralLightSurface = Color(0xFFFFFFFF)
    val NeutralLightLowest = Color(0xFFFFFFFF)
    val NeutralLightLow = Color(0xFFF7FAF8)
    val NeutralLightContainer = Color(0xFFEEF3F0)
    val NeutralLightHigh = Color(0xFFE5ECE8)
    val NeutralLightHighest = Color(0xFFDCE5E0)
    val NeutralLightInk = Color(0xFF101816)
    val NeutralLightMuted = Color(0xFF3E4C47)
    val NeutralLightOutline = Color(0xFF6B7B75)
    val NeutralLightOutlineVar = Color(0xFFCBD5D0)

    // Neutral Deep Slate-Emerald (Dark)
    val NeutralDarkBg = Color(0xFF0A100E)
    val NeutralDarkSurface = Color(0xFF121B18)
    val NeutralDarkLowest = Color(0xFF070C0A)
    val NeutralDarkLow = Color(0xFF101916)
    val NeutralDarkContainer = Color(0xFF17221E)
    val NeutralDarkHigh = Color(0xFF1F2D28)
    val NeutralDarkHighest = Color(0xFF283832)
    val NeutralDarkInk = Color(0xFFECF3F0)
    val NeutralDarkMuted = Color(0xFFB3C5BE)
    val NeutralDarkOutline = Color(0xFF7C9289)
    val NeutralDarkOutlineVar = Color(0xFF2F413A)
}

// ---------- LAYER 2: SEMANTIC MATERIAL 3 COLOR SCHEMES ----------
private val LightColors = lightColorScheme(
    primary = PrimitiveColors.Emerald600,
    onPrimary = Color.White,
    primaryContainer = PrimitiveColors.Emerald200,
    onPrimaryContainer = PrimitiveColors.Emerald950,
    secondary = PrimitiveColors.Sky600,
    onSecondary = Color.White,
    secondaryContainer = PrimitiveColors.Sky100,
    onSecondaryContainer = PrimitiveColors.Sky950,
    tertiary = PrimitiveColors.Amber600,
    onTertiary = Color.White,
    tertiaryContainer = PrimitiveColors.Amber100,
    onTertiaryContainer = PrimitiveColors.Amber950,
    background = PrimitiveColors.NeutralLightBg,
    onBackground = PrimitiveColors.NeutralLightInk,
    surface = PrimitiveColors.NeutralLightSurface,
    onSurface = PrimitiveColors.NeutralLightInk,
    surfaceVariant = PrimitiveColors.NeutralLightContainer,
    onSurfaceVariant = PrimitiveColors.NeutralLightMuted,
    surfaceContainerLowest = PrimitiveColors.NeutralLightLowest,
    surfaceContainerLow = PrimitiveColors.NeutralLightLow,
    surfaceContainer = PrimitiveColors.NeutralLightContainer,
    surfaceContainerHigh = PrimitiveColors.NeutralLightHigh,
    surfaceContainerHighest = PrimitiveColors.NeutralLightHighest,
    outline = PrimitiveColors.NeutralLightOutline,
    outlineVariant = PrimitiveColors.NeutralLightOutlineVar,
    error = PrimitiveColors.Red700,
    onError = Color.White,
    errorContainer = PrimitiveColors.Red100,
    onErrorContainer = PrimitiveColors.Red950
)

private val DarkColors = darkColorScheme(
    primary = PrimitiveColors.Emerald400,
    onPrimary = PrimitiveColors.Emerald950,
    primaryContainer = PrimitiveColors.Emerald700,
    onPrimaryContainer = PrimitiveColors.Emerald50,
    secondary = PrimitiveColors.Sky400,
    onSecondary = PrimitiveColors.Sky950,
    secondaryContainer = PrimitiveColors.Sky800,
    onSecondaryContainer = PrimitiveColors.Sky50,
    tertiary = PrimitiveColors.Amber400,
    onTertiary = PrimitiveColors.Amber950,
    tertiaryContainer = PrimitiveColors.Amber800,
    onTertiaryContainer = PrimitiveColors.Amber50,
    background = PrimitiveColors.NeutralDarkBg,
    onBackground = PrimitiveColors.NeutralDarkInk,
    surface = PrimitiveColors.NeutralDarkSurface,
    onSurface = PrimitiveColors.NeutralDarkInk,
    surfaceVariant = PrimitiveColors.NeutralDarkHigh,
    onSurfaceVariant = PrimitiveColors.NeutralDarkMuted,
    surfaceContainerLowest = PrimitiveColors.NeutralDarkLowest,
    surfaceContainerLow = PrimitiveColors.NeutralDarkLow,
    surfaceContainer = PrimitiveColors.NeutralDarkContainer,
    surfaceContainerHigh = PrimitiveColors.NeutralDarkHigh,
    surfaceContainerHighest = PrimitiveColors.NeutralDarkHighest,
    outline = PrimitiveColors.NeutralDarkOutline,
    outlineVariant = PrimitiveColors.NeutralDarkOutlineVar,
    error = PrimitiveColors.Red400,
    onError = PrimitiveColors.Red950,
    errorContainer = PrimitiveColors.Red900,
    onErrorContainer = PrimitiveColors.Red100
)

// ---------- LAYER 3: EXTENDED DOMAIN TOKENS ----------
@Immutable
data class AppExtendedColors(
    val waterAccent: Color,
    val waterContainer: Color,
    val onWaterContainer: Color,
    val successAccent: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val streakAccent: Color,
    val streakContainer: Color,
    val onStreakContainer: Color
)

private val LightExtendedColors = AppExtendedColors(
    waterAccent = PrimitiveColors.Sky600,
    waterContainer = PrimitiveColors.Sky100,
    onWaterContainer = PrimitiveColors.Sky950,
    successAccent = PrimitiveColors.Green700,
    successContainer = PrimitiveColors.Green100,
    onSuccessContainer = PrimitiveColors.Green950,
    streakAccent = PrimitiveColors.Amber600,
    streakContainer = PrimitiveColors.Amber100,
    onStreakContainer = PrimitiveColors.Amber950
)

private val DarkExtendedColors = AppExtendedColors(
    waterAccent = PrimitiveColors.Sky300,
    waterContainer = PrimitiveColors.Sky900,
    onWaterContainer = PrimitiveColors.Sky50,
    successAccent = PrimitiveColors.Green400,
    successContainer = PrimitiveColors.Green900,
    onSuccessContainer = PrimitiveColors.Emerald50,
    streakAccent = PrimitiveColors.Amber400,
    streakContainer = PrimitiveColors.Amber800,
    onStreakContainer = PrimitiveColors.Amber50
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

// ---------- TYPOGRAPHY & SHAPES ----------
private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.15.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    )
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RotinaFitnessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
