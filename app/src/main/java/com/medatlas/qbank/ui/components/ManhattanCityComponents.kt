package com.medatlas.qbank.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.data.MedicalSubject
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.PlusJakartaFamily

/**
 * Data model representing a Distinct Pure-Vector Architectural Tower in Manhattan Medical City / USMLE Campus.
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
 * Zero-lag crisp solid surface container (replaces obscuring blurred glass).
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalStudioColors.current.primary,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    CrispVectorCard(
        modifier = modifier,
        accentColor = accentColor,
        cornerRadius = cornerRadius,
        contentPadding = contentPadding,
        onClick = onClick,
        content = content
    )
}

/**
 * Pure-Vector Distinct Architectural Skyline (INI-CET 19 Towers <-> USMLE 14 Organ Systems).
 * Every specialty tower has its OWN unique vector architectural silhouette (no identical towers,
 * zero bitmap lag, zero obscuring frosted glass!).
 */
@Composable
fun ManhattanMedicalCitySection(
    isTablet: Boolean,
    track: String,
    buildings: List<SkylineBuildingModel>,
    selectedBuildingId: String?,
    focusSubjectId: String? = null,
    compact: Boolean = false,
    onTrackChange: (String) -> Unit,
    onSelectBuilding: (String?) -> Unit,
    onEnterBuilding: (String) -> Unit,
    onOpenImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val selectedBuilding = remember(buildings, selectedBuildingId) {
        buildings.firstOrNull { it.subject.id == selectedBuildingId }
    }
    val totalTrackQs = remember(buildings) { buildings.sumOf { it.questionCount } }
    val totalTrackChapters = remember(buildings) { buildings.sumOf { it.chapterCount } }

    // If JARVIS focused a specific weak subject, sort it first so the skyline adapts in real time!
    val orderedBuildings = remember(buildings, focusSubjectId) {
        if (focusSubjectId.isNullOrBlank()) buildings
        else buildings.sortedByDescending { it.subject.id == focusSubjectId }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
    ) {
        // Crisp Header + INI-CET / USMLE Track Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = if (track == "usmle") Icons.Outlined.Public else Icons.Outlined.Apartment,
                        contentDescription = null,
                        tint = studio.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (track == "usmle") "USMLE ORGAN-SYSTEM TOWERS (14)" else "INI-CET CLINICAL TOWERS (19)",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = studio.primary
                    )
                }
                Text(
                    text = "$totalTrackQs MCQs across $totalTrackChapters module floors · Distinct vector architecture",
                    style = MaterialTheme.typography.bodySmall,
                    color = studio.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OxygenSegmentPill(
                    label = "INI-CET",
                    selected = track == "inicet",
                    onClick = { onTrackChange("inicet") },
                    accentColor = studio.primary
                )
                OxygenSegmentPill(
                    label = "USMLE",
                    selected = track == "usmle",
                    onClick = { onTrackChange("usmle") },
                    accentColor = studio.emerald
                )
            }
        }

        // Pure-Vector Architectural Skyline Strip (Every Building Has a Unique Vector Silhouette!)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(orderedBuildings, key = { it.subject.id }) { b ->
                val isSelected = b.subject.id == selectedBuildingId
                val isJarvisFocus = b.subject.id == focusSubjectId
                DistinctVectorTowerCard(
                    model = b,
                    selected = isSelected,
                    jarvisFocused = isJarvisFocus,
                    compact = compact,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isSelected) onEnterBuilding(b.subject.id)
                        else onSelectBuilding(b.subject.id)
                    }
                )
            }
        }

        // Expanding Clean Building Floor Directory
        AnimatedVisibility(
            visible = selectedBuilding != null,
            enter = fadeIn() + expandVertically(animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)),
            exit = fadeOut() + shrinkVertically()
        ) {
            selectedBuilding?.let { b ->
                CrispVectorCard(
                    accentColor = b.subject.color,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(16.dp),
                    highlighted = true,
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
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(b.subject.color.copy(alpha = 0.14f))
                                        .border(1.dp, b.subject.color.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Elevator, contentDescription = null, tint = b.subject.color, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text(
                                        text = "${b.subject.name} Tower",
                                        fontFamily = NewsreaderFamily,
                                        fontSize = 19.sp,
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
                                size = 32.dp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TowerStatCell("F1 · BANK", "${b.questionCount} Qs", "${b.attemptedCount} solved", b.subject.color, Modifier.weight(1f))
                            TowerStatCell("F2 · ACC", if (b.accuracy > 0) "${b.accuracy}%" else "—", "${(b.coverage * 100).toInt()}% done", studio.emerald, Modifier.weight(1f))
                            TowerStatCell("F3 · FSRS", "${b.flashcardCount}", "Cards", studio.gold, Modifier.weight(1f))
                        }

                        if (b.questionCount > 0) {
                            OxygenPopButton(
                                text = "Launch ${b.subject.name} Briefing",
                                onClick = { onEnterBuilding(b.subject.id) },
                                icon = Icons.AutoMirrored.Outlined.ArrowForward,
                                accentColor = b.subject.color,
                                compact = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            OxygenPopButton(
                                text = "Import ${b.subject.name} Modules",
                                onClick = onOpenImport,
                                icon = Icons.Outlined.School,
                                accentColor = b.subject.color,
                                compact = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DistinctVectorTowerCard(
    model: SkylineBuildingModel,
    selected: Boolean,
    jarvisFocused: Boolean,
    compact: Boolean,
    onClick: () -> Unit
) {
    val studio = LocalStudioColors.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    val accent = model.subject.color
    val borderCol = when {
        selected -> accent
        jarvisFocused -> studio.emerald
        else -> studio.border
    }

    Column(
        modifier = Modifier
            .oxygenSpringPress(interaction, pressedScale = 0.97f)
            .width(if (compact) 118.dp else 132.dp)
            .clip(shape)
            .background(studio.card)
            .border(if (selected || jarvisFocused) 1.4.dp else 1.dp, borderCol, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = model.subject.code,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            if (jarvisFocused) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(studio.emerald.copy(alpha = 0.16f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text("AI", fontFamily = JetBrainsMonoFamily, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = studio.emerald)
                }
            } else if (model.accuracy > 0) {
                Text(
                    text = "${model.accuracy}%",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (model.accuracy >= 70) studio.emerald else studio.gold
                )
            }
        }

        // Unique Per-Specialty Architectural Vector Building Silhouette
        SpecialtyVectorTowerArt(
            subjectId = model.subject.id,
            accent = accent,
            coverage = model.coverage,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 54.dp else 66.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = model.subject.name,
                fontFamily = PlusJakartaFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = studio.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (model.questionCount > 0) "${model.questionCount} Qs · ${model.chapterCount.coerceAtLeast(1)}F" else "Empty",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                color = studio.inkMuted,
                maxLines = 1
            )
            LinearProgressIndicator(
                progress = { model.coverage.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accent,
                trackColor = studio.track
            )
        }
    }
}

@Composable
private fun TowerStatCell(
    tag: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = studio.elevated,
        border = BorderStroke(1.dp, studio.border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tag, fontFamily = JetBrainsMonoFamily, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
            Text(value, fontFamily = JetBrainsMonoFamily, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = studio.ink, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = studio.inkMuted, maxLines = 1)
        }
    }
}
