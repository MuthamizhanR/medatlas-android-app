package com.medatlas.qbank.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.FocusSessionEntity
import com.medatlas.qbank.data.MedicalSubject
import com.medatlas.qbank.data.StudyModuleEntity
import com.medatlas.qbank.data.SubjectAggregateRow
import com.medatlas.qbank.data.SubjectCardCountRow
import com.medatlas.qbank.data.SubjectProgressRow
import com.medatlas.qbank.ui.horizon.HorizonCard
import com.medatlas.qbank.ui.horizon.HorizonPillButton
import com.medatlas.qbank.ui.horizon.HorizonReadinessRing
import com.medatlas.qbank.ui.horizon.HorizonSegmentBar
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalHorizonColors
import com.medatlas.qbank.ui.theme.PlusJakartaFamily
import com.medatlas.qbank.viewmodel.StudySessionState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HorizonSubjectTileData(
    val subject: MedicalSubject,
    val total: Int,
    val chapters: Int,
    val attempted: Int,
    val correct: Int,
    val cardCount: Int
) {
    val accuracy: Int get() = if (attempted == 0) 0 else ((correct * 100f) / attempted).toInt()
    val coverage: Float get() = if (total == 0) 0f else (attempted.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

@Composable
fun HorizonHomeScreen(
    isTablet: Boolean,
    study: StudySessionState,
    modules: List<StudyModuleEntity>,
    totalQuestionCount: Int,
    totalFlashcardCount: Int,
    dueFlashcardCount: Int,
    flashcardCountsBySubject: List<SubjectCardCountRow>,
    subjectAggregates: List<SubjectAggregateRow>,
    subjectProgressAggregates: List<SubjectProgressRow>,
    focusSessions: List<FocusSessionEntity>,
    onOpenSubject: (String) -> Unit,
    onResumeStudy: () -> Unit,
    onStartDailyRounds: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenCards: () -> Unit
) {
    val h = LocalHorizonColors.current
    var selectedVault by remember { mutableStateOf("all") }
    var loadedOnly by remember { mutableStateOf(false) }

    val cardsBySubject = remember(flashcardCountsBySubject) {
        flashcardCountsBySubject.associate { it.subjectId to it.count }
    }
    val filteredAggs = remember(subjectAggregates, selectedVault) {
        if (selectedVault == "all") subjectAggregates else subjectAggregates.filter { it.vault == selectedVault }
    }
    val filteredProg = remember(subjectProgressAggregates, selectedVault) {
        if (selectedVault == "all") subjectProgressAggregates else subjectProgressAggregates.filter { it.vault == selectedVault }
    }
    val totalAttempted = remember(filteredProg) { filteredProg.sumOf { it.attemptedCount } }
    val totalCorrect = remember(filteredProg) { filteredProg.sumOf { it.correctCount } }
    val overallAcc = if (totalAttempted == 0) 0 else ((totalCorrect * 100f) / totalAttempted).toInt()
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayFocusMins = remember(focusSessions, todayKey) {
        focusSessions.filter { it.dateKey == todayKey }.sumOf { it.durationMins }
    }

    val subjects = remember(filteredAggs, filteredProg, cardsBySubject, loadedOnly) {
        val bySub = filteredAggs.groupBy { it.subjectId }
        val progBySub = filteredProg.groupBy { it.subjectId }
        CurriculumCatalog.SUBJECTS.map { sub ->
            val rows = bySub[sub.id].orEmpty()
            val pRows = progBySub[sub.id].orEmpty()
            HorizonSubjectTileData(
                subject = sub,
                total = rows.sumOf { it.questionCount },
                chapters = rows.sumOf { it.chapterCount },
                attempted = pRows.sumOf { it.attemptedCount },
                correct = pRows.sumOf { it.correctCount },
                cardCount = cardsBySubject[sub.id] ?: 0
            )
        }.let { list -> if (loadedOnly) list.filter { it.total > 0 } else list }
    }

    val heroSection: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            HorizonCard(accentGlow = h.metaBlue, cornerRadius = 26.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = h.metaBlue.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(h.metaBlue))
                                Text(
                                    text = "DAILY CLINICAL ROUNDS",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = h.metaCyan
                                )
                            }
                        }
                        Text(
                            text = if (totalQuestionCount > 0) "Ready for Rounds" else "Build Your Vault",
                            style = MaterialTheme.typography.headlineMedium,
                            color = h.ink
                        )
                        Text(
                            text = if (totalQuestionCount > 0) {
                                "$totalQuestionCount offline MCQs · ${modules.size} packs · $dueFlashcardCount cards due"
                            } else {
                                "Import HTML, JSON, TSV, or Anki .apkg files to launch offline adaptive clinical rounds."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = h.inkSecondary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (totalQuestionCount > 0) {
                                HorizonPillButton(
                                    text = "Start Rounds",
                                    icon = Icons.Rounded.Bolt,
                                    primary = true,
                                    onClick = onStartDailyRounds,
                                    modifier = Modifier.testTag("hero_daily_rounds_button")
                                )
                                HorizonPillButton(
                                    text = "Import",
                                    icon = Icons.Rounded.Add,
                                    primary = false,
                                    onClick = onOpenImport,
                                    modifier = Modifier.testTag("hero_import_button")
                                )
                            } else {
                                HorizonPillButton(
                                    text = "Import Study Files",
                                    icon = Icons.Rounded.Add,
                                    primary = true,
                                    onClick = onOpenImport,
                                    modifier = Modifier.testTag("hero_import_button")
                                )
                            }
                        }
                    }
                    HorizonReadinessRing(
                        percent = if (totalAttempted > 0) overallAcc else if (totalQuestionCount > 0) 100 else 0,
                        label = if (totalAttempted > 0) "ACC" else "READY",
                        ringSize = if (isTablet) 98.dp else 78.dp
                    )
                }
            }

            // 2x2 Compact Meta Horizon Metric Pills
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizonMetricPill(
                    label = "Attempted",
                    value = "$totalAttempted",
                    accent = h.metaCyan,
                    modifier = Modifier.weight(1f)
                )
                HorizonMetricPill(
                    label = "Due FSRS",
                    value = "$dueFlashcardCount",
                    accent = h.gold,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenCards
                )
                HorizonMetricPill(
                    label = "Focus",
                    value = "${todayFocusMins}m",
                    accent = h.emerald,
                    modifier = Modifier.weight(1f)
                )
            }

            // Active Session Resume Card (if any)
            if (study.questionIds.isNotEmpty()) {
                val subMeta = CurriculumCatalog.SUBJECT_BY_ID[study.subjectId]
                HorizonCard(
                    accentGlow = subMeta?.color ?: h.metaCyan,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = onResumeStudy
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "CONTINUE SESSION · Q ${study.currentIndex + 1}/${study.questionIds.size}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = h.metaCyan
                            )
                            Text(
                                text = study.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = h.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(h.metaBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }

    val filterHeader: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizonSegmentBar(
                items = listOf(
                    "all" to "All (${subjects.size})",
                    "qbank" to "QBank",
                    "pyq" to "PYQ",
                    "exam" to "Exams"
                ),
                selectedKey = selectedVault,
                onSelect = { selectedVault = it }
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (loadedOnly) h.metaBlue.copy(alpha = 0.20f) else h.surfaceElevated,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { loadedOnly = !loadedOnly }
            ) {
                Text(
                    text = if (loadedOnly) "Loaded ✓" else "Loaded Only",
                    fontFamily = PlusJakartaFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (loadedOnly) h.metaCyan else h.inkSecondary,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                )
            }
        }
    }

    if (isTablet) {
        // True Meta Horizon Tablet 2-Pane Split Layout (Stitch MedOS Spatial Tablet design)
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                heroSection()
            }

            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                filterHeader()
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 220.dp),
                    modifier = Modifier.fillMaxSize().testTag("atlas_grid"),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(subjects, key = { it.subject.id }) { row ->
                        HorizonSubjectCard(row = row, onClick = { onOpenSubject(row.subject.id) })
                    }
                }
            }
        }
    } else {
        // Clean Meta Horizon Mobile 1-Hand Layout
        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            modifier = Modifier.fillMaxSize().testTag("atlas_grid"),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { heroSection() }
            item(span = { GridItemSpan(maxLineSpan) }) { filterHeader() }
            items(subjects, key = { it.subject.id }) { row ->
                HorizonSubjectCard(row = row, onClick = { onOpenSubject(row.subject.id) })
            }
        }
    }
}

@Composable
private fun HorizonMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val h = LocalHorizonColors.current
    HorizonCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = h.inkSecondary, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(value, fontFamily = JetBrainsMonoFamily, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
    }
}

@Composable
private fun HorizonSubjectCard(
    row: HorizonSubjectTileData,
    onClick: () -> Unit
) {
    val h = LocalHorizonColors.current
    val sub = row.subject
    HorizonCard(
        modifier = Modifier.testTag("subject_card_${sub.id}"),
        cornerRadius = 22.dp,
        accentGlow = if (row.total > 0) sub.color else null,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(999.dp), color = sub.color.copy(alpha = 0.16f)) {
                    Text(
                        text = sub.code,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = sub.color,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
                if (row.cardCount > 0) {
                    Surface(shape = RoundedCornerShape(999.dp), color = h.gold.copy(alpha = 0.16f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Style, contentDescription = null, tint = h.gold, modifier = Modifier.size(11.dp))
                            Text("${row.cardCount}", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = h.gold)
                        }
                    }
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = if (row.total > 0) h.metaCyan else h.inkSecondary,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(sub.name, style = MaterialTheme.typography.titleMedium, color = h.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = if (row.total > 0) "${row.total} MCQs · ${row.chapters} ch · ${if (row.attempted > 0) "${row.accuracy}% acc" else "Ready"}"
            else "Empty vault · tap to inspect",
            style = MaterialTheme.typography.bodySmall,
            color = h.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(10.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(5.dp)) {
            val cr = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = h.track, cornerRadius = cr)
            if (row.coverage > 0.005f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(sub.color, h.metaBlue)),
                    size = Size(size.width * row.coverage, size.height),
                    cornerRadius = cr
                )
            }
        }
    }
}
