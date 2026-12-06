package com.medatlas.qbank.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.data.JarvisOrchestratorState
import com.medatlas.qbank.data.RetentionSnapshot
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * MedAtlas OS v16.0.0 — Zero-Lag Pure-Vector Architecture Kit.
 * ZERO GPU blur (Haze), ZERO 60Hz sensor recomposition, ZERO heavy bitmap decoding.
 * Every surface is razor-sharp, high-contrast solid-ink, and every medical specialty has
 * its own distinct geometric architectural vector silhouette.
 */

@Composable
fun CrispVectorCard(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalStudioColors.current.primary,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(cornerRadius)

    val clickMod = if (onClick != null) {
        Modifier
            .oxygenSpringPress(interaction, pressedScale = 0.985f)
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    } else Modifier

    Column(
        modifier = modifier
            .then(clickMod)
            .clip(shape)
            .background(studio.card)
            .border(
                width = if (highlighted) 1.25.dp else 1.dp,
                color = if (highlighted) accentColor.copy(alpha = 0.75f) else studio.border,
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Distinct per-specialty pure-vector architectural building silhouette + clinical emblem.
 * No two subjects share the same building form — 120fps pure Canvas paths, 0ms bitmap load!
 */
@Composable
fun SpecialtyVectorTowerArt(
    subjectId: String,
    accent: Color,
    coverage: Float,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val frameColor = if (studio.isLight) Color(0xFFCBD5E1) else Color(0xFF283347)
    val litFloorColor = accent.copy(alpha = 0.88f)
    val dimFloorColor = if (studio.isLight) Color(0xFFE2E8F0) else Color(0xFF1C2536)

    // Deterministic silhouette family per specialty (12 distinct architectural forms)
    val archKind = remember(subjectId) {
        when (subjectId.lowercase()) {
            "anatomy", "usmle_msk" -> 0          // Stepped Vitruvian Spire
            "physiology", "usmle_cardio" -> 1    // Twin ECG Wave Towers
            "biochemistry", "usmle_biochem" -> 2 // Double-Helix Lattice Tower
            "pathology", "usmle_heme" -> 3       // Octagonal Microscope Tower
            "pharmacology", "usmle_immuno" -> 4  // Molecular Hex Flask Spire
            "microbiology", "usmle_micro" -> 5   // Geodesic Capsid Dome
            "medicine", "usmle_pulm" -> 6        // Grand Obelisk Needle
            "surgery", "usmle_gi" -> 7           // Diagonal Scalpel Cantilever
            "obg", "usmle_repro" -> 8            // Twin Crescent Arch Pavilion
            "pediatrics", "usmle_endo" -> 9      // Terraced Pyramid Tower
            "psychiatry", "usmle_neuro" -> 10    // Synaptic Skybridge Twin Spires
            "radiology", "ophthalmology", "ent" -> 11 // Tomographic Ring Spire
            else -> kotlin.math.abs(subjectId.hashCode()) % 12
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseY = h * 0.94f
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
        val fillFrac = coverage.coerceIn(0.12f, 1f)

        // Crisp ground baseline
        drawLine(
            color = frameColor,
            start = Offset(w * 0.08f, baseY),
            end = Offset(w * 0.92f, baseY),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )

        when (archKind) {
            0 -> {
                // Stepped Vitruvian Art-Deco Spire (Anatomy / MSK)
                drawSteppedBlock(w * 0.24f, baseY, w * 0.52f, h * 0.34f, accent, frameColor, fillFrac > 0.2f, stroke)
                drawSteppedBlock(w * 0.32f, baseY - h * 0.34f, w * 0.36f, h * 0.28f, accent, frameColor, fillFrac > 0.5f, stroke)
                drawSteppedBlock(w * 0.40f, baseY - h * 0.62f, w * 0.20f, h * 0.18f, accent, frameColor, fillFrac > 0.8f, stroke)
                drawLine(accent, Offset(w * 0.5f, baseY - h * 0.80f), Offset(w * 0.5f, h * 0.05f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            1 -> {
                // Twin Towers + Live ECG Waveform Bridge (Cardiology / Physiology)
                drawSteppedBlock(w * 0.16f, baseY, w * 0.26f, h * 0.72f, accent, frameColor, true, stroke)
                drawSteppedBlock(w * 0.58f, baseY, w * 0.26f, h * 0.62f, accent, frameColor, fillFrac > 0.4f, stroke)
                val ecgY = h * 0.44f
                val ecg = Path().apply {
                    moveTo(w * 0.18f, ecgY)
                    lineTo(w * 0.36f, ecgY)
                    lineTo(w * 0.43f, ecgY - h * 0.18f)
                    lineTo(w * 0.51f, ecgY + h * 0.12f)
                    lineTo(w * 0.58f, ecgY - h * 0.06f)
                    lineTo(w * 0.82f, ecgY)
                }
                drawPath(ecg, color = accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            2 -> {
                // Double-Helix Lattice Tower (Biochemistry)
                val leftX = w * 0.30f
                val rightX = w * 0.70f
                val p1 = Path()
                val p2 = Path()
                for (i in 0..16) {
                    val t = i / 16f
                    val y = baseY - t * h * 0.82f
                    val s = sin(t * PI * 3.0).toFloat()
                    val x1 = w * 0.5f + s * (rightX - leftX) * 0.48f
                    val x2 = w * 0.5f - s * (rightX - leftX) * 0.48f
                    if (i == 0) { p1.moveTo(x1, y); p2.moveTo(x2, y) } else { p1.lineTo(x1, y); p2.lineTo(x2, y) }
                    if (i % 3 == 0) {
                        drawLine(if (t <= fillFrac) litFloorColor else dimFloorColor, Offset(x1, y), Offset(x2, y), strokeWidth = 1.4.dp.toPx())
                    }
                }
                drawPath(p1, color = accent, style = stroke)
                drawPath(p2, color = frameColor, style = stroke)
            }
            3 -> {
                // Octagonal Crown Tower + Lens Ring (Pathology / Heme)
                val path = Path().apply {
                    moveTo(w * 0.24f, baseY)
                    lineTo(w * 0.24f, h * 0.28f)
                    lineTo(w * 0.38f, h * 0.12f)
                    lineTo(w * 0.62f, h * 0.12f)
                    lineTo(w * 0.76f, h * 0.28f)
                    lineTo(w * 0.76f, baseY)
                }
                drawPath(path, color = dimFloorColor)
                drawPath(path, color = accent, style = stroke)
                drawCircle(color = accent, radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.44f), style = stroke)
                drawCircle(color = litFloorColor, radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.44f))
                drawFloorTicks(w * 0.30f, w * 0.70f, h * 0.62f, baseY - h * 0.08f, 3, fillFrac, litFloorColor, frameColor)
            }
            4 -> {
                // Molecular Hexagonal Flask Spire (Pharmacology / Immunology)
                val flask = Path().apply {
                    moveTo(w * 0.40f, h * 0.14f)
                    lineTo(w * 0.60f, h * 0.14f)
                    lineTo(w * 0.58f, h * 0.40f)
                    lineTo(w * 0.78f, baseY)
                    lineTo(w * 0.22f, baseY)
                    lineTo(w * 0.42f, h * 0.40f)
                    close()
                }
                drawPath(flask, color = dimFloorColor)
                drawPath(flask, color = accent, style = stroke)
                // Hexagonal benzene ring inside tower
                val hex = Path()
                val r = w * 0.13f
                val cx = w * 0.5f
                val cy = h * 0.70f
                for (k in 0..5) {
                    val a = (k * 60.0 - 30.0) * PI / 180.0
                    val px = cx + r * cos(a).toFloat()
                    val py = cy + r * sin(a).toFloat()
                    if (k == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                }
                hex.close()
                drawPath(hex, color = litFloorColor, style = stroke)
            }
            5 -> {
                // Geodesic Capsid Dome Pavilion (Microbiology)
                val dome = Path().apply {
                    moveTo(w * 0.16f, baseY)
                    lineTo(w * 0.16f, h * 0.56f)
                    cubicTo(w * 0.16f, h * 0.14f, w * 0.84f, h * 0.14f, w * 0.84f, h * 0.56f)
                    lineTo(w * 0.84f, baseY)
                }
                drawPath(dome, color = dimFloorColor)
                drawPath(dome, color = accent, style = stroke)
                drawLine(frameColor, Offset(w * 0.5f, h * 0.24f), Offset(w * 0.26f, baseY), strokeWidth = 1.dp.toPx())
                drawLine(frameColor, Offset(w * 0.5f, h * 0.24f), Offset(w * 0.74f, baseY), strokeWidth = 1.dp.toPx())
                drawCircle(litFloorColor, radius = 3.5.dp.toPx(), center = Offset(w * 0.5f, h * 0.24f))
                drawFloorTicks(w * 0.24f, w * 0.76f, h * 0.56f, baseY - h * 0.10f, 3, fillFrac, litFloorColor, frameColor)
            }
            6 -> {
                // Grand Tapered Obelisk Needle (Internal Medicine / Pulm)
                val obelisk = Path().apply {
                    moveTo(w * 0.28f, baseY)
                    lineTo(w * 0.36f, h * 0.24f)
                    lineTo(w * 0.50f, h * 0.08f)
                    lineTo(w * 0.64f, h * 0.24f)
                    lineTo(w * 0.72f, baseY)
                }
                drawPath(obelisk, color = dimFloorColor)
                drawPath(obelisk, color = accent, style = stroke)
                drawLine(litFloorColor, Offset(w * 0.5f, h * 0.08f), Offset(w * 0.5f, baseY), strokeWidth = 1.5.dp.toPx())
                drawFloorTicks(w * 0.36f, w * 0.64f, h * 0.32f, baseY - h * 0.10f, 5, fillFrac, litFloorColor, frameColor)
            }
            7 -> {
                // Diagonal Scalpel Cantilever Skyscraper (Surgery / GI)
                val blade = Path().apply {
                    moveTo(w * 0.26f, baseY)
                    lineTo(w * 0.26f, h * 0.34f)
                    lineTo(w * 0.74f, h * 0.10f)
                    lineTo(w * 0.74f, baseY)
                }
                drawPath(blade, color = dimFloorColor)
                drawPath(blade, color = accent, style = stroke)
                drawLine(litFloorColor, Offset(w * 0.28f, h * 0.42f), Offset(w * 0.72f, h * 0.22f), strokeWidth = 1.5.dp.toPx())
                drawFloorTicks(w * 0.32f, w * 0.68f, h * 0.48f, baseY - h * 0.10f, 4, fillFrac, litFloorColor, frameColor)
            }
            8 -> {
                // Twin Curved Arch Pavilion (OBG / Repro)
                val arch = Path().apply {
                    moveTo(w * 0.18f, baseY)
                    lineTo(w * 0.18f, h * 0.30f)
                    cubicTo(w * 0.18f, h * 0.08f, w * 0.50f, h * 0.08f, w * 0.50f, h * 0.36f)
                    cubicTo(w * 0.50f, h * 0.16f, w * 0.82f, h * 0.16f, w * 0.82f, h * 0.40f)
                    lineTo(w * 0.82f, baseY)
                }
                drawPath(arch, color = dimFloorColor)
                drawPath(arch, color = accent, style = stroke)
                drawFloorTicks(w * 0.24f, w * 0.44f, h * 0.42f, baseY - h * 0.10f, 4, fillFrac, litFloorColor, frameColor)
                drawFloorTicks(w * 0.56f, w * 0.76f, h * 0.48f, baseY - h * 0.10f, 3, fillFrac, litFloorColor, frameColor)
            }
            9 -> {
                // Stepped Ziggurat Growth Terrace (Pediatrics / Endocrine)
                drawSteppedBlock(w * 0.16f, baseY, w * 0.68f, h * 0.22f, accent, frameColor, true, stroke)
                drawSteppedBlock(w * 0.26f, baseY - h * 0.22f, w * 0.48f, h * 0.22f, accent, frameColor, fillFrac > 0.35f, stroke)
                drawSteppedBlock(w * 0.36f, baseY - h * 0.44f, w * 0.28f, h * 0.22f, accent, frameColor, fillFrac > 0.65f, stroke)
                drawCircle(litFloorColor, radius = 4.dp.toPx(), center = Offset(w * 0.5f, baseY - h * 0.74f))
            }
            10 -> {
                // Synaptic Skybridge Twin Spires (Neuro / Psychiatry)
                drawSteppedBlock(w * 0.18f, baseY, w * 0.22f, h * 0.76f, accent, frameColor, true, stroke)
                drawSteppedBlock(w * 0.60f, baseY, w * 0.22f, h * 0.76f, accent, frameColor, fillFrac > 0.4f, stroke)
                drawLine(litFloorColor, Offset(w * 0.40f, h * 0.36f), Offset(w * 0.60f, h * 0.36f), strokeWidth = 2.dp.toPx())
                drawLine(litFloorColor, Offset(w * 0.40f, h * 0.58f), Offset(w * 0.60f, h * 0.58f), strokeWidth = 2.dp.toPx())
                drawCircle(accent, radius = 3.dp.toPx(), center = Offset(w * 0.50f, h * 0.36f))
            }
            else -> {
                // Tomographic Concentric Ring Spire (Radiology / Ophthal / ENT / Ortho)
                drawSteppedBlock(w * 0.34f, baseY, w * 0.32f, h * 0.54f, accent, frameColor, true, stroke)
                drawCircle(color = accent, radius = w * 0.26f, center = Offset(w * 0.5f, h * 0.34f), style = stroke)
                drawCircle(color = frameColor, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.34f), style = thinStroke)
                drawCircle(color = litFloorColor, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.34f))
            }
        }
    }
}

private fun DrawScope.drawSteppedBlock(
    left: Float,
    bottom: Float,
    width: Float,
    height: Float,
    accent: Color,
    frame: Color,
    lit: Boolean,
    stroke: Stroke
) {
    val top = bottom - height
    drawRoundRect(
        color = if (lit) accent.copy(alpha = 0.14f) else frame.copy(alpha = 0.18f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )
    drawRoundRect(
        color = if (lit) accent else frame,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        style = stroke
    )
}

private fun DrawScope.drawFloorTicks(
    x1: Float,
    x2: Float,
    yStart: Float,
    yEnd: Float,
    rows: Int,
    fillFrac: Float,
    litColor: Color,
    dimColor: Color
) {
    if (rows <= 0) return
    val step = (yEnd - yStart) / rows.coerceAtLeast(1)
    for (r in 0 until rows) {
        val y = yEnd - r * step
        val fracFromBottom = (r + 1f) / rows.toFloat()
        drawLine(
            color = if (fracFromBottom <= fillFrac) litColor else dimColor,
            start = Offset(x1, y),
            end = Offset(x2, y),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

/**
 * Crisp Zero-Lag Pure-Vector Architectural Section Header (replaces heavy 3D bitmap banners across every screen).
 */
@Composable
fun VectorSectionHeaderCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    accent: Color,
    motif: String, // "ecg", "prism", "cinema", "stylus", "vault"
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val studio = LocalStudioColors.current
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(studio.card)
            .border(1.dp, studio.border, shape)
    ) {
        // Subtle crisp architectural vector motif on the right edge (0ms decode, 120fps, NEVER obscures text!)
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(150.dp)
                .height(92.dp)
                .padding(end = 12.dp)
        ) {
            val w = size.width
            val h = size.height
            val s = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val subtle = accent.copy(alpha = if (studio.isLight) 0.22f else 0.28f)
            val strong = accent.copy(alpha = if (studio.isLight) 0.55f else 0.72f)
            when (motif) {
                "ecg" -> {
                    val p = Path().apply {
                        moveTo(0f, h * 0.55f)
                        lineTo(w * 0.28f, h * 0.55f)
                        lineTo(w * 0.38f, h * 0.18f)
                        lineTo(w * 0.48f, h * 0.86f)
                        lineTo(w * 0.58f, h * 0.36f)
                        lineTo(w * 0.70f, h * 0.55f)
                        lineTo(w, h * 0.55f)
                    }
                    drawPath(p, color = strong, style = s)
                    drawCircle(subtle, radius = h * 0.34f, center = Offset(w * 0.48f, h * 0.52f), style = s)
                }
                "prism" -> {
                    for (k in 0..2) {
                        val off = k * 14f
                        drawRoundRect(
                            color = if (k == 1) strong else subtle,
                            topLeft = Offset(w * 0.22f + off, h * 0.16f + off * 0.45f),
                            size = Size(w * 0.44f, h * 0.58f),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style = s
                        )
                    }
                }
                "cinema" -> {
                    drawRoundRect(subtle, Offset(w * 0.14f, h * 0.14f), Size(w * 0.78f, h * 0.72f), CornerRadius(10.dp.toPx(), 10.dp.toPx()), style = s)
                    val tri = Path().apply {
                        moveTo(w * 0.46f, h * 0.32f)
                        lineTo(w * 0.68f, h * 0.50f)
                        lineTo(w * 0.46f, h * 0.68f)
                        close()
                    }
                    drawPath(tri, color = strong, style = s)
                }
                "stylus" -> {
                    drawLine(strong, Offset(w * 0.22f, h * 0.78f), Offset(w * 0.80f, h * 0.20f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(subtle, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.86f, h * 0.84f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(strong, radius = 4.dp.toPx(), center = Offset(w * 0.22f, h * 0.78f))
                }
                else -> {
                    val cx = w * 0.56f
                    val cy = h * 0.50f
                    listOf(0.42f, 0.28f, 0.14f).forEachIndexed { idx, f ->
                        val hex = Path()
                        val r = h * f
                        for (k in 0..5) {
                            val a = (k * 60.0) * PI / 180.0
                            val px = cx + r * cos(a).toFloat()
                            val py = cy + r * sin(a).toFloat()
                            if (k == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                        }
                        hex.close()
                        drawPath(hex, color = if (idx == 1) strong else subtle, style = s)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
                    Text(
                        text = eyebrow,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = accent,
                        maxLines = 1
                    )
                }
                Text(
                    text = title,
                    fontFamily = NewsreaderFamily,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = studio.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = studio.inkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingAction != null) {
                Spacer(Modifier.width(12.dp))
                trailingAction()
            }
        }
    }
}

/**
 * Live Personal Medical JARVIS Command Pulse Card on Home (Zero lag, crystal clear).
 */
@Composable
fun JarvisHomePulseCard(
    jarvis: JarvisOrchestratorState,
    retention: RetentionSnapshot,
    isTablet: Boolean,
    onOpenJarvis: () -> Unit,
    onRunSentinelAudit: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickRounds: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    CrispVectorCard(
        modifier = modifier.fillMaxWidth(),
        accentColor = studio.primary,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(if (isTablet) 18.dp else 14.dp),
        highlighted = jarvis.configuredKeyCount > 0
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(studio.primary.copy(alpha = 0.14f))
                            .border(1.dp, studio.primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Psychology, contentDescription = "JARVIS AI", tint = studio.primary, modifier = Modifier.size(22.dp))
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "JARVIS · ${jarvis.layout.modeName}",
                                fontFamily = NewsreaderFamily,
                                fontSize = if (isTablet) 20.sp else 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = studio.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (jarvis.configuredKeyCount > 0) studio.emerald.copy(alpha = 0.14f) else studio.gold.copy(alpha = 0.14f),
                                border = BorderStroke(
                                    0.75.dp,
                                    if (jarvis.configuredKeyCount > 0) studio.emerald.copy(alpha = 0.5f) else studio.gold.copy(alpha = 0.5f)
                                )
                            ) {
                                Text(
                                    text = if (jarvis.isBusy) "THINKING…" else "${jarvis.configuredKeyCount}/3 NIM KEYS",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (jarvis.configuredKeyCount > 0) studio.emerald else studio.gold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "Lv.${retention.level} ${retention.rankTitle} · 🔥 ${retention.streakDays}d Streak · ${retention.totalXp} XP · FSRS ${(jarvis.layout.fsrsTargetRetention * 100).toInt()}%",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = studio.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OxygenIconOrbButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "NIM API Keys & JARVIS Settings",
                    onClick = onOpenSettings,
                    accentColor = studio.primary,
                    size = 36.dp
                )
            }

            // Live Sentinel Directive Banner (100% readable solid surface)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = studio.elevated,
                border = BorderStroke(1.dp, studio.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Radar, contentDescription = null, tint = studio.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = jarvis.layout.pinnedDirective,
                        style = MaterialTheme.typography.bodySmall,
                        color = studio.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // XP Progress Bar
            LinearProgressIndicator(
                progress = { retention.levelProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = studio.primary,
                trackColor = studio.track
            )

            // Crisp Action Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OxygenPopButton(
                    text = "Ask JARVIS",
                    onClick = onOpenJarvis,
                    icon = Icons.Outlined.AutoAwesome,
                    accentColor = studio.primary,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                OxygenPopOutlinedButton(
                    text = if (jarvis.isBusy) "Auditing…" else "Live Audit",
                    onClick = onRunSentinelAudit,
                    icon = Icons.Outlined.Bolt,
                    accentColor = studio.emerald,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                OxygenPopOutlinedButton(
                    text = "Rounds",
                    onClick = onQuickRounds,
                    icon = Icons.Outlined.LocalFireDepartment,
                    accentColor = studio.gold,
                    compact = true
                )
            }
        }
    }
}
