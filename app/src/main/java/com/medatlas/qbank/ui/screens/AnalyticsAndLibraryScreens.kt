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
import androidx.compose.material.icons.outlined.Shield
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
import com.medatlas.qbank.data.GlobalProgressSummaryRow
import com.medatlas.qbank.data.QuestionProgressEntity
import com.medatlas.qbank.data.StorageStats
import com.medatlas.qbank.data.StudyModuleEntity
import com.medatlas.qbank.data.SubjectAggregateRow
import com.medatlas.qbank.data.SubjectProgressRow
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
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
    globalProgressSummary: GlobalProgressSummaryRow = GlobalProgressSummaryRow(),
    onOpenSubject: (String) -> Unit,
    onOpenBuzzword: (String) -> Unit,
    onDrillWeakest: () -> Unit,
    onDrillQuestions: (String, List<String>) -> Unit,
    onLaunchAutopsyDrill: (errorTag: String, label: String) -> Unit = { _, _ -> }
) {
    val studio = LocalStudioColors.current
    val attemptedCount = globalProgressSummary.attemptedCount
    val correctCount = globalProgressSummary.correctCount
    val incorrectCount = (attemptedCount - correctCount).coerceAtLeast(0)
    val avgSec = (globalProgressSummary.avgTimeMs / 1000.0).roundToInt()
    val bookmarkedCount = globalProgressSummary.bookmarkedCount
    val aggBySub = remember(subjectAggregates) { subjectAggregates.groupBy { it.subjectId } }
    val progBySub = remember(subjectProgressAggregates) { subjectProgressAggregates.groupBy { it.subjectId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(studio.canvas)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        com.medatlas.qbank.ui.components.Spatial3DHeroStage(
            drawableRes = com.medatlas.qbank.R.drawable.render_vault_core_3d,
            contentDescription = "3D Clinical Telemetry & Mistake Autopsy Core",
            height = 152.dp,
            accentColor = studio.primary,
            cornerRadius = 22.dp
        ) { _ ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "PERFORMANCE TELEMETRY & AUTOPSY",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = studio.primary
                    )
                    Text(
                        "Analytics & Mistake Autopsy",
                        fontFamily = NewsreaderFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Cognitive error patterns & mastery matrix",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
                if (incorrectCount > 0) {
                    com.medatlas.qbank.ui.components.OxygenPopButton(
                        text = "Drill Weakest",
                        onClick = onDrillWeakest,
                        icon = Icons.Outlined.PlayArrow,
                        accentColor = studio.primary,
                        compact = true
                    )
                }
            }
        }

        // KPI Row (100% Lifetime SQLite Aggregates — zero OOM!)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "Attempted",
                value = attemptedCount.toString(),
                sub = "of $totalQuestionCount MCQs",
                accent = studio.primary
            )
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "Accuracy",
                value = if (attemptedCount == 0) "—" else "${(correctCount * 100f / attemptedCount).roundToInt()}%",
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
                value = bookmarkedCount.toString(),
                sub = "High-yield saved",
                accent = studio.primary
            )
        }

        // Mistake Autopsy Lab (SQLite Indexed Error-Tag Clustering + 1-Tap Drill!)
        com.medatlas.qbank.ui.components.OxygenBentoCard(
            accentColor = studio.rose,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            shape = RoundedCornerShape(16.dp),
                            color = studio.elevated,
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
                                com.medatlas.qbank.ui.components.OxygenPopButton(
                                    text = "Drill",
                                    onClick = { onLaunchAutopsyDrill(row.errorTag, label) },
                                    accentColor = accent,
                                    compact = true
                                )
                            }
                        }
                    }
                }
            }
        }

        // 19-Subject Mastery Heatmap
        com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.emerald, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("19-Subject Mastery Heatmap", style = MaterialTheme.typography.titleLarge)
                Text("Tap any subject cell to jump directly into its Warm Paper Study chapters.", style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
                CurriculumCatalog.SUBJECTS.chunked(4).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { sub ->
                            val subTotal = aggBySub[sub.id].orEmpty().sumOf { it.questionCount }
                            val subAtt = progBySub[sub.id].orEmpty().sumOf { it.attemptedCount }
                            val subCor = progBySub[sub.id].orEmpty().sumOf { it.correctCount }
                            val acc = if (subAtt == 0) -1 else (subCor * 100f / subAtt).roundToInt()
                            val cellColor = when {
                                acc < 0 -> studio.elevated
                                acc >= 75 -> studio.emerald.copy(alpha = 0.25f)
                                acc >= 50 -> studio.gold.copy(alpha = 0.22f)
                                else -> studio.rose.copy(alpha = 0.25f)
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenSubject(sub.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = cellColor,
                                border = BorderStroke(1.dp, if (subTotal > 0) sub.color.copy(alpha = 0.55f) else studio.border)
                            ) {
                                Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(sub.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = if (acc >= 0) "$acc%" else "${subTotal}Q",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (acc >= 75) studio.emerald else if (acc >= 50) studio.gold else if (acc >= 0) studio.rose else studio.inkMuted,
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
        com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.primary, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Text("Import QBank modules from Marrow, PrepLadder, DAMS, or others to compare accuracy.", style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
                } else {
                    byInst.forEach { (inst, att, acc) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(inst, style = MaterialTheme.typography.titleSmall)
                                Text("$acc% ($att solved)", style = MaterialTheme.typography.labelSmall, color = studio.primary)
                            }
                            LinearProgressIndicator(
                                progress = { (acc / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                                color = CurriculumCatalog.INSTITUTE_COLORS[inst] ?: studio.primary,
                                trackColor = studio.cardAlt
                            )
                        }
                    }
                }
            }
        }

        // Speed vs Accuracy Quadrant Scatter Matrix
        com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.gold, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Speed vs. Accuracy Quadrant Matrix", style = MaterialTheme.typography.titleLarge)
                Text("Top-left: Fast & Mastered · Top-right: Slow & Accurate · Bottom-left: Impulsive · Bottom-right: Concept Gap", style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(studio.cardAlt)
                ) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    drawLine(studio.border, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), strokeWidth = 1.5.dp.toPx(), pathEffect = dash)
                    drawLine(studio.border, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 1.5.dp.toPx(), pathEffect = dash)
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
        com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.rose, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Error-Reason Diagnostics", style = MaterialTheme.typography.titleLarge)
                val errGroups = CurriculumCatalog.ERROR_REASONS.map { (k, lbl) ->
                    val ids = progressList.filter { it.errorTag == k }.map { it.questionId }
                    Triple(k, lbl, ids)
                }
                val totalErr = errGroups.sumOf { it.third.size }
                if (totalErr == 0) {
                    Text("Tag wrong answers in Study view ('Why Missed?') to expose error root causes.", style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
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
                            Text("${ids.size} Qs →", style = MaterialTheme.typography.labelMedium, color = studio.rose)
                        }
                        LinearProgressIndicator(
                            progress = { if (totalErr == 0) 0f else ids.size.toFloat() / totalErr },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                            color = studio.rose,
                            trackColor = studio.cardAlt
                        )
                    }
                }
            }
        }

        // 7-Day FSRS Review Forecast Bar Chart
        com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.primary, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(studio.cardAlt)
                        .padding(12.dp)
                ) {
                    val slotW = size.width / 7f
                    buckets.forEachIndexed { idx, count ->
                        val barH = (count.toFloat() / maxBucket) * (size.height - 10f)
                        drawRoundRect(
                            color = if (idx == 0) studio.emerald else studio.primary,
                            topLeft = Offset(idx * slotW + slotW * 0.22f, size.height - barH),
                            size = Size(slotW * 0.56f, barH.coerceAtLeast(4.dp.toPx())),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    listOf("Today", "+1d", "+2d", "+3d", "+4d", "+5d", "+6d").forEachIndexed { idx, d ->
                        Text("$d (${buckets[idx]})", style = MaterialTheme.typography.labelSmall, color = studio.inkMuted)
                    }
                }
            }
        }

        // Top Cross-Linked Clinical Buzzwords
        com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.primary, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cross-Linked Clinical Buzzwords", style = MaterialTheme.typography.titleLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurriculumCatalog.CLINICAL_CONCEPTS.take(14).forEach { c ->
                        com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                            text = c.label,
                            onClick = { onOpenBuzzword(c.key) },
                            accentColor = studio.primary,
                            compact = true
                        )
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
    retention: com.medatlas.qbank.data.RetentionSnapshot = com.medatlas.qbank.data.RetentionSnapshot(),
    onSignInFirebase: (apiKey: String, email: String, password: String, isSignUp: Boolean) -> Unit = { _, _, _, _ -> },
    onSignOutFirebase: () -> Unit = {},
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
    val studio = LocalStudioColors.current
    var vaultPin by remember { mutableStateOf("") }
    var fbApiKey by remember(retention.firebaseApiKey) { mutableStateOf(retention.firebaseApiKey) }
    var fbEmail by remember(retention.firebaseEmail) { mutableStateOf(retention.firebaseEmail) }
    var fbPassword by remember { mutableStateOf("") }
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        com.medatlas.qbank.ui.components.Spatial3DHeroStage(
            drawableRes = com.medatlas.qbank.R.drawable.render_vault_core_3d,
            contentDescription = "3D AES-256 Encrypted Medical Vault Core",
            height = 150.dp,
            accentColor = studio.emerald,
            cornerRadius = 22.dp
        ) { _ ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "AES-256-GCM VAULT & FIREBASE CLOUD",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = studio.emerald
                    )
                    Text(
                        "Library & Vault Manager",
                        fontFamily = NewsreaderFamily,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                        text = "Dedup",
                        onClick = onDeduplicate,
                        icon = Icons.Outlined.CleaningServices,
                        accentColor = studio.gold,
                        compact = true
                    )
                    com.medatlas.qbank.ui.components.OxygenPopButton(
                        text = "Upload",
                        onClick = onOpenImport,
                        icon = Icons.Outlined.Add,
                        accentColor = studio.primary,
                        compact = true,
                        modifier = Modifier.testTag("library_import_button")
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "MODULES",
                value = modules.size.toString(),
                sub = "Room SQLite",
                accent = studio.primary
            )
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "MCQS",
                value = totalQuestionCount.toString(),
                sub = "Offline indexed",
                accent = studio.primary
            )
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "FSRS CARDS",
                value = flashcards.size.toString(),
                sub = "Unified deck",
                accent = studio.gold
            )
            KpiMetricCard(
                modifier = Modifier.weight(1f),
                label = "PDF CACHE",
                value = "${storageStats.pdfCount}",
                sub = String.format("%.1f MB", storageStats.pdfSizeMb),
                accent = studio.emerald
            )
        }

        // Installed Modules List
        com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.primary, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Installed Study Modules", style = MaterialTheme.typography.titleLarge)
                if (modules.isEmpty()) {
                    Text(
                        "No imported modules yet. Tap Upload to add Marrow, PrepLadder, DAMS HTMLs, JSON packs, or Anki .apkg decks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = studio.inkMuted
                    )
                } else {
                    modules.forEach { mod ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = studio.elevated,
                            border = BorderStroke(1.dp, studio.border),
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
                                        color = studio.inkMuted
                                    )
                                }
                                IconButton(onClick = { editingModule = mod }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit module", tint = studio.primary)
                                }
                                IconButton(onClick = { onDeleteModule(mod.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete module", tint = studio.rose)
                                }
                            }
                        }
                    }
                }
            }
        }

        // AES-256 Encrypted Vault & Memory Manager
        com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.emerald, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("AES-256 Encrypted Vault & Storage", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Local Vault: ${storageStats.dataPath} (${String.format("%.2f", storageStats.totalDataMb)} MB used)",
                    style = MaterialTheme.typography.labelSmall,
                    color = studio.primary
                )
                OutlinedTextField(
                    value = vaultPin,
                    onValueChange = { vaultPin = it },
                    label = { Text("Vault Passphrase / PIN (leave blank for plain JSON)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.medatlas.qbank.ui.components.OxygenPopButton(
                        text = "Export Vault",
                        onClick = { exportLauncher.launch("MedAtlas_Vault_Backup.medatlas") },
                        icon = Icons.Outlined.Lock,
                        accentColor = studio.emerald,
                        compact = true
                    )
                    com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                        text = "Unlock & Restore",
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                        icon = Icons.Outlined.LockOpen,
                        accentColor = studio.primary,
                        compact = true
                    )
                    com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                        text = "Optimize RAM",
                        onClick = onOptimizeMemory,
                        icon = Icons.Outlined.Memory,
                        accentColor = studio.gold,
                        compact = true
                    )
                }
            }
        }

        // Firebase Auth Cloud Identity & Streak Sync (Optional Runtime REST Bridge)
        com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.primary, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = studio.primary)
                        Text("Firebase Auth · Streak & Rank Cloud", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (retention.firebaseSignedIn) studio.emerald.copy(alpha = 0.16f) else studio.elevated,
                        border = BorderStroke(1.dp, if (retention.firebaseSignedIn) studio.emerald else studio.border)
                    ) {
                        Text(
                            text = if (retention.firebaseSignedIn) "CONNECTED" else "OFFLINE LOCAL",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (retention.firebaseSignedIn) studio.emerald else studio.inkMuted,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    if (retention.firebaseSignedIn) {
                        "Signed in as ${retention.firebaseEmail} · Lv.${retention.level} ${retention.rankTitle} · ${retention.streakDays}-day streak (${retention.totalXp} XP)"
                    } else {
                        "Your XP, streaks, and daily quests work 100% offline. Optionally connect your Firebase project Web API Key & Email/Password for cloud identity."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = studio.inkMuted
                )
                if (retention.firebaseSignedIn) {
                    com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                        text = "Sign Out Firebase",
                        onClick = onSignOutFirebase,
                        accentColor = studio.rose,
                        compact = true
                    )
                } else {
                    OutlinedTextField(
                        value = fbApiKey,
                        onValueChange = { fbApiKey = it },
                        label = { Text("Firebase Web API Key (AIza…)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = fbEmail,
                        onValueChange = { fbEmail = it },
                        label = { Text("Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = fbPassword,
                        onValueChange = { fbPassword = it },
                        label = { Text("Password (6+ chars)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.medatlas.qbank.ui.components.OxygenPopButton(
                            text = "Sign In",
                            onClick = { onSignInFirebase(fbApiKey, fbEmail, fbPassword, false) },
                            accentColor = studio.primary,
                            compact = true
                        )
                        com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                            text = "Create Account",
                            onClick = { onSignInFirebase(fbApiKey, fbEmail, fbPassword, true) },
                            accentColor = studio.emerald,
                            compact = true
                        )
                    }
                }
            }
        }

        // Background Transfer Activity Log
        if (downloadHistory.isNotEmpty()) {
            com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.gold, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Recent Offline Transfers", style = MaterialTheme.typography.titleMedium)
                    downloadHistory.take(8).forEach { entry ->
                        Text("• $entry", style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
                    }
                }
            }
        }

        // Danger Zone
        com.medatlas.qbank.ui.components.OxygenBentoCard(accentColor = studio.rose, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Danger Zone", style = MaterialTheme.typography.titleMedium, color = studio.rose, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                        text = "Reset Progress",
                        onClick = { confirmAction = "reset" },
                        accentColor = studio.rose,
                        compact = true
                    )
                    com.medatlas.qbank.ui.components.OxygenPopButton(
                        text = "Wipe Data",
                        onClick = { confirmAction = "wipe" },
                        accentColor = studio.rose,
                        compact = true
                    )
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
            containerColor = studio.card,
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
                            CurriculumCatalog.ALL_SUBJECTS.forEach { s ->
                                DropdownMenuItem(text = { Text("${if (s.track == "usmle") "[USMLE] " else ""}${s.name}") }, onClick = { subId = s.id; subMenu = false })
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("qbank", "pyq", "exam").forEach { v ->
                            com.medatlas.qbank.ui.components.OxygenSegmentPill(
                                label = v.uppercase(),
                                selected = vault == v,
                                onClick = { vault = v },
                                accentColor = studio.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                com.medatlas.qbank.ui.components.OxygenPopButton(
                    text = "Save",
                    onClick = { onUpdateModule(mod.id, title, inst, subId, vault); editingModule = null },
                    accentColor = studio.primary,
                    compact = true
                )
            },
            dismissButton = { TextButton(onClick = { editingModule = null }) { Text("Cancel") } }
        )
    }

    confirmAction?.let { act ->
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            containerColor = studio.card,
            title = { Text(if (act == "reset") "Reset Study Progress?" else "Wipe All Imported Modules?") },
            text = {
                Text(
                    if (act == "reset") "This clears all solved question attempts, error tags, and resets FSRS card intervals."
                    else "This permanently deletes all imported QBank modules, questions, and custom flashcard decks."
                )
            },
            confirmButton = {
                com.medatlas.qbank.ui.components.OxygenPopButton(
                    text = "Confirm",
                    onClick = {
                        if (act == "reset") onResetProgress() else onWipeAll()
                        confirmAction = null
                    },
                    accentColor = studio.rose,
                    compact = true
                )
            },
            dismissButton = { TextButton(onClick = { confirmAction = null }) { Text("Cancel") } }
        )
    }
}
