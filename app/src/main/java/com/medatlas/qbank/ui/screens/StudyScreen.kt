package com.medatlas.qbank.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.FlashcardEntity
import com.medatlas.qbank.data.ImportersAndCrypto
import com.medatlas.qbank.data.QuestionEntity
import com.medatlas.qbank.data.QuestionProgressEntity
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalPaperColors
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.StrikethroughS
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import com.medatlas.qbank.data.ChapterSummaryRow
import com.medatlas.qbank.ui.components.OxygenPopButton
import com.medatlas.qbank.ui.components.OxygenStatPill
import com.medatlas.qbank.ui.components.ResilientClinicalImage
import com.medatlas.qbank.ui.components.InlineAudioExplanationPlayer
import com.medatlas.qbank.ui.components.QuickMarginScratchpad
import com.medatlas.qbank.ui.components.SmartClozeCardDialog
import com.medatlas.qbank.ui.components.VideoExplanationCard
import com.medatlas.qbank.ui.components.extractEmbeddedExternalLinks
import com.medatlas.qbank.ui.components.mergeAndExtractExplanationMedia
import com.medatlas.qbank.ui.components.openExternalUrl
import com.medatlas.qbank.ui.components.oxygenSpringPress
import com.medatlas.qbank.ui.components.prefetchImagesOffline
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.WarmPaperScope
import com.medatlas.qbank.viewmodel.StudySessionState
import kotlinx.coroutines.launch

private val stemImageCueRegex = Regex(
    "\\b(?:image|figure|picture|photo|shown|below|given|marked|arrow|identify|radiograph|x[\\-\\s]?ray|ecg|ekg|ct\\s*scan|mri|ultrasound|usg|histolog|biopsy|smear|stain|micrograph|slide|fundus|rash|lesion|diagram|chart|graph|table|scan|angiogram)\\b",
    RegexOption.IGNORE_CASE
)

private data class ChapterGroup(
    val chapterId: String,
    val title: String,
    val institute: String,
    val vault: String,
    val questionCount: Int,
    val attempted: Int,
    val correct: Int
) {
    val accuracy: Int get() = if (attempted == 0) 0 else ((correct * 100f) / attempted).toInt()
    val progress: Float get() = if (questionCount == 0) 0f else (attempted.toFloat() / questionCount).coerceIn(0f, 1f)
}

@Composable
fun StudyScreen(
    isTablet: Boolean,
    study: StudySessionState,
    retention: com.medatlas.qbank.data.RetentionSnapshot = com.medatlas.qbank.data.RetentionSnapshot(),
    subjectChapters: List<ChapterSummaryRow>,
    sessionQuestionMap: Map<String, QuestionEntity>,
    progressList: List<QuestionProgressEntity>,
    flashcards: List<FlashcardEntity>,
    jarvisBusy: Boolean = false,
    onAskJarvisQuestion: ((QuestionEntity, Int, (String) -> Unit) -> Unit)? = null,
    onSelectSubject: (String) -> Unit,
    onSelectChapterById: (subjectId: String, chapterId: String, title: String, subtitle: String) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onAnswerQuestion: (QuestionEntity, Int) -> Unit,
    onRetryQuestion: (String) -> Unit,
    onSendToFlashcard: (QuestionEntity) -> Unit,
    onCreateClozeCard: (deckName: String, subjectId: String, front: String, back: String) -> Unit = { _, _, _, _ -> },
    onToggleBookmark: (String) -> Unit,
    onSetErrorTag: (String, String) -> Unit,
    onSetTimedMode: (Boolean) -> Unit,
    onSubmitExam: () -> Unit,
    onToggleRapid: () -> Unit,
    onToggleBuzzLinks: () -> Unit,
    onOpenBuzzword: (String) -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenImport: () -> Unit,
    onOpenVideoUrl: (title: String, url: String) -> Unit = { _, _ -> }
) {
    val studio = LocalStudioColors.current
    val progressMap = remember(progressList) { progressList.associateBy { it.questionId } }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val globalPaper = com.medatlas.qbank.ui.theme.LocalIsPaperTheme.current
    var usePaperMode by remember(globalPaper) { mutableStateOf(globalPaper) }

    if (!isTablet && drawerState.isOpen) {
        BackHandler {
            scope.launch { drawerState.close() }
        }
    }

    val sidebarContent: @Composable () -> Unit = {
        StitchChapterIndexSidebar(
            subjectId = study.subjectId,
            activeChapterId = study.chapterId,
            subjectChapters = subjectChapters,
            flashcards = flashcards,
            onSelectSubject = onSelectSubject,
            onSelectChapter = { ch ->
                onSelectChapterById(
                    study.subjectId,
                    ch.chapterId,
                    ch.title,
                    "${ch.institute} · ${ch.vault.uppercase()} · ${ch.questionCount} Qs"
                )
                if (!isTablet) scope.launch { drawerState.close() }
            },
            onOpenImport = {
                if (!isTablet) scope.launch { drawerState.close() }
                onOpenImport()
            }
        )
    }

    val stageContent: @Composable () -> Unit = {
        StitchStudyStage(
            isTablet = isTablet,
            usePaperMode = usePaperMode,
            onTogglePaperMode = { usePaperMode = !usePaperMode },
            study = study,
            retention = retention,
            questionById = sessionQuestionMap,
            progressMap = progressMap,
            onOpenChapterDrawer = { scope.launch { drawerState.open() } },
            onSelectIndex = onSelectIndex,
            onAnswerQuestion = onAnswerQuestion,
            onRetryQuestion = onRetryQuestion,
            onSendToFlashcard = onSendToFlashcard,
            onCreateClozeCard = onCreateClozeCard,
            onToggleBookmark = onToggleBookmark,
            onSetErrorTag = onSetErrorTag,
            onSetTimedMode = onSetTimedMode,
            onSubmitExam = onSubmitExam,
            onToggleRapid = onToggleRapid,
            onToggleBuzzLinks = onToggleBuzzLinks,
            onOpenBuzzword = onOpenBuzzword,
            onOpenImage = onOpenImage,
            onOpenImport = onOpenImport,
            onOpenVideoUrl = onOpenVideoUrl,
            jarvisBusy = jarvisBusy,
            onAskJarvisQuestion = onAskJarvisQuestion
        )
    }

    if (isTablet) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(308.dp)
                    .fillMaxHeight()
                    .background(studio.rail)
            ) {
                sidebarContent()
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(studio.border.copy(alpha = 0.35f))
            )
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                stageContent()
            }
        }
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = studio.rail,
                    modifier = Modifier.width(310.dp)
                ) {
                    sidebarContent()
                }
            }
        ) {
            stageContent()
        }
    }
}

@Composable
private fun StitchChapterIndexSidebar(
    subjectId: String,
    activeChapterId: String?,
    subjectChapters: List<ChapterSummaryRow>,
    flashcards: List<FlashcardEntity>,
    onSelectSubject: (String) -> Unit,
    onSelectChapter: (ChapterGroup) -> Unit,
    onOpenImport: () -> Unit
) {
    val studio = LocalStudioColors.current
    var search by remember { mutableStateOf("") }
    var vaultFilter by remember { mutableStateOf("all") }
    var instituteFilter by remember { mutableStateOf("all") }
    var subjectMenuOpen by remember { mutableStateOf(false) }

    val subject = CurriculumCatalog.SUBJECT_BY_ID[subjectId] ?: CurriculumCatalog.SUBJECTS.first()
    val subjectTotalQs = remember(subjectChapters) { subjectChapters.sumOf { it.questionCount } }
    val subjectInstitutes = remember(subjectChapters) {
        subjectChapters.map { it.institute }.distinct().sorted()
    }
    val qbankCount = remember(subjectChapters) { subjectChapters.filter { it.vault == "qbank" }.sumOf { it.questionCount } }
    val pyqCount = remember(subjectChapters) { subjectChapters.filter { it.vault == "pyq" }.sumOf { it.questionCount } }
    val gtCount = remember(subjectChapters) { subjectChapters.filter { it.vault == "exam" }.sumOf { it.questionCount } }

    val chapters = remember(subjectChapters, search, vaultFilter, instituteFilter) {
        subjectChapters.filter {
            (vaultFilter == "all" || it.vault == vaultFilter) &&
                (instituteFilter == "all" || it.institute == instituteFilter) &&
                (search.isBlank() || it.chapterTitle.contains(search, ignoreCase = true) || it.institute.contains(search, ignoreCase = true))
        }.map { row ->
            ChapterGroup(
                chapterId = row.chapterId,
                title = row.chapterTitle,
                institute = row.institute,
                vault = row.vault,
                questionCount = row.questionCount,
                attempted = row.attemptedCount,
                correct = row.correctCount
            )
        }
    }

    val subjectCards = remember(flashcards, subjectId) { flashcards.filter { it.subjectId == subjectId } }
    val matureOrReviewed = remember(subjectCards) { subjectCards.count { it.reps > 0 } }
    val subjectAttempted = remember(subjectChapters) { subjectChapters.sumOf { it.attemptedCount } }
    val subjectCorrect = remember(subjectChapters) { subjectChapters.sumOf { it.correctCount } }
    val retentionLabel = when {
        subjectAttempted > 0 -> "${((subjectCorrect * 100f) / subjectAttempted).toInt()}% Accuracy"
        subjectCards.isNotEmpty() -> "$matureOrReviewed / ${subjectCards.size} Cards Reviewed"
        else -> "No attempts yet"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Subject Code + Phase + High Yield Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${subject.code} · ${subject.phase.uppercase()}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = studio.inkMuted
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = studio.gold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, studio.gold.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "$subjectTotalQs Qs",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = studio.gold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // Newsreader Subject Switcher
        Box {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { subjectMenuOpen = true },
                shape = RoundedCornerShape(12.dp),
                color = studio.card,
                border = BorderStroke(1.dp, subject.color.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(subject.color)
                        )
                        Text(
                            text = subject.name,
                            fontFamily = NewsreaderFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = studio.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("▾", color = studio.primary, fontSize = 14.sp)
                }
            }
            DropdownMenu(
                expanded = subjectMenuOpen,
                onDismissRequest = { subjectMenuOpen = false }
            ) {
                CurriculumCatalog.ALL_SUBJECTS.forEach { s ->
                    val prefix = if (s.track == "usmle") "[USMLE] " else ""
                    DropdownMenuItem(
                        text = { Text("$prefix${s.code} · ${s.name}") },
                        onClick = {
                            subjectMenuOpen = false
                            instituteFilter = "all"
                            onSelectSubject(s.id)
                        }
                    )
                }
            }
        }

        // Institute Filter Chips (Real loaded institutes)
        if (subjectInstitutes.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("all" to "All Institutes").plus(subjectInstitutes.map { it to it }).forEach { (k, lbl) ->
                    val on = instituteFilter == k
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (on) studio.primary.copy(alpha = 0.18f) else studio.card,
                        border = BorderStroke(1.dp, if (on) studio.primary else studio.border.copy(alpha = 0.4f)),
                        modifier = Modifier.clickable { instituteFilter = k }
                    ) {
                        Text(
                            text = lbl,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = if (on) studio.primary else studio.inkMuted,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Segmented QBank / PYQ / GT Tabs
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = studio.card,
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf(
                    "all" to "All ($subjectTotalQs)",
                    "qbank" to "QBank ($qbankCount)",
                    "pyq" to "PYQ ($pyqCount)",
                    "exam" to "GT ($gtCount)"
                ).forEach { (k, lbl) ->
                    val active = vaultFilter == k
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { vaultFilter = k },
                        shape = RoundedCornerShape(7.dp),
                        color = if (active) studio.elevated else Color.Transparent
                    ) {
                        Text(
                            text = lbl,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) studio.primary else studio.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Filter chapters…", style = MaterialTheme.typography.bodySmall) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CORE SYLLABUS BLOCKS",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.5.sp,
                letterSpacing = 0.8.sp,
                color = studio.inkMuted.copy(alpha = 0.78f)
            )
            Text(
                text = "${chapters.size} MODULES",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = studio.primary
            )
        }

        if (chapters.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        "No chapters imported for ${subject.name} yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = studio.inkMuted
                    )
                    OutlinedButton(
                        onClick = onOpenImport,
                        border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = studio.primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Import QBank", color = studio.primary)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chapters, key = { it.chapterId }) { ch ->
                    val active = ch.chapterId == activeChapterId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectChapter(ch) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) studio.elevated else studio.card,
                        border = BorderStroke(
                            1.dp,
                            if (active) studio.primary.copy(alpha = 0.65f) else studio.border.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(82.dp)
                                        .background(studio.primary)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${ch.institute.uppercase()} · ${ch.vault.uppercase()}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.sp,
                                        color = if (active) studio.primary else studio.inkMuted.copy(alpha = 0.72f),
                                        maxLines = 1
                                    )
                                    if (ch.attempted == ch.questionCount && ch.questionCount > 0) {
                                        Icon(
                                            Icons.Outlined.CheckCircle,
                                            contentDescription = "Completed",
                                            tint = studio.emerald,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = studio.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${ch.attempted} / ${ch.questionCount} Questions",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = studio.inkMuted
                                    )
                                    Text(
                                        text = if (ch.attempted > 0) "${ch.accuracy}% Acc" else "Queued",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            ch.attempted == 0 -> studio.inkMuted.copy(alpha = 0.6f)
                                            ch.accuracy >= 70 -> studio.emerald
                                            else -> studio.gold
                                        }
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ch.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.5.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (active) studio.primary else studio.emerald,
                                    trackColor = studio.track
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Real Subject FSRS & Retention Card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = studio.card,
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Bolt, contentDescription = null, tint = studio.primary, modifier = Modifier.size(16.dp))
                    Column {
                        Text(
                            text = "SUBJECT MASTERY",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = studio.inkMuted.copy(alpha = 0.72f)
                        )
                        Text(
                            text = retentionLabel,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = studio.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = studio.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "FSRS v4",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = studio.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StitchStudyStage(
    isTablet: Boolean,
    usePaperMode: Boolean,
    onTogglePaperMode: () -> Unit,
    study: StudySessionState,
    retention: com.medatlas.qbank.data.RetentionSnapshot = com.medatlas.qbank.data.RetentionSnapshot(),
    questionById: Map<String, QuestionEntity>,
    progressMap: Map<String, QuestionProgressEntity>,
    onOpenChapterDrawer: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onAnswerQuestion: (QuestionEntity, Int) -> Unit,
    onRetryQuestion: (String) -> Unit,
    onSendToFlashcard: (QuestionEntity) -> Unit,
    onCreateClozeCard: (deckName: String, subjectId: String, front: String, back: String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSetErrorTag: (String, String) -> Unit,
    onSetTimedMode: (Boolean) -> Unit,
    onSubmitExam: () -> Unit,
    onToggleRapid: () -> Unit,
    onToggleBuzzLinks: () -> Unit,
    onOpenBuzzword: (String) -> Unit,
    onOpenImage: (String) -> Unit,
    onOpenImport: () -> Unit,
    onOpenVideoUrl: (title: String, url: String) -> Unit,
    jarvisBusy: Boolean = false,
    onAskJarvisQuestion: ((QuestionEntity, Int, (String) -> Unit) -> Unit)? = null
) {
    val studio = LocalStudioColors.current
    val paper = LocalPaperColors.current
    val haptics = LocalHapticFeedback.current
    var showScratchpad by remember { mutableStateOf(false) }
    var showClozeDialog by remember { mutableStateOf(false) }

    val stageBg = if (usePaperMode) paper.background else studio.canvas
    val cardBg = if (usePaperMode) paper.sheet else studio.card
    val subCardBg = if (usePaperMode) paper.sheetAlt else studio.cardAlt
    val borderCol = if (usePaperMode) paper.border else studio.border.copy(alpha = 0.42f)
    val inkMain = if (usePaperMode) paper.ink else studio.ink
    val inkMuted = if (usePaperMode) paper.muted else studio.inkMuted

    val innerContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(stageBg)
        ) {
            // Top Mode & Matrix Ribbon (Obsidian Stitch Bar)
            Surface(
                color = studio.rail,
                border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isTablet) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = studio.elevated,
                                border = BorderStroke(1.dp, studio.border.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .testTag("study_chapters_button")
                                    .clickable(onClick = onOpenChapterDrawer)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Outlined.MenuBook, contentDescription = "Chapters", modifier = Modifier.size(15.dp), tint = studio.primary)
                                    Text("Chapters", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = studio.ink, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Tutor / Timed / Rapid / Links Pills
                        StudyModePill(
                            label = "Tutor Mode",
                            selected = !study.isTimedMode,
                            dotColor = studio.primary,
                            onClick = { onSetTimedMode(false) }
                        )
                        StudyModePill(
                            label = if (study.isTimedMode && !study.examSubmitted) {
                                val m = study.remainingSeconds / 60
                                val s = study.remainingSeconds % 60
                                "Timed %02d:%02d".format(m, s)
                            } else "Timed (+4/-1)",
                            selected = study.isTimedMode,
                            icon = Icons.Outlined.Timer,
                            onClick = { onSetTimedMode(true) }
                        )
                        if (study.isTimedMode && !study.examSubmitted && study.questionIds.isNotEmpty()) {
                            Button(
                                onClick = onSubmitExam,
                                colors = ButtonDefaults.buttonColors(containerColor = studio.rose, contentColor = Color(0xFF690005)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Submit Block", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                        StudyModePill(
                            label = if (study.rapidRevision) "Rapid: ON" else "Rapid Revision",
                            selected = study.rapidRevision,
                            icon = Icons.Outlined.Bolt,
                            onClick = onToggleRapid
                        )
                        StudyModePill(
                            label = if (study.buzzLinksEnabled) "Links: ON" else "Links: OFF",
                            selected = study.buzzLinksEnabled,
                            icon = Icons.Outlined.Link,
                            onClick = onToggleBuzzLinks
                        )
                        StudyModePill(
                            label = if (showScratchpad) "Scratchpad: ON" else "Scratchpad",
                            selected = showScratchpad,
                            icon = Icons.Outlined.EditNote,
                            onClick = { showScratchpad = !showScratchpad }
                        )

                        // Paper / Dark Mode Reading Toggle
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (usePaperMode) Color(0xFFF8F9FA) else studio.elevated,
                            border = BorderStroke(1.dp, if (usePaperMode) Color(0xFFCBD5E1) else studio.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .testTag("study_surface_toggle")
                                .clickable(onClick = onTogglePaperMode)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (usePaperMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = "Toggle Paper or Dark reading mode",
                                    tint = if (usePaperMode) Color(0xFF1A1A2E) else studio.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (usePaperMode) "Paper" else "Studio Dark",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (usePaperMode) Color(0xFF1A1A2E) else studio.primary
                                )
                            }
                        }
                    }

                    // Subtitle + Compact Tablet Q-Matrix Dots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = study.title,
                            fontFamily = NewsreaderFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = studio.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (study.questionIds.isNotEmpty() && isTablet) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "Q-Matrix:",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = studio.inkMuted
                                )
                                val start = (study.currentIndex - 3).coerceAtLeast(0)
                                val end = (start + 7).coerceAtMost(study.questionIds.lastIndex)
                                for (idx in start..end) {
                                    val qid = study.questionIds[idx]
                                    val p = progressMap[qid]
                                    val active = idx == study.currentIndex
                                    val dotColor = when {
                                        active -> studio.rose
                                        p != null && p.selectedIndex >= 0 && (!study.isTimedMode || study.examSubmitted) ->
                                            if (p.isCorrect) studio.emerald else studio.rose
                                        p?.bookmarked == true -> studio.gold
                                        else -> studio.track
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(if (active) 22.dp else 11.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .clickable { onSelectIndex(idx) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (active) {
                                            Text(
                                                text = "${idx + 1}",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF690005)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "…${study.questionIds.size}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = studio.inkMuted
                                )
                            }
                        }
                    }
                }
            }

            val currentQ = study.questionIds.getOrNull(study.currentIndex)?.let { questionById[it] }
            val moduleSessionKey = "${study.subjectId}|${study.chapterId ?: "all"}|${study.title}|${study.questionIds.size}"
            var briefingLaunched by remember(moduleSessionKey) { mutableStateOf(false) }
            val attemptedInBlock = remember(study.questionIds, progressMap) {
                study.questionIds.count { qid -> (progressMap[qid]?.selectedIndex ?: -1) >= 0 }
            }
            val showBriefingLobby = currentQ != null && !briefingLaunched && study.currentIndex == 0 && attemptedInBlock == 0

            if (currentQ == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(if (isTablet) 28.dp else 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        com.medatlas.qbank.ui.components.VectorSectionHeaderCard(
                            eyebrow = "DIAGNOSTIC COMMAND CHAMBER",
                            title = "Clinical Study Workspace",
                            subtitle = "Zero-lag pure-vector QBank studio with Tutor, Serious Timed Exam & JARVIS Dissector",
                            accent = studio.primary,
                            motif = "ecg"
                        )
                        com.medatlas.qbank.ui.components.CrispVectorCard(
                            accentColor = studio.primary,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Choose any specialty tower from Manhattan City or import INI-CET / USMLE QBank files to launch a focused clinical module.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = studio.inkMuted
                                )
                                OxygenPopButton(
                                    text = "Import QBank Files",
                                    onClick = onOpenImport,
                                    icon = Icons.Outlined.Add,
                                    accentColor = studio.primary,
                                    compact = true
                                )
                            }
                        }
                    }
                }
            } else if (showBriefingLobby) {
                val subMeta = CurriculumCatalog.SUBJECT_BY_ID[study.subjectId]
                val buildingColor = subMeta?.color ?: studio.primary
                val estMins = ((study.questionIds.size * 54) / 60).coerceAtLeast(1)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (isTablet) 32.dp else 16.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 660.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        com.medatlas.qbank.ui.components.VectorSectionHeaderCard(
                            eyebrow = "${if (subMeta?.track == "usmle") "USMLE STEP BRIEFING" else "CLINICAL EXAM BRIEFING"} · 🔥 ${retention.streakDays}d · Lv.${retention.level} ${retention.rankTitle}",
                            title = study.title.ifBlank { subMeta?.name ?: "Clinical Block" },
                            subtitle = "${subMeta?.name ?: "Clinical"} Tower · ${study.subtitle.ifBlank { "High-Yield Module" }}",
                            accent = buildingColor,
                            motif = "ecg"
                        )

                        com.medatlas.qbank.ui.components.CrispVectorCard(
                            accentColor = buildingColor,
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    color = studio.elevated,
                                    border = BorderStroke(1.dp, studio.border)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("QUESTIONS", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = studio.inkMuted)
                                        Text("${study.questionIds.size} MCQs", fontFamily = JetBrainsMonoFamily, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = buildingColor)
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    color = studio.elevated,
                                    border = BorderStroke(1.dp, studio.border)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("EST. TIME", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = studio.inkMuted)
                                        Text("~$estMins min", fontFamily = JetBrainsMonoFamily, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = studio.ink)
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    color = studio.elevated,
                                    border = BorderStroke(1.dp, studio.border)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("REWARD", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = studio.inkMuted)
                                        Text("+${study.questionIds.size * 15} XP", fontFamily = JetBrainsMonoFamily, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = studio.emerald)
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "SELECT PROTOCOL BEFORE STARTING",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = studio.inkMuted
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    com.medatlas.qbank.ui.components.OxygenSegmentPill(
                                        label = "Tutor Mastery",
                                        selected = !study.isTimedMode && !study.rapidRevision,
                                        onClick = {
                                            onSetTimedMode(false)
                                            if (study.rapidRevision) onToggleRapid()
                                        },
                                        accentColor = studio.primary
                                    )
                                    com.medatlas.qbank.ui.components.OxygenSegmentPill(
                                        label = "Serious Timed Exam (+4/-1)",
                                        selected = study.isTimedMode,
                                        onClick = {
                                            if (study.rapidRevision) onToggleRapid()
                                            onSetTimedMode(true)
                                        },
                                        icon = Icons.Outlined.Timer,
                                        accentColor = studio.rose
                                    )
                                    com.medatlas.qbank.ui.components.OxygenSegmentPill(
                                        label = "Rapid Revision",
                                        selected = study.rapidRevision,
                                        onClick = {
                                            onSetTimedMode(false)
                                            if (!study.rapidRevision) onToggleRapid()
                                        },
                                        icon = Icons.Outlined.Bolt,
                                        accentColor = studio.gold
                                    )
                                }
                            }

                            Text(
                                text = when {
                                    study.isTimedMode -> "Exam Protocol: Answers & explanations stay locked until you submit the block. +4 for correct, -1 for incorrect."
                                    study.rapidRevision -> "Rapid Protocol: High-yield clinical pearls & answer highlights shown immediately for fast revision sweeps."
                                    else -> "Tutor Protocol: Instant clinical explanations, cognitive error tagging, combo XP streaks, and 1-tap FSRS card export."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = studio.inkMuted
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OxygenPopButton(
                                    text = if (study.isTimedMode) "Begin Timed Exam" else "Launch Module",
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        briefingLaunched = true
                                    },
                                    icon = Icons.AutoMirrored.Outlined.ArrowForward,
                                    accentColor = if (study.isTimedMode) studio.rose else buildingColor,
                                    modifier = Modifier.weight(1f).testTag("study_launch_module_button")
                                )
                                if (!isTablet) {
                                    com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                                        text = "Floors",
                                        onClick = onOpenChapterDrawer,
                                        icon = Icons.Outlined.MenuBook,
                                        accentColor = studio.primary,
                                        compact = true
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            } else {
                val prog = progressMap[currentQ.id]
                val selectedIdx = prog?.selectedIndex ?: -1
                val hasAnswered = selectedIdx >= 0
                val revealAnswer = study.rapidRevision || (!study.isTimedMode && hasAnswered) || study.examSubmitted
                val options = remember(currentQ.id) {
                    runCatching { ImportersAndCrypto.json.decodeFromString<List<String>>(currentQ.optionsJson) }.getOrDefault(emptyList())
                }
                val (images, explanationImages) = remember(currentQ.id) {
                    val rawQ = runCatching { ImportersAndCrypto.json.decodeFromString<List<String>>(currentQ.imageUrlsJson) }.getOrDefault(emptyList())
                    val rawE = runCatching { ImportersAndCrypto.json.decodeFromString<List<String>>(currentQ.explanationImagesJson) }.getOrDefault(emptyList())
                    if (rawE.isEmpty() && rawQ.isNotEmpty() && !stemImageCueRegex.containsMatchIn(currentQ.stem)) {
                        // Legacy pre-v5.2.0 import had explanation_images merged into imageUrlsJson; keep them in Explanation so answers aren't spoiled!
                        emptyList<String>() to rawQ
                    } else {
                        rawQ to rawE
                    }
                }
                val parsedMedia = remember(currentQ.id) {
                    val audios = runCatching { ImportersAndCrypto.json.decodeFromString<List<String>>(currentQ.audioUrlsJson) }.getOrDefault(emptyList())
                    val videos = runCatching { ImportersAndCrypto.json.decodeFromString<List<String>>(currentQ.videoUrlsJson) }.getOrDefault(emptyList())
                    mergeAndExtractExplanationMedia(currentQ.explanation, audios, videos)
                }
                val buzzwords = remember(currentQ.id) {
                    currentQ.buzzwordsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                }

                val blockScore = remember(study.questionIds, progressMap) {
                    var score = 0
                    for (qid in study.questionIds) {
                        val p = progressMap[qid] ?: continue
                        if (p.selectedIndex >= 0) score += if (p.isCorrect) 4 else -1
                    }
                    score
                }

                var struckOptions by remember(currentQ.id) { mutableStateOf(emptySet<Int>()) }

                if (showClozeDialog) {
                    val correctOpt = options.getOrNull(currentQ.correctIndex).orEmpty()
                    val subName = CurriculumCatalog.SUBJECT_BY_ID[currentQ.subjectId]?.name ?: "Clinical"
                    val defaultFront = buildString {
                        append(currentQ.stem.take(260))
                        if (correctOpt.isNotBlank()) append("\n\nAnswer: {{c1::$correctOpt}}")
                    }
                    val defaultBack = buildString {
                        if (currentQ.clinicalPearl.isNotBlank()) append("Pearl: ${currentQ.clinicalPearl}\n\n")
                        append(currentQ.explanation.take(420))
                    }.trim()
                    SmartClozeCardDialog(
                        defaultDeck = "$subName — Cloze Pearls",
                        defaultFront = defaultFront,
                        defaultBack = defaultBack,
                        onDismiss = { showClozeDialog = false },
                        onSave = { deckName, front, back ->
                            onCreateClozeCard(deckName, currentQ.subjectId, front, back)
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = if (isTablet) 24.dp else 14.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Live Duolingo-style Combo & XP Dopamine Banner
                        AnimatedVisibility(
                            visible = retention.currentCombo >= 2 || retention.lastXpGain > 0,
                            enter = fadeIn() + expandVertically()
                        ) {
                            val onFire = retention.currentCombo >= 5
                            val comboColor = if (onFire) studio.gold else studio.emerald
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = comboColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, comboColor.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (retention.currentCombo >= 2) {
                                            "🔥 ${retention.currentCombo}x COMBO ${if (onFire) "ON FIRE!" else "STREAK"} · ${retention.comboMultiplier}x XP"
                                        } else {
                                            "⚡ +${retention.lastXpGain} XP · Lv.${retention.level} ${retention.rankTitle}"
                                        },
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = comboColor
                                    )
                                    Text(
                                        text = "${retention.totalXp} XP",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = studio.ink
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showScratchpad,
                            enter = fadeIn() + expandVertically()
                        ) {
                            QuickMarginScratchpad(
                                questionKey = currentQ.id,
                                usePaperMode = usePaperMode,
                                onClose = { showScratchpad = false }
                            )
                        }

                        // Main Vignette + Options Surface
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, borderCol),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(if (isTablet) 22.dp else 16.dp),
                                verticalArrangement = Arrangement.spacedBy(15.dp)
                            ) {
                                // Meta Strip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (usePaperMode) paper.sheetAlt else studio.elevated
                                        ) {
                                            Text(
                                                text = "QUESTION ${study.currentIndex + 1} / ${study.questionIds.size}",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (usePaperMode) paper.ink else studio.primary,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (currentQ.vault == "pyq") {
                                                if (usePaperMode) paper.pyqBg else studio.rose.copy(alpha = 0.16f)
                                            } else {
                                                if (usePaperMode) paper.coreBg else studio.gold.copy(alpha = 0.14f)
                                            }
                                        ) {
                                            Text(
                                                text = "${currentQ.institute} · ${currentQ.vault.uppercase()}",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (currentQ.vault == "pyq") {
                                                    if (usePaperMode) paper.pyqBorder else studio.rose
                                                } else {
                                                    if (usePaperMode) paper.coreBorder else studio.gold
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (study.isTimedMode && study.examSubmitted) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = studio.emerald.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = "Score: $blockScore",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (usePaperMode) paper.correctBorder else studio.emerald,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        // Live NEET-PG (+4 / -1) Simulated Score Telemetry Pill
                                        val liveNeetScore = remember(progressMap, study.questionIds) {
                                            var c = 0; var w = 0
                                            for (qid in study.questionIds) {
                                                val p = progressMap[qid] ?: continue
                                                if (p.selectedIndex >= 0) {
                                                    if (p.isCorrect) c++ else w++
                                                }
                                            }
                                            Triple(c * 4 - w, c, w)
                                        }
                                        if (liveNeetScore.second + liveNeetScore.third > 0) {
                                            OxygenStatPill(
                                                label = "NEET",
                                                value = "${if (liveNeetScore.first >= 0) "+" else ""}${liveNeetScore.first}",
                                                accentColor = if (liveNeetScore.first >= 0) studio.emerald else studio.rose
                                            )
                                        }
                                        // 1-Tap Save All Question Figures Offline Pill
                                        val allQImages = remember(currentQ.id, images, explanationImages) {
                                            (images + explanationImages).filter { it.startsWith("http", true) }.distinct()
                                        }
                                        if (allQImages.isNotEmpty()) {
                                            val cacheCtx = LocalContext.current
                                            val cacheScope = rememberCoroutineScope()
                                            var caching by remember(currentQ.id) { mutableStateOf(false) }
                                            var cachedCount by remember(currentQ.id) { mutableIntStateOf(0) }
                                            OxygenStatPill(
                                                label = if (caching) "SAVING" else if (cachedCount >= allQImages.size) "OFFLINE" else "SAVE",
                                                value = if (cachedCount > 0) "$cachedCount/${allQImages.size}" else "${allQImages.size} FIG",
                                                accentColor = if (cachedCount >= allQImages.size) studio.emerald else studio.primary,
                                                icon = if (cachedCount >= allQImages.size) Icons.Outlined.CloudDone else Icons.Outlined.CloudDownload,
                                                onClick = {
                                                    if (!caching) {
                                                        caching = true
                                                        cacheScope.launch {
                                                            cachedCount = prefetchImagesOffline(cacheCtx, allQImages)
                                                            caching = false
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { showClozeDialog = true },
                                            modifier = Modifier.testTag("study_cloze_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Style,
                                                contentDescription = "Create Smart Cloze Flashcard",
                                                tint = if (usePaperMode) paper.pearlBorder else studio.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleBookmark(currentQ.id)
                                            },
                                            modifier = Modifier.testTag("study_bookmark_button")
                                        ) {
                                            Icon(
                                                imageVector = if (prog?.bookmarked == true) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                                contentDescription = "Bookmark question",
                                                tint = if (prog?.bookmarked == true) studio.gold else inkMuted
                                            )
                                        }
                                    }
                                }

                                // Newsreader Editorial Vignette (with live high-yield buzzword highlighting)
                                val highlightedStem = remember(currentQ.id, currentQ.stem, buzzwords, study.buzzLinksEnabled, usePaperMode) {
                                    if (!study.buzzLinksEnabled || buzzwords.isEmpty()) {
                                        buildAnnotatedString { append(currentQ.stem) }
                                    } else {
                                        val labels = buzzwords.mapNotNull { key ->
                                            CurriculumCatalog.CLINICAL_CONCEPTS.firstOrNull { it.key == key }?.label ?: key
                                        }.filter { it.length >= 3 }.distinct()
                                        val hiColor = if (usePaperMode) paper.coreBorder else studio.primary
                                        val hiBg = if (usePaperMode) paper.coreBg else studio.primary.copy(alpha = 0.16f)
                                        buildAnnotatedString {
                                            append(currentQ.stem)
                                            val lower = currentQ.stem.lowercase()
                                            labels.forEach { term ->
                                                val tLower = term.lowercase()
                                                var start = lower.indexOf(tLower)
                                                while (start >= 0) {
                                                    addStyle(
                                                        SpanStyle(
                                                            color = hiColor,
                                                            background = hiBg,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        start,
                                                        start + term.length
                                                    )
                                                    start = lower.indexOf(tLower, start + term.length)
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (isTablet) {
                                        Text(
                                            text = "${study.currentIndex + 1}.",
                                            fontFamily = NewsreaderFamily,
                                            fontSize = 21.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (usePaperMode) paper.coreBorder else studio.primary
                                        )
                                    }
                                    Text(
                                        text = highlightedStem,
                                        fontFamily = NewsreaderFamily,
                                        fontSize = if (isTablet) 19.sp else 18.sp,
                                        lineHeight = if (isTablet) 29.sp else 27.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = inkMain,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Embedded external links inside question stem
                                val stemLinks = remember(currentQ.id, currentQ.stem) { extractEmbeddedExternalLinks(currentQ.stem) }
                                if (stemLinks.isNotEmpty()) {
                                    val linkCtx = LocalContext.current
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        stemLinks.forEach { linkUrl ->
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = studio.primary.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.42f)),
                                                modifier = Modifier.clickable { openExternalUrl(linkCtx, linkUrl) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = studio.primary, modifier = Modifier.size(13.dp))
                                                    Text(
                                                        text = linkUrl.removePrefix("https://").removePrefix("http://").take(34),
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = studio.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Clinical Figures (Tap-to-Zoom Lightbox)
                                if (images.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        images.forEach { url ->
                                            Box(
                                                modifier = Modifier
                                                    .width(248.dp)
                                                    .heightIn(min = 148.dp, max = 216.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(subCardBg)
                                                    .clickable { onOpenImage(url) }
                                            ) {
                                                ResilientClinicalImage(
                                                    url = url,
                                                    contentDescription = "Clinical figure — tap to zoom",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(8.dp),
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Color(0xCC0D0D17)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(Icons.Outlined.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                        Text("Zoom", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Options A – D (Exam-grade Strike-Through enabled)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    options.forEachIndexed { idx, optText ->
                                        val isSelected = selectedIdx == idx
                                        val isCorrect = idx == currentQ.correctIndex
                                        val isStruck = idx in struckOptions && !revealAnswer
                                        val optStyle = resolveOptionStyle(
                                            usePaper = usePaperMode,
                                            reveal = revealAnswer,
                                            isSelected = isSelected,
                                            isCorrect = isCorrect,
                                            paper = paper,
                                            studio = studio
                                        )
                                        val optInteraction = remember(currentQ.id, idx) { MutableInteractionSource() }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .oxygenSpringPress(optInteraction, pressedScale = 0.97f)
                                                .testTag("study_option_$idx")
                                                .clickable(
                                                    interactionSource = optInteraction,
                                                    indication = null
                                                ) {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onAnswerQuestion(currentQ, idx)
                                                },
                                            shape = RoundedCornerShape(20.dp),
                                            color = if (isStruck) optStyle.bg.copy(alpha = 0.45f) else optStyle.bg,
                                            border = BorderStroke(
                                                if (isSelected || (revealAnswer && isCorrect)) 1.5.dp else 1.dp,
                                                optStyle.border
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(CircleShape)
                                                        .background(optStyle.badgeBg),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (revealAnswer && isCorrect) {
                                                        Icon(Icons.Outlined.Check, contentDescription = "Correct", tint = optStyle.badgeInk, modifier = Modifier.size(16.dp))
                                                    } else if (revealAnswer && isSelected && !isCorrect) {
                                                        Icon(Icons.Outlined.Close, contentDescription = "Incorrect", tint = optStyle.badgeInk, modifier = Modifier.size(16.dp))
                                                    } else {
                                                        Text(
                                                            text = ('A' + idx).toString(),
                                                            fontFamily = JetBrainsMonoFamily,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = optStyle.badgeInk
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = optText,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    textDecoration = if (isStruck) TextDecoration.LineThrough else TextDecoration.None,
                                                    fontWeight = if (revealAnswer && isCorrect) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isStruck) optStyle.textInk.copy(alpha = 0.45f) else optStyle.textInk,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (!revealAnswer) {
                                                    IconButton(
                                                        onClick = {
                                                            struckOptions = if (idx in struckOptions) struckOptions - idx else struckOptions + idx
                                                        },
                                                        modifier = Modifier.size(30.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.StrikethroughS,
                                                            contentDescription = "Strike out option",
                                                            tint = if (isStruck) studio.rose else inkMuted.copy(alpha = 0.5f),
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                } else if (isCorrect) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (usePaperMode) paper.correctBorder else studio.emerald.copy(alpha = 0.22f)
                                                    ) {
                                                        Text(
                                                            text = "CORRECT",
                                                            fontFamily = JetBrainsMonoFamily,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (usePaperMode) Color.White else studio.emerald,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                } else if (isSelected) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (usePaperMode) paper.wrongBorder.copy(alpha = 0.16f) else studio.rose.copy(alpha = 0.2f)
                                                    ) {
                                                        Text(
                                                            text = "YOUR ANSWER",
                                                            fontFamily = JetBrainsMonoFamily,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (usePaperMode) paper.wrongBorder else studio.rose,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Inline Personal Medical JARVIS Vignette Dissector (1-Tap NVIDIA NIM Multi-Agent Attending)
                        if (onAskJarvisQuestion != null) {
                            var jarvisDissection by remember(currentQ.id) { mutableStateOf<String?>(null) }
                            var askingThisQuestion by remember(currentQ.id) { mutableStateOf(false) }

                            com.medatlas.qbank.ui.components.CrispVectorCard(
                                accentColor = studio.primary,
                                cornerRadius = 18.dp,
                                contentPadding = PaddingValues(14.dp),
                                highlighted = jarvisDissection != null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                tint = studio.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "JARVIS CLINICAL DISSECTOR",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = studio.primary
                                                )
                                                Text(
                                                    text = if (askingThisQuestion) "Reasoning across NIM failover pool…" else "Dissect distractors, mechanism & 1-line clinical pearl",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = studio.inkMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        OxygenPopButton(
                                            text = if (askingThisQuestion) "Thinking…" else if (jarvisDissection == null) "Ask JARVIS" else "Re-Ask",
                                            onClick = {
                                                askingThisQuestion = true
                                                onAskJarvisQuestion(currentQ, selectedIdx) { replyText ->
                                                    jarvisDissection = replyText
                                                    askingThisQuestion = false
                                                }
                                            },
                                            icon = Icons.Outlined.AutoAwesome,
                                            accentColor = studio.primary,
                                            enabled = !askingThisQuestion && !jarvisBusy,
                                            compact = true
                                        )
                                    }

                                    jarvisDissection?.let { answer ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = studio.elevated,
                                            border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.35f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = answer,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = studio.ink
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                                                        text = "Save Pearl to FSRS",
                                                        onClick = {
                                                            val subName = CurriculumCatalog.SUBJECT_BY_ID[currentQ.subjectId]?.name ?: "Clinical"
                                                            onCreateClozeCard(
                                                                "$subName — JARVIS Pearls",
                                                                currentQ.subjectId,
                                                                currentQ.stem.take(260),
                                                                answer.take(600)
                                                            )
                                                        },
                                                        icon = Icons.Outlined.Style,
                                                        accentColor = studio.emerald,
                                                        compact = true
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Revealed Diagnostic & Explanation Stack
                        if (revealAnswer) {
                            // Why Missed? Cognitive Diagnostic Bar
                            if (hasAnswered && prog?.isCorrect == false) {
                                val whyBg = if (usePaperMode) paper.whyBg else studio.card
                                val whyBorder = if (usePaperMode) paper.whyBorder.copy(alpha = 0.45f) else studio.gold.copy(alpha = 0.4f)
                                val whyTitle = if (usePaperMode) paper.whyBorder else studio.gold
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = whyBg,
                                    border = BorderStroke(1.dp, whyBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Text(
                                            text = "COGNITIVE DIAGNOSTIC ROOT · WHY MISSED?",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.8.sp,
                                            color = whyTitle,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CurriculumCatalog.ERROR_REASONS.forEach { (key, label) ->
                                                val chosen = prog.errorTag == key
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = when {
                                                        chosen && usePaperMode -> paper.whyBorder
                                                        chosen -> studio.rose
                                                        usePaperMode -> Color.White
                                                        else -> studio.elevated
                                                    },
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (chosen) Color.Transparent else whyBorder
                                                    ),
                                                    modifier = Modifier.clickable { onSetErrorTag(currentQ.id, key) }
                                                ) {
                                                    Text(
                                                        text = if (chosen) "✓ $label" else label,
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = when {
                                                            chosen && usePaperMode -> Color.White
                                                            chosen -> Color(0xFF690005)
                                                            usePaperMode -> paper.whyBorder
                                                            else -> studio.ink
                                                        },
                                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Explanation Action Header + Send to Flashcards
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
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = if (usePaperMode) paper.correctBorder else studio.emerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Explanation · Correct: ${('A' + currentQ.correctIndex.coerceIn(0, 5))}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = inkMain
                                    )
                                }
                                Button(
                                    onClick = { onSendToFlashcard(currentQ) },
                                    modifier = Modifier.testTag("study_send_flashcard_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (usePaperMode) paper.coreBorder else studio.primary,
                                        contentColor = if (usePaperMode) Color.White else studio.onPrimary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("+ Send to Flashcards", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Core Knowledge / Explanation Card (with Explanation-only images + Audio/Video players)
                            if (parsedMedia.cleanedText.isNotBlank() || explanationImages.isNotEmpty() || parsedMedia.audioUrls.isNotEmpty() || parsedMedia.videoUrls.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (usePaperMode) paper.coreBg else studio.card,
                                    border = BorderStroke(
                                        1.dp,
                                        if (usePaperMode) paper.coreBorder.copy(alpha = 0.35f) else studio.primary.copy(alpha = 0.32f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(17.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "CLINICAL BREAKDOWN & CORE KNOWLEDGE",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.8.sp,
                                            color = if (usePaperMode) paper.coreBorder else studio.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (parsedMedia.cleanedText.isNotBlank()) {
                                            Text(
                                                text = parsedMedia.cleanedText,
                                                style = MaterialTheme.typography.bodyLarge,
                                                lineHeight = 25.sp,
                                                color = inkMain
                                            )
                                        }
                                        // Embedded external links inside explanation
                                        val expLinks = remember(currentQ.id, parsedMedia.cleanedText) {
                                            extractEmbeddedExternalLinks(parsedMedia.cleanedText)
                                        }
                                        if (expLinks.isNotEmpty()) {
                                            val expLinkCtx = LocalContext.current
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                expLinks.forEach { linkUrl ->
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = studio.primary.copy(alpha = 0.14f),
                                                        border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.42f)),
                                                        modifier = Modifier.clickable { openExternalUrl(expLinkCtx, linkUrl) }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = studio.primary, modifier = Modifier.size(13.dp))
                                                            Text(
                                                                text = linkUrl.removePrefix("https://").removePrefix("http://").take(34),
                                                                fontFamily = JetBrainsMonoFamily,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = studio.primary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        // Explanation-Only Figures (Tap-to-Zoom Lightbox — never leaked into stem!)
                                        if (explanationImages.isNotEmpty()) {
                                            Text(
                                                text = "EXPLANATION FIGURES (${explanationImages.size})",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 9.5.sp,
                                                letterSpacing = 0.8.sp,
                                                color = inkMuted,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                explanationImages.forEach { url ->
                                                    Box(
                                                        modifier = Modifier
                                                            .width(248.dp)
                                                            .heightIn(min = 148.dp, max = 216.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(subCardBg)
                                                            .clickable { onOpenImage(url) }
                                                    ) {
                                                        ResilientClinicalImage(
                                                            url = url,
                                                            contentDescription = "Explanation figure — tap to zoom",
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        Surface(
                                                            modifier = Modifier
                                                                .align(Alignment.BottomEnd)
                                                                .padding(8.dp),
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = Color(0xCC0D0D17)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                                Text("Zoom", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = Color.White)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        // Inline Media3 Audio Explanations (Play/Pause, Seek, Speed, External Open)
                                        parsedMedia.audioUrls.forEachIndexed { idx, aUrl ->
                                            InlineAudioExplanationPlayer(
                                                url = aUrl,
                                                label = if (parsedMedia.audioUrls.size > 1) "Audio Explanation #${idx + 1}" else "Audio Explanation"
                                            )
                                        }
                                        // Video Explanations (Watch In-App Studio or Open External)
                                        parsedMedia.videoUrls.forEachIndexed { idx, vUrl ->
                                            VideoExplanationCard(
                                                url = vUrl,
                                                title = if (parsedMedia.videoUrls.size > 1) "Video Explanation #${idx + 1}" else "Video Explanation",
                                                onPlayInApp = { url -> onOpenVideoUrl("Q${currentQ.questionNumber} Video · ${currentQ.chapterTitle}", url) }
                                            )
                                        }
                                    }
                                }
                            }

                            // High-Yield Pearl Callout
                            if (currentQ.clinicalPearl.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (usePaperMode) paper.pearlBg else studio.card,
                                    border = BorderStroke(
                                        1.dp,
                                        if (usePaperMode) paper.pearlBorder.copy(alpha = 0.4f) else studio.emerald.copy(alpha = 0.36f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(17.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Text(
                                            text = "HIGH-YIELD CLINICAL PEARL",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.8.sp,
                                            color = if (usePaperMode) paper.pearlBorder else studio.emerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = currentQ.clinicalPearl,
                                            style = MaterialTheme.typography.bodyMedium,
                                            lineHeight = 23.sp,
                                            color = inkMain,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            // Cross-Linked Buzzword Chips
                            if (study.buzzLinksEnabled && buzzwords.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (usePaperMode) paper.sheet else studio.card,
                                    border = BorderStroke(1.dp, borderCol),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "HIGH-YIELD BUZZWORDS",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.8.sp,
                                            color = if (usePaperMode) paper.muted else studio.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            buzzwords.forEach { key ->
                                                val label = CurriculumCatalog.CLINICAL_CONCEPTS.firstOrNull { it.key == key }?.label ?: key
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (usePaperMode) paper.coreBg else studio.elevated,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (usePaperMode) paper.coreBorder.copy(alpha = 0.4f) else studio.primary.copy(alpha = 0.4f)
                                                    ),
                                                    modifier = Modifier.clickable { onOpenBuzzword(key) }
                                                ) {
                                                    Text(
                                                        text = label,
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (usePaperMode) paper.coreBorder else studio.primary,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Scrollable Question Matrix Strip
                        if (study.questionIds.size > 1) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = studio.card,
                                border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "EXAM MATRIX (${study.questionIds.size} QS)",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.5.sp,
                                        color = studio.inkMuted
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        study.questionIds.forEachIndexed { idx, qid ->
                                            val p = progressMap[qid]
                                            val active = idx == study.currentIndex
                                            val dotBg = when {
                                                active -> studio.rose
                                                p != null && p.selectedIndex >= 0 && (!study.isTimedMode || study.examSubmitted) ->
                                                    if (p.isCorrect) studio.emerald.copy(alpha = 0.25f) else studio.rose.copy(alpha = 0.22f)
                                                p?.bookmarked == true -> studio.gold.copy(alpha = 0.25f)
                                                else -> studio.elevated
                                            }
                                            val dotInk = when {
                                                active -> Color(0xFF690005)
                                                p != null && p.selectedIndex >= 0 && (!study.isTimedMode || study.examSubmitted) ->
                                                    if (p.isCorrect) studio.emerald else studio.rose
                                                p?.bookmarked == true -> studio.gold
                                                else -> studio.inkMuted
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(dotBg)
                                                    .clickable { onSelectIndex(idx) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "${idx + 1}",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 11.sp,
                                                    color = dotInk,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                    }
                }

                // Floating OnePlus OxygenOS 15 Bottom Action Capsule Dock (Previous · Retry · Next Question)
                Surface(
                    color = studio.rail.copy(alpha = 0.96f),
                    border = BorderStroke(
                        1.dp,
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.16f), studio.border.copy(alpha = 0.35f))
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isTablet) 18.dp else 12.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                            text = if (isTablet) "Previous" else "Prev",
                            onClick = { if (study.currentIndex > 0) onSelectIndex(study.currentIndex - 1) },
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            accentColor = if (study.currentIndex > 0) studio.primary else studio.inkMuted.copy(alpha = 0.35f),
                            modifier = Modifier.weight(1f)
                        )

                        com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                            text = "Retry",
                            onClick = { if (hasAnswered) onRetryQuestion(currentQ.id) },
                            icon = Icons.Outlined.Refresh,
                            accentColor = if (hasAnswered) studio.gold else studio.inkMuted.copy(alpha = 0.35f),
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("study_retry_button")
                        )

                        OxygenPopButton(
                            text = if (isTablet) "Next Question" else "Next",
                            onClick = { onSelectIndex(study.currentIndex + 1) },
                            icon = Icons.AutoMirrored.Outlined.ArrowForward,
                            accentColor = studio.primary,
                            enabled = study.currentIndex < study.questionIds.lastIndex,
                            modifier = Modifier.weight(1.35f)
                        )
                    }
                }
            }
        }
    }

    if (usePaperMode) {
        WarmPaperScope { innerContent() }
    } else {
        innerContent()
    }
}

private data class OptionStyle(
    val bg: Color,
    val border: Color,
    val badgeBg: Color,
    val badgeInk: Color,
    val textInk: Color
)

private fun resolveOptionStyle(
    usePaper: Boolean,
    reveal: Boolean,
    isSelected: Boolean,
    isCorrect: Boolean,
    paper: com.medatlas.qbank.ui.theme.PaperColors,
    studio: com.medatlas.qbank.ui.theme.StudioColors
): OptionStyle {
    return if (usePaper) {
        when {
            reveal && isCorrect -> OptionStyle(paper.correctBg, paper.correctBorder, paper.correctBorder, Color.White, paper.ink)
            reveal && isSelected && !isCorrect -> OptionStyle(paper.wrongBg, paper.wrongBorder, paper.wrongBorder, Color.White, paper.wrongBorder)
            isSelected -> OptionStyle(paper.coreBg, paper.coreBorder, paper.coreBorder, Color.White, paper.ink)
            else -> OptionStyle(paper.sheet, paper.border, paper.sheetAlt, paper.ink, paper.ink)
        }
    } else {
        when {
            reveal && isCorrect -> OptionStyle(studio.emerald.copy(alpha = 0.18f), studio.emerald, studio.emerald, Color.White, studio.ink)
            reveal && isSelected && !isCorrect -> OptionStyle(studio.rose.copy(alpha = 0.18f), studio.rose, studio.rose, Color.White, studio.ink)
            isSelected -> OptionStyle(studio.primary.copy(alpha = 0.20f), studio.primary, studio.primary, Color.White, studio.ink)
            else -> OptionStyle(studio.elevated.copy(alpha = 0.72f), studio.border.copy(alpha = 0.70f), studio.card, studio.ink, studio.ink)
        }
    }
}

@Composable
private fun StudyModePill(
    label: String,
    selected: Boolean,
    dotColor: Color? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    val studio = LocalStudioColors.current
    com.medatlas.qbank.ui.components.OxygenSegmentPill(
        label = label,
        selected = selected,
        onClick = onClick,
        icon = icon,
        accentColor = dotColor ?: studio.primary
    )
}
