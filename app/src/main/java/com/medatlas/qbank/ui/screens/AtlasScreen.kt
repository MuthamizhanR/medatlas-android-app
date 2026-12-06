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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items as lazyRowItems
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
import com.medatlas.qbank.data.FocusSessionEntity
import com.medatlas.qbank.data.JarvisOrchestratorState
import com.medatlas.qbank.data.MedicalSubject
import com.medatlas.qbank.data.QuestionProgressEntity
import com.medatlas.qbank.data.RetentionSnapshot
import com.medatlas.qbank.data.StudyModuleEntity
import com.medatlas.qbank.data.SubjectAggregateRow
import com.medatlas.qbank.data.SubjectCardCountRow
import com.medatlas.qbank.data.SubjectProgressRow
import com.medatlas.qbank.ui.components.AppleMusicSubjectCoverCard
import com.medatlas.qbank.ui.components.AuroraBentoSubjectCard
import com.medatlas.qbank.ui.components.FluidSegmentDock
import com.medatlas.qbank.ui.components.JarvisHomePulseCard
import com.medatlas.qbank.ui.components.ManhattanMedicalCitySection
import com.medatlas.qbank.ui.components.OxygenBentoCard
import com.medatlas.qbank.ui.components.OxygenControlTile
import com.medatlas.qbank.ui.components.OxygenPopOutlinedButton
import com.medatlas.qbank.ui.components.SkylineBuildingModel
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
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
    totalFlashcardCount: Int,
    dueFlashcardCount: Int,
    flashcardCountsBySubject: List<SubjectCardCountRow>,
    subjectAggregates: List<SubjectAggregateRow>,
    subjectProgressAggregates: List<SubjectProgressRow>,
    activeSessionProgress: List<QuestionProgressEntity>,
    focusSessions: List<FocusSessionEntity>,
    retention: RetentionSnapshot = RetentionSnapshot(),
    jarvis: JarvisOrchestratorState = JarvisOrchestratorState(),
    onOpenJarvis: () -> Unit = {},
    onRunSentinelAudit: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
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
    val studio = LocalStudioColors.current
    var cityTrack by remember { mutableStateOf("inicet") } // "inicet" or "usmle"
    var selectedBuildingId by remember { mutableStateOf<String?>(null) }
    var selectedVault by remember { mutableStateOf("all") }
    var selectedInstitute by remember { mutableStateOf("all") }
    var loadedOnly by remember { mutableStateOf(false) }
    var sortKey by remember { mutableStateOf("curriculum") }
    var instMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val progressMap = remember(activeSessionProgress) { activeSessionProgress.associateBy { it.questionId } }
    val institutes = remember(subjectAggregates) { subjectAggregates.map { it.institute }.distinct().sorted() }
    val cardsBySubject = remember(flashcardCountsBySubject) { flashcardCountsBySubject.associate { it.subjectId to it.count } }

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

    val activeTrackSubjects = remember(cityTrack) {
        if (cityTrack == "usmle") CurriculumCatalog.USMLE_SUBJECTS else CurriculumCatalog.SUBJECTS
    }

    val focusSubId = jarvis.layout.focusSubjectId
    val subjectRows = remember(filteredAggs, filteredProgAggs, cardsBySubject, loadedOnly, sortKey, activeTrackSubjects, focusSubId) {
        val bySub = filteredAggs.groupBy { it.subjectId }
        val progBySub = filteredProgAggs.groupBy { it.subjectId }
        val base = activeTrackSubjects.map { sub ->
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
        val sorted = when (sortKey) {
            "questions_desc" -> base.sortedByDescending { it.total }
            "accuracy_asc" -> base.sortedWith(compareBy<SubjectStats> { it.attempted == 0 }.thenBy { it.accuracy })
            "accuracy_desc" -> base.sortedByDescending { it.accuracy }
            "name_asc" -> base.sortedBy { it.subject.name }
            else -> base
        }
        if (!focusSubId.isNullOrBlank() && sortKey == "curriculum") {
            sorted.sortedByDescending { it.subject.id == focusSubId }
        } else sorted
    }

    val skylineBuildings = remember(subjectRows) {
        subjectRows.map { r ->
            SkylineBuildingModel(
                subject = r.subject,
                questionCount = r.total,
                chapterCount = r.chapters,
                attemptedCount = r.attempted,
                accuracy = r.accuracy,
                coverage = r.coverage,
                flashcardCount = r.cardCount
            )
        }
    }

    val totalAttempted = remember(filteredProgAggs) { filteredProgAggs.sumOf { it.attemptedCount } }
    val totalCorrect = remember(filteredProgAggs) { filteredProgAggs.sumOf { it.correctCount } }
    val overallAcc = if (totalAttempted == 0) 0 else ((totalCorrect * 100f) / totalAttempted).toInt()
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val todayFocusMins = remember(focusSessions, todayKey) {
        focusSessions.filter { it.dateKey == todayKey }.sumOf { it.durationMins }
    }
    val todayTrees = remember(focusSessions, todayKey) {
        focusSessions.count { it.dateKey == todayKey }
    }

    val sessionIds = study.questionIds
    val activeSessionCounts = remember(sessionIds, progressMap) {
        if (sessionIds.isEmpty()) null
        else {
            var att = 0
            var hit = 0
            for (qid in sessionIds) {
                val p = progressMap[qid] ?: continue
                if (p.selectedIndex >= 0) {
                    att++
                    if (p.isCorrect) hit++
                }
            }
            val acc = if (att == 0) 0 else ((hit * 100f) / att).toInt()
            att to acc
        }
    }
    val activeSessionStats = remember(activeSessionCounts, sessionIds.size, study.currentIndex) {
        activeSessionCounts?.let { (att, acc) ->
            val remQs = (sessionIds.size - study.currentIndex).coerceAtLeast(1)
            val estMins = ((remQs * 54) / 60).coerceAtLeast(1)
            Triple(att, acc, estMins)
        }
    }

    val spotlightSubjects = remember(subjectRows) {
        val loaded = subjectRows.filter { it.total > 0 }.sortedByDescending { it.total }
        (if (loaded.isNotEmpty()) loaded else subjectRows).take(8)
    }

    val isCompact = jarvis.layout.layoutDensity == "compact"
    val sectionSpacing = when (jarvis.layout.layoutDensity) {
        "compact" -> 12.dp
        "zen" -> 22.dp
        else -> 16.dp
    }
    val orderedSections = remember(jarvis.layout.sectionOrder) {
        val valid = jarvis.layout.sectionOrder.distinct()
        if (valid.isEmpty()) listOf("jarvis_pulse", "vector_skyline", "quick_launch", "metrics_strip", "subject_catalog")
        else valid
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (isTablet) 280.dp else 300.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(studio.canvas)
            .testTag("atlas_grid"),
        contentPadding = PaddingValues(
            start = if (isTablet) 24.dp else 14.dp,
            end = if (isTablet) 24.dp else 14.dp,
            top = if (isCompact) 12.dp else 16.dp,
            bottom = 96.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(if (isCompact) 12.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(sectionSpacing)
    ) {
        // Dynamically ordered Home layout sections controlled in real time by JARVIS UI Remodeler
        orderedSections.forEach { sectionKey ->
            when (sectionKey) {
                "jarvis_pulse" -> {
                    item(key = "sec_jarvis_pulse", span = { GridItemSpan(maxLineSpan) }) {
                        JarvisHomePulseCard(
                            jarvis = jarvis,
                            retention = retention,
                            isTablet = isTablet,
                            onOpenJarvis = onOpenJarvis,
                            onRunSentinelAudit = onRunSentinelAudit,
                            onOpenSettings = onOpenSettings,
                            onQuickRounds = onStartDailyRounds
                        )
                    }
                }

                "vector_skyline" -> {
                    if (jarvis.layout.showSkyline) {
                        item(key = "sec_vector_skyline", span = { GridItemSpan(maxLineSpan) }) {
                            ManhattanMedicalCitySection(
                                isTablet = isTablet,
                                track = cityTrack,
                                buildings = skylineBuildings,
                                selectedBuildingId = selectedBuildingId,
                                focusSubjectId = jarvis.layout.focusSubjectId,
                                compact = isCompact,
                                onTrackChange = { next ->
                                    cityTrack = next
                                    selectedBuildingId = null
                                },
                                onSelectBuilding = { selectedBuildingId = it },
                                onEnterBuilding = { subId -> onOpenSubject(subId) },
                                onOpenImport = onOpenImport
                            )
                        }
                    }
                }

                "quick_launch" -> {
                    item(key = "sec_quick_launch", span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (isTablet) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OxygenControlTile(
                                        title = "Video Theater",
                                        subtitle = "Split Notes + Media3",
                                        icon = Icons.Outlined.PlayCircleOutline,
                                        accentColor = studio.primary,
                                        badge = "HD",
                                        onClick = onNavigateVideos,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OxygenControlTile(
                                        title = "S-Pen PDF Studio",
                                        subtitle = "Annotate & Ink",
                                        icon = Icons.Outlined.PictureAsPdf,
                                        accentColor = studio.emerald,
                                        badge = "INK",
                                        onClick = onNavigatePdf,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OxygenControlTile(
                                        title = "FSRS Flashcards",
                                        subtitle = "$dueFlashcardCount due today",
                                        icon = Icons.Outlined.Style,
                                        accentColor = studio.gold,
                                        badge = if (dueFlashcardCount > 0) "$dueFlashcardCount" else "ALL",
                                        onClick = onNavigateCards,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OxygenControlTile(
                                        title = "Exam Builder",
                                        subtitle = "NEET-PG / INI-CET",
                                        icon = Icons.Outlined.Tune,
                                        accentColor = studio.rose,
                                        badge = "SIM",
                                        onClick = onNavigateBuilder,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OxygenControlTile(
                                            title = "Video Theater",
                                            subtitle = "Split Notes",
                                            icon = Icons.Outlined.PlayCircleOutline,
                                            accentColor = studio.primary,
                                            onClick = onNavigateVideos,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OxygenControlTile(
                                            title = "PDF Studio",
                                            subtitle = "S-Pen Ink",
                                            icon = Icons.Outlined.PictureAsPdf,
                                            accentColor = studio.emerald,
                                            onClick = onNavigatePdf,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OxygenControlTile(
                                            title = "Flashcards",
                                            subtitle = "$dueFlashcardCount due",
                                            icon = Icons.Outlined.Style,
                                            accentColor = studio.gold,
                                            onClick = onNavigateCards,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OxygenControlTile(
                                            title = "Exam Builder",
                                            subtitle = "Timed Sim",
                                            icon = Icons.Outlined.Tune,
                                            accentColor = studio.rose,
                                            onClick = onNavigateBuilder,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OxygenPopOutlinedButton("Analytics", onNavigateGraph, icon = Icons.Outlined.Hub, accentColor = studio.primary, compact = true)
                                OxygenPopOutlinedButton("High-Yield Articles", onNavigateArticles, icon = Icons.Outlined.Article, accentColor = studio.gold, compact = true)
                                OxygenPopOutlinedButton("Vault & Library", onNavigateLibrary, icon = Icons.Outlined.FolderOpen, accentColor = studio.emerald, compact = true)
                            }
                        }
                    }

                    // Active Session in Memory Spotlight (or Clean Onboarding Card)
                    item(key = "sec_active_session", span = { GridItemSpan(maxLineSpan) }) {
                        if (activeSessionStats != null) {
                            val (att, acc, estMins) = activeSessionStats
                            val subMeta = CurriculumCatalog.SUBJECT_BY_ID[study.subjectId]
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = studio.card,
                                border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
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
                                                    .background(studio.primary)
                                            )
                                            Text(
                                                text = "ACTIVE SESSION IN MEMORY",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.5.sp,
                                                letterSpacing = 1.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = studio.primary
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = studio.elevated
                                        ) {
                                            Text(
                                                text = subMeta?.code ?: "BLOCK",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.sp,
                                                color = studio.inkMuted,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "${subMeta?.name ?: "Study"} · ${study.subtitle}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.5.sp,
                                            color = studio.inkMuted
                                        )
                                        Text(
                                            text = study.title,
                                            fontFamily = NewsreaderFamily,
                                            fontSize = 22.sp,
                                            lineHeight = 28.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = studio.ink,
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
                                            valueColor = studio.ink
                                        )
                                        SessionSubTile(
                                            modifier = Modifier.weight(1f),
                                            label = "Block Acc.",
                                            value = if (att > 0) "$acc%" else "—",
                                            valueColor = if (acc >= 70) studio.emerald else studio.gold
                                        )
                                        SessionSubTile(
                                            modifier = Modifier.weight(1f),
                                            label = "Est. Time",
                                            value = "${estMins}m left",
                                            valueColor = studio.ink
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
                                                tint = studio.inkMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Saved state pinned offline",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                color = studio.inkMuted
                                            )
                                        }
                                        Button(
                                            onClick = onResumeStudy,
                                            modifier = Modifier.testTag("atlas_resume_study_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = studio.primary,
                                                contentColor = studio.onPrimary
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
                        } else {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = studio.card,
                                border = BorderStroke(1.dp, studio.border),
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
                                                    .background(studio.primary)
                                            )
                                            Text(
                                                text = if (totalQuestionCount == 0) "READY FOR OFFLINE STUDY VAULTS" else "START A PRACTICE BLOCK",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.sp,
                                                letterSpacing = 1.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = studio.primary
                                            )
                                        }
                                        Text(
                                            text = if (totalQuestionCount == 0) "Import QBank HTML, JSON, TSV, or Anki .apkg"
                                            else "Tap any specialty tower to launch Tutor or Timed (+4/-1) mode",
                                            fontFamily = NewsreaderFamily,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = studio.ink
                                        )
                                        Text(
                                            text = "Files parse locally in Room SQLite, or jump straight into your 37 CoreBTR lectures, S-Pen PDFs, and starter FSRS cards.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = studio.inkMuted
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    OutlinedButton(
                                        onClick = onNavigateLibrary,
                                        modifier = Modifier.testTag("empty_restore_button"),
                                        border = BorderStroke(1.dp, studio.border),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = studio.primary)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Vault", color = studio.ink)
                                    }
                                }
                            }
                        }
                    }

                    // Pure-Vector "Jump Back In" Subject Deck Carousel
                    if (!isCompact) {
                        item(key = "sec_jump_back_in", span = { GridItemSpan(maxLineSpan) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "JUMP BACK IN",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        letterSpacing = 1.4.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = studio.inkMuted
                                    )
                                    Text(
                                        text = "VECTOR COVERS · ${spotlightSubjects.size}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = studio.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    lazyRowItems(spotlightSubjects, key = { "cover_${it.subject.id}" }) { row ->
                                        AppleMusicSubjectCoverCard(
                                            code = row.subject.code,
                                            name = row.subject.name,
                                            questionCount = row.total,
                                            accuracy = row.accuracy,
                                            coverage = row.coverage,
                                            accent = row.subject.color,
                                            subjectId = row.subject.id,
                                            onClick = { onOpenSubject(row.subject.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "metrics_strip" -> {
                    if (jarvis.layout.showMetrics) {
                        item(key = "sec_metrics_strip", span = { GridItemSpan(maxLineSpan) }) {
                            if (isTablet) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StitchTelemetryCard(
                                        modifier = Modifier.weight(1f),
                                        label = "Questions",
                                        value = filteredQuestionTotal.toString(),
                                        sub = "$chapterCountTotal chapters · ${modules.size} modules",
                                        accent = studio.primary,
                                        progress = if (filteredQuestionTotal == 0) 0f else (totalAttempted.toFloat() / filteredQuestionTotal).coerceIn(0.06f, 1f)
                                    )
                                    StitchTelemetryCard(
                                        modifier = Modifier.weight(1f),
                                        label = "Accuracy",
                                        value = if (totalAttempted > 0) "$overallAcc%" else "—",
                                        sub = "$totalAttempted attempted · $totalCorrect correct",
                                        accent = studio.emerald,
                                        progress = if (totalAttempted == 0) 0f else (overallAcc / 100f).coerceIn(0f, 1f)
                                    )
                                    StitchTelemetryCard(
                                        modifier = Modifier.weight(1f),
                                        label = "Due Flashcards",
                                        value = dueFlashcardCount.toString(),
                                        sub = "$totalFlashcardCount total cards",
                                        accent = studio.gold,
                                        progress = if (totalFlashcardCount == 0) 0f else (dueFlashcardCount.toFloat() / totalFlashcardCount).coerceIn(0.06f, 1f),
                                        onClick = onNavigateCards
                                    )
                                    StitchTelemetryCard(
                                        modifier = Modifier.weight(1f),
                                        label = "Focus Today",
                                        value = "${todayFocusMins}m",
                                        sub = "$todayTrees sessions logged",
                                        accent = studio.primary,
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
                                        modifier = Modifier.width(168.dp),
                                        label = "Questions",
                                        value = filteredQuestionTotal.toString(),
                                        sub = "$chapterCountTotal chapters",
                                        accent = studio.primary,
                                        progress = if (filteredQuestionTotal == 0) 0f else (totalAttempted.toFloat() / filteredQuestionTotal).coerceIn(0.06f, 1f)
                                    )
                                    StitchTelemetryCard(
                                        modifier = Modifier.width(168.dp),
                                        label = "Accuracy",
                                        value = if (totalAttempted > 0) "$overallAcc%" else "—",
                                        sub = "$totalAttempted attempted",
                                        accent = studio.emerald,
                                        progress = if (totalAttempted == 0) 0f else (overallAcc / 100f).coerceIn(0f, 1f)
                                    )
                                    StitchTelemetryCard(
                                        modifier = Modifier.width(162.dp),
                                        label = "Due Cards",
                                        value = dueFlashcardCount.toString(),
                                        sub = "$totalFlashcardCount total",
                                        accent = studio.gold,
                                        progress = if (totalFlashcardCount == 0) 0f else (dueFlashcardCount.toFloat() / totalFlashcardCount).coerceIn(0.06f, 1f),
                                        onClick = onNavigateCards
                                    )
                                    StitchTelemetryCard(
                                        modifier = Modifier.width(162.dp),
                                        label = "Focus Today",
                                        value = "${todayFocusMins}m",
                                        sub = "$todayTrees sessions",
                                        accent = studio.primary,
                                        progress = (todayFocusMins / 120f).coerceIn(0f, 1f)
                                    )
                                }
                            }
                        }
                    }
                }

                "subject_catalog" -> {
                    item(key = "sec_catalog_header", span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (cityTrack == "usmle") "USMLE ORGAN SYSTEMS" else "CURRICULAR VAULTS",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = studio.inkMuted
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
                                        Icon(Icons.Outlined.Sort, contentDescription = null, tint = studio.primary, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = when (sortKey) {
                                                "questions_desc" -> "Most Qs"
                                                "accuracy_asc" -> "Weakest"
                                                "accuracy_desc" -> "Strongest"
                                                "name_asc" -> "A–Z"
                                                else -> "Curriculum"
                                            },
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            color = studio.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = sortMenuExpanded,
                                        onDismissRequest = { sortMenuExpanded = false }
                                    ) {
                                        listOf(
                                            "curriculum" to "Curriculum Order",
                                            "questions_desc" to "Most Questions",
                                            "accuracy_asc" -> "Weakest Accuracy",
                                            "accuracy_desc" -> "Highest Accuracy",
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
                                FluidSegmentDock(
                                    items = listOf(
                                        "all" to "All (${subjectRows.size})",
                                        "qbank" to "QBank",
                                        "pyq" to "PYQ Vault",
                                        "exam" to "GT / SWT"
                                    ),
                                    selectedKey = selectedVault,
                                    onSelect = { selectedVault = it }
                                )

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (loadedOnly) studio.primary.copy(alpha = 0.16f) else studio.card,
                                    border = BorderStroke(1.dp, if (loadedOnly) studio.primary else studio.border),
                                    modifier = Modifier.clickable { loadedOnly = !loadedOnly }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (loadedOnly) {
                                            Icon(Icons.Outlined.Check, contentDescription = null, tint = studio.primary, modifier = Modifier.size(14.dp))
                                        }
                                        Text(
                                            text = "Loaded Only",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.5.sp,
                                            color = if (loadedOnly) studio.primary else studio.inkMuted
                                        )
                                    }
                                }

                                Box {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selectedInstitute != "all") studio.primary.copy(alpha = 0.16f) else studio.card,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selectedInstitute != "all") studio.primary else studio.border
                                        ),
                                        modifier = Modifier.clickable { instMenuExpanded = true }
                                    ) {
                                        Text(
                                            text = if (selectedInstitute == "all") "Institute: All ▾" else "$selectedInstitute ▾",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.5.sp,
                                            color = if (selectedInstitute != "all") studio.primary else studio.inkMuted,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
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

                    if (subjectRows.isEmpty()) {
                        item(key = "sec_catalog_empty", span = { GridItemSpan(maxLineSpan) }) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = studio.card,
                                border = BorderStroke(1.dp, studio.border)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("No loaded subjects match this filter", style = MaterialTheme.typography.titleMedium, color = studio.ink)
                                    Text(
                                        "Disable 'Loaded Only' or import HTML / JSON / .apkg modules via Add Study Files.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = studio.inkMuted
                                    )
                                }
                            }
                        }
                    } else {
                        items(subjectRows, key = { it.subject.id }) { row ->
                            AuroraBentoSubjectCard(
                                code = row.subject.code,
                                name = row.subject.name,
                                phase = row.subject.phase,
                                questionCount = row.total,
                                chapterCount = row.chapters,
                                attemptedCount = row.attempted,
                                accuracy = row.accuracy,
                                cardCount = row.cardCount,
                                coverage = row.coverage,
                                accent = row.subject.color,
                                onClick = { onOpenSubject(row.subject.id) },
                                modifier = Modifier.testTag("subject_card_${row.subject.id}")
                            )
                        }
                    }
                }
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
    val studio = LocalStudioColors.current
    Surface(
        modifier = Modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = studio.card,
        border = BorderStroke(1.dp, studio.border)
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
                color = studio.ink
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
    val studio = LocalStudioColors.current
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = studio.card,
        border = BorderStroke(1.dp, studio.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = studio.inkMuted,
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
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.5.sp,
                color = studio.inkMuted.copy(alpha = 0.85f),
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
                trackColor = studio.track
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
    val studio = LocalStudioColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = studio.cardAlt,
        border = BorderStroke(1.dp, studio.border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = studio.inkMuted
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
    val studio = LocalStudioColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) studio.primary else studio.card,
        border = BorderStroke(1.dp, if (selected) studio.primary else studio.border),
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
                style = MaterialTheme.typography.labelLarge,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) studio.onPrimary else studio.ink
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
    val studio = LocalStudioColors.current
    OxygenBentoCard(
        modifier = modifier,
        accentColor = accent,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = studio.inkMuted,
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
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = studio.inkMuted.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StitchSubjectCard(stats: SubjectStats, onClick: () -> Unit) {
    val studio = LocalStudioColors.current
    val sub = stats.subject
    val pctDone = (stats.coverage * 100).toInt()
    val ringColor = when {
        stats.total == 0 -> studio.track
        stats.attempted > 0 && stats.accuracy < 60 -> studio.gold
        stats.attempted > 0 && stats.accuracy >= 75 -> studio.emerald
        else -> studio.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("subject_card_${sub.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = studio.card,
        border = BorderStroke(
            1.dp,
            if (stats.total > 0) sub.color.copy(alpha = 0.35f) else studio.border
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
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
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = sub.code,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = sub.color
                            )
                            Text(
                                text = sub.phase,
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = studio.inkMuted
                            )
                        }
                        Text(
                            text = sub.name,
                            fontFamily = NewsreaderFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = studio.ink,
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
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 10.sp,
                                color = studio.inkMuted
                            )
                            Text(
                                text = if (stats.attempted > 0) "${stats.accuracy}%" else "—",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    stats.attempted == 0 -> studio.inkMuted
                                    stats.accuracy >= 70 -> studio.emerald
                                    else -> studio.gold
                                }
                            )
                        }
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = 3.5.dp.toPx()
                                val inset = sw / 2f
                                val arcSize = Size(size.width - sw, size.height - sw)
                                drawArc(
                                    color = studio.track,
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
                                color = studio.ink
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
                        style = MaterialTheme.typography.bodySmall,
                        color = studio.inkMuted
                    )
                    if (stats.total > 0) {
                        Text(
                            text = "· $pctDone% Done",
                            style = MaterialTheme.typography.bodySmall,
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
                                color = studio.elevated
                            ) {
                                Text(
                                    text = inst,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = studio.ink,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        stats.primaryVault?.let { v ->
                            val badgeColor = when (v) {
                                "pyq" -> studio.rose
                                "exam" -> studio.gold
                                else -> studio.primary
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
                        color = studio.cardAlt,
                        border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                tint = studio.gold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${stats.cardCount} Cards",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = studio.ink
                            )
                        }
                    }
                }
            }
        }
    }
}
