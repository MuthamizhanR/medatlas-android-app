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

val NewsreaderFamily = FontFamily(
    Font(R.font.newsreader, FontWeight.Normal),
    Font(R.font.newsreader, FontWeight.Medium),
    Font(R.font.newsreader, FontWeight.SemiBold),
    Font(R.font.newsreader, FontWeight.Bold)
)

val RobotoFlexFamily = FontFamily(
    Font(R.font.roboto_flex, FontWeight.Normal),
    Font(R.font.roboto_flex, FontWeight.Medium),
    Font(R.font.roboto_flex, FontWeight.SemiBold),
    Font(R.font.roboto_flex, FontWeight.Bold)
)

val PlusJakartaFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

// -----------------------------------------------------------------------------
// MedAtlas OS v9.0 — Apple Music × Fluent 2 Mica × Linux Hyprland Spatial Glass
// Zero legacy public static constants: LocalStudioColors.current enforced everywhere.
// -----------------------------------------------------------------------------

// Midnight Velvet & Frosted Acrylic Glass (NEW DEFAULT)
private val SpatialDarkRail = Color(0xFF05060A)
private val SpatialDarkCanvas = Color(0xFF08090F)
private val SpatialDarkCard = Color(0xFF121521)
private val SpatialDarkCardAlt = Color(0xFF181C2C)
private val SpatialDarkElevated = Color(0xFF22283E)
private val SpatialDarkTrack = Color(0xFF2C3450)
private val SpatialDarkBorder = Color(0xFF2D3552)
private val SpatialDarkInk = Color(0xFFF5F7FF)
private val SpatialDarkInkMuted = Color(0xFF94A0BC)
private val SpatialDarkPrimary = Color(0xFFFA2D48)        // Apple Music Luminous Crimson-Rose
private val SpatialDarkOnPrimary = Color(0xFFFFFFFF)
private val SpatialDarkEmerald = Color(0xFF30D158)        // Apple System Mint Green
private val SpatialDarkGold = Color(0xFFFFD60A)           // Apple Luminous Gold
private val SpatialDarkRose = Color(0xFFFF453A)           // Apple System Red

// Frosted Pearl Daylight (1-tap toggle)
private val SpatialLightRail = Color(0xFFECEEF6)
private val SpatialLightCanvas = Color(0xFFF5F6FA)
private val SpatialLightCard = Color(0xFFFFFFFF)
private val SpatialLightCardAlt = Color(0xFFEEEFF6)
private val SpatialLightElevated = Color(0xFFE4E6F0)
private val SpatialLightTrack = Color(0xFFD7DAE8)
private val SpatialLightBorder = Color(0xFFDCE0EE)
private val SpatialLightInk = Color(0xFF11131C)
private val SpatialLightInkMuted = Color(0xFF5D657A)
private val SpatialLightPrimary = Color(0xFFE01E3C)       // Rich Apple Crimson
private val SpatialLightOnPrimary = Color(0xFFFFFFFF)
private val SpatialLightEmerald = Color(0xFF1D9A4B)
private val SpatialLightGold = Color(0xFFB57B00)
private val SpatialLightRose = Color(0xFFD92D3A)

data class PaperColors(
    val background: Color = SpatialLightCanvas,
    val sheet: Color = SpatialLightCard,
    val sheetAlt: Color = SpatialLightCardAlt,
    val border: Color = SpatialLightBorder,
    val ink: Color = SpatialLightInk,
    val muted: Color = SpatialLightInkMuted,
    val coreBg: Color = Color(0xFFFDF0F2),
    val coreBorder: Color = SpatialLightPrimary,
    val pearlBg: Color = Color(0xFFEAF7EE),
    val pearlBorder: Color = SpatialLightEmerald,
    val pyqBg: Color = Color(0xFFFEEFEF),
    val pyqBorder: Color = SpatialLightRose,
    val whyBg: Color = Color(0xFFFFF8E6),
    val whyBorder: Color = SpatialLightGold,
    val mnemonicBg: Color = Color(0xFFF2EFFC),
    val mnemonicBorder: Color = Color(0xFF6366F1),
    val rxBg: Color = Color(0xFFFFF2EC),
    val rxBorder: Color = Color(0xFFD9532F),
    val correctBg: Color = Color(0xFFEAF7EE),
    val correctBorder: Color = SpatialLightEmerald,
    val wrongBg: Color = Color(0xFFFEEFEF),
    val wrongBorder: Color = SpatialLightRose
)

val LocalPaperColors = staticCompositionLocalOf { PaperColors() }

private val DarkSpatialColorScheme = darkColorScheme(
    primary = SpatialDarkPrimary,
    onPrimary = SpatialDarkOnPrimary,
    primaryContainer = Color(0xFF5C0B19),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = Color(0xFF6366F1),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E1F4F),
    onSecondaryContainer = Color(0xFFE0E1FF),
    tertiary = SpatialDarkGold,
    onTertiary = Color(0xFF282000),
    tertiaryContainer = Color(0xFF473A00),
    onTertiaryContainer = Color(0xFFFFF0A8),
    background = SpatialDarkCanvas,
    onBackground = SpatialDarkInk,
    surface = SpatialDarkCanvas,
    onSurface = SpatialDarkInk,
    surfaceVariant = SpatialDarkElevated,
    onSurfaceVariant = SpatialDarkInkMuted,
    surfaceContainerLowest = SpatialDarkRail,
    surfaceContainerLow = SpatialDarkCard,
    surfaceContainer = SpatialDarkCardAlt,
    surfaceContainerHigh = SpatialDarkElevated,
    surfaceContainerHighest = SpatialDarkTrack,
    outline = Color(0xFF424D72),
    outlineVariant = SpatialDarkBorder,
    error = SpatialDarkRose,
    onError = Color.White,
    errorContainer = Color(0xFF5F1112),
    onErrorContainer = Color(0xFFFFDAD8)
)

private val LightSpatialColorScheme = lightColorScheme(
    primary = SpatialLightPrimary,
    onPrimary = SpatialLightOnPrimary,
    primaryContainer = Color(0xFFFFDCE1),
    onPrimaryContainer = Color(0xFF6A0717),
    secondary = Color(0xFF4F46E5),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8E7FF),
    onSecondaryContainer = Color(0xFF1B1668),
    tertiary = SpatialLightGold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF0C4),
    onTertiaryContainer = Color(0xFF563A00),
    background = SpatialLightCanvas,
    onBackground = SpatialLightInk,
    surface = SpatialLightCard,
    onSurface = SpatialLightInk,
    surfaceVariant = SpatialLightCardAlt,
    onSurfaceVariant = SpatialLightInkMuted,
    surfaceContainerLowest = SpatialLightCard,
    surfaceContainerLow = SpatialLightCanvas,
    surfaceContainer = SpatialLightCardAlt,
    surfaceContainerHigh = SpatialLightElevated,
    surfaceContainerHighest = SpatialLightTrack,
    outline = Color(0xFFBDC3D8),
    outlineVariant = SpatialLightBorder,
    error = SpatialLightRose,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF7A111A)
)

val MedAtlasTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.25).sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = RobotoFlexFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = RobotoFlexFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = RobotoFlexFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

val MedAtlasShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

data class StudioColors(
    val isLight: Boolean,
    val rail: Color,
    val canvas: Color,
    val card: Color,
    val cardAlt: Color,
    val elevated: Color,
    val track: Color,
    val border: Color,
    val ink: Color,
    val inkMuted: Color,
    val primary: Color,
    val onPrimary: Color,
    val emerald: Color,
    val gold: Color,
    val rose: Color
)

val DarkStudioColors = StudioColors(
    isLight = false,
    rail = SpatialDarkRail,
    canvas = SpatialDarkCanvas,
    card = SpatialDarkCard,
    cardAlt = SpatialDarkCardAlt,
    elevated = SpatialDarkElevated,
    track = SpatialDarkTrack,
    border = SpatialDarkBorder,
    ink = SpatialDarkInk,
    inkMuted = SpatialDarkInkMuted,
    primary = SpatialDarkPrimary,
    onPrimary = SpatialDarkOnPrimary,
    emerald = SpatialDarkEmerald,
    gold = SpatialDarkGold,
    rose = SpatialDarkRose
)

val LightPaperStudioColors = StudioColors(
    isLight = true,
    rail = SpatialLightRail,
    canvas = SpatialLightCanvas,
    card = SpatialLightCard,
    cardAlt = SpatialLightCardAlt,
    elevated = SpatialLightElevated,
    track = SpatialLightTrack,
    border = SpatialLightBorder,
    ink = SpatialLightInk,
    inkMuted = SpatialLightInkMuted,
    primary = SpatialLightPrimary,
    onPrimary = SpatialLightOnPrimary,
    emerald = SpatialLightEmerald,
    gold = SpatialLightGold,
    rose = SpatialLightRose
)

val LocalStudioColors = staticCompositionLocalOf { DarkStudioColors }
val LocalIsPaperTheme = staticCompositionLocalOf { false }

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
        LocalPaperColors provides PaperColors(),
        LocalStudioColors provides if (isPaperTheme) LightPaperStudioColors else DarkStudioColors,
        LocalIsPaperTheme provides isPaperTheme
    ) {
        MaterialTheme(
            colorScheme = if (isPaperTheme) LightSpatialColorScheme else DarkSpatialColorScheme,
            typography = MedAtlasTypography,
            shapes = MedAtlasShapes,
            content = content
        )
    }
}

@Composable
fun WarmPaperScope(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightSpatialColorScheme,
        typography = MedAtlasTypography,
        shapes = MedAtlasShapes,
        content = content
    )
}
