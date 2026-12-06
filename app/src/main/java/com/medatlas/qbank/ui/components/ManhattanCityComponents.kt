package com.medatlas.qbank.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Elevator
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Timer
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.data.MedicalSubject
import com.medatlas.qbank.data.RetentionSnapshot
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.PlusJakartaFamily

/**
 * Data model representing a Skyscraper Building in Manhattan Medical City.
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
 * Multi-layered Liquid Glass / Meta Horizon OS Surface with diagonal specular sheen and 1dp frosted rim.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalStudioColors.current.primary,
    cornerRadius: Dp = 26.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(cornerRadius)

    val clickMod = if (onClick != null) {
        Modifier
            .oxygenSpringPress(interaction, pressedScale = 0.97f)
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    } else Modifier

    Column(
        modifier = modifier
            .then(clickMod)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = if (studio.isLight) {
                        listOf(studio.card.copy(alpha = 0.94f), studio.cardAlt.copy(alpha = 0.86f))
                    } else {
                        listOf(studio.card.copy(alpha = 0.88f), studio.canvas.copy(alpha = 0.94f))
                    },
                    start = Offset.Zero,
                    end = Offset(700f, 700f)
                )
            )
            .drawBehind {
                // Liquid Glass ambient color-bleed refraction
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = if (studio.isLight) 0.10f else 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.16f, size.height * 0.12f),
                        radius = size.maxDimension * 0.65f
                    ),
                    radius = size.maxDimension * 0.65f,
                    center = Offset(size.width * 0.16f, size.height * 0.12f)
                )
            }
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (studio.isLight) 0.85f else 0.30f),
                        accentColor.copy(alpha = 0.30f),
                        Color.White.copy(alpha = if (studio.isLight) 0.25f else 0.08f)
                    )
                ),
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Duolingo + Instagram Habit Retention Header Strip:
 * Daily Streak Flame, Freeze Shield, Clinical Rank XP Progress Bar, and Daily Quest Pills.
 */
@Composable
fun DopamineHeaderStrip(
    retention: RetentionSnapshot,
    isTablet: Boolean,
    onQuestTap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = studio.gold,
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Streak Flame + Freeze Shield
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = studio.rose.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, studio.rose.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = studio.rose, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${retention.streakDays}d Streak",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = studio.rose
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = studio.primary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = studio.primary, modifier = Modifier.size(13.dp))
                            Text(
                                text = "${retention.streakFreezes}x",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = studio.primary
                            )
                        }
                    }

                    if (retention.currentCombo >= 2) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = studio.gold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, studio.gold.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "⚡ ${retention.currentCombo} COMBO · ${retention.comboMultiplier}x",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = studio.gold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Clinical Rank & XP Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.MilitaryTech, contentDescription = null, tint = studio.gold, modifier = Modifier.size(18.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${retention.rankTitle} · Lv.${retention.level}",
                            fontFamily = PlusJakartaFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = studio.ink
                        )
                        Text(
                            text = "${retention.totalXp} XP (${retention.xpIntoLevel}/${retention.xpForNextLevel})",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            color = studio.gold
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { retention.levelProgress.coerceIn(0.03f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = studio.gold,
                trackColor = studio.track
            )

            // Daily Quests Horizontal Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                retention.quests.forEach { q ->
                    val accent = if (q.completed) studio.emerald else studio.primary
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = if (q.completed) 0.18f else 0.10f),
                        border = BorderStroke(1.dp, accent.copy(alpha = if (q.completed) 0.6f else 0.35f)),
                        modifier = Modifier.clickable { onQuestTap(q.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (q.completed) Icons.Outlined.CheckCircle else Icons.Outlined.Bolt,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${q.title} (${q.current.coerceAtMost(q.target)}/${q.target})",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (q.completed) studio.emerald else studio.ink
                            )
                            Text(
                                text = "+${q.rewardXp}XP",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = studio.gold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Twilight Manhattan Medical City Skyline!
 * Each medical subject (INI-CET 19-Subject City) or USMLE Organ System (USMLE City)
 * is rendered as a 3D Liquid Glass Skyscraper whose height reflects question count
 * and whose glowing lit windows reflect real mastery %.
 * Tapping any skyscraper opens its Building Floor Directory with a spring zoom-in transition.
 */
@Composable
fun ManhattanMedicalCitySection(
    isTablet: Boolean,
    cityTrack: String, // "inicet" or "usmle"
    onChangeTrack: (String) -> Unit,
    buildings: List<SkylineBuildingModel>,
    selectedBuildingId: String?,
    onSelectBuilding: (String?) -> Unit,
    onEnterBuildingFloor: (subjectId: String, timed: Boolean) -> Unit,
    onOpenImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val maxQs = remember(buildings) { (buildings.maxOfOrNull { it.questionCount } ?: 1).coerceAtLeast(1) }
    val selectedBuilding = remember(buildings, selectedBuildingId) {
        buildings.firstOrNull { it.subject.id == selectedBuildingId }
    }

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = if (cityTrack == "usmle") studio.rose else studio.primary,
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // District Header + INI-CET / USMLE City Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Apartment,
                            contentDescription = null,
                            tint = if (cityTrack == "usmle") studio.rose else studio.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (cityTrack == "usmle") "MANHATTAN · USMLE ORGAN-SYSTEM SKYLINE" else "MANHATTAN · INI-CET 19-SUBJECT SKYLINE",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            letterSpacing = 1.1.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (cityTrack == "usmle") studio.rose else studio.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Tap any skyscraper to take the elevator to its topic floors",
                        style = MaterialTheme.typography.bodySmall,
                        color = studio.inkMuted
                    )
                }
            }

            // City Track Switcher Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OxygenSegmentPill(
                    label = "INI-CET / NEET-PG (19 Towers)",
                    selected = cityTrack == "inicet",
                    onClick = { onChangeTrack("inicet") },
                    icon = Icons.Outlined.School,
                    accentColor = studio.primary
                )
                OxygenSegmentPill(
                    label = "USMLE Organ-System (14 Towers)",
                    selected = cityTrack == "usmle",
                    onClick = { onChangeTrack("usmle") },
                    icon = Icons.Outlined.Public,
                    accentColor = studio.rose
                )
            }

            // Twilight Skyline Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isTablet) 248.dp else 224.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = if (studio.isLight) {
                                listOf(Color(0xFF10192D), Color(0xFF1B2B4B), Color(0xFF0E1729))
                            } else {
                                listOf(Color(0xFF060913), Color(0xFF0E162B), Color(0xFF070A12))
                            }
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f))),
                        RoundedCornerShape(22.dp)
                    )
            ) {
                // Subtle Twilight Stars & Horizon Water Glow
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val horizonY = size.height * 0.86f
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0x332997FF), Color(0x55060913)),
                            startY = horizonY - 24f,
                            endY = size.height
                        ),
                        topLeft = Offset(0f, horizonY - 24f),
                        size = Size(size.width, size.height - horizonY + 24f)
                    )
                    // Ambient skyline stars
                    val starCoords = listOf(
                        0.08f to 0.14f, 0.19f to 0.09f, 0.31f to 0.18f, 0.44f to 0.10f,
                        0.58f to 0.15f, 0.71f to 0.08f, 0.84f to 0.17f, 0.93f to 0.11f
                    )
                    starCoords.forEach { (sx, sy) ->
                        drawCircle(Color.White.copy(alpha = 0.35f), radius = 1.6.dp.toPx(), center = Offset(size.width * sx, size.height * sy))
                    }
                    // Horizon glow line
                    drawLine(
                        color = Color(0x662997FF),
                        start = Offset(0f, horizonY),
                        end = Offset(size.width, horizonY),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }

                // Interactive Scrollable Glass Skyscrapers
                LazyRow(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    items(buildings, key = { "bldg_${it.subject.id}" }) { bldg ->
                        val isSelected = selectedBuildingId == bldg.subject.id
                        val heightFrac = if (bldg.questionCount == 0) 0.34f
                        else (0.44f + 0.52f * (bldg.questionCount.toFloat() / maxQs.toFloat()).coerceIn(0f, 1f))
                        val targetHeight = ((if (isTablet) 186 else 162) * heightFrac).dp
                        val animHeight by animateDpAsState(
                            targetValue = if (isSelected) targetHeight + 10.dp else targetHeight,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "tower_h"
                        )
                        val towerInteraction = remember(bldg.subject.id) { MutableInteractionSource() }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier
                                .width(if (isTablet) 82.dp else 72.dp)
                                .oxygenSpringPress(towerInteraction, pressedScale = 0.94f)
                                .clickable(interactionSource = towerInteraction, indication = null) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectBuilding(if (isSelected) null else bldg.subject.id)
                                }
                        ) {
                            // Floating Rooftop Question Count Beacon
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) bldg.subject.color else Color(0xCC111827),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) Color.White.copy(alpha = 0.7f) else bldg.subject.color.copy(alpha = 0.65f)
                                )
                            ) {
                                Text(
                                    text = if (bldg.questionCount > 0) "${bldg.questionCount}Q" else "NEW",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            Spacer(Modifier.height(4.dp))

                            // 3D Liquid Glass Skyscraper Body with Lit Floor Windows
                            Box(
                                modifier = Modifier
                                    .width(if (isTablet) 64.dp else 56.dp)
                                    .height(animHeight)
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height
                                    val spireH = 10.dp.toPx()
                                    val bodyTop = spireH

                                    // Rooftop Spire
                                    drawLine(
                                        color = if (isSelected) Color.White else bldg.subject.color.copy(alpha = 0.9f),
                                        start = Offset(w * 0.5f, 0f),
                                        end = Offset(w * 0.5f, bodyTop),
                                        strokeWidth = 2.dp.toPx()
                                    )
                                    drawCircle(
                                        color = if (bldg.questionCount > 0) bldg.subject.color else Color.White.copy(alpha = 0.4f),
                                        radius = 3.dp.toPx(),
                                        center = Offset(w * 0.5f, 2.dp.toPx())
                                    )

                                    // Tower Glass Facade
                                    drawRoundRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                bldg.subject.color.copy(alpha = if (isSelected) 0.72f else 0.42f),
                                                bldg.subject.darkColor.copy(alpha = 0.85f),
                                                Color(0xFF0B1120)
                                            ),
                                            startY = bodyTop,
                                            endY = h
                                        ),
                                        topLeft = Offset(0f, bodyTop),
                                        size = Size(w, h - bodyTop),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )

                                    // 3D Right Edge Shade
                                    drawRect(
                                        color = Color.Black.copy(alpha = 0.25f),
                                        topLeft = Offset(w * 0.76f, bodyTop + 4.dp.toPx()),
                                        size = Size(w * 0.24f, (h - bodyTop - 4.dp.toPx()).coerceAtLeast(0f))
                                    )

                                    // Specular Top-Left Edge Highlight
                                    drawLine(
                                        color = Color.White.copy(alpha = if (isSelected) 0.80f else 0.35f),
                                        start = Offset(2.dp.toPx(), bodyTop + 4.dp.toPx()),
                                        end = Offset(2.dp.toPx(), h - 4.dp.toPx()),
                                        strokeWidth = 1.2.dp.toPx()
                                    )

                                    // Glowing Floor Window Grid (Lit floors proportional to mastery/coverage)
                                    val floors = ((h - bodyTop - 16.dp.toPx()) / 12.dp.toPx()).toInt().coerceIn(3, 12)
                                    val litFloors = ((bldg.coverage.coerceAtLeast(if (bldg.accuracy > 0) bldg.accuracy / 100f else 0f)) * floors).toInt()
                                        .coerceAtLeast(if (bldg.questionCount > 0) 1 else 0)
                                    val cols = 3
                                    val winW = (w - 16.dp.toPx()) / cols - 3.dp.toPx()
                                    val winH = 5.dp.toPx()

                                    for (f in 0 until floors) {
                                        val isLit = (floors - 1 - f) < litFloors
                                        val wy = bodyTop + 8.dp.toPx() + f * 11.dp.toPx()
                                        if (wy + winH > h - 6.dp.toPx()) break
                                        for (c in 0 until cols) {
                                            val wx = 6.dp.toPx() + c * (winW + 4.dp.toPx())
                                            val winColor = when {
                                                isLit && bldg.accuracy >= 75 -> Color(0xFF00E599)
                                                isLit -> Color(0xFFFFD166)
                                                bldg.questionCount > 0 -> Color.White.copy(alpha = 0.22f)
                                                else -> Color.White.copy(alpha = 0.08f)
                                            }
                                            drawRoundRect(
                                                color = winColor,
                                                topLeft = Offset(wx, wy),
                                                size = Size(winW.coerceAtLeast(4f), winH),
                                                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(5.dp))

                            Text(
                                text = bldg.subject.name,
                                fontFamily = PlusJakartaFamily,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Zoom-In Interactive Building Floor Directory (appears when a skyscraper is tapped!)
            AnimatedVisibility(
                visible = selectedBuilding != null,
                enter = fadeIn(tween(200)) + expandVertically() + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(150)) + shrinkVertically() + scaleOut(targetScale = 0.96f)
            ) {
                selectedBuilding?.let { bldg ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = studio.elevated.copy(alpha = 0.94f),
                        border = BorderStroke(
                            1.2.dp,
                            Brush.linearGradient(listOf(bldg.subject.color.copy(alpha = 0.85f), Color.White.copy(alpha = 0.18f)))
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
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
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(bldg.subject.color, bldg.subject.darkColor))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Elevator, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                    Column {
                                        Text(
                                            text = "${bldg.subject.name} Tower",
                                            fontFamily = NewsreaderFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = studio.ink
                                        )
                                        Text(
                                            text = "${bldg.subject.code} · ${bldg.questionCount} MCQs · ${bldg.chapterCount} Floors · ${bldg.accuracy}% Mastery",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            color = bldg.subject.color
                                        )
                                    }
                                }
                                OxygenIconOrbButton(
                                    icon = Icons.Outlined.Close,
                                    contentDescription = "Close floor directory",
                                    onClick = { onSelectBuilding(null) },
                                    size = 34.dp
                                )
                            }

                            if (bldg.questionCount == 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (cityTrack == "usmle") "Import UWorld / NBME / Amboss / First Aid files to light up this tower's floors."
                                        else "Import QBank or PYQ packs to construct floors inside ${bldg.subject.name} Tower.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = studio.inkMuted,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    OxygenPopButton(
                                        text = if (cityTrack == "usmle") "Import USMLE" else "Import Files",
                                        onClick = onOpenImport,
                                        accentColor = bldg.subject.color,
                                        compact = true
                                    )
                                }
                            } else {
                                // Interactive Architectural Floors
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BuildingFloorRow(
                                        floorTag = "PENTHOUSE",
                                        title = "Serious Timed Exam Simulation (+4 / -1)",
                                        subtitle = "Full exam framing · Countdown timer · Mistake autopsy",
                                        accent = studio.rose,
                                        icon = Icons.Outlined.Timer,
                                        onClick = { onEnterBuildingFloor(bldg.subject.id, true) }
                                    )
                                    BuildingFloorRow(
                                        floorTag = "FLOOR ${bldg.chapterCount.coerceAtLeast(1)}F",
                                        title = "Explore All ${bldg.chapterCount.coerceAtLeast(1)} Topic Chapters (Tutor Mode)",
                                        subtitle = "${bldg.questionCount} MCQs · Instant pearls · Combo XP active",
                                        accent = bldg.subject.color,
                                        icon = Icons.Outlined.PlayArrow,
                                        onClick = { onEnterBuildingFloor(bldg.subject.id, false) }
                                    )
                                    if (bldg.flashcardCount > 0) {
                                        BuildingFloorRow(
                                            floorTag = "MEZZANINE",
                                            title = "${bldg.flashcardCount} Linked FSRS Flashcards",
                                            subtitle = "Spaced repetition pearls bound to ${bldg.subject.name}",
                                            accent = studio.gold,
                                            icon = Icons.Outlined.Style,
                                            onClick = { onEnterBuildingFloor(bldg.subject.id, false) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildingFloorRow(
    floorTag: String,
    title: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .oxygenSpringPress(interaction, pressedScale = 0.97f)
            .clip(shape)
            .background(studio.card.copy(alpha = 0.92f))
            .border(1.dp, accent.copy(alpha = 0.38f), shape)
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = accent.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
        ) {
            Text(
                text = floorTag,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = studio.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = studio.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}
