package com.medatlas.qbank.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import dev.chrisbanes.haze.hazeChild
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.PlusJakartaFamily

/**
 * MedAtlas OS v9.0 — Brand-New Geometric "Spatial Pulse-Prism" Vector Logo
 * Matches the new ic_launcher_fg.xml adaptive icon: frosted indigo prism + Apple Music Crimson-Rose ECG pulse.
 */
@Composable
fun MedAtlasPulsePrismLogo(
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val cyan = Color(0xFF00C2FF)
    val mPath = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.43f

        // Soft Meta Blue ambient halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(studio.primary.copy(alpha = 0.30f), cyan.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(cx, cy),
                radius = minOf(w, h) * 0.54f
            ),
            radius = minOf(w, h) * 0.54f,
            center = Offset(cx, cy)
        )

        // Outer Meta Horizon Spatial Ring
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(studio.primary, cyan),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = (w * 0.085f).coerceAtLeast(2.2f))
        )

        // Geometric M-Ribbon
        mPath.reset()
        mPath.moveTo(w * 0.30f, h * 0.62f)
        mPath.lineTo(w * 0.30f, h * 0.38f)
        mPath.lineTo(cx, h * 0.54f)
        mPath.lineTo(w * 0.70f, h * 0.38f)
        mPath.lineTo(w * 0.70f, h * 0.62f)

        drawPath(
            path = mPath,
            brush = Brush.linearGradient(listOf(cyan, Color.White)),
            style = Stroke(
                width = (w * 0.095f).coerceAtLeast(2.4f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/**
 * Apple Music / Fluent 2 Mica Spatial Glass Card
 * Features 24dp squircle corners, layered frosted gradient sheen, 1dp specular top-rim highlight,
 * and optional ambient color-bleed radial bloom.
 */
@Composable
fun SpatialGlassCard(
    modifier: Modifier = Modifier,
    accentGlow: Color? = null,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val studio = LocalStudioColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glass_card_press"
    )

    val topRim = if (studio.isLight) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.16f)
    val midRim = accentGlow?.copy(alpha = if (studio.isLight) 0.25f else 0.34f) ?: studio.border.copy(alpha = 0.72f)
    val bottomRim = if (studio.isLight) studio.border else Color.White.copy(alpha = 0.04f)

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(topRim, midRim, bottomRim)),
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = shape,
        color = if (studio.isLight) studio.card.copy(alpha = 0.92f) else studio.card.copy(alpha = 0.86f),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    // Top frosted acrylic sheen
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (studio.isLight) 0.35f else 0.06f),
                                Color.Transparent
                            ),
                            endY = size.height * 0.45f
                        )
                    )
                    // Optional ambient color-bleed bloom
                    if (accentGlow != null) {
                        val center = Offset(size.width * 0.88f, size.height * 0.14f)
                        val r = (size.width * 0.58f).coerceAtLeast(130f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accentGlow.copy(alpha = if (studio.isLight) 0.11f else 0.22f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = r
                            ),
                            radius = r,
                            center = center
                        )
                    }
                }
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Tactile Spring-Physics Glass Pill Button (Apple Music / macOS Sonoma style)
 */
@Composable
fun SpringGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = true,
    accent: Color = LocalStudioColors.current.primary
) {
    val studio = LocalStudioColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "spring_btn_scale"
    )
    val shape = RoundedCornerShape(999.dp)

    val bgBrush = if (filled) {
        Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.82f)))
    } else {
        Brush.verticalGradient(
            listOf(
                if (studio.isLight) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.10f),
                if (studio.isLight) studio.cardAlt.copy(alpha = 0.75f) else studio.elevated.copy(alpha = 0.65f)
            )
        )
    }
    val borderBrush = if (filled) {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), Color.Transparent))
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = if (studio.isLight) 0.8f else 0.20f), studio.border))
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(46.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (filled) Color.White else studio.ink,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                fontFamily = PlusJakartaFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (filled) Color.White else studio.ink,
                maxLines = 1
            )
        }
    }
}

/**
 * Tactile Circular Frosted Glass Icon Button (Video HUD, Top Bar, Quick Actions)
 */
@Composable
fun SpringGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    tint: Color = LocalStudioColors.current.ink,
    active: Boolean = false,
    accent: Color = LocalStudioColors.current.primary
) {
    val studio = LocalStudioColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "spring_icon_scale"
    )
    val bg = when {
        active -> accent.copy(alpha = 0.22f)
        studio.isLight -> Color.White.copy(alpha = 0.82f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val border = if (active) accent.copy(alpha = 0.65f) else studio.border.copy(alpha = 0.75f)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) accent else tint,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

/**
 * GPU-Accelerated Apple Music-Style Ambient Color-Bleed Mesh Backdrop
 * Reads animation state strictly inside Canvas draw scope for zero recomposition overhead.
 */
@Composable
fun SpatialAmbientMeshBackdrop(
    primaryBlob: Color = LocalStudioColors.current.primary,
    secondaryBlob: Color = Color(0xFF6366F1),
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val infinite = rememberInfiniteTransition(label = "spatial_mesh")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mesh_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { }
    ) {
        val w = size.width
        val h = size.height
        val a1 = if (studio.isLight) 0.08f else 0.18f
        val a2 = if (studio.isLight) 0.07f else 0.16f

        val c1 = Offset(w * (0.18f + 0.14f * phase), h * (0.14f + 0.08f * (1f - phase)))
        val c2 = Offset(w * (0.85f - 0.12f * phase), h * (0.28f + 0.12f * phase))
        val r1 = (minOf(w, h) * 0.75f).coerceAtLeast(220f)
        val r2 = (minOf(w, h) * 0.65f).coerceAtLeast(180f)

        drawCircle(
            brush = Brush.radialGradient(listOf(primaryBlob.copy(alpha = a1), Color.Transparent), center = c1, radius = r1),
            radius = r1,
            center = c1
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(secondaryBlob.copy(alpha = a2), Color.Transparent), center = c2, radius = r2),
            radius = r2,
            center = c2
        )
    }
}

/**
 * Apple Music Album-Cover Style Subject Card ("Jump Back In" Horizontal Carousel)
 */
@Composable
fun AppleMusicSubjectCoverCard(
    code: String,
    name: String,
    questionCount: Int,
    accuracy: Int,
    coverage: Float,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "album_cover_press"
    )
    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .spatialTilt3D(maxDegrees = 4f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .width(178.dp)
            .height(196.dp)
            .clip(shape)
            .background(Color(0xFF090D16))
            .border(
                0.75.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.24f),
                        accent.copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.05f)
                    )
                ),
                shape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        // Photorealistic 3D Smoked-Glass Spire Render Backdrop
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.medatlas.qbank.R.drawable.render_tower_spire_3d),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.62f }
        )
        // Refined architectural obsidian + subtle specialty rim atmosphere (ZERO glossy plastic!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.22f),
                            Color(0xFF090D16).copy(alpha = 0.56f),
                            Color(0xFF070A12).copy(alpha = 0.94f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0D121D).copy(alpha = 0.74f))
                        .border(0.75.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = code,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0D121D).copy(alpha = 0.72f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Start $name",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = name,
                    fontFamily = PlusJakartaFamily,
                    fontSize = 16.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (questionCount > 0) "$questionCount MCQs · ${if (accuracy > 0) "$accuracy% acc" else "Ready"}" else "Tap to import",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                ) {
                    val cr = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(Color.White.copy(alpha = 0.16f), cornerRadius = cr)
                    val frac = coverage.coerceIn(0f, 1f)
                    if (frac > 0.01f) {
                        drawRoundRect(accent, size = Size(size.width * frac, size.height), cornerRadius = cr)
                    }
                }
            }
        }
    }
}

/**
 * VisionOS Real Optical Frosted Glass Floating "Now Studying" Pill (GPU Haze Backdrop Blur + Dismiss X).
 */
@Composable
fun AppleMusicNowStudyingBar(
    title: String,
    subtitle: String,
    progressText: String,
    accent: Color,
    onResume: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val hazeState = LocalHazeState.current
    val shape = RoundedCornerShape(999.dp)
    val tintColor = if (studio.isLight) Color.White.copy(alpha = 0.80f) else Color(0xFF101520).copy(alpha = 0.68f)

    val blurMod = if (hazeState != null) {
        Modifier.hazeChild(
            state = hazeState,
            shape = shape,
            style = dev.chrisbanes.haze.HazeDefaults.style(
                backgroundColor = studio.canvas,
                tint = tintColor,
                blurRadius = 26.dp,
                noiseFactor = 0.08f
            )
        )
    } else {
        Modifier.background(tintColor, shape)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(blurMod)
            .border(
                0.75.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (studio.isLight) 0.85f else 0.24f),
                        accent.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.06f)
                    )
                ),
                shape
            )
            .clickable(onClick = onResume)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f))
                    .border(0.75.dp, accent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Resume",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = studio.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$subtitle · $progressText",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = studio.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(studio.primary.copy(alpha = 0.22f))
                    .border(0.75.dp, studio.primary.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Resume",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (studio.isLight) studio.primary else Color.White
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = if (studio.isLight) studio.primary else Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            if (onDismiss != null) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(studio.elevated.copy(alpha = 0.72f))
                        .border(0.75.dp, studio.border.copy(alpha = 0.65f), CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Outlined.Close,
                        contentDescription = "Dismiss resume bar",
                        tint = studio.inkMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
