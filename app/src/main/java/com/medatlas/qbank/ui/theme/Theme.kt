package com.medatlas.qbank.ui.theme

import android.app.Activity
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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.medatlas.qbank.R

val PlusJakartaFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val RobotoFlexFamily = FontFamily(
    Font(R.font.roboto_flex, FontWeight.Normal),
    Font(R.font.roboto_flex, FontWeight.Medium),
    Font(R.font.roboto_flex, FontWeight.SemiBold),
    Font(R.font.roboto_flex, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val NewsreaderFamily = FontFamily(
    Font(R.font.newsreader, FontWeight.Normal),
    Font(R.font.newsreader, FontWeight.Medium),
    Font(R.font.newsreader, FontWeight.SemiBold),
    Font(R.font.newsreader, FontWeight.Bold)
)

// -----------------------------------------------------------------------------
// MedAtlas OS v10.0 — Meta Horizon OS / Quest Spatial UI Design System
// Ground-up rebuild aligned with Stitch "Spatial Clinical" Design System.
// -----------------------------------------------------------------------------
data class HorizonColors(
    val isLight: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfacePill: Color,
    val track: Color,
    val border: Color,
    val ink: Color,
    val inkSecondary: Color,
    val metaBlue: Color,
    val metaCyan: Color,
    val onMetaBlue: Color,
    val emerald: Color,
    val gold: Color,
    val rose: Color
)

val DarkHorizonColors = HorizonColors(
    isLight = false,
    bg = Color(0xFF121417),
    surface = Color(0xFF1C2026),
    surfaceElevated = Color(0xFF252A33),
    surfacePill = Color(0xFF2D3340),
    track = Color(0xFF323947),
    border = Color(0xFF303744),
    ink = Color(0xFFF2F4F7),
    inkSecondary = Color(0xFF9AA3B2),
    metaBlue = Color(0xFF0866FF),
    metaCyan = Color(0xFF00C2FF),
    onMetaBlue = Color(0xFFFFFFFF),
    emerald = Color(0xFF31D0AA),
    gold = Color(0xFFF5B942),
    rose = Color(0xFFFF453A)
)

val LightHorizonColors = HorizonColors(
    isLight = true,
    bg = Color(0xFFF2F4F7),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE9EDF2),
    surfacePill = Color(0xFFE0E5EC),
    track = Color(0xFFD4DBE4),
    border = Color(0xFFDCE2EA),
    ink = Color(0xFF101318),
    inkSecondary = Color(0xFF5D6778),
    metaBlue = Color(0xFF0064E0),
    metaCyan = Color(0xFF0088CC),
    onMetaBlue = Color(0xFFFFFFFF),
    emerald = Color(0xFF148F68),
    gold = Color(0xFFB37800),
    rose = Color(0xFFD92D3A)
)

val LocalHorizonColors = staticCompositionLocalOf { DarkHorizonColors }

private val DarkHorizonScheme = darkColorScheme(
    primary = DarkHorizonColors.metaBlue,
    onPrimary = DarkHorizonColors.onMetaBlue,
    secondary = DarkHorizonColors.metaCyan,
    onSecondary = Color(0xFF001C29),
    tertiary = DarkHorizonColors.gold,
    background = DarkHorizonColors.bg,
    onBackground = DarkHorizonColors.ink,
    surface = DarkHorizonColors.surface,
    onSurface = DarkHorizonColors.ink,
    surfaceVariant = DarkHorizonColors.surfaceElevated,
    onSurfaceVariant = DarkHorizonColors.inkSecondary,
    outline = DarkHorizonColors.border,
    error = DarkHorizonColors.rose
)

private val LightHorizonScheme = lightColorScheme(
    primary = LightHorizonColors.metaBlue,
    onPrimary = LightHorizonColors.onMetaBlue,
    secondary = LightHorizonColors.metaCyan,
    onSecondary = Color.White,
    tertiary = LightHorizonColors.gold,
    background = LightHorizonColors.bg,
    onBackground = LightHorizonColors.ink,
    surface = LightHorizonColors.surface,
    onSurface = LightHorizonColors.ink,
    surfaceVariant = LightHorizonColors.surfaceElevated,
    onSurfaceVariant = LightHorizonColors.inkSecondary,
    outline = LightHorizonColors.border,
    error = LightHorizonColors.rose
)

val HorizonTypography = Typography(
    displaySmall = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp),
    titleSmall = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = RobotoFlexFamily, fontWeight = FontWeight.Normal, fontSize = 15.5.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = RobotoFlexFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = RobotoFlexFamily, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = PlusJakartaFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

val HorizonShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MedAtlasTheme(
    isPaperTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isPaperTheme
                controller.isAppearanceLightNavigationBars = isPaperTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalHorizonColors provides if (isPaperTheme) LightHorizonColors else DarkHorizonColors
    ) {
        MaterialTheme(
            colorScheme = if (isPaperTheme) LightHorizonScheme else DarkHorizonScheme,
            typography = HorizonTypography,
            shapes = HorizonShapes,
            content = content
        )
    }
}
