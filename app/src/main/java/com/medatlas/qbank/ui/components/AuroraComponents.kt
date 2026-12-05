package com.medatlas.qbank.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.PlusJakartaFamily

/**
 * MedAtlas OS v7.1 — GPU-Accelerated Aurora Hero Spotlight Card
 * Designed from the Mistral Large 4 UI spec & verified against Compose BOM 2024.06.00.
 * Uses GPU drawBehind radial gradients + animated Canvas readiness ring (zero RenderEffect/blur crashes).
 */
@Composable
fun AuroraHeroSpotlightCard(
    isTablet: Boolean,
    totalQuestionCount: Int,
    totalFlashcardCount: Int,
    dueFlashcardCount: Int,
    moduleCount: Int,
    overallAcc: Int,
    totalAttempted: Int,
    onStartDailyRounds: () -> Unit,
    onOpenImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val shape = RoundedCornerShape(22.dp)

    // Subtle slow ambient aurora drift (GPU-only drawBehind, zero recomposition of children)
    val infinite = rememberInfiniteTransition(label = "aurora_drift")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_phase"
    )

    val jadeAlpha = if (studio.isLight) 0.10f else 0.22f
    val goldAlpha = if (studio.isLight) 0.08f else 0.16f
    val topHighlight = if (studio.isLight) {
        studio.primary.copy(alpha = 0.22f)
    } else {
        studio.primary.copy(alpha = 0.34f)
    }

    val readinessScore = if (totalAttempted > 0) {
        overallAcc.coerceIn(0, 100)
    } else if (totalQuestionCount > 0) {
        100
    } else {
        0
    }
    val readinessLabel = if (totalAttempted > 0) "ACCURACY" else if (totalQuestionCount > 0) "READY" else "EMPTY"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(topHighlight, studio.border, studio.gold.copy(alpha = if (studio.isLight) 0.18f else 0.24f))
                ),
                shape = shape
            ),
        shape = shape,
        color = studio.card,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val jadeCenter = Offset(
                        x = w * (0.14f + 0.08f * drift),
                        y = h * (0.12f + 0.06f * (1f - drift))
                    )
                    val goldCenter = Offset(
                        x = w * (0.88f - 0.07f * drift),
                        y = h * (0.82f - 0.08f * drift)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(studio.primary.copy(alpha = jadeAlpha), Color.Transparent),
                            center = jadeCenter,
                            radius = (w * 0.62f).coerceAtLeast(180f)
                        ),
                        radius = (w * 0.62f).coerceAtLeast(180f),
                        center = jadeCenter
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(studio.gold.copy(alpha = goldAlpha), Color.Transparent),
                            center = goldCenter,
                            radius = (w * 0.50f).coerceAtLeast(140f)
                        ),
                        radius = (w * 0.50f).coerceAtLeast(140f),
                        center = goldCenter
                    )
                }
                .padding(horizontal = if (isTablet) 24.dp else 18.dp, vertical = if (isTablet) 22.dp else 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Eyebrow pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (dueFlashcardCount > 0) studio.gold else studio.primary)
                        )
                        Text(
                            text = if (dueFlashcardCount > 0) {
                                "$dueFlashcardCount FSRS CARDS DUE TODAY"
                            } else {
                                "OFFLINE CLINICAL WORKSPACE"
                            },
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp,
                            color = if (dueFlashcardCount > 0) studio.gold else studio.primary
                        )
                    }

                    Text(
                        text = "Clinical Atlas",
                        fontFamily = NewsreaderFamily,
                        fontSize = if (isTablet) 34.sp else 28.sp,
                        lineHeight = if (isTablet) 40.sp else 34.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = studio.ink
                    )

                    Text(
                        text = if (totalQuestionCount > 0) {
                            "$totalQuestionCount MCQs · $moduleCount modules · $totalFlashcardCount FSRS cards · $dueFlashcardCount due"
                        } else {
                            "Import QBanks, PYQs, or Anki decks to begin offline clinical practice with FSRS flashcards and paired lectures."
                        },
                        fontFamily = PlusJakartaFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = studio.inkMuted
                    )

                    Spacer(Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (totalQuestionCount > 0) {
                            Button(
                                onClick = onStartDailyRounds,
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("hero_daily_rounds_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = studio.primary,
                                    contentColor = studio.onPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    "Today's Rounds",
                                    fontFamily = PlusJakartaFamily,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenImport,
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("hero_import_button"),
                                border = BorderStroke(1.dp, studio.border),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, tint = studio.ink, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Import Files",
                                    fontFamily = PlusJakartaFamily,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = studio.ink
                                )
                            }
                        } else {
                            Button(
                                onClick = onOpenImport,
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("hero_import_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = studio.primary,
                                    contentColor = studio.onPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    "Add Study Files",
                                    fontFamily = PlusJakartaFamily,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Right-side GPU Readiness Ring (full ring on tablet, compact badge on phone)
                AuroraReadinessRing(
                    percent = readinessScore,
                    label = readinessLabel,
                    ringSize = if (isTablet) 108.dp else 76.dp,
                    strokeWidth = if (isTablet) 8.dp else 6.dp
                )
            }
        }
    }
}

@Composable
fun AuroraReadinessRing(
    percent: Int,
    label: String,
    ringSize: Dp = 96.dp,
    strokeWidth: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100) / 100f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "readiness_sweep"
    )
    val arcColor = when {
        percent >= 75 -> studio.primary
        percent >= 50 -> studio.gold
        percent > 0 -> studio.rose
        else -> studio.inkMuted
    }

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Base track
            drawArc(
                color = studio.track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Soft outer glow halo
            if (animatedProgress > 0.01f) {
                drawArc(
                    color = arcColor.copy(alpha = if (studio.isLight) 0.18f else 0.26f),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx * 2.1f, cap = StrokeCap.Round)
                )
                // Crisp foreground arc
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(arcColor, studio.emerald, studio.gold, arcColor)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (ringSize >= 96.dp) 22.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                color = studio.ink
            )
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (ringSize >= 96.dp) 9.sp else 8.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                color = studio.inkMuted
            )
        }
    }
}

/**
 * MedAtlas OS v7.1 — Fluid Segment Dock
 * Reusable pill-segmented control with animated color transitions and hairline focus framing.
 */
@Composable
fun FluidSegmentDock(
    items: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val containerShape = RoundedCornerShape(16.dp)
    val itemShape = RoundedCornerShape(12.dp)

    Surface(
        modifier = modifier,
        shape = containerShape,
        color = studio.card,
        border = BorderStroke(1.dp, studio.border)
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (key, label) ->
                val active = key == selectedKey
                val bg by animateColorAsState(
                    targetValue = if (active) studio.primary.copy(alpha = 0.16f) else Color.Transparent,
                    animationSpec = tween(durationMillis = 180),
                    label = "segment_bg"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (active) studio.primary.copy(alpha = 0.65f) else Color.Transparent,
                    animationSpec = tween(durationMillis = 180),
                    label = "segment_border"
                )
                val textColor by animateColorAsState(
                    targetValue = if (active) studio.ink else studio.inkMuted,
                    animationSpec = tween(durationMillis = 180),
                    label = "segment_ink"
                )

                Box(
                    modifier = Modifier
                        .clip(itemShape)
                        .background(bg)
                        .border(1.dp, borderColor, itemShape)
                        .clickable { onSelect(key) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = PlusJakartaFamily,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
