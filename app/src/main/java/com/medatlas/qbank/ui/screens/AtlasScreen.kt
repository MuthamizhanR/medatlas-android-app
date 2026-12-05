package com.medatlas.qbank.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.FlashcardEntity
import com.medatlas.qbank.data.FocusSessionEntity
import com.medatlas.qbank.data.MedicalSubject
import com.medatlas.qbank.data.QuestionProgressEntity
import com.medatlas.qbank.data.StudyModuleEntity
import com.medatlas.qbank.data.SubjectAggregateRow
import com.medatlas.qbank.data.SubjectProgressRow
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.StitchContainer
import com.medatlas.qbank.ui.theme.StitchEmerald
import com.medatlas.qbank.ui.theme.StitchGold
import com.medatlas.qbank.ui.theme.StitchHigh
import com.medatlas.qbank.ui.theme.StitchHighest
import com.medatlas.qbank.ui.theme.StitchLow
import com.medatlas.qbank.ui.theme.StitchMintCore
import com.medatlas.qbank.ui.theme.StitchOnPrimary
import com.medatlas.qbank.ui.theme.StitchOnSurface
import com.medatlas.qbank.ui.theme.StitchOnSurfaceVariant
import com.medatlas.qbank.ui.theme.StitchOutlineVariant
import com.medatlas.qbank.ui.theme.StitchPrimaryGlow
import com.medatlas.qbank.ui.theme.StitchRose
import com.medatlas.qbank.viewmodel.StudySessionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SubjectStats(
    val subject: MedicalSubject,
    val total: Int,
    val chapters: Int,
    val attempted: Int,
    val correct: Int,
    val cardCount: Int,
    val institutes: List<String>,
    val primaryVault: String?
) {
    val accuracy: Int get() = if (attempted == 0) 0 else ((correct * 100f) / attempted).toInt()
    val coverage: Float get() = if (total == 0) 0f else (attempted.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

@Composable
fun AtlasScreen(
    isTablet: Boolean,
    study: StudySessionState,
    modules: List<StudyModuleEntity>,
    totalQuestionCount: Int,
    subjectAggregates: List<SubjectAggregateRow>,
    subjectProgressAggregates: List<SubjectProgressRow>,
    progressList: List<QuestionProgressEntity>,
    flashcards: List<FlashcardEntity>,
    focusSessions: List<FocusSessionEntity>,
    onOpenSubject: (String) -> Unit,
    onResumeStudy: () -> Unit,
    onStartDailyRounds: () -> Unit = {},
    onOpenImport: () -> Unit,
    onNavigateCards: () -> Unit,
    onNavigateVideos: () -> Unit,
    onNavigatePdf: () -> Unit,
    onNavigateArticles: () -> Unit,
    onNavigateBuilder: () -> Unit,
    onNavigateGraph: () -> Unit,
    onNavigateLibrary: () -> Unit
) {
    var selectedVault by remember { mutableStateOf("all") }
    var selectedInstitute by remember { mutableStateOf("all") }
    var loadedOnly by remember { mutableStateOf(false) }
    var sortKey by remember { mutableStateOf("curriculum") }
    var instMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val progressMap = remember(progressList) { progressList.associateBy { it.questionId } }
    val institutes = remember(subjectAggregates) { subjectAggregates.map { it.institute }.distinct().sorted() }
    val cardsBySubject = remember(flashcards) { flashcards.groupingBy { it.subjectId }.eachCount() }

    val filteredAggs = remember(subjectAggregates, selectedVault, selectedInstitute) {
        subjectAggregates.filter { row ->
            (selectedVault == "all" || row.vault == selectedVault) &&
                (selectedInstitute == "all" || row.institute == selectedInstitute)
        }
    }
    val filteredProgAggs = remember(subjectProgressAggregates, selectedVault, selectedInstitute) {
        subjectProgressAggregates.filter { row ->
            (selectedVault == "all" || row.vault == selectedVault) &&
                (selectedInstitute == "all" || row.institute == selectedInstitute)
        }
    }

    val filteredQuestionTotal = remember(filteredAggs) { filteredAggs.sumOf { it.questionCount } }
    val chapterCountTotal = remember(filteredAggs) { filteredAggs.sumOf { it.chapterCount } }

    val subjectRows = remember(filteredAggs, filteredProgAggs, cardsBySubject, loadedOnly, sortKey) {
        val bySub = filteredAggs.groupBy { it.subjectId }
        val progBySub = filteredProgAggs.groupBy { it.subjectId }
        val base = CurriculumCatalog.SUBJECTS.map { sub ->
            val rows = bySub[sub.id].orEmpty()
            val progRows = progBySub[sub.id].orEmpty()
            val total = rows.sumOf { it.questionCount }
            val chapters = rows.sumOf { it.chapterCount }
            val attempted = progRows.sumOf { it.attemptedCount }
            val correct = progRows.sumOf { it.correctCount }
            val topVault = rows.groupBy { it.vault }.maxByOrNull { e -> e.value.sumOf { it.questionCount } }?.key
            SubjectStats(
                subject = sub,
                total = total,
                chapters = chapters,
                attempted = attempted,
                correct = correct,
                cardCount = cardsBySubject[sub.id] ?: 0,
                institutes = rows.map { it.institute }.distinct(),
                primaryVault = topVault
            )
        }.let { rows ->
            if (loadedOnly) rows.filter { it.total > 0 } else rows
        }
        when (sortKey) {
            "questions_desc" -> base.sortedByDescending { it.total }
            "accuracy_asc" -> base.sortedWith(compareBy<SubjectStats> { it.attempted == 0 }.thenBy { it.accuracy })
            "accuracy_desc" -> base.sortedByDescending { it.accuracy }
            "name_asc" -> base.sortedBy { it.subject.name }
            else -> base
        }
    }

    val totalAttempted = remember(filteredProgAggs) { filteredProgAggs.sumOf { it.attemptedCount } }
    val totalCorrect = remember(filteredProgAggs) { filteredProgAggs.sumOf { it.correctCount } }
    val overallAcc = if (totalAttempted == 0) 0 else ((totalCorrect * 100f) / totalAttempted).toInt()
    val dueCards = remember(flashcards) {
        val now = System.currentTimeMillis()
        flashcards.count { it.dueAt <= now }
    }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayFocusMins = remember(focusSessions, todayKey) {
        focusSessions.filter { it.dateKey == todayKey }.sumOf { it.durationMins }
    }
    val todayTrees = remember(focusSessions, todayKey) {
        focusSessions.count { it.dateKey == todayKey }
    }

    val activeSessionStats = remember(study, progressMap) {
        if (study.questionIds.isEmpty()) null
        else {
            val att = study.questionIds.count { (progressMap[it]?.selectedIndex ?: -1) >= 0 }
            val hit = study.questionIds.count { progressMap[it]?.isCorrect == true }
            val acc = if (att == 0) 0 else ((hit * 100f) / att).toInt()
            val remQs = (study.questionIds.size - study.currentIndex).coerceAtLeast(1)
            val estMins = ((remQs * 54) / 60).coerceAtLeast(1)
            Triple(att, acc, estMins)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (isTablet) 280.dp else 300.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("atlas_grid"),
        contentPadding = PaddingValues(horizontal = if (isTablet) 22.dp else 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Calm Editorial Command Hero + Today's Rounds Launchpad
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Clinical Atlas",
                    fontFamily = NewsreaderFamily,
                    fontSize = if (isTablet) 34.sp else 28.sp,
                    lineHeight = if (isTablet) 40.sp else 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StitchOnSurface
                )

                Text(
                    text = if (totalQuestionCount > 0) {
                        "$totalQuestionCount offline MCQs · ${modules.size} modules · ${flashcards.size} FSRS cards ready"
                    } else {
                        "Import QBanks, PYQs, or Anki decks to begin offline clinical practice with FSRS flashcards and paired lectures."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = StitchOnSurfaceVariant
                )

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (totalQuestionCount > 0) {
                        Button(
                            onClick = onStartDailyRounds,
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("hero_daily_rounds_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StitchPrimaryGlow,
                                contentColor = StitchOnPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                "Today's Rounds",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenImport,
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("hero_import_button"),
                            border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, tint = StitchOnSurface, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import Files", style = MaterialTheme.typography.labelLarge, color = StitchOnSurface)
                        }
                    } else {
                        Button(
                            onClick = onOpenImport,
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("hero_import_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StitchPrimaryGlow,
                                contentColor = StitchOnPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Add Study Files", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    StitchLaunchChip("Lectures", Icons.Outlined.PlayCircleOutline, StitchPrimaryGlow, onNavigateVideos)
                    StitchLaunchChip("PDF Studio", Icons.Outlined.PictureAsPdf, StitchEmerald, onNavigatePdf)
                    StitchLaunchChip("Flashcards", Icons.Outlined.Style, StitchGold, onNavigateCards)
                    StitchLaunchChip("Spider Graph", Icons.Outlined.Hub, StitchPrimaryGlow, onNavigateGraph)
                    StitchLaunchChip("Custom Test", Icons.Outlined.Tune, StitchEmerald, onNavigateBuilder)
                    StitchLaunchChip("Articles", Icons.Outlined.Article, StitchGold, onNavigateArticles)
                }
            }
        }

        // 2. Telemetry & Sync Index (100% Real Live Room Data)
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TELEMETRY & SYNC INDEX",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = StitchOnSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(StitchEmerald)
                        )
                        Text(
                            text = "0ms Latency (Local)",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            color = StitchEmerald
                        )
                    }
                }

                if (isTablet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StitchTelemetryCard(
                            modifier = Modifier.weight(1f),
                            label = "LOADED MCQS",
                            value = filteredQuestionTotal.toString(),
                            sub = "$chapterCountTotal chapters · ${modules.size} mod",
                            accent = StitchPrimaryGlow,
                            progress = if (filteredQuestionTotal == 0) 0f else (totalAttempted.toFloat() / filteredQuestionTotal).coerceIn(0.08f, 1f)
                        )
                        StitchTelemetryCard(
                            modifier = Modifier.weight(1f),
                            label = "OVERALL ACC.",
                            value = if (totalAttempted > 0) "$overallAcc%" else "—",
                            sub = "$totalAttempted att · $totalCorrect hit",
                            accent = StitchEmerald,
                            progress = if (totalAttempted == 0) 0f else (overallAcc / 100f).coerceIn(0f, 1f)
                        )
                        StitchTelemetryCard(
                            modifier = Modifier.weight(1f),
                            label = "FSRS DUE",
                            value = dueCards.toString(),
                            sub = "${flashcards.size} cards in deck",
                            accent = StitchGold,
                            progress = if (flashcards.isEmpty()) 0f else (dueCards.toFloat() / flashcards.size).coerceIn(0.08f, 1f),
                            onClick = onNavigateCards
                        )
                        StitchTelemetryCard(
                            modifier = Modifier.weight(1f),
                            label = "FOCUS TODAY",
                            value = "${todayFocusMins}m",
                            sub = "$todayTrees trees harvested",
                            accent = StitchPrimaryGlow,
                            progress = (todayFocusMins / 120f).coerceIn(0f, 1f)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StitchTelemetryCard(
                            modifier = Modifier.width(172.dp),
                            label = "LOADED MCQS",
                            value = filteredQuestionTotal.toString(),
                            sub = "$chapterCountTotal chapters · ${modules.size} mod",
                            accent = StitchPrimaryGlow,
                            progress = if (filteredQuestionTotal == 0) 0f else (totalAttempted.toFloat() / filteredQuestionTotal).coerceIn(0.08f, 1f)
                        )
                        StitchTelemetryCard(
                            modifier = Modifier.width(172.dp),
                            label = "OVERALL ACC.",
                            value = if (totalAttempted > 0) "$overallAcc%" else "—",
                            sub = "$totalAttempted att · $totalCorrect hit",
                            accent = StitchEmerald,
                            progress = if (totalAttempted == 0) 0f else (overallAcc / 100f).coerceIn(0f, 1f)
                        )
                        StitchTelemetryCard(
                            modifier = Modifier.width(164.dp),
                            label = "FSRS DUE",
                            value = dueCards.toString(),
                            sub = "${flashcards.size} cards total",
                            accent = StitchGold,
                            progress = if (flashcards.isEmpty()) 0f else (dueCards.toFloat() / flashcards.size).coerceIn(0.08f, 1f),
                            onClick = onNavigateCards
                        )
                        StitchTelemetryCard(
                            modifier = Modifier.width(164.dp),
                            label = "FOCUS TODAY",
                            value = "${todayFocusMins}m",
                            sub = "$todayTrees trees today",
                            accent = StitchPrimaryGlow,
                            progress = (todayFocusMins / 120f).coerceIn(0f, 1f)
                        )
                    }
                }
            }
        }

        // 3. Active Session in Memory Spotlight (or Clean Real-State Onboarding Card when empty)
        item(span = { GridItemSpan(maxLineSpan) }) {
            if (activeSessionStats != null) {
                val (att, acc, estMins) = activeSessionStats
                val subMeta = CurriculumCatalog.SUBJECT_BY_ID[study.subjectId]
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StitchLow,
                    border = BorderStroke(1.dp, StitchPrimaryGlow.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        StitchPrimaryGlow.copy(alpha = 0.06f),
                                        Color.Transparent,
                                        StitchEmerald.copy(alpha = 0.05f)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(StitchPrimaryGlow)
                                    )
                                    Text(
                                        text = "ACTIVE SESSION IN MEMORY",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp,
                                        letterSpacing = 1.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StitchPrimaryGlow
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StitchHigh
                                ) {
                                    Text(
                                        text = subMeta?.code ?: "BLOCK",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = StitchOnSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "${subMeta?.name ?: "Study"} · ${study.subtitle}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.5.sp,
                                    color = StitchOnSurfaceVariant
                                )
                                Text(
                                    text = study.title,
                                    fontFamily = NewsreaderFamily,
                                    fontSize = 23.sp,
                                    lineHeight = 29.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StitchOnSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SessionSubTile(
                                    modifier = Modifier.weight(1f),
                                    label = "Progress",
                                    value = "Q ${study.currentIndex + 1} / ${study.questionIds.size}",
                                    valueColor = StitchOnSurface
                                )
                                SessionSubTile(
                                    modifier = Modifier.weight(1f),
                                    label = "Block Acc.",
                                    value = if (att > 0) "$acc%" else "—",
                                    valueColor = if (acc >= 70) StitchEmerald else StitchGold
                                )
                                SessionSubTile(
                                    modifier = Modifier.weight(1f),
                                    label = "Est. Time",
                                    value = "${estMins}m left",
                                    valueColor = StitchOnSurface
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Bolt,
                                        contentDescription = null,
                                        tint = StitchOnSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Saved state pinned offline",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        color = StitchOnSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = onResumeStudy,
                                    modifier = Modifier.testTag("atlas_resume_study_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StitchPrimaryGlow,
                                        contentColor = StitchOnPrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        "Resume Practice",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            } else {
                // Clean Zero-State Spotlight when no session is currently active in memory
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = StitchLow,
                    border = BorderStroke(1.dp, StitchPrimaryGlow.copy(alpha = 0.26f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(StitchPrimaryGlow)
                                )
                                Text(
                                    text = if (totalQuestionCount == 0) "READY FOR OFFLINE STUDY VAULTS" else "START A PRACTICE BLOCK",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StitchPrimaryGlow
                                )
                            }
                            Text(
                                text = if (totalQuestionCount == 0) "Import QBank HTML, JSON, TSV, or Anki .apkg"
                                else "Tap any subject below to launch Tutor or Timed (+4/-1) mode",
                                fontFamily = NewsreaderFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StitchOnSurface
                            )
                            Text(
                                text = "Files parse locally in the background via Room SQLite, or jump straight into your 37 CoreBTR lectures, S-Pen PDFs, and starter FSRS cards.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StitchOnSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        OutlinedButton(
                            onClick = onNavigateLibrary,
                            modifier = Modifier.testTag("empty_restore_button"),
                            border = BorderStroke(1.dp, StitchOutlineVariant),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = StitchPrimaryGlow)
                            Spacer(Modifier.width(6.dp))
                            Text("Vault", color = StitchOnSurface)
                        }
                    }
                }
            }
        }

        // 4. Curricular Vaults Header + Pill Filter Strip
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CURRICULAR VAULTS",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = StitchOnSurfaceVariant
                    )
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { sortMenuExpanded = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Outlined.Sort, contentDescription = null, tint = StitchPrimaryGlow, modifier = Modifier.size(16.dp))
                            Text(
                                text = when (sortKey) {
                                    "questions_desc" -> "Most Qs"
                                    "accuracy_asc" -> "Weakest"
                                    "accuracy_desc" -> "Strongest"
                                    "name_asc" -> "A–Z"
                                    else -> "Curriculum (1–19)"
                                },
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = StitchPrimaryGlow,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            listOf(
                                "curriculum" to "Curriculum (1–19)",
                                "questions_desc" to "Most Questions",
                                "accuracy_asc" to "Weakest Accuracy",
                                "accuracy_desc" to "Highest Accuracy",
                                "name_asc" to "Subject A–Z"
                            ).forEach { (k, lbl) ->
                                DropdownMenuItem(
                                    text = { Text(lbl) },
                                    onClick = { sortKey = k; sortMenuExpanded = false }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VaultFilterPill(
                        label = "All Vaults (${subjectRows.size})",
                        selected = selectedVault == "all",
                        dotColor = null,
                        onClick = { selectedVault = "all" }
                    )
                    VaultFilterPill(
                        label = "QBank",
                        selected = selectedVault == "qbank",
                        dotColor = null,
                        onClick = { selectedVault = "qbank" }
                    )
                    VaultFilterPill(
                        label = "PYQ Vault",
                        selected = selectedVault == "pyq",
                        dotColor = StitchRose,
                        onClick = { selectedVault = "pyq" }
                    )
                    VaultFilterPill(
                        label = "GT / SWT",
                        selected = selectedVault == "exam",
                        dotColor = StitchGold,
                        onClick = { selectedVault = "exam" }
                    )

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (loadedOnly) StitchPrimaryGlow.copy(alpha = 0.16f) else StitchLow,
                        border = BorderStroke(1.dp, if (loadedOnly) StitchPrimaryGlow else StitchOutlineVariant.copy(alpha = 0.45f)),
                        modifier = Modifier.clickable { loadedOnly = !loadedOnly }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (loadedOnly) {
                                Icon(Icons.Outlined.Check, contentDescription = null, tint = StitchPrimaryGlow, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = "Loaded Only",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                color = if (loadedOnly) StitchPrimaryGlow else StitchOnSurfaceVariant
                            )
                        }
                    }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selectedInstitute != "all") StitchPrimaryGlow.copy(alpha = 0.16f) else StitchLow,
                            border = BorderStroke(
                                1.dp,
                                if (selectedInstitute != "all") StitchPrimaryGlow else StitchOutlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.clickable { instMenuExpanded = true }
                        ) {
                            Text(
                                text = if (selectedInstitute == "all") "Institute: All ▾" else "$selectedInstitute ▾",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                color = if (selectedInstitute != "all") StitchPrimaryGlow else StitchOnSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = instMenuExpanded,
                            onDismissRequest = { instMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Institutes") },
                                onClick = { selectedInstitute = "all"; instMenuExpanded = false }
                            )
                            institutes.forEach { inst ->
                                DropdownMenuItem(
                                    text = { Text(inst) },
                                    onClick = { selectedInstitute = inst; instMenuExpanded = false }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. 19-Subject Curricular Grid
        if (subjectRows.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StitchLow,
                    border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("No loaded subjects match this filter", style = MaterialTheme.typography.titleMedium, color = StitchOnSurface)
                        Text(
                            "Disable 'Loaded Only' or import HTML / JSON / .apkg modules via Add Study Files.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StitchOnSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(subjectRows, key = { it.subject.id }) { row ->
                StitchSubjectCard(
                    stats = row,
                    onClick = { onOpenSubject(row.subject.id) }
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StitchLaunchChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = StitchLow,
        border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp), tint = tint)
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = StitchOnSurface
            )
        }
    }
}

@Composable
private fun StitchTelemetryCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    progress: Float,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = StitchLow,
        border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                letterSpacing = 1.sp,
                color = StitchOnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = sub,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                color = StitchOnSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accent,
                trackColor = StitchHighest
            )
        }
    }
}

@Composable
private fun SessionSubTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = StitchContainer,
        border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                color = StitchOnSurfaceVariant.copy(alpha = 0.78f)
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VaultFilterPill(
    label: String,
    selected: Boolean,
    dotColor: Color?,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) StitchPrimaryGlow else StitchLow,
        border = BorderStroke(1.dp, if (selected) StitchPrimaryGlow else StitchOutlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null && !selected) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) StitchOnPrimary else StitchOnSurface
            )
        }
    }
}

@Composable
fun KpiMetricCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(15.dp),
        color = StitchLow,
        border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = StitchOnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = sub,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                color = StitchOnSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StitchSubjectCard(stats: SubjectStats, onClick: () -> Unit) {
    val sub = stats.subject
    val pctDone = (stats.coverage * 100).toInt()
    val ringColor = when {
        stats.total == 0 -> StitchHighest
        stats.attempted > 0 && stats.accuracy < 60 -> StitchGold
        stats.attempted > 0 && stats.accuracy >= 75 -> StitchEmerald
        else -> StitchPrimaryGlow
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subject_card_${sub.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = StitchLow,
        border = BorderStroke(
            1.dp,
            if (stats.total > 0) sub.color.copy(alpha = 0.42f) else StitchOutlineVariant.copy(alpha = 0.35f)
        )
    ) {
        Column {
            // Top 3dp Subject Color Accent Ribbon (Matches Stitch Command Atlas cards)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(sub.color)
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = sub.code,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = sub.color
                            )
                            Text(
                                text = sub.phase.uppercase(),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp,
                                color = StitchOnSurfaceVariant.copy(alpha = 0.75f)
                            )
                        }
                        Text(
                            text = sub.name,
                            fontFamily = NewsreaderFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StitchOnSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Accuracy",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.5.sp,
                                color = StitchOnSurfaceVariant.copy(alpha = 0.7f)
                            )
                            Text(
                                text = if (stats.attempted > 0) "${stats.accuracy}%" else "—",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    stats.attempted == 0 -> StitchOnSurfaceVariant
                                    stats.accuracy >= 70 -> StitchEmerald
                                    else -> StitchGold
                                }
                            )
                        }
                        // Native Canvas Circular Progress Ring
                        Box(
                            modifier = Modifier.size(46.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 4.dp.toPx()
                                val inset = sw / 2f
                                val arcSize = Size(size.width - sw, size.height - sw)
                                drawArc(
                                    color = StitchHighest,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                                if (stats.coverage > 0f) {
                                    drawArc(
                                        color = ringColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * stats.coverage,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = sw, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Text(
                                text = "$pctDone%",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = StitchOnSurface
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (stats.total > 0) "${stats.total} Qs · ${stats.chapters} Ch" else "0 Qs · Ready to import",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.5.sp,
                        color = StitchOnSurfaceVariant
                    )
                    if (stats.total > 0) {
                        Text(
                            text = "· $pctDone% Done",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ringColor
                        )
                    }
                }

                // Bottom Institute Chips + Vault Badge + Real Card Count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        stats.institutes.take(2).forEach { inst ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = StitchHigh
                            ) {
                                Text(
                                    text = inst,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = StitchOnSurface,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        stats.primaryVault?.let { v ->
                            val badgeColor = when (v) {
                                "pyq" -> StitchRose
                                "exam" -> StitchGold
                                else -> StitchPrimaryGlow
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = badgeColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = v.uppercase(),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StitchContainer,
                        border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                tint = StitchGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${stats.cardCount} Cards",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = StitchOnSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
