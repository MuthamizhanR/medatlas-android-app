package com.medatlas.qbank.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Elevator
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.R
import com.medatlas.qbank.data.MedicalSubject
import com.medatlas.qbank.data.RetentionSnapshot
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.PlusJakartaFamily
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.hazeChild

/**
 * Data model representing a 3D Architectural Skyscraper Tower in Manhattan Medical City / USMLE Campus.
 */
data class SkylineBuildingModel(
    val subject: MedicalSubject,
    val questionCount: Int,
    val chapterCount: Int,
    val attemptedCount: Int,
    val accuracy: Int,
    val coverage: Float,
    val flashcardCount: Int
)

/**
 * Unified Optical Frosted Glass Container (Zero glossy plastic — delegates to SpatialLiquidGlass3D).
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalStudioColors.current.primary,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    OpticalFrostedGlassCard(
        modifier = modifier,
        accentColor = accentColor,
        cornerRadius = cornerRadius,
        contentPadding = contentPadding,
        onClick = onClick,
        content = content
    )
}

/**
 * Legacy-compatible hook upgraded to Dr. Atlas 3D Attending Physician Mentor Card.
 */
@Composable
fun DopamineHeaderStrip(
    retention: RetentionSnapshot,
    isTablet: Boolean,
    totalQuestions: Int = 0,
    dueFlashcards: Int = 0,
    onQuickRounds: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    DrAtlasMentorCard(
        retention = retention,
        totalQuestions = totalQuestions,
        dueFlashcards = dueFlashcards,
        isTablet = isTablet,
        onQuickRounds = onQuickRounds,
        modifier = modifier
    )
}

/**
 * Photorealistic 3D Manhattan Medical City (INI-CET 19 Towers) & USMLE Biomedical Campus (14 Towers).
 * Replaces 2D Canvas rectangle drawings with real Octane/Stitch 3D architectural renders,
 * live gyroscope 3D depth parallax, real GPU Haze frosted glass HUDs, and 3D tilted smoked-glass spires.
 */
@Composable
fun ManhattanMedicalCitySection(
    isTablet: Boolean,
    track: String,
    buildings: List<SkylineBuildingModel>,
    selectedBuildingId: String?,
    onTrackChange: (String) -> Unit,
    onSelectBuilding: (String?) -> Unit,
    onEnterBuilding: (String) -> Unit,
    onOpenImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val maxQs = remember(buildings) { (buildings.maxOfOrNull { it.questionCount } ?: 1).coerceAtLeast(1) }
    val selectedBuilding = remember(buildings, selectedBuildingId) {
        buildings.firstOrNull { it.subject.id == selectedBuildingId }
    }
    val totalTrackQs = remember(buildings) { buildings.sumOf { it.questionCount } }
    val totalTrackChapters = remember(buildings) { buildings.sumOf { it.chapterCount } }
    val heroDrawable = if (track == "usmle") R.drawable.render_usmle_campus_3d else R.drawable.render_manhattan_skyline_3d
    val heroAccent = if (track == "usmle") studio.emerald else studio.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Cinema-Grade 3D Architectural Skyline Hero Stage with Live Gyro Parallax & Real GPU Haze Blur
        Spatial3DHeroStage(
            drawableRes = heroDrawable,
            contentDescription = if (track == "usmle") "USMLE 3D Biomedical Campus" else "Manhattan Medical City 3D Twilight Skyline",
            height = if (isTablet) 256.dp else 224.dp,
            accentColor = heroAccent,
            cornerRadius = 26.dp
        ) { heroHaze ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isTablet) 22.dp else 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Real GPU Frosted Glass Track Switcher Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val pillShape = RoundedCornerShape(999.dp)
                    Row(
                        modifier = Modifier
                            .clip(pillShape)
                            .hazeChild(
                                state = heroHaze,
                                shape = pillShape,
                                style = HazeDefaults.style(
                                    backgroundColor = Color(0xFF070B14),
                                    tint = Color(0xFF0C121E).copy(alpha = 0.56f),
                                    blurRadius = 20.dp,
                                    noiseFactor = 0.06f
                                )
                            )
                            .border(0.75.dp, Color.White.copy(alpha = 0.22f), pillShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (track == "usmle") Icons.Outlined.Public else Icons.Outlined.Apartment,
                            contentDescription = null,
                            tint = heroAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (track == "usmle") "USMLE BIOMEDICAL CAMPUS · 14" else "MANHATTAN MEDICAL CITY · 19",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.6.sp
                        )
                    }

                    // Track Toggle Buttons (Frosted Glass)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("inicet" to "INI-CET", "usmle" to "USMLE").forEach { (key, label) ->
                            val active = track == key
                            val chipShape = RoundedCornerShape(999.dp)
                            Box(
                                modifier = Modifier
                                    .clip(chipShape)
                                    .hazeChild(
                                        state = heroHaze,
                                        shape = chipShape,
                                        style = HazeDefaults.style(
                                            backgroundColor = Color(0xFF070B14),
                                            tint = if (active) heroAccent.copy(alpha = 0.36f) else Color(0xFF0C121E).copy(alpha = 0.54f),
                                            blurRadius = 18.dp,
                                            noiseFactor = 0.05f
                                        )
                                    )
                                    .border(
                                        0.75.dp,
                                        if (active) heroAccent.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.18f),
                                        chipShape
                                    )
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTrackChange(key)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Bottom Frosted Glass Headline & Live City Telemetry
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (track == "usmle") "Organ-System Research District" else "Clinical Tower District",
                        fontFamily = NewsreaderFamily,
                        fontSize = if (isTablet) 28.sp else 23.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (totalTrackQs > 0) {
                            "$totalTrackQs indexed MCQs across $totalTrackChapters module floors · Select any 3D tower to inspect floors"
                        } else {
                            "Import ${if (track == "usmle") "UWorld / NBME / Amboss" else "Marrow / PrepLadder / DAMS"} modules to illuminate the towers"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.80f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. Photorealistic 3D Architectural Tower Deck (Each tower backed by 3D rendered glass spire + Gyro 3D tilt!)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(buildings, key = { it.subject.id }) { b ->
                val isSelected = b.subject.id == selectedBuildingId
                Spatial3DSkyscraperCard(
                    model = b,
                    maxQuestions = maxQs,
                    selected = isSelected,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isSelected) onEnterBuilding(b.subject.id)
                        else onSelectBuilding(b.subject.id)
                    }
                )
            }
        }

        // 3. Animated Building Floor Directory (Real Optical Frosted Glass, Crisp Grid Alignment)
        AnimatedVisibility(
            visible = selectedBuilding != null,
            enter = fadeIn() + expandVertically(animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut() + shrinkVertically()
        ) {
            selectedBuilding?.let { b ->
                OpticalFrostedGlassCard(
                    accentColor = b.subject.color,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(b.subject.color.copy(alpha = 0.16f))
                                        .border(0.75.dp, b.subject.color.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Elevator, contentDescription = null, tint = b.subject.color, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text(
                                        text = "${b.subject.name} Tower",
                                        fontFamily = NewsreaderFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = studio.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${b.subject.code} · ${b.chapterCount.coerceAtLeast(1)} Floors · ${b.questionCount} MCQs · ${b.flashcardCount} Cards",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = studio.inkMuted
                                    )
                                }
                            }
                            OxygenIconOrbButton(
                                icon = Icons.Outlined.Close,
                                contentDescription = "Close tower directory",
                                onClick = { onSelectBuilding(null) },
                                size = 34.dp
                            )
                        }

                        // 3 Architectural Floor Access Rows (Uniform Spacing)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TowerFloorStatTile(
                                floor = "F1 · LOBBY",
                                title = "${b.questionCount} Qs",
                                subtitle = if (b.attemptedCount > 0) "${b.attemptedCount} solved" else "Fresh block",
                                accent = b.subject.color,
                                modifier = Modifier.weight(1f)
                            )
                            TowerFloorStatTile(
                                floor = "F2 · MASTERY",
                                title = if (b.accuracy > 0) "${b.accuracy}%" else "—",
                                subtitle = "${(b.coverage * 100).toInt()}% lit",
                                accent = studio.emerald,
                                modifier = Modifier.weight(1f)
                            )
                            TowerFloorStatTile(
                                floor = "F3 · FSRS",
                                title = "${b.flashcardCount}",
                                subtitle = "Cards linked",
                                accent = studio.gold,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (b.questionCount > 0) {
                                OxygenPopButton(
                                    text = "Enter ${b.subject.code} Briefing",
                                    onClick = { onEnterBuilding(b.subject.id) },
                                    icon = Icons.AutoMirrored.Outlined.ArrowForward,
                                    accentColor = b.subject.color,
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                OxygenPopButton(
                                    text = "Import ${b.subject.name} Modules",
                                    onClick = onOpenImport,
                                    icon = Icons.Outlined.School,
                                    accentColor = b.subject.color,
                                    compact = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Spatial3DSkyscraperCard(
    model: SkylineBuildingModel,
    maxQuestions: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "towerScale3d"
    )
    val cardHeight by animateDpAsState(
        targetValue = if (selected) 186.dp else 174.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "towerHeight3d"
    )
    val shape = RoundedCornerShape(20.dp)
    val accent = model.subject.color
    val heightRatio = (model.questionCount.toFloat() / maxQuestions.coerceAtLeast(1)).coerceIn(0.14f, 1f)

    Box(
        modifier = Modifier
            .spatialTilt3D(maxDegrees = 5f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .width(132.dp)
            .height(cardHeight)
            .clip(shape)
            .background(Color(0xFF080C15))
            .border(
                width = if (selected) 1.25.dp else 0.75.dp,
                brush = Brush.linearGradient(
                    listOf(
                        if (selected) accent else Color.White.copy(alpha = 0.24f),
                        accent.copy(alpha = if (selected) 0.75f else 0.28f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                shape = shape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        // Real Photorealistic 3D Smoked-Glass Skyscraper Spire Render
        Image(
            painter = painterResource(id = R.drawable.render_tower_spire_3d),
            contentDescription = "${model.subject.name} 3D Tower",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = if (model.questionCount > 0) 0.78f else 0.36f
                    scaleX = 1.08f
                    scaleY = 1.08f
                }
        )

        // Subtle obsidian architectural scrim + specialty illumination floor wash
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = if (selected) 0.24f else 0.12f),
                            Color(0xFF070B14).copy(alpha = 0.42f),
                            Color(0xFF060911).copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0C121E).copy(alpha = 0.76f))
                        .border(0.75.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = model.subject.code,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.28f))
                            .border(0.75.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = model.subject.name,
                    fontFamily = PlusJakartaFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    lineHeight = 16.sp,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (model.questionCount > 0) "${model.questionCount} Qs · ${model.chapterCount.coerceAtLeast(1)}F" else "Empty Tower",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.5.sp,
                    color = Color.White.copy(alpha = 0.74f),
                    maxLines = 1
                )
                LinearProgressIndicator(
                    progress = { if (model.coverage > 0f) model.coverage else heightRatio * 0.35f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
            }
        }
    }
}

@Composable
private fun TowerFloorStatTile(
    floor: String,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = studio.elevated.copy(alpha = 0.68f),
        border = BorderStroke(0.75.dp, studio.border.copy(alpha = 0.65f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(floor, fontFamily = JetBrainsMonoFamily, fontSize = 8.5.sp, color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(title, fontFamily = JetBrainsMonoFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = studio.ink, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = studio.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
