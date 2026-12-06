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
 * 60fps Hardware-Layer Spring Press Physics.
 * Reads animation state strictly inside Modifier.graphicsLayer {} (zero layout recomposition).
 */
fun Modifier.oxygenSpringPress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "opticalSpringScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * VisionOS Architectural Primary Action Pill (Zero cartoon plastic gloss; refined 0.75dp frosted edge).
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
    val verticalPad = if (compact) 9.dp else 13.dp
    val horizontalPad = if (compact) 15.dp else 20.dp

    Box(
        modifier = modifier
            .oxygenSpringPress(interactionSource, pressedScale = 0.96f)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        effectiveAccent.copy(alpha = 0.94f),
                        Color(
                            red = (effectiveAccent.red * 0.76f).coerceIn(0f, 1f),
                            green = (effectiveAccent.green * 0.78f).coerceIn(0f, 1f),
                            blue = (effectiveAccent.blue * 0.86f).coerceIn(0f, 1f),
                            alpha = effectiveAccent.alpha
                        )
                    )
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.28f else 0.08f),
                        Color.White.copy(alpha = 0.05f)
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
 * VisionOS Matte Optical Frosted Outlined Pill.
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
            .oxygenSpringPress(interactionSource, pressedScale = 0.96f)
            .clip(shape)
            .background(
                if (studio.isLight) Color.White.copy(alpha = 0.78f)
                else Color(0xFF141923).copy(alpha = 0.82f)
            )
            .border(
                width = 0.75.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (studio.isLight) 0.8f else 0.20f),
                        accentColor.copy(alpha = 0.36f),
                        Color.White.copy(alpha = 0.05f)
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
                fontWeight = FontWeight.SemiBold,
                color = studio.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Spatial Frosted Glass Quick-Action Control Tile (Uniform Grid Aligned, Zero Plastic Gloss).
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
    OpticalFrostedGlassCard(
        modifier = modifier,
        accentColor = accentColor,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(15.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(0.75.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (!badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.32f))
                    ) {
                        Text(
                            text = badge,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = studio.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = studio.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Real Optical Frosted Glass Bento Card Container (delegates to OpticalFrostedGlassCard with 0.75dp rim).
 */
@Composable
fun OxygenBentoCard(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalStudioColors.current.primary,
    cornerRadius: Dp = 22.dp,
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
 * Compact Architectural Telemetry Pill (live exam score, offline cache progress, streaks).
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
            .oxygenSpringPress(interactionSource, pressedScale = 0.95f)
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    } else Modifier

    Row(
        modifier = modifier
            .then(clickMod)
            .clip(shape)
            .background(accentColor.copy(alpha = 0.14f))
            .border(0.75.dp, accentColor.copy(alpha = 0.36f), shape)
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
 * VisionOS Matte Optical Segment / Filter Pill (Zero plastic glare).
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

    val bgColor = when {
        selected -> accentColor.copy(alpha = 0.22f)
        studio.isLight -> Color.White.copy(alpha = 0.72f)
        else -> Color(0xFF141923).copy(alpha = 0.78f)
    }

    val borderBrush = if (selected) {
        Brush.linearGradient(listOf(accentColor.copy(alpha = 0.75f), accentColor.copy(alpha = 0.28f)))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(alpha = if (studio.isLight) 0.75f else 0.14f), Color.White.copy(alpha = 0.04f)))
    }

    Box(
        modifier = modifier
            .oxygenSpringPress(interactionSource, pressedScale = 0.95f)
            .clip(shape)
            .background(bgColor)
            .border(0.75.dp, borderBrush, shape)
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
                    tint = if (selected) accentColor else studio.inkMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) (if (studio.isLight) accentColor else Color.White) else studio.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * VisionOS Frosted Circular Icon Button.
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
            .oxygenSpringPress(interactionSource, pressedScale = 0.92f)
            .clip(CircleShape)
            .background(
                when {
                    active -> accentColor.copy(alpha = 0.24f)
                    studio.isLight -> Color.White.copy(alpha = 0.78f)
                    else -> Color(0xFF141923).copy(alpha = 0.82f)
                }
            )
            .border(
                0.75.dp,
                if (active) accentColor.copy(alpha = 0.65f) else Color.White.copy(alpha = if (studio.isLight) 0.7f else 0.14f),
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
                active -> accentColor
                else -> studio.ink
            },
            modifier = Modifier.size(size * 0.46f)
        )
    }
}
