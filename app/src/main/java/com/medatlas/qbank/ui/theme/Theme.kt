package com.medatlas.qbank.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
// MedAtlas OS v7.0 — Rebuilt Obsidian Aurora Studio (Dark) & Crisp Editorial Daylight (Light)
// -----------------------------------------------------------------------------
val StitchLowest = Color(0xFF06080D)           // Ultra-deep OLED Rail, Topbar, Canvas Wells
val StitchSurface = Color(0xFF0B0F17)          // Primary Workspace Canvas
val StitchLow = Color(0xFF121826)              // Level-1 Elevated Cards & Inspector
val StitchContainer = Color(0xFF192234)        // Nested Telemetry Tiles & Floating Pills
val StitchHigh = Color(0xFF222D44)             // Raised Buttons, Active Chapter Card, Chips
val StitchHighest = Color(0xFF2E3B57)          // Progress Tracks & Raised Highlights

val StitchOnSurface = Color(0xFFF4F7FB)
val StitchOnSurfaceVariant = Color(0xFF8E9BB0)
val StitchOutline = Color(0xFF3A4763)
val StitchOutlineVariant = Color(0xFF222B3F)

val StitchPrimaryGlow = Color(0xFF00E5B0)      // Electric Jade Primary Accent
val StitchMintCore = Color(0xFF00C89A)         // Active Accent Container
val StitchPrimaryDim = Color(0xFF00B88A)
val StitchOnPrimary = Color(0xFF001E17)
val StitchOnPrimaryContainer = Color(0xFF003B2A)

val StitchEmerald = Color(0xFF34D399)          // Secondary / Focus Forest / Accuracy Good
val StitchEmeraldContainer = Color(0xFF059669)
val StitchOnEmerald = Color(0xFF022C22)

val StitchGold = Color(0xFFF6C158)             // Warm Champagne Gold Pearl
val StitchGoldContainer = Color(0xFFC28624)
val StitchOnGold = Color(0xFF2E1900)

val StitchRose = Color(0xFFFF5E7E)             // Luminous Clinical Coral Error
val StitchRoseContainer = Color(0xFF9F1239)
val StitchOnRose = Color(0xFF4C0519)
val StitchOnRoseContainer = Color(0xFFFFE4E6)

// Semantic Aliases (Propagates v7.0 Palette Across Every Screen Seamlessly)
val ObsidianBg = StitchSurface
val SlateSurface = StitchLow
val SlateSurfaceElevated = StitchContainer
val SlateSurfaceHigher = StitchHigh
val SlateOutline = StitchOutlineVariant.copy(alpha = 0.60f)
val ClinicalTeal = StitchPrimaryGlow
val ClinicalTealDark = StitchMintCore
val DiagnosticCyan = StitchPrimaryDim
val AmberGold = StitchGold
val ClinicalEmerald = StitchEmerald
val ClinicalRose = StitchRose
val InkLight = StitchOnSurface
val InkMuted = StitchOnSurfaceVariant

// Crisp Editorial Daylight Paper Tokens
data class PaperColors(
    val background: Color = Color(0xFFF7F4ED),
    val sheet: Color = Color(0xFFFFFFFF),
    val sheetAlt: Color = Color(0xFFEFECE3),
    val border: Color = Color(0xFFE2DCD0),
    val ink: Color = Color(0xFF141821),
    val muted: Color = Color(0xFF606978),
    val coreBg: Color = Color(0xFFEBF5FB),
    val coreBorder: Color = Color(0xFF1D628F),
    val pearlBg: Color = Color(0xFFE6F6F1),
    val pearlBorder: Color = Color(0xFF0A7B66),
    val pyqBg: Color = Color(0xFFFEF2F2),
    val pyqBorder: Color = Color(0xFFC43E4B),
    val whyBg: Color = Color(0xFFFDF8EB),
    val whyBorder: Color = Color(0xFFA66E1E),
    val mnemonicBg: Color = Color(0xFFF5EEF8),
    val mnemonicBorder: Color = Color(0xFF6C3483),
    val rxBg: Color = Color(0xFFFDF2E9),
    val rxBorder: Color = Color(0xFFBA4A00),
    val correctBg: Color = Color(0xFFECFDF5),
    val correctBorder: Color = Color(0xFF1E7E5B),
    val wrongBg: Color = Color(0xFFFEF2F2),
    val wrongBorder: Color = Color(0xFFC43E4B)
)

val LocalPaperColors = staticCompositionLocalOf { PaperColors() }

private val DarkClinicalColorScheme = darkColorScheme(
    primary = StitchPrimaryGlow,
    onPrimary = StitchOnPrimary,
    primaryContainer = StitchMintCore,
    onPrimaryContainer = StitchOnPrimaryContainer,
    secondary = StitchEmerald,
    onSecondary = StitchOnEmerald,
    secondaryContainer = StitchEmeraldContainer,
    onSecondaryContainer = Color(0xFF004320),
    tertiary = StitchGold,
    onTertiary = StitchOnGold,
    tertiaryContainer = StitchGoldContainer,
    onTertiaryContainer = Color(0xFF5D4B00),
    background = StitchSurface,
    onBackground = StitchOnSurface,
    surface = StitchSurface,
    onSurface = StitchOnSurface,
    surfaceVariant = StitchHigh,
    onSurfaceVariant = StitchOnSurfaceVariant,
    surfaceContainerLowest = StitchLowest,
    surfaceContainerLow = StitchLow,
    surfaceContainer = StitchContainer,
    surfaceContainerHigh = StitchHigh,
    surfaceContainerHighest = StitchHighest,
    outline = StitchOutline,
    outlineVariant = StitchOutlineVariant,
    error = StitchRose,
    onError = StitchOnRose,
    errorContainer = StitchRoseContainer,
    onErrorContainer = StitchOnRoseContainer
)

private val CrispPaperColorScheme = lightColorScheme(
    primary = Color(0xFF0A7B66),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6F6F1),
    onPrimaryContainer = Color(0xFF064B3E),
    secondary = Color(0xFF1D628F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBF5FB),
    onSecondaryContainer = Color(0xFF0E2F44),
    tertiary = Color(0xFFA66E1E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFDF8EB),
    onTertiaryContainer = Color(0xFF6B440E),
    background = Color(0xFFF7F4ED),
    onBackground = Color(0xFF141821),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141821),
    surfaceVariant = Color(0xFFEFECE3),
    onSurfaceVariant = Color(0xFF606978),
    outline = Color(0xFFCFC8B8),
    outlineVariant = Color(0xFFE2DCD0),
    error = Color(0xFFC43E4B),
    onError = Color.White,
    errorContainer = Color(0xFFFEF2F2),
    onErrorContainer = Color(0xFF991B1B)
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
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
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
    rail = StitchLowest,
    canvas = StitchSurface,
    card = StitchLow,
    cardAlt = StitchContainer,
    elevated = StitchHigh,
    track = StitchHighest,
    border = StitchOutlineVariant.copy(alpha = 0.72f),
    ink = StitchOnSurface,
    inkMuted = StitchOnSurfaceVariant,
    primary = StitchPrimaryGlow,
    onPrimary = StitchOnPrimary,
    emerald = StitchEmerald,
    gold = StitchGold,
    rose = StitchRose
)

val LightPaperStudioColors = StudioColors(
    isLight = true,
    rail = Color(0xFFEDE9DF),
    canvas = Color(0xFFF7F4ED),
    card = Color(0xFFFFFFFF),
    cardAlt = Color(0xFFEFECE3),
    elevated = Color(0xFFE6E1D5),
    track = Color(0xFFDAD4C6),
    border = Color(0xFFE2DCD0),
    ink = Color(0xFF141821),
    inkMuted = Color(0xFF606978),
    primary = Color(0xFF0A7B66),
    onPrimary = Color(0xFFFFFFFF),
    emerald = Color(0xFF1E7E5B),
    gold = Color(0xFFA66E1E),
    rose = Color(0xFFC43E4B)
)

val LocalStudioColors = staticCompositionLocalOf { DarkStudioColors }
val LocalIsPaperTheme = staticCompositionLocalOf { false }

@Composable
fun MedAtlasTheme(
    isPaperTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalPaperColors provides PaperColors(),
        LocalStudioColors provides if (isPaperTheme) LightPaperStudioColors else DarkStudioColors,
        LocalIsPaperTheme provides isPaperTheme
    ) {
        MaterialTheme(
            colorScheme = if (isPaperTheme) CrispPaperColorScheme else DarkClinicalColorScheme,
            typography = MedAtlasTypography,
            shapes = MedAtlasShapes,
            content = content
        )
    }
}

@Composable
fun WarmPaperScope(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CrispPaperColorScheme,
        typography = MedAtlasTypography,
        shapes = MedAtlasShapes,
        content = content
    )
}
