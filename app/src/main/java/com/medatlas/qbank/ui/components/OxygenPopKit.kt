package com.medatlas.qbank.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors

/**
 * 60fps Hardware-Layer OnePlus OxygenOS 15 Spring Press Bounce.
 * Reads animation state strictly inside Modifier.graphicsLayer {} (zero layout recomposition).
 */
fun Modifier.oxygenSpringPress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.95f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "oxygenSpringScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * OnePlus OxygenOS 15 Luminous Pop Button.
 * Features vertical luminous gradient fill, 1dp specular top-rim highlight,
 * ambient radial glow behind the capsule, 60fps spring press bounce, and tactile haptics.
 */
@Composable
fun OxygenPopButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = LocalStudioColors.current.primary,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    compact: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)
    val effectiveAccent = if (enabled) accentColor else accentColor.copy(alpha = 0.35f)
    val gradTop = effectiveAccent
    val gradBottom = Color(
        red = (effectiveAccent.red * 0.78f).coerceIn(0f, 1f),
        green = (effectiveAccent.green * 0.78f).coerceIn(0f, 1f),
        blue = (effectiveAccent.blue * 0.88f).coerceIn(0f, 1f),
        alpha = effectiveAccent.alpha
    )
    val verticalPad = if (compact) 9.dp else 13.dp
    val horizontalPad = if (compact) 15.dp else 20.dp

    Box(
        modifier = modifier
            .oxygenSpringPress(interactionSource, pressedScale = 0.94f)
            .drawBehind {
                if (enabled) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                effectiveAccent.copy(alpha = 0.34f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.62f),
                            radius = size.maxDimension * 0.72f
                        ),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
            }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(gradTop, gradBottom)))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.42f else 0.12f),
                        Color.White.copy(alpha = 0.06f)
                    )
                ),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = horizontalPad, vertical = verticalPad),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (compact) 11.5.sp else 12.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * OnePlus OxygenOS 15 Frosted Glass Outlined Pop Pill.
 */
@Composable
fun OxygenPopOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = LocalStudioColors.current.primary,
    compact: Boolean = false
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)

    Box(
        modifier = modifier
            .oxygenSpringPress(interactionSource, pressedScale = 0.94f)
            .clip(shape)
            .background(studio.card.copy(alpha = 0.92f))
            .border(
                width = 1.15.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.65f),
                        accentColor.copy(alpha = 0.22f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(
                horizontal = if (compact) 13.dp else 17.dp,
                vertical = if (compact) 8.dp else 11.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(if (compact) 15.dp else 17.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                color = studio.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * OnePlus OxygenOS 15 Control Center / Shelf Squircle Quick-Action Tile.
 */
@Composable
fun OxygenControlTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .oxygenSpringPress(interactionSource, pressedScale = 0.95f)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        studio.elevated.copy(alpha = 0.96f),
                        studio.card.copy(alpha = 0.96f)
                    )
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.24f),
                        radius = size.maxDimension * 0.65f
                    ),
                    radius = size.maxDimension * 0.65f,
                    center = Offset(size.width * 0.18f, size.height * 0.24f)
                )
            }
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.24f),
                        accentColor.copy(alpha = 0.26f),
                        studio.border.copy(alpha = 0.45f)
                    )
                ),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Luminous circular OxygenOS icon orb
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accentColor,
                                    accentColor.copy(alpha = 0.72f)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = badge,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    color = studio.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * OnePlus OxygenOS 15 Shelf Bento Card Container with specular top-lit border.
 */
@Composable
fun OxygenBentoCard(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalStudioColors.current.primary,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(cornerRadius)

    val clickableMod = if (onClick != null) {
        Modifier
            .oxygenSpringPress(interactionSource, pressedScale = 0.97f)
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    } else Modifier

    Column(
        modifier = modifier
            .then(clickableMod)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        studio.card.copy(alpha = 0.98f),
                        studio.cardAlt.copy(alpha = 0.94f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.22f),
                        accentColor.copy(alpha = 0.22f),
                        studio.border.copy(alpha = 0.45f)
                    )
                ),
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Compact OnePlus OxygenOS Telemetry Pill (live exam score, offline cache progress, streaks).
 */
@Composable
fun OxygenStatPill(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)

    val clickMod = if (onClick != null) {
        Modifier
            .oxygenSpringPress(interactionSource, pressedScale = 0.94f)
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    } else Modifier

    Row(
        modifier = modifier
            .then(clickMod)
            .clip(shape)
            .background(accentColor.copy(alpha = 0.15f))
            .border(1.dp, accentColor.copy(alpha = 0.45f), shape)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1
        )
        if (label.isNotBlank()) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.5.sp,
                color = studio.inkMuted,
                maxLines = 1
            )
        }
    }
}

/**
 * OnePlus OxygenOS 15 Luminous Segment / Filter Pill.
 * Replaces flat M3 FilterChip, SegmentedButton, and StudyModePill across all secondary pages.
 */
@Composable
fun OxygenSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = LocalStudioColors.current.primary
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(999.dp)

    val bgBrush = if (selected) {
        Brush.verticalGradient(
            listOf(
                accentColor,
                Color(
                    red = (accentColor.red * 0.78f).coerceIn(0f, 1f),
                    green = (accentColor.green * 0.78f).coerceIn(0f, 1f),
                    blue = (accentColor.blue * 0.88f).coerceIn(0f, 1f),
                    alpha = accentColor.alpha
                )
            )
        )
    } else {
        Brush.verticalGradient(listOf(studio.elevated.copy(alpha = 0.9f), studio.card.copy(alpha = 0.9f)))
    }

    val borderBrush = if (selected) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f)))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), studio.border.copy(alpha = 0.55f)))
    }

    Box(
        modifier = modifier
            .oxygenSpringPress(interactionSource, pressedScale = 0.93f)
            .drawBehind {
                if (selected) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.32f), Color.Transparent),
                            center = Offset(size.width * 0.5f, size.height * 0.6f),
                            radius = size.maxDimension * 0.72f
                        ),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                    )
                }
            }
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else accentColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) Color.White else studio.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * OnePlus OxygenOS 15 Circular Tactile Glass Orb Icon Button.
 */
@Composable
fun OxygenIconOrbButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = LocalStudioColors.current.primary,
    active: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 40.dp
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(size)
            .oxygenSpringPress(interactionSource, pressedScale = 0.90f)
            .clip(CircleShape)
            .background(
                if (active) Brush.verticalGradient(listOf(accentColor, accentColor.copy(alpha = 0.76f)))
                else Brush.verticalGradient(listOf(studio.elevated, studio.card))
            )
            .border(
                1.dp,
                if (active) Color.White.copy(alpha = 0.42f) else studio.border.copy(alpha = 0.7f),
                CircleShape
            )
            .clickable(enabled = enabled, interactionSource = interactionSource, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = when {
                !enabled -> studio.inkMuted.copy(alpha = 0.4f)
                active -> Color.White
                else -> studio.ink
            },
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

