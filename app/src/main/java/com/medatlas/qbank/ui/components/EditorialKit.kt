package com.medatlas.qbank.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.StitchContainer
import com.medatlas.qbank.ui.theme.StitchGold
import com.medatlas.qbank.ui.theme.StitchLow
import com.medatlas.qbank.ui.theme.StitchLowest
import com.medatlas.qbank.ui.theme.StitchOnPrimary
import com.medatlas.qbank.ui.theme.StitchOnSurface
import com.medatlas.qbank.ui.theme.StitchOnSurfaceVariant
import com.medatlas.qbank.ui.theme.StitchOutlineVariant
import com.medatlas.qbank.ui.theme.StitchPrimaryGlow

/**
 * Calm, tonal Editorial surface card — replaces noisy neon borders with clean elevation & 1dp hairlines.
 */
@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    containerColor: Color = StitchLow,
    borderColor: Color = StitchOutlineVariant.copy(alpha = 0.45f),
    contentPaddingDp: Int = 18,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(contentPaddingDp.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

/**
 * Clean Newsreader serif section header without monospace badge clutter.
 */
@Composable
fun EditorialSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontFamily = NewsreaderFamily,
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = StitchOnSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = StitchOnSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

private data class ScratchStroke(
    val color: Color,
    val widthPx: Float,
    val points: MutableList<Offset>
)

/**
 * Lightweight, zero-lag S-Pen Quick Margin Scratchpad for Study Mode.
 * Uses quadratic Bezier smoothing and pre-allocated Path so sketching stays locked at 60fps.
 */
@Composable
fun QuickMarginScratchpad(
    questionKey: String,
    usePaperMode: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strokes = remember(questionKey) { mutableStateListOf<ScratchStroke>() }
    var activeStrokeVersion by remember(questionKey) { mutableIntStateOf(0) }
    var selectedColorIdx by remember { mutableIntStateOf(0) }
    var isHighlighter by remember { mutableStateOf(false) }

    val inkPalette = remember(usePaperMode) {
        if (usePaperMode) {
            listOf(Color(0xFF1A1A2E), Color(0xFF0F766E), Color(0xFFB84A4A), Color(0xFF9A6B2F))
        } else {
            listOf(Color(0xFFF1F5F9), StitchPrimaryGlow, StitchGold, Color(0xFFFB7185))
        }
    }
    val padBg = if (usePaperMode) Color(0xFFFAF7F0) else StitchLowest
    val padBorder = if (usePaperMode) Color(0xFFE2DDD0) else StitchOutlineVariant.copy(alpha = 0.45f)
    val inkMain = if (usePaperMode) Color(0xFF1A1A2E) else StitchOnSurface
    val inkMuted = if (usePaperMode) Color(0xFF64748B) else StitchOnSurfaceVariant
    val reusablePath = remember { Path() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = padBg,
        border = BorderStroke(1.dp, padBorder)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.EditNote, contentDescription = null, tint = StitchPrimaryGlow, modifier = Modifier.size(18.dp))
                    Text(
                        text = "S-Pen Margin Scratchpad",
                        style = MaterialTheme.typography.titleSmall,
                        color = inkMain
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    inkPalette.forEachIndexed { idx, col ->
                        Box(
                            modifier = Modifier
                                .size(if (selectedColorIdx == idx) 22.dp else 18.dp)
                                .clip(CircleShape)
                                .background(col)
                                .clickable { selectedColorIdx = idx; isHighlighter = false }
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isHighlighter) StitchGold.copy(alpha = 0.22f) else Color.Transparent,
                        modifier = Modifier.clickable { isHighlighter = !isHighlighter }
                    ) {
                        Icon(
                            Icons.Outlined.Brush,
                            contentDescription = "Highlighter",
                            tint = if (isHighlighter) StitchGold else inkMuted,
                            modifier = Modifier.padding(6.dp).size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = { if (strokes.isNotEmpty()) { strokes.removeAt(strokes.lastIndex); activeStrokeVersion++ } },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo", tint = inkMuted, modifier = Modifier.size(17.dp))
                    }
                    IconButton(
                        onClick = { strokes.clear(); activeStrokeVersion++ },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear", tint = inkMuted, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close Scratchpad", tint = inkMuted, modifier = Modifier.size(17.dp))
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(padBg)
            ) {
                if (strokes.isEmpty()) {
                    Text(
                        text = "Sketch pathways, ECG vectors, or lab calculations here…",
                        style = MaterialTheme.typography.bodySmall,
                        color = inkMuted.copy(alpha = 0.65f),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(questionKey, selectedColorIdx, isHighlighter) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val baseCol = inkPalette[selectedColorIdx]
                                    val col = if (isHighlighter) baseCol.copy(alpha = 0.28f) else baseCol
                                    val width = if (isHighlighter) 22f else 5f
                                    strokes.add(ScratchStroke(col, width, mutableListOf(start)))
                                    activeStrokeVersion++
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val current = strokes.lastOrNull() ?: return@detectDragGestures
                                    val lastPt = current.points.lastOrNull()
                                    val pos = change.position
                                    if (lastPt == null || (pos - lastPt).getDistanceSquared() > 6f) {
                                        current.points.add(pos)
                                        activeStrokeVersion++
                                    }
                                }
                            )
                        }
                ) {
                    val unusedV = activeStrokeVersion
                    for (stroke in strokes) {
                        val pts = stroke.points
                        if (pts.isEmpty()) continue
                        if (pts.size == 1) {
                            drawCircle(stroke.color, radius = stroke.widthPx * 0.5f, center = pts[0])
                        } else {
                            reusablePath.reset()
                            reusablePath.moveTo(pts[0].x, pts[0].y)
                            for (i in 1 until pts.size) {
                                val prev = pts[i - 1]
                                val cur = pts[i]
                                val midX = (prev.x + cur.x) * 0.5f
                                val midY = (prev.y + cur.y) * 0.5f
                                reusablePath.quadraticBezierTo(prev.x, prev.y, midX, midY)
                            }
                            reusablePath.lineTo(pts.last().x, pts.last().y)
                            drawPath(
                                path = reusablePath,
                                color = stroke.color,
                                style = Stroke(
                                    width = stroke.widthPx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                    if (unusedV < 0) Unit
                }
            }
        }
    }
}

/**
 * 1-Tap Smart Cloze Flashcard Synthesis Dialog.
 * Pre-fills a high-yield {{c1::...}} cloze prompt from any MCQ so users can review & save directly to FSRS.
 */
@Composable
fun SmartClozeCardDialog(
    defaultDeck: String,
    defaultFront: String,
    defaultBack: String,
    onDismiss: () -> Unit,
    onSave: (deckName: String, front: String, back: String) -> Unit
) {
    var deck by remember(defaultDeck) { mutableStateOf(defaultDeck) }
    var front by remember(defaultFront) { mutableStateOf(defaultFront) }
    var back by remember(defaultBack) { mutableStateOf(defaultBack) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StitchLow,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Style, contentDescription = null, tint = StitchPrimaryGlow, modifier = Modifier.size(20.dp))
                Text(
                    text = "Smart Cloze Flashcard",
                    fontFamily = NewsreaderFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StitchOnSurface
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pre-filled with {{c1::answer}} cloze syntax. Edit freely before saving to FSRS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StitchOnSurfaceVariant
                )
                OutlinedTextField(
                    value = deck,
                    onValueChange = { deck = it },
                    label = { Text("Deck") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("Front (Cloze Prompt)") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text("Back (Clinical Pearl & Explanation)") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (front.isNotBlank()) {
                        onSave(deck.ifBlank { "QBank Pearls" }, front.trim(), back.trim())
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = StitchPrimaryGlow, contentColor = StitchOnPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save to FSRS", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = StitchOnSurfaceVariant)
            }
        }
    )
}
