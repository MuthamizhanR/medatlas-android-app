package com.medatlas.qbank.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.medatlas.qbank.data.AmbientSoundMode
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.FlashcardEntity
import com.medatlas.qbank.data.FocusSessionEntity
import com.medatlas.qbank.data.QuestionEntity
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.viewmodel.BuzzwordSheetState
import com.medatlas.qbank.viewmodel.FocusForestState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// -----------------------------------------------------------------------------
// 1. STITCH FOCUS FOREST STUDIO (Native Layered Botanical Tree + AudioTrack)
// -----------------------------------------------------------------------------
@Composable
fun FocusForestDialog(
    focus: FocusForestState,
    sessions: List<FocusSessionEntity>,
    onDismiss: () -> Unit,
    onSetDuration: (Int) -> Unit,
    onSetSpecies: (Int) -> Unit,
    onSetSound: (AmbientSoundMode) -> Unit,
    onToggleTimer: () -> Unit
) {
    val studio = LocalStudioColors.current
    val sp = CurriculumCatalog.FOCUS_SPECIES[focus.speciesIdx]
    val totalSec = (focus.durationMins * 60).coerceAtLeast(1)
    val progress = ((totalSec - focus.remainingSec).toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todaySessions = remember(sessions, todayKey) { sessions.filter { it.dateKey == todayKey } }
    val todayMins = remember(todaySessions) { todaySessions.sumOf { it.durationMins } }
    val totalHours = remember(sessions) { sessions.sumOf { it.durationMins } / 60.0 }

    // Real consecutive study streak computed from actual Room FocusSessionEntity dates
    val streakDays = remember(sessions, todayKey) {
        val uniqueDates = sessions.map { it.dateKey }.toSet()
        if (uniqueDates.isEmpty()) 0 else {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            var streak = 0
            if (!uniqueDates.contains(todayKey)) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            while (uniqueDates.contains(fmt.format(cal.time))) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            streak
        }
    }

    val durationCards = listOf(
        15 to "Quick High-Yield",
        25 to "Clinical Pomodoro",
        50 to "Full Vignette Drill",
        90 to "Mock Exam Block"
    )
    val speciesSubtitles = listOf("Active Cultivar", "Anatomy Deck", "Pharma Recall", "Surgery Vasc")

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 540.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = studio.rail,
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Stitch Top Header Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = studio.card,
                    border = BorderStroke(1.dp, studio.border.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = studio.emerald.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, studio.emerald.copy(alpha = 0.35f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Forest, contentDescription = null, tint = studio.emerald, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "MedAtlas Focus Forest",
                                        fontFamily = NewsreaderFamily,
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = studio.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (focus.isRunning) studio.emerald.copy(alpha = 0.18f) else studio.elevated
                                    ) {
                                        Text(
                                            text = if (focus.isRunning) "LIVE MODE" else "OFFLINE",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (focus.isRunning) studio.emerald else studio.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Deep Offline Clinical Concentration",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = studio.inkMuted
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close Focus Forest", tint = studio.inkMuted)
                        }
                    }
                }

                // Glowing Botanical Centerpiece Stage
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = studio.card,
                    border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(216.dp), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val stroke = 8.dp.toPx()
                                val pad = stroke + 6.dp.toPx()
                                val arcSize = Size(size.width - pad * 2, size.height - pad * 2)

                                // Soft emerald radial aura
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(sp.leafPrimary.copy(alpha = 0.18f), Color.Transparent),
                                        center = Offset(cx, cy),
                                        radius = size.minDimension * 0.5f
                                    )
                                )
                                // Ring track
                                drawArc(
                                    color = studio.track,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                // Progress sweep
                                val sweep = if (focus.isRunning) (360f * progress).coerceAtLeast(18f) else 255f
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(sp.leafSecondary, sp.leafPrimary, studio.primary)),
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )

                                // Layered 3-Tier Stitch Botanical Tree + Roots + Glowing Spores
                                val g = if (focus.isRunning) (0.35f + progress * 0.65f) else 0.85f
                                val baseY = size.height * 0.72f
                                val trunkH = (26f * g).dp.toPx()

                                // Subtle root tendrils
                                drawLine(
                                    color = studio.border.copy(alpha = 0.65f),
                                    start = Offset(cx, baseY),
                                    end = Offset(cx - 22.dp.toPx(), baseY + 14.dp.toPx()),
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = studio.border.copy(alpha = 0.65f),
                                    start = Offset(cx, baseY),
                                    end = Offset(cx + 22.dp.toPx(), baseY + 14.dp.toPx()),
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = Color(0xFF8D6E63),
                                    start = Offset(cx, baseY),
                                    end = Offset(cx, baseY - trunkH),
                                    strokeWidth = 6.dp.toPx(),
                                    cap = StrokeCap.Round
                                )

                                // 3-tier layered evergreen / cultivar crown
                                val tiers = listOf(
                                    Triple(baseY - trunkH + 4.dp.toPx(), 42.dp.toPx() * g, sp.leafSecondary),
                                    Triple(baseY - trunkH - 22.dp.toPx() * g, 34.dp.toPx() * g, sp.leafPrimary),
                                    Triple(baseY - trunkH - 46.dp.toPx() * g, 24.dp.toPx() * g, studio.primary.copy(alpha = 0.9f))
                                )
                                tiers.forEach { (yBottom, halfW, col) ->
                                    val tierH = halfW * 1.15f
                                    val path = Path().apply {
                                        moveTo(cx, yBottom - tierH)
                                        lineTo(cx - halfW, yBottom)
                                        lineTo(cx + halfW, yBottom)
                                        close()
                                    }
                                    drawPath(path, color = col)
                                }

                                // Floating botanical spores
                                drawCircle(sp.blossomColor, radius = 2.6.dp.toPx(), center = Offset(cx - 40.dp.toPx(), cy - 16.dp.toPx()))
                                drawCircle(studio.primary, radius = 2.2.dp.toPx(), center = Offset(cx + 42.dp.toPx(), cy - 4.dp.toPx()))
                                drawCircle(sp.leafPrimary, radius = 2.dp.toPx(), center = Offset(cx + 26.dp.toPx(), cy - 44.dp.toPx()))
                            }

                            Text(
                                text = if (focus.isRunning) "FOCUSING" else sp.shortName.uppercase(),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.5.sp,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.Bold,
                                color = studio.primary,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 26.dp)
                            )
                        }

                        val m = focus.remainingSec / 60
                        val s = focus.remainingSec % 60
                        Text(
                            text = "%02d:%02d".format(m, s),
                            fontFamily = NewsreaderFamily,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                            color = studio.ink
                        )

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = studio.cardAlt,
                            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (focus.isRunning) studio.emerald else studio.primary)
                                )
                                Text(
                                    text = focus.completionBanner.ifBlank {
                                        when {
                                            !focus.isRunning -> "Ready to plant ${sp.name} (${focus.durationMins}m offline)"
                                            progress < 0.3f -> "Sprouting — ${m}m left to full canopy"
                                            progress < 0.75f -> "Sapling Growing — stay in deep focus"
                                            else -> "Almost full bloom — finish strong!"
                                        }
                                    },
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

                // 2x2 Session Length Bento
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("SESSION LENGTH", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = studio.inkMuted)
                        Text("Offline Block", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.emerald)
                    }
                    durationCards.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (mins, subtitle) ->
                                val selected = focus.durationMins == mins
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(enabled = !focus.isRunning) { onSetDuration(mins) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) studio.emerald else studio.card,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) studio.emerald else studio.border.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${mins}m",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) studio.onPrimary else studio.ink
                                        )
                                        Text(
                                            text = subtitle,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 9.5.sp,
                                            color = if (selected) studio.onPrimary.copy(alpha = 0.85f) else studio.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2x2 Curricular Botanical Species
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CURRICULAR BOTANICAL SPECIES", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = studio.inkMuted)
                    CurriculumCatalog.FOCUS_SPECIES.chunked(2).forEachIndexed { rowIdx, pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEachIndexed { colIdx, item ->
                                val idx = rowIdx * 2 + colIdx
                                val selected = focus.speciesIdx == idx
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSetSpecies(idx) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) studio.elevated else studio.card,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) item.leafPrimary else studio.border.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(item.leafPrimary.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.Forest, contentDescription = null, tint = item.leafPrimary, modifier = Modifier.size(16.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = studio.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = speciesSubtitles.getOrElse(idx) { "Cultivar" },
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 9.5.sp,
                                                color = if (selected) item.leafPrimary else studio.inkMuted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Acoustic Shield (Wired directly to procedural FocusAudioEngine)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ACOUSTIC SHIELD", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = studio.inkMuted)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AmbientSoundMode.entries.forEach { mode ->
                            val selected = focus.soundMode == mode
                            val icon = when (mode) {
                                AmbientSoundMode.OFF -> Icons.Outlined.VolumeOff
                                AmbientSoundMode.RAIN -> Icons.Outlined.WaterDrop
                                AmbientSoundMode.BROWN -> Icons.Outlined.Waves
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetSound(mode) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) studio.primary.copy(alpha = 0.15f) else studio.card,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) studio.primary else studio.border.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = if (selected) studio.primary else studio.inkMuted, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = mode.label,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) studio.primary else studio.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Primary Mint Plant CTA / Rose Give Up CTA
                Button(
                    onClick = onToggleTimer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("focus_toggle_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (focus.isRunning) studio.rose.copy(alpha = 0.18f) else studio.primary,
                        contentColor = if (focus.isRunning) studio.rose else studio.onPrimary
                    ),
                    border = if (focus.isRunning) BorderStroke(1.dp, studio.rose.copy(alpha = 0.55f)) else null,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (focus.isRunning) Icons.Outlined.Close else Icons.Outlined.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (focus.isRunning) "Give Up Session (Withers Specimen)" else "Plant Tree & Maintain Focus",
                        fontFamily = NewsreaderFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Today's Real Room Harvest Grid
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = studio.card,
                    border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("TODAY'S HARVEST", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, letterSpacing = 1.sp, color = studio.emerald, fontWeight = FontWeight.Bold)
                                Text(
                                    "${todaySessions.size} Trees Grown · $todayMins Mins Focused",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    color = studio.ink
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = studio.emerald.copy(alpha = 0.14f)
                            ) {
                                Icon(Icons.Outlined.Forest, contentDescription = null, tint = studio.emerald, modifier = Modifier.padding(7.dp).size(16.dp))
                            }
                        }

                        if (todaySessions.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = studio.cardAlt,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Complete your first focus block today to harvest a botanical specimen into your offline clinical garden.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = studio.inkMuted,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                todaySessions.forEach { sess ->
                                    val species = CurriculumCatalog.FOCUS_SPECIES.firstOrNull { it.id == sess.speciesId }
                                        ?: CurriculumCatalog.FOCUS_SPECIES.first()
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = studio.cardAlt,
                                        border = BorderStroke(1.dp, species.leafPrimary.copy(alpha = 0.35f)),
                                        modifier = Modifier.width(96.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Outlined.Forest, contentDescription = null, tint = species.leafPrimary, modifier = Modifier.size(22.dp))
                                            Text(
                                                text = timeFmt.format(Date(sess.completedAt)),
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = studio.ink
                                            )
                                            Text(
                                                text = "${species.shortName} · ${sess.durationMins}m",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 9.5.sp,
                                                color = species.leafPrimary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Real Streak & Lifetime Hours Banner (Zero Placeholders)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = studio.card,
                    border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(studio.gold.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = studio.gold, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text(
                                    text = "$streakDays-Day Study Streak",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = studio.ink
                                )
                                Text(
                                    text = "${sessions.size} completed focus blocks logged locally",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = studio.inkMuted
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${"%.1f".format(totalHours)} Hrs",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = studio.emerald
                            )
                            Text(
                                text = "Total Harvest",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.5.sp,
                                color = studio.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 2. GLOBAL SEARCH & COMMAND PALETTE DIALOG
// -----------------------------------------------------------------------------
@Composable
fun GlobalCommandSearchDialog(
    onSearchQuestions: suspend (String) -> List<QuestionEntity>,
    onSearchFlashcards: suspend (String) -> List<FlashcardEntity>,
    onDismiss: () -> Unit,
    onOpenQuestion: (QuestionEntity) -> Unit,
    onOpenBuzzword: (String) -> Unit,
    onJumpCards: () -> Unit,
    onJumpPdf: () -> Unit,
    onJumpVideos: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenImport: () -> Unit,
    onEnterPip: () -> Unit
) {
    val studio = LocalStudioColors.current
    var query by remember { mutableStateOf("") }
    val qTrim = query.trim()
    var qHits by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }
    var fcHits by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }

    LaunchedEffect(qTrim) {
        if (qTrim.length < 2) {
            qHits = emptyList()
            fcHits = emptyList()
        } else {
            delay(180L)
            qHits = onSearchQuestions(qTrim).take(12)
            fcHits = onSearchFlashcards(qTrim).take(6)
        }
    }
    val buzzHits = remember(qTrim) {
        if (qTrim.length < 2) emptyList()
        else CurriculumCatalog.CLINICAL_CONCEPTS.filter { it.label.contains(qTrim, true) }.take(5)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .imePadding()
                .padding(16.dp)
                .widthIn(max = 580.dp)
                .heightIn(max = 620.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = studio.card,
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search MCQs, FSRS cards, buzzwords, or commands…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = studio.primary) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("global_search_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close search")
                    }
                }

                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (qTrim.length < 2) {
                        Text("QUICK COMMANDS", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
                        CommandRow("Open Focus Forest Garden") { onDismiss(); onOpenFocus() }
                        CommandRow("Open Offline S-Pen PDF Studio") { onDismiss(); onJumpPdf() }
                        CommandRow("Open Unified FSRS Flashcards") { onDismiss(); onJumpCards() }
                        CommandRow("Open CoreBTR Lecture Studio") { onDismiss(); onJumpVideos() }
                        CommandRow("Import QBank / .apkg Files") { onDismiss(); onOpenImport() }
                        CommandRow("Enter Picture-in-Picture (PiP)") { onDismiss(); onEnterPip() }
                    } else {
                        if (buzzHits.isNotEmpty()) {
                            Text("CLINICAL CONCEPTS", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
                            buzzHits.forEach { c ->
                                CommandRow("Concept: ${c.label}") { onDismiss(); onOpenBuzzword(c.key) }
                            }
                        }
                        if (qHits.isNotEmpty()) {
                            Text("QUESTIONS (${qHits.size})", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.emerald)
                            qHits.forEach { q ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onDismiss(); onOpenQuestion(q) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = studio.cardAlt,
                                    border = BorderStroke(1.dp, studio.border.copy(alpha = 0.4f))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("${q.institute} · ${q.chapterTitle}", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
                                        Text(q.stem, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        if (fcHits.isNotEmpty()) {
                            Text("FLASHCARDS (${fcHits.size})", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.gold)
                            fcHits.forEach { fc ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onDismiss(); onJumpCards() },
                                    shape = RoundedCornerShape(10.dp),
                                    color = studio.cardAlt,
                                    border = BorderStroke(1.dp, studio.border.copy(alpha = 0.4f))
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(fc.deckName, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.gold)
                                        Text(fc.front, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        if (qHits.isEmpty() && fcHits.isEmpty() && buzzHits.isEmpty()) {
                            Text("No matches found for \"$qTrim\".", style = MaterialTheme.typography.bodyMedium, color = studio.inkMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandRow(label: String, onClick: () -> Unit) {
    val studio = LocalStudioColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = studio.cardAlt,
        border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = studio.ink)
            Text("↵", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = studio.primary)
        }
    }
}

// -----------------------------------------------------------------------------
// 3. MULTI-FORMAT BACKGROUND IMPORT DIALOG
// -----------------------------------------------------------------------------
@Composable
fun ImportFilesDialog(
    onDismiss: () -> Unit,
    onImportUris: (uris: List<Uri>, institute: String, subject: String, vault: String) -> Unit,
    onImportPaste: (title: String, rawText: String, institute: String, subject: String, vault: String) -> Unit
) {
    val studio = LocalStudioColors.current
    var curriculumTrack by remember { mutableStateOf("inicet") } // "inicet" or "usmle"
    var inst by remember { mutableStateOf("auto") }
    var customInst by remember { mutableStateOf("") }
    var sub by remember { mutableStateOf("auto") }
    var vault by remember { mutableStateOf("auto") }
    var instMenu by remember { mutableStateOf(false) }
    var subMenu by remember { mutableStateOf(false) }
    var showPaste by remember { mutableStateOf(false) }
    var pasteTitle by remember { mutableStateOf("") }
    var pasteBody by remember { mutableStateOf("") }

    val resolvedInst = when {
        inst == "Custom" && customInst.isNotBlank() -> customInst.trim()
        inst == "auto" && curriculumTrack == "usmle" -> "UWorld"
        else -> inst
    }
    val trackSubjects = if (curriculumTrack == "usmle") CurriculumCatalog.USMLE_SUBJECTS else CurriculumCatalog.SUBJECTS

    val multiFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportUris(uris, resolvedInst, sub, vault)
            onDismiss()
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .imePadding()
                .padding(16.dp)
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = studio.card,
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Import QBank, USMLE & Anki", fontFamily = NewsreaderFamily, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = studio.ink)
                    IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Close import") }
                }

                // Dedicated Track Selector: INI-CET 19-Subject vs USMLE Organ-System
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OxygenSegmentPill(
                        label = "INI-CET / NEET-PG (19)",
                        selected = curriculumTrack == "inicet",
                        onClick = { curriculumTrack = "inicet"; sub = "auto" },
                        accentColor = studio.primary,
                        modifier = Modifier.weight(1f)
                    )
                    OxygenSegmentPill(
                        label = "USMLE Organ-System (14)",
                        selected = curriculumTrack == "usmle",
                        onClick = { curriculumTrack = "usmle"; sub = "auto"; if (inst == "auto") inst = "UWorld" },
                        accentColor = studio.rose,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    if (curriculumTrack == "usmle")
                        "USMLE Mode routes UWorld, NBME, Amboss, First Aid, Pathoma & AnKing decks directly into the 14 USMLE Organ-System Manhattan Towers (Cardio, Pulm, Renal, GI, Endo, Heme/Onc, Neuro, MSK, Repro, Psych, Immuno, Micro, Pharm, Biostats)."
                    else
                        "Supports Marrow, PrepLadder, DAMS, Cerebellum, DBMCI & BTR HTML QBanks (with images & chapters), .zip packs, Anki .apkg decks, .json, .csv, .tsv & .txt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (curriculumTrack == "usmle") studio.rose else studio.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        OutlinedButton(onClick = { instMenu = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(999.dp)) {
                            Text(if (inst == "auto") "Institute: Auto" else inst, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = instMenu, onDismissRequest = { instMenu = false }) {
                            DropdownMenuItem(text = { Text("Auto-Detect") }, onClick = { inst = "auto"; instMenu = false })
                            CurriculumCatalog.INSTITUTES.forEach { i ->
                                DropdownMenuItem(text = { Text(i) }, onClick = { inst = i; instMenu = false })
                            }
                        }
                    }

                    Box(Modifier.weight(1f)) {
                        OutlinedButton(onClick = { subMenu = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(999.dp)) {
                            Text(
                                if (sub == "auto") (if (curriculumTrack == "usmle") "System: Auto" else "Subject: Auto")
                                else CurriculumCatalog.SUBJECT_BY_ID[sub]?.name ?: sub,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        DropdownMenu(expanded = subMenu, onDismissRequest = { subMenu = false }) {
                            DropdownMenuItem(text = { Text("Auto-Detect") }, onClick = { sub = "auto"; subMenu = false })
                            trackSubjects.forEach { s ->
                                DropdownMenuItem(text = { Text("${s.code} · ${s.name}") }, onClick = { sub = s.id; subMenu = false })
                            }
                        }
                    }
                }

                if (inst == "Custom") {
                    OutlinedTextField(
                        value = customInst,
                        onValueChange = { customInst = it },
                        label = { Text("Custom Institute Name (e.g., Kaplan / DocTutorials)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("auto" to "Auto Vault", "qbank" to "QBank", "pyq" to "PYQ", "exam" to "GT / NBME").forEach { (k, lbl) ->
                        OxygenSegmentPill(
                            label = lbl,
                            selected = vault == k,
                            onClick = { vault = k },
                            accentColor = if (curriculumTrack == "usmle") studio.rose else studio.primary
                        )
                    }
                }

                OxygenPopButton(
                    text = if (curriculumTrack == "usmle") "Select USMLE / UWorld / .apkg Files" else "Select HTML / .zip / .apkg / .json Files",
                    onClick = { multiFilePicker.launch(arrayOf("*/*")) },
                    icon = Icons.Outlined.CloudUpload,
                    accentColor = if (curriculumTrack == "usmle") studio.rose else studio.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_select_files_button")
                )

                OxygenPopOutlinedButton(
                    text = if (showPaste) "Hide Direct Paste" else "Or Paste HTML / JSON / MCQs Directly",
                    onClick = { showPaste = !showPaste },
                    accentColor = studio.emerald,
                    compact = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (showPaste) {
                    OutlinedTextField(
                        value = pasteTitle,
                        onValueChange = { pasteTitle = it },
                        label = { Text("Module Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pasteBody,
                        onValueChange = { pasteBody = it },
                        label = { Text("Paste HTML, JSON, Q1/A-D MCQs, CSV, or Front<TAB>Back") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OxygenPopButton(
                        text = "Import Pasted Content",
                        onClick = {
                            onImportPaste(pasteTitle, pasteBody, resolvedInst, sub, vault)
                            onDismiss()
                        },
                        enabled = pasteBody.isNotBlank(),
                        accentColor = if (curriculumTrack == "usmle") studio.rose else studio.primary,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 4. BUZZWORD CROSS-LINK DIALOG & TAP-TO-ZOOM IMAGE LIGHTBOX
// -----------------------------------------------------------------------------
@Composable
fun BuzzwordCrossLinkDialog(
    state: BuzzwordSheetState,
    onLoadQuestions: suspend (List<String>) -> List<QuestionEntity>,
    onLoadFlashcards: suspend (List<String>) -> List<FlashcardEntity>,
    onDismiss: () -> Unit,
    onPracticeMcqs: (String, List<String>) -> Unit,
    onOpenQuestion: (QuestionEntity) -> Unit
) {
    val studio = LocalStudioColors.current
    var linkedQs by remember(state) { mutableStateOf<List<QuestionEntity>>(emptyList()) }
    var linkedCards by remember(state) { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    LaunchedEffect(state) {
        linkedQs = onLoadQuestions(state.questionIds.take(40))
        linkedCards = onLoadFlashcards(state.flashcardIds.take(20))
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .imePadding()
                .padding(16.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 580.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = studio.card,
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("CLINICAL BUZZWORD", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
                        Text(state.label, fontFamily = NewsreaderFamily, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = studio.ink)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Close buzzword") }
                }
                Text(
                    "${linkedQs.size} linked MCQs · ${linkedCards.size} linked FSRS cards",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = studio.inkMuted
                )
                if (linkedQs.isNotEmpty()) {
                    Button(
                        onClick = { onDismiss(); onPracticeMcqs("Buzzword Drill: ${state.label}", state.questionIds) },
                        colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary)
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Practice Linked MCQs", fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = studio.border.copy(alpha = 0.4f))
                linkedQs.take(15).forEach { q ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDismiss(); onOpenQuestion(q) },
                        shape = RoundedCornerShape(10.dp),
                        color = studio.cardAlt,
                        border = BorderStroke(1.dp, studio.border.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${q.institute} · ${q.chapterTitle}", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
                            Text(q.stem, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                linkedCards.take(10).forEach { fc ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = studio.cardAlt,
                        border = BorderStroke(1.dp, studio.gold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("CARD · ${fc.deckName}", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.gold)
                            Text(fc.front, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImageLightboxOverlay(
    url: String,
    onDismiss: () -> Unit
) {
    val studio = LocalStudioColors.current
    val context = LocalContext.current
    BackHandler { onDismiss() }
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offsetX by remember(url) { mutableFloatStateOf(0f) }
    var offsetY by remember(url) { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF507080D))
            .pointerInput(url) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                    scale = newScale
                    if (newScale > 1.02f) {
                        offsetX += pan.x
                        offsetY += pan.y
                    } else {
                        offsetX = 0f
                        offsetY = 0f
                    }
                }
            }
            .pointerInput(url) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offsetX = 0f
                            offsetY = 0f
                        } else {
                            scale = 2.6f
                        }
                    }
                )
            }
    ) {
        ResilientClinicalImage(
            url = url,
            contentDescription = "Zoomed clinical figure",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                }
        )
        // Floating OxygenOS 15 Lightbox Control Pill
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 48.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = studio.card.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, studio.border)
            ) {
                Text(
                    text = "${(scale * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = studio.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = studio.card.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, studio.border),
                modifier = Modifier.clickable {
                    if (scale > 1.2f) {
                        scale = 1f; offsetX = 0f; offsetY = 0f
                    } else {
                        scale = 2.5f
                    }
                }
            ) {
                Icon(
                    if (scale > 1.2f) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn,
                    contentDescription = "Toggle zoom",
                    tint = studio.ink,
                    modifier = Modifier.padding(11.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = studio.card.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, studio.border),
                modifier = Modifier.clickable { openExternalUrl(context, url) }
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = "Open image externally",
                    tint = studio.gold,
                    modifier = Modifier.padding(11.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = studio.rose,
                modifier = Modifier.clickable(onClick = onDismiss)
            ) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Close lightbox",
                    tint = Color.White,
                    modifier = Modifier.padding(11.dp)
                )
            }
        }
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp),
            shape = RoundedCornerShape(999.dp),
            color = studio.card.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.6f))
        ) {
            Text(
                text = "Pinch to zoom (1x–5x) · Drag to pan · Double-tap to reset",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = studio.inkMuted,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}
