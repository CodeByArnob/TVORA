package com.codebyarnob.tvora.ui.theme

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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.codebyarnob.tvora.core.model.ThemeMode

data class TvoraSemanticColors(
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceCard: Color,
    val border: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val cyan: Color,
    val cyanContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

private val DarkSemanticColors = TvoraSemanticColors(
    canvas = Color(0xFF080B0F),
    surface = Color(0xFF0E1319),
    surfaceElevated = Color(0xFF141B23),
    surfaceCard = Color(0xFF171F28),
    border = Color(0xFF232E3B),
    emerald = Color(0xFF14E096),
    emeraldContainer = Color(0xFF0E382B),
    cyan = Color(0xFF26D0CE),
    cyanContainer = Color(0xFF0F353A),
    amber = Color(0xFFF5A524),
    amberContainer = Color(0xFF3A2910),
    critical = Color(0xFFF45866),
    criticalContainer = Color(0xFF3E1920),
    textPrimary = Color(0xFFF2F6FA),
    textSecondary = Color(0xFFA9B7C6),
    textMuted = Color(0xFF7D8C9D)
)

// Independently calibrated high-contrast Light Palette (never inverted dark glare)
private val LightSemanticColors = TvoraSemanticColors(
    canvas = Color(0xFFF1F5F9),
    surface = Color(0xFFF8FAFC),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceCard = Color(0xFFFFFFFF),
    border = Color(0xFFCBD5E1),
    emerald = Color(0xFF047857),
    emeraldContainer = Color(0xFFD1FAE5),
    cyan = Color(0xFF0E7490),
    cyanContainer = Color(0xFFCFFAFE),
    amber = Color(0xFFB45309),
    amberContainer = Color(0xFFFEF3C7),
    critical = Color(0xFFBE123C),
    criticalContainer = Color(0xFFFFE4E6),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF334155),
    textMuted = Color(0xFF64748B)
)

val LocalTvoraColors = staticCompositionLocalOf { DarkSemanticColors }

private val TvoraDarkScheme = darkColorScheme(
    primary = Color(0xFF14E096),
    onPrimary = Color(0xFF032117),
    primaryContainer = Color(0xFF0E382B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF26D0CE),
    onSecondary = Color(0xFF042022),
    secondaryContainer = Color(0xFF0F353A),
    onSecondaryContainer = Color(0xFFA5F3FC),
    tertiary = Color(0xFFF5A524),
    onTertiary = Color(0xFF281800),
    background = Color(0xFF0B0E11),
    onBackground = Color(0xFFF2F6FA),
    surface = Color(0xFF11161C),
    onSurface = Color(0xFFF2F6FA),
    surfaceVariant = Color(0xFF1C252F),
    onSurfaceVariant = Color(0xFFA9B7C6),
    outline = Color(0xFF283442),
    outlineVariant = Color(0xFF1E2833),
    error = Color(0xFFF45866),
    onError = Color(0xFF31040B),
    errorContainer = Color(0xFF3E1920),
    onErrorContainer = Color(0xFFFFD9DD)
)

private val TvoraLightScheme = lightColorScheme(
    primary = Color(0xFF047857),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0E7490),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFBE123C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

private val TvoraTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
)

private val TvoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TvoraTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val semanticColors = if (isDark) DarkSemanticColors else LightSemanticColors
    val materialScheme = if (isDark) TvoraDarkScheme else TvoraLightScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalTvoraColors provides semanticColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = TvoraTypography,
            shapes = TvoraShapes,
            content = content
        )
    }
}

object TvoraColors {
    val current: TvoraSemanticColors
        @Composable get() = LocalTvoraColors.current
}
