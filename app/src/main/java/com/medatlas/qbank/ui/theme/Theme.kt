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
// Stitch MedAtlas OS Material 3 Tonal Palette ("Tactile Clinical Glassmorphism")
// -----------------------------------------------------------------------------
val StitchLowest = Color(0xFF0D0D17)           // Studio Rail, Topbar, Canvas Wells, Footer
val StitchSurface = Color(0xFF12121D)          // Primary Workspace Canvas
val StitchLow = Color(0xFF1B1B25)              // Level-1 Cards, Subject Cards, Inspector
val StitchContainer = Color(0xFF1F1F29)        // Nested Telemetry Tiles & Sub-Cards
val StitchHigh = Color(0xFF292934)             // Raised Buttons, Active Chapter Card, Chips
val StitchHighest = Color(0xFF34343F)          // Progress Tracks & Raised Highlights

val StitchOnSurface = Color(0xFFE4E1F0)
val StitchOnSurfaceVariant = Color(0xFFBACAC5)
val StitchOutline = Color(0xFF859490)
val StitchOutlineVariant = Color(0xFF3C4A46)

val StitchPrimaryGlow = Color(0xFF57F1DB)      // Primary Mint Glow
val StitchMintCore = Color(0xFF2DD4BF)         // Primary Container / Active Rail Pill
val StitchPrimaryDim = Color(0xFF3CDDC7)
val StitchOnPrimary = Color(0xFF003731)
val StitchOnPrimaryContainer = Color(0xFF00574D)

val StitchEmerald = Color(0xFF4AE183)          // Secondary / Focus Forest / Accuracy Good
val StitchEmeraldContainer = Color(0xFF06BB63)
val StitchOnEmerald = Color(0xFF003919)

val StitchGold = Color(0xFFFFD651)             // Tertiary / High-Yield Pearl / Bookmarks
val StitchGoldContainer = Color(0xFFE3BA23)
val StitchOnGold = Color(0xFF3C2F00)

val StitchRose = Color(0xFFFFB4AB)             // Error / Wrong Answer / Attention Vector
val StitchRoseContainer = Color(0xFF93000A)
val StitchOnRose = Color(0xFF690005)
val StitchOnRoseContainer = Color(0xFFFFDAD6)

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
