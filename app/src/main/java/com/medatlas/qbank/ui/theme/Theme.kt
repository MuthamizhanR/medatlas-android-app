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
// MedAtlas OS Flagship Obsidian-Editorial Tonal Palette
// -----------------------------------------------------------------------------
val StitchLowest = Color(0xFF090B10)           // Deepest Rail, Topbar, Canvas Wells, Footer
val StitchSurface = Color(0xFF0E1117)          // Primary Workspace Canvas
val StitchLow = Color(0xFF151923)              // Level-1 Elevated Cards & Inspector
val StitchContainer = Color(0xFF1B202E)        // Nested Telemetry Tiles & Sub-Cards
val StitchHigh = Color(0xFF232A3B)             // Raised Buttons, Active Chapter Card, Chips
val StitchHighest = Color(0xFF2E374D)          // Progress Tracks & Raised Highlights

val StitchOnSurface = Color(0xFFF1F5F9)
val StitchOnSurfaceVariant = Color(0xFF94A3B8)
val StitchOutline = Color(0xFF475569)
val StitchOutlineVariant = Color(0xFF262E42)

val StitchPrimaryGlow = Color(0xFF38D9C0)      // Refined Clinical Mint-Teal Accent
val StitchMintCore = Color(0xFF14B8A6)         // Active Rail Pill / Primary Container
val StitchPrimaryDim = Color(0xFF2DD4BF)
val StitchOnPrimary = Color(0xFF042F2E)
val StitchOnPrimaryContainer = Color(0xFF064E3B)

val StitchEmerald = Color(0xFF34D399)          // Secondary / Focus Forest / Accuracy Good
val StitchEmeraldContainer = Color(0xFF059669)
val StitchOnEmerald = Color(0xFF022C22)

val StitchGold = Color(0xFFF5B942)             // Tertiary / Warm Champagne-Amber Pearl
val StitchGoldContainer = Color(0xFFD97706)
val StitchOnGold = Color(0xFF3B1F00)

val StitchRose = Color(0xFFFB7185)             // Refined Coral-Rose Error / Attention
val StitchRoseContainer = Color(0xFF9F1239)
val StitchOnRose = Color(0xFF4C0519)
val StitchOnRoseContainer = Color(0xFFFFE4E6)

// Semantic Aliases (Propagates Stitch Palette Across Every Screen Seamlessly)
val ObsidianBg = StitchSurface
val SlateSurface = StitchLow
val SlateSurfaceElevated = StitchContainer
val SlateSurfaceHigher = StitchHigh
val SlateOutline = StitchOutlineVariant.copy(alpha = 0.55f)
val ClinicalTeal = StitchPrimaryGlow
val ClinicalTealDark = StitchMintCore
val DiagnosticCyan = StitchPrimaryDim
val AmberGold = StitchGold
val ClinicalEmerald = StitchEmerald
val ClinicalRose = StitchRose
val InkLight = StitchOnSurface
val InkMuted = StitchOnSurfaceVariant

// Crisp Clinical Paper Tokens (Stitch High-Contrast Light Study Surface & Articles)
data class PaperColors(
    val background: Color = Color(0xFFF8F9FA),
    val sheet: Color = Color(0xFFFFFFFF),
    val sheetAlt: Color = Color(0xFFEEF1F5),
    val border: Color = Color(0xFFE2E8F0),
    val ink: Color = Color(0xFF1A1A2E),
    val muted: Color = Color(0xFF64748B),
    val coreBg: Color = Color(0xFFEBF5FB),
    val coreBorder: Color = Color(0xFF2471A3),
    val pearlBg: Color = Color(0xFFEAF9F5),
    val pearlBorder: Color = Color(0xFF117A65),
    val pyqBg: Color = Color(0xFFFEF2F2),
    val pyqBorder: Color = Color(0xFFDC2626),
    val whyBg: Color = Color(0xFFFFFBEB),
    val whyBorder: Color = Color(0xFFD97706),
    val mnemonicBg: Color = Color(0xFFF5EEF8),
    val mnemonicBorder: Color = Color(0xFF6C3483),
    val rxBg: Color = Color(0xFFFDF2E9),
    val rxBorder: Color = Color(0xFFBA4A00),
    val correctBg: Color = Color(0xFFECFDF5),
    val correctBorder: Color = Color(0xFF059669),
    val wrongBg: Color = Color(0xFFFEF2F2),
    val wrongBorder: Color = Color(0xFFDC2626)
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
    primary = Color(0xFF117A65),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEAF9F5),
    onPrimaryContainer = Color(0xFF0B4A3E),
    secondary = Color(0xFF2471A3),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBF5FB),
    onSecondaryContainer = Color(0xFF0E2F44),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFFBEB),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFF8F9FA),
    onBackground = Color(0xFF1A1A2E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A2E),
    surfaceVariant = Color(0xFFEEF1F5),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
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
        fontFamily = RobotoFlexFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = RobotoFlexFamily,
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
        fontFamily = RobotoFlexFamily,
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
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.65.sp
    )
)

val MedAtlasShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MedAtlasTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPaperColors provides PaperColors()) {
        MaterialTheme(
            colorScheme = DarkClinicalColorScheme,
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
