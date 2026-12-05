package com.medatlas.qbank.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.ErrorTagAutopsyRow
import com.medatlas.qbank.data.FlashcardEntity
import com.medatlas.qbank.data.QuestionProgressEntity
import com.medatlas.qbank.data.StorageStats
import com.medatlas.qbank.data.StudyModuleEntity
import com.medatlas.qbank.data.SubjectAggregateRow
import com.medatlas.qbank.data.SubjectProgressRow
import com.medatlas.qbank.ui.theme.AmberGold
import com.medatlas.qbank.ui.theme.ClinicalEmerald
import com.medatlas.qbank.ui.theme.ClinicalRose
import com.medatlas.qbank.ui.theme.ClinicalTeal
import com.medatlas.qbank.ui.theme.DiagnosticCyan
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.SlateOutline
import com.medatlas.qbank.ui.theme.SlateSurface
import com.medatlas.qbank.ui.theme.SlateSurfaceElevated
import kotlin.math.roundToInt

// -----------------------------------------------------------------------------
// 4. INTERACTIVE ANALYTICS LAB (NATIVE COMPOSE CANVAS CHARTS)
// -----------------------------------------------------------------------------
@Composable
fun AnalyticsLabPane(
    totalQuestionCount: Int,
    subjectAggregates: List<SubjectAggregateRow>,
    subjectProgressAggregates: List<SubjectProgressRow>,
    progressList: List<QuestionProgressEntity>,
    flashcards: List<FlashcardEntity>,
    errorTagAutopsy: List<ErrorTagAutopsyRow> = emptyList(),
    onOpenSubject: (String) -> Unit,
    onOpenBuzzword: (String) -> Unit,
    onDrillWeakest: () -> Unit,
    onDrillQuestions: (String, List<String>) -> Unit,
    onLaunchAutopsyDrill: (errorTag: String, label: String) -> Unit = { _, _ -> }
) {
    val studio = LocalStudioColors.current
    val attemptedProgress = remember(progressList) {
        progressList.filter { it.selectedIndex >= 0 }
    }
    val correctCount = remember(attemptedProgress) {
        attemptedProgress.count { it.isCorrect }
    }
    val incorrectCount = remember(attemptedProgress) {
        attemptedProgress.count { !it.isCorrect }
    }
    val avgSec = remember(attemptedProgress) {
        if (attemptedProgress.isEmpty()) 0
        else (attemptedProgress.map { it.timeSpentMs / 1000.0 }.average()).roundToInt()
    }
    val aggBySub = remember(subjectAggregates) { subjectAggregates.groupBy { it.subjectId } }
    val progBySub = remember(subjectProgressAggregates) { subjectProgressAggregates.groupBy { it.subjectId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(studio.canvas)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Analytics & Mistake Autopsy",
                    fontFamily = NewsreaderFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = studio.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("Performance telemetry, cognitive error patterns & mastery matrix", style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
            }
            if (incorrectCount > 0) {
                Button(
                    onClick = onDrillWeakest,
                    colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Drill Weakest", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }
        }

        // KPI Row
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "Attempted",
                value = attemptedProgress.size.toString(),
                sub = "of $totalQuestionCount MCQs",
                accent = studio.primary
            )
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "Accuracy",
                value = if (attemptedProgress.isEmpty()) "—" else "${(correctCount * 100f / attemptedProgress.size).roundToInt()}%",
                sub = "$correctCount correct",
                accent = studio.emerald
            )
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "Avg Pace",
                value = if (avgSec > 0) "${avgSec}s" else "—",
                sub = "Target ≤ 54s/Q",
                accent = studio.gold
            )
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "Bookmarks",
                value = progressList.count { it.bookmarked }.toString(),
                sub = "High-yield saved",
                accent = studio.primary
            )
        }

        // Mistake Autopsy Lab (SQLite Indexed Error-Tag Clustering + 1-Tap Drill!)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = studio.card,
            border = BorderStroke(1.dp, studio.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Mistake Autopsy Lab",
                            fontFamily = NewsreaderFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = studio.ink
                        )
                        Text(
                            "Root-cause breakdown of incorrect MCQs with average time spent & 1-tap targeted re-drill.",
                            style = MaterialTheme.typography.bodySmall,
                            color = studio.inkMuted
                        )
                    }
                }
                if (errorTagAutopsy.isEmpty()) {
                    Text(
                        "Tag why you missed an MCQ in Study Mode (Concept Gap, Memory Lapse, Silly Mistake, Misread Stem) to unlock targeted Autopsy Drills.",
                        style = MaterialTheme.typography.bodySmall,
                        color = studio.inkMuted
                    )
                } else {
                    val totalTagged = errorTagAutopsy.sumOf { it.errorCount }.coerceAtLeast(1)
                    errorTagAutopsy.forEach { row ->
                        val (label, accent) = when (row.errorTag) {
                            "err_concept" -> "Concept Gap" to studio.rose
                            "err_memory" -> "Memory Lapse" to studio.gold
                            "err_silly" -> "Silly Mistake" to studio.primary
                            "err_misread" -> "Misread Stem" to studio.emerald
                            else -> row.errorTag.replaceFirstChar { it.uppercase() } to studio.primary
                        }
                        val avgErrSec = (row.avgTimeSpentMs / 1000.0).roundToInt().coerceAtLeast(1)
                        val share = (row.errorCount.toFloat() / totalTagged).coerceIn(0.04f, 1f)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = studio.cardAlt,
                            border = BorderStroke(1.dp, studio.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(label, style = MaterialTheme.typography.titleSmall, color = studio.ink)
                                        Text(
                                            "${row.errorCount} missed · ${avgErrSec}s avg",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            color = accent
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { share },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = accent,
                                        trackColor = studio.track
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onLaunchAutopsyDrill(row.errorTag, label) },
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Drill", style = MaterialTheme.typography.labelLarge, color = accent)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 19-Subject Mastery Heatmap
        Surface(shape = RoundedCornerShape(16.dp), color = studio.card, border = BorderStroke(1.dp, studio.border), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("19-Subject Mastery Heatmap", style = MaterialTheme.typography.titleLarge)
                Text("Tap any subject cell to jump directly into its Warm Paper Study chapters.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CurriculumCatalog.SUBJECTS.chunked(4).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { sub ->
                            val subTotal = aggBySub[sub.id].orEmpty().sumOf { it.questionCount }
                            val subAtt = progBySub[sub.id].orEmpty().sumOf { it.attemptedCount }
                            val subCor = progBySub[sub.id].orEmpty().sumOf { it.correctCount }
                            val acc = if (subAtt == 0) -1 else (subCor * 100f / subAtt).roundToInt()
                            val cellColor = when {
                                acc < 0 -> SlateSurfaceElevated
                                acc >= 75 -> ClinicalEmerald.copy(alpha = 0.25f)
                                acc >= 50 -> AmberGold.copy(alpha = 0.22f)
                                else -> ClinicalRose.copy(alpha = 0.25f)
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenSubject(sub.id) },
                                shape = RoundedCornerShape(10.dp),
                                color = cellColor,
                                border = BorderStroke(1.dp, if (subTotal > 0) sub.color.copy(alpha = 0.55f) else SlateOutline)
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(sub.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (acc >= 0) "$acc%" else "${subTotal}Q",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (acc >= 75) ClinicalEmerald else if (acc >= 50) AmberGold else if (acc >= 0) ClinicalRose else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        // Institute Accuracy Comparison + Speed-vs-Accuracy Quadrant
        Surface(shape = RoundedCornerShape(16.dp), color = SlateSurface, border = BorderStroke(1.dp, SlateOutline), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Institute-vs-Institute Accuracy", style = MaterialTheme.typography.titleLarge)
                val byInst = remember(subjectAggregates, subjectProgressAggregates) {
                    val instNames = subjectAggregates.map { it.institute }.distinct()
                    val progByInst = subjectProgressAggregates.groupBy { it.institute }
                    instNames.map { inst ->
                        val pRows = progByInst[inst].orEmpty()
                        val att = pRows.sumOf { it.attemptedCount }
                        val cor = pRows.sumOf { it.correctCount }
                        Triple(inst, att, if (att == 0) 0 else (cor * 100f / att).roundToInt())
                    }.sortedByDescending { it.third }
                }
                if (byInst.isEmpty()) {
                    Text("Import QBank modules from Marrow, PrepLadder, DAMS, or others to compare accuracy.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    byInst.forEach { (inst, att, acc) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(inst, style = MaterialTheme.typography.titleSmall)
                                Text("$acc% ($att solved)", style = MaterialTheme.typography.labelSmall, color = ClinicalTeal)
                            }
                            LinearProgressIndicator(
                                progress = { (acc / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                                color = CurriculumCatalog.INSTITUTE_COLORS[inst] ?: DiagnosticCyan,
                                trackColor = SlateSurfaceElevated
                            )
                        }
                    }
                }
            }
        }

        // Speed vs Accuracy Quadrant Scatter Matrix
        Surface(shape = RoundedCornerShape(16.dp), color = SlateSurface, border = BorderStroke(1.dp, SlateOutline), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Speed vs. Accuracy Quadrant Matrix", style = MaterialTheme.typography.titleLarge)
                Text("Top-left: Fast & Mastered · Top-right: Slow & Accurate · Bottom-left: Impulsive · Bottom-right: Concept Gap", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val dots = remember(progBySub, avgSec) {
                    CurriculumCatalog.SUBJECTS.mapNotNull { s ->
                        val pRows = progBySub[s.id].orEmpty()
                        val att = pRows.sumOf { it.attemptedCount }
                        if (att == 0) null
                        else {
                            val acc = pRows.sumOf { it.correctCount }.toFloat() / att
                            val xNorm = (avgSec.coerceAtLeast(15) / 120f).coerceIn(0.12f, 0.88f)
                            Triple(s.color, xNorm, acc.coerceIn(0.06f, 0.94f))
                        }
                    }
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SlateSurfaceElevated)
                ) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    drawLine(SlateOutline, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 1.5.dp.toPx(), pathEffect = dash)
                    drawLine(SlateOutline, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1.5.dp.toPx(), pathEffect = dash)
                    dots.forEach { (color, xNorm, yAcc) ->
                        val cx = xNorm * size.width
                        val cy = (1f - yAcc) * size.height
                        drawCircle(color.copy(alpha = 0.28f), radius = 14.dp.toPx(), center = Offset(cx, cy))
                        drawCircle(color, radius = 6.dp.toPx(), center = Offset(cx, cy))
                    }
                }
            }
        }

        // Error-Reason Diagnostics & 7-Day FSRS Forecast
        Surface(shape = RoundedCornerShape(16.dp), color = SlateSurface, border = BorderStroke(1.dp, SlateOutline), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Error-Reason Diagnostics", style = MaterialTheme.typography.titleLarge)
                val errGroups = CurriculumCatalog.ERROR_REASONS.map { (k, lbl) ->
                    val ids = progressList.filter { it.errorTag == k }.map { it.questionId }
                    Triple(k, lbl, ids)
                }
                val totalErr = errGroups.sumOf { it.third.size }
                if (totalErr == 0) {
                    Text("Tag wrong answers in Study view ('Why Missed?') to expose error root causes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    errGroups.forEach { (_, lbl, ids) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = ids.isNotEmpty()) { onDrillQuestions("Error Drill: $lbl", ids) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(lbl, style = MaterialTheme.typography.titleSmall)
                            Text("${ids.size} Qs →", style = MaterialTheme.typography.labelMedium, color = ClinicalRose)
                        }
                        LinearProgressIndicator(
                            progress = { if (totalErr == 0) 0f else ids.size.toFloat() / totalErr },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                            color = ClinicalRose,
                            trackColor = SlateSurfaceElevated
                        )
                    }
                }
            }
        }

        // 7-Day FSRS Review Forecast Bar Chart
        Surface(shape = RoundedCornerShape(16.dp), color = SlateSurface, border = BorderStroke(1.dp, SlateOutline), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("7-Day FSRS Review Forecast", style = MaterialTheme.typography.titleLarge)
                val now = System.currentTimeMillis()
                val dayMs = 86_400_000L
                val buckets = remember(flashcards, now) {
                    (0..6).map { d ->
                        val start = now + d * dayMs
                        val end = start + dayMs
                        flashcards.count { c -> if (d == 0) c.dueAt <= end else c.dueAt in start until end }
                    }
                }
                val maxBucket = (buckets.maxOrNull() ?: 1).coerceAtLeast(1)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SlateSurfaceElevated)
                        .padding(12.dp)
                ) {
                    val slotW = size.width / 7f
                    buckets.forEachIndexed { idx, count ->
                        val barH = (count.toFloat() / maxBucket) * (size.height - 10f)
                        drawRoundRect(
                            color = if (idx == 0) ClinicalTeal else DiagnosticCyan,
                            topLeft = Offset(idx * slotW + slotW * 0.22f, size.height - barH),
                            size = Size(slotW * 0.56f, barH.coerceAtLeast(4.dp.toPx())),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("Today", "+1d", "+2d", "+3d", "+4d", "+5d", "+6d").forEachIndexed { idx, d ->
                        Text("$d (${buckets[idx]})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Top Cross-Linked Clinical Buzzwords
        Surface(shape = RoundedCornerShape(16.dp), color = SlateSurface, border = BorderStroke(1.dp, SlateOutline), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cross-Linked Clinical Buzzwords", style = MaterialTheme.typography.titleLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurriculumCatalog.CLINICAL_CONCEPTS.take(14).forEach { c ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SlateSurfaceElevated,
                            border = BorderStroke(1.dp, ClinicalTeal.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable { onOpenBuzzword(c.key) }
                        ) {
                            Text(
                                text = c.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = ClinicalTeal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

// -----------------------------------------------------------------------------
// 5. LIBRARY & AES-256 ENCRYPTED VAULT MANAGER
// -----------------------------------------------------------------------------
@Composable
fun LibraryVaultPane(
    modules: List<StudyModuleEntity>,
    totalQuestionCount: Int,
    flashcards: List<FlashcardEntity>,
    storageStats: StorageStats,
    downloadHistory: List<String>,
    onOpenImport: () -> Unit,
    onUpdateModule: (moduleId: String, title: String, institute: String, subjectId: String, vault: String) -> Unit,
    onDeleteModule: (String) -> Unit,
    onDeduplicate: () -> Unit,
    onExportVault: (Uri, String) -> Unit,
    onRestoreVault: (Uri, String) -> Unit,
    onOptimizeMemory: () -> Unit,
    onResetProgress: () -> Unit,
    onWipeAll: () -> Unit
) {
    var vaultPin by remember { mutableStateOf("") }
    var editingModule by remember { mutableStateOf<StudyModuleEntity?>(null) }
    var confirmAction by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) onExportVault(uri, vaultPin)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) onRestoreVault(uri, vaultPin)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Library & Vault Manager",
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDeduplicate) {
                    Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Dedup", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onOpenImport,
                    modifier = Modifier.testTag("library_import_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicalTeal, contentColor = Color(0xFF042F2E))
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Upload", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "MODULES",
                value = modules.size.toString(),
                sub = "Room SQLite",
                accent = DiagnosticCyan
            )
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "MCQS",
                value = totalQuestionCount.toString(),
                sub = "Offline indexed",
                accent = ClinicalTeal
            )
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "FSRS CARDS",
                value = flashcards.size.toString(),
                sub = "Unified deck",
                accent = AmberGold
            )
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "PDF CACHE",
                value = "${storageStats.pdfCount}",
                sub = String.format("%.1f MB", storageStats.pdfSizeMb),
                accent = ClinicalEmerald
            )
        }

        // Installed Modules List
        Surface(shape = RoundedCornerShape(16.dp), color = SlateSurface, border = BorderStroke(1.dp, SlateOutline), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Installed Study Modules", style = MaterialTheme.typography.titleLarge)
                if (modules.isEmpty()) {
                    Text(
                        "No imported modules yet. Tap Upload Files to add Marrow, PrepLadder, DAMS HTMLs, JSON packs, or Anki .apkg decks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    modules.forEach { mod ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SlateSurfaceElevated,
                            border = BorderStroke(1.dp, SlateOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(mod.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${mod.institute} · ${CurriculumCatalog.SUBJECT_BY_ID[mod.subjectId]?.name ?: mod.subjectId} · ${mod.vault.uppercase()} · ${mod.itemCount} items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editingModule = mod }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit module", tint = DiagnosticCyan)
                                }
                                IconButton(onClick = { onDeleteModule(mod.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete module", tint = ClinicalRose)
                                }
                            }
                        }
                    }
                }
            }
        }

        // AES-256 Encrypted Vault & Memory Manager
        Surface(shape = RoundedCornerShape(16.dp), color = SlateSurface, border = BorderStroke(1.dp, SlateOutline), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("AES-256 Encrypted Vault & Storage", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Local Vault: ${storageStats.dataPath} (${String.format("%.2f", storageStats.totalDataMb)} MB used)",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClinicalTeal
                )
                OutlinedTextField(
                    value = vaultPin,
                    onValueChange = { vaultPin = it },
                    label = { Text("Vault Passphrase / PIN (leave blank for plain JSON)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { exportLauncher.launch("MedAtlas_Vault_Backup.medatlas") },
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicalTeal, contentColor = Color(0xFF042F2E))
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Export Vault", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Outlined.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Unlock & Restore")
                    }
                    OutlinedButton(onClick = onOptimizeMemory) {
                        Icon(Icons.Outlined.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Optimize RAM")
                    }
                }
            }
        }

        // Background Transfer Activity Log
        if (downloadHistory.isNotEmpty()) {
            Surface(shape = RoundedCornerShape(16.dp), color = SlateSurface, border = BorderStroke(1.dp, SlateOutline), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Recent Offline Transfers", style = MaterialTheme.typography.titleMedium)
                    downloadHistory.take(8).forEach { entry ->
                        Text("• $entry", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Danger Zone
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF1F1317), border = BorderStroke(1.dp, ClinicalRose.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Danger Zone", style = MaterialTheme.typography.titleMedium, color = ClinicalRose)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { confirmAction = "reset" },
                        border = BorderStroke(1.dp, ClinicalRose)
                    ) { Text("Reset Study Progress", color = ClinicalRose) }
                    OutlinedButton(
                        onClick = { confirmAction = "wipe" },
                        border = BorderStroke(1.dp, ClinicalRose)
                    ) { Text("Wipe Imported Data", color = ClinicalRose) }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    editingModule?.let { mod ->
        var title by remember { mutableStateOf(mod.title) }
        var inst by remember { mutableStateOf(mod.institute) }
        var subId by remember { mutableStateOf(mod.subjectId) }
        var vault by remember { mutableStateOf(mod.vault) }
        var subMenu by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { editingModule = null },
            containerColor = SlateSurface,
            title = { Text("Edit Module Metadata") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Module Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = inst, onValueChange = { inst = it }, label = { Text("Institute") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Box {
                        OutlinedButton(onClick = { subMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Subject: ${CurriculumCatalog.SUBJECT_BY_ID[subId]?.name ?: subId}")
                        }
                        DropdownMenu(expanded = subMenu, onDismissRequest = { subMenu = false }) {
                            CurriculumCatalog.SUBJECTS.forEach { s ->
                                DropdownMenuItem(text = { Text(s.name) }, onClick = { subId = s.id; subMenu = false })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("qbank", "pyq", "exam").forEach { v ->
                            OutlinedButton(
                                onClick = { vault = v },
                                border = BorderStroke(1.dp, if (vault == v) ClinicalTeal else SlateOutline)
                            ) { Text(v.uppercase(), color = if (vault == v) ClinicalTeal else MaterialTheme.colorScheme.onSurface) }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onUpdateModule(mod.id, title, inst, subId, vault); editingModule = null },
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicalTeal, contentColor = Color(0xFF042F2E))
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { editingModule = null }) { Text("Cancel") } }
        )
    }

    confirmAction?.let { act ->
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            containerColor = SlateSurface,
            title = { Text(if (act == "reset") "Reset Study Progress?" else "Wipe All Imported Modules?") },
            text = {
                Text(
                    if (act == "reset") "This clears all solved question attempts, error tags, and resets FSRS card intervals."
                    else "This permanently deletes all imported QBank modules, questions, and custom flashcard decks."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (act == "reset") onResetProgress() else onWipeAll()
                        confirmAction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicalRose, contentColor = Color.White)
                ) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { confirmAction = null }) { Text("Cancel") } }
        )
    }
}
