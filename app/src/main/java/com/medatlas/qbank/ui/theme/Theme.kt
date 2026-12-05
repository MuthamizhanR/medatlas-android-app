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
// MedAtlas OS v8.0 — Warm Clinical Atelier (Scorched-Earth Theme Replacement)
// Zero legacy public Stitch* constants: compiler enforces LocalStudioColors.current everywhere.
// -----------------------------------------------------------------------------

// Deep Espresso / Charcoal Dark Palette
private val AtelierDarkRail = Color(0xFF0A0908)
private val AtelierDarkCanvas = Color(0xFF0E0C0A)
private val AtelierDarkCard = Color(0xFF171411)
private val AtelierDarkCardAlt = Color(0xFF211C18)
private val AtelierDarkElevated = Color(0xFF2C2520)
private val AtelierDarkTrack = Color(0xFF3A322B)
private val AtelierDarkBorder = Color(0xFF352D26)
private val AtelierDarkInk = Color(0xFFF6F1EA)
private val AtelierDarkInkMuted = Color(0xFFA69B8E)
private val AtelierDarkPrimary = Color(0xFFE86A4A)        // Terracotta-Coral
private val AtelierDarkOnPrimary = Color(0xFF1E0B05)
private val AtelierDarkEmerald = Color(0xFF2E9E76)        // Sage Emerald
private val AtelierDarkGold = Color(0xFFD9A441)           // Warm Brass
private val AtelierDarkRose = Color(0xFFE85D75)           // Clinical Coral Rose

// Warm Ivory Paper Light Palette (NEW DEFAULT)
private val AtelierLightRail = Color(0xFFEFE9DE)
private val AtelierLightCanvas = Color(0xFFF8F5EF)
private val AtelierLightCard = Color(0xFFFFFDF9)
private val AtelierLightCardAlt = Color(0xFFF2ECE1)
private val AtelierLightElevated = Color(0xFFE8E0D2)
private val AtelierLightTrack = Color(0xFFDED5C5)
private val AtelierLightBorder = Color(0xFFE0D7C6)
private val AtelierLightInk = Color(0xFF1C1815)
private val AtelierLightInkMuted = Color(0xFF6B6258)
private val AtelierLightPrimary = Color(0xFFD45534)       // Rich Terracotta (WCAG AA on Ivory)
private val AtelierLightOnPrimary = Color(0xFFFFFFFF)
private val AtelierLightEmerald = Color(0xFF237D5D)       // Deep Sage Emerald
private val AtelierLightGold = Color(0xFFB37D20)          // Antique Warm Brass
private val AtelierLightRose = Color(0xFFC43A4B)          // Editorial Crimson

// Warm Editorial Paper Callout Tokens (Clinical Explanations & Article Reader)
data class PaperColors(
    val background: Color = AtelierLightCanvas,
    val sheet: Color = AtelierLightCard,
    val sheetAlt: Color = AtelierLightCardAlt,
    val border: Color = AtelierLightBorder,
    val ink: Color = AtelierLightInk,
    val muted: Color = AtelierLightInkMuted,
    val coreBg: Color = Color(0xFFF4EDE4),
    val coreBorder: Color = AtelierLightPrimary,
    val pearlBg: Color = Color(0xFFEAF4EE),
    val pearlBorder: Color = AtelierLightEmerald,
    val pyqBg: Color = Color(0xFFFDF0F1),
    val pyqBorder: Color = AtelierLightRose,
    val whyBg: Color = Color(0xFFFBF5E7),
    val whyBorder: Color = AtelierLightGold,
    val mnemonicBg: Color = Color(0xFFF4EEF7),
    val mnemonicBorder: Color = Color(0xFF7A4988),
    val rxBg: Color = Color(0xFFFDF2EA),
    val rxBorder: Color = Color(0xFFC25B28),
    val correctBg: Color = Color(0xFFEAF6F0),
    val correctBorder: Color = AtelierLightEmerald,
    val wrongBg: Color = Color(0xFFFDF0F1),
    val wrongBorder: Color = AtelierLightRose
)

val LocalPaperColors = staticCompositionLocalOf { PaperColors() }

private val DarkAtelierColorScheme = darkColorScheme(
    primary = AtelierDarkPrimary,
    onPrimary = AtelierDarkOnPrimary,
    primaryContainer = Color(0xFF4A1F13),
    onPrimaryContainer = Color(0xFFFFDBD1),
    secondary = AtelierDarkEmerald,
    onSecondary = Color(0xFF04261B),
    secondaryContainer = Color(0xFF113C2D),
    onSecondaryContainer = Color(0xFFC9F2E1),
    tertiary = AtelierDarkGold,
    onTertiary = Color(0xFF2B1C00),
    tertiaryContainer = Color(0xFF45310A),
    onTertiaryContainer = Color(0xFFFBE5B5),
    background = AtelierDarkCanvas,
    onBackground = AtelierDarkInk,
    surface = AtelierDarkCanvas,
    onSurface = AtelierDarkInk,
    surfaceVariant = AtelierDarkElevated,
    onSurfaceVariant = AtelierDarkInkMuted,
    surfaceContainerLowest = AtelierDarkRail,
    surfaceContainerLow = AtelierDarkCard,
    surfaceContainer = AtelierDarkCardAlt,
    surfaceContainerHigh = AtelierDarkElevated,
    surfaceContainerHighest = AtelierDarkTrack,
    outline = Color(0xFF52473D),
    outlineVariant = AtelierDarkBorder,
    error = AtelierDarkRose,
    onError = Color(0xFF3E0815),
    errorContainer = Color(0xFF6B1528),
    onErrorContainer = Color(0xFFFFDCE2)
)

private val LightAtelierColorScheme = lightColorScheme(
    primary = AtelierLightPrimary,
    onPrimary = AtelierLightOnPrimary,
    primaryContainer = Color(0xFFFBE4DC),
    onPrimaryContainer = Color(0xFF6B200D),
    secondary = AtelierLightEmerald,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2F3EB),
    onSecondaryContainer = Color(0xFF0E402E),
    tertiary = AtelierLightGold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFAF0D7),
    onTertiaryContainer = Color(0xFF5B3D08),
    background = AtelierLightCanvas,
    onBackground = AtelierLightInk,
    surface = AtelierLightCard,
    onSurface = AtelierLightInk,
    surfaceVariant = AtelierLightCardAlt,
    onSurfaceVariant = AtelierLightInkMuted,
    surfaceContainerLowest = AtelierLightCard,
    surfaceContainerLow = AtelierLightCanvas,
    surfaceContainer = AtelierLightCardAlt,
    surfaceContainerHigh = AtelierLightElevated,
    surfaceContainerHighest = AtelierLightTrack,
    outline = Color(0xFFC8BCA8),
    outlineVariant = AtelierLightBorder,
    error = AtelierLightRose,
    onError = Color.White,
    errorContainer = Color(0xFFFDECEF),
    onErrorContainer = Color(0xFF7F1624)
)

val MedAtlasTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = NewsreaderFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = NewsreaderFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 25.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = NewsreaderFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = NewsreaderFamily,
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
        letterSpacing = 0.25.sp
    )
)

val MedAtlasShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
    rail = AtelierDarkRail,
    canvas = AtelierDarkCanvas,
    card = AtelierDarkCard,
    cardAlt = AtelierDarkCardAlt,
    elevated = AtelierDarkElevated,
    track = AtelierDarkTrack,
    border = AtelierDarkBorder,
    ink = AtelierDarkInk,
    inkMuted = AtelierDarkInkMuted,
    primary = AtelierDarkPrimary,
    onPrimary = AtelierDarkOnPrimary,
    emerald = AtelierDarkEmerald,
    gold = AtelierDarkGold,
    rose = AtelierDarkRose
)

val LightPaperStudioColors = StudioColors(
    isLight = true,
    rail = AtelierLightRail,
    canvas = AtelierLightCanvas,
    card = AtelierLightCard,
    cardAlt = AtelierLightCardAlt,
    elevated = AtelierLightElevated,
    track = AtelierLightTrack,
    border = AtelierLightBorder,
    ink = AtelierLightInk,
    inkMuted = AtelierLightInkMuted,
    primary = AtelierLightPrimary,
    onPrimary = AtelierLightOnPrimary,
    emerald = AtelierLightEmerald,
    gold = AtelierLightGold,
    rose = AtelierLightRose
)

val LocalStudioColors = staticCompositionLocalOf { LightPaperStudioColors }
val LocalIsPaperTheme = staticCompositionLocalOf { true }

@Composable
fun MedAtlasTheme(
    isPaperTheme: Boolean = true,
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
            colorScheme = if (isPaperTheme) LightAtelierColorScheme else DarkAtelierColorScheme,
            typography = MedAtlasTypography,
            shapes = MedAtlasShapes,
            content = content
        )
    }
}

@Composable
fun WarmPaperScope(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightAtelierColorScheme,
        typography = MedAtlasTypography,
        shapes = MedAtlasShapes,
        content = content
    )
}
