package com.medatlas.qbank.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.ErrorTagAutopsyRow
import com.medatlas.qbank.data.FlashcardEntity
import com.medatlas.qbank.data.GlobalProgressSummaryRow
import com.medatlas.qbank.data.QuestionBuzzwordProjection
import com.medatlas.qbank.data.QuestionProgressEntity
import com.medatlas.qbank.data.SavedArticleEntity
import com.medatlas.qbank.data.StorageStats
import com.medatlas.qbank.data.StudyModuleEntity
import com.medatlas.qbank.data.SubjectAggregateRow
import com.medatlas.qbank.data.SubjectProgressRow
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalPaperColors
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.WarmPaperScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class ToolSection(val key: String, val label: String, val icon: ImageVector) {
    HUB("hub", "Tools Hub", Icons.Outlined.AutoAwesomeMosaic),
    GRAPH("graph", "Syndrome Graph", Icons.Outlined.Hub),
    BUILDER("builder", "Custom Test", Icons.Outlined.Tune),
    ANALYTICS("analytics", "Analytics", Icons.Outlined.Analytics),
    ARTICLES("web", "Articles", Icons.Outlined.Article),
    LIBRARY("library", "Library & Vault", Icons.Outlined.LibraryBooks)
}

@Composable
fun ToolsHubScreen(
    isTablet: Boolean,
    activeTool: ToolSection,
    onSelectTool: (ToolSection) -> Unit,
    totalQuestionCount: Int,
    subjectAggregates: List<SubjectAggregateRow>,
    subjectProgressAggregates: List<SubjectProgressRow>,
    progressList: List<QuestionProgressEntity>,
    flashcards: List<FlashcardEntity>,
    errorTagAutopsy: List<ErrorTagAutopsyRow> = emptyList(),
    globalProgressSummary: GlobalProgressSummaryRow = GlobalProgressSummaryRow(),
    articles: List<SavedArticleEntity>,
    modules: List<StudyModuleEntity>,
    storageStats: StorageStats,
    downloadHistory: List<String>,
    onLoadBuzzwords: suspend () -> List<QuestionBuzzwordProjection>,
    onCountCustomBlock: suspend (subjectFilter: String, instFilter: String, vaultFilter: String, statusFilter: String) -> Int,
    onLaunchCustomBlockFiltered: (title: String, subjectFilter: String, instFilter: String, vaultFilter: String, statusFilter: String, limit: Int, timed: Boolean) -> Unit,
    onDrillWeakest: (subjectId: String?) -> Unit,
    onLaunchAutopsyDrill: (errorTag: String, label: String) -> Unit = { _, _ -> },
    onFetchArticle: (String) -> Unit,
    onPasteArticle: (title: String, source: String, body: String) -> Unit,
    onTogglePinArticle: (SavedArticleEntity) -> Unit,
    onDeleteArticle: (String) -> Unit,
    onCreateCardFromArticle: (front: String, back: String) -> Unit,
    onPushConceptToFlashcard: (label: String, pearl: String) -> Unit,
    onLaunchCustomBlock: (title: String, qIds: List<String>, timed: Boolean) -> Unit,
    onOpenSubjectInStudy: (String) -> Unit,
    onOpenBuzzword: (String) -> Unit,
    onOpenImport: () -> Unit,
    onUpdateModuleMeta: (moduleId: String, title: String, institute: String, subjectId: String, vault: String) -> Unit,
    onDeleteModule: (String) -> Unit,
    onDeduplicate: () -> Unit,
    onExportVault: (Uri, String) -> Unit,
    onRestoreVault: (Uri, String) -> Unit,
    onOptimizeMemory: () -> Unit,
    onResetProgress: () -> Unit,
    onWipeAll: () -> Unit
) {
    val studio = LocalStudioColors.current
    var expandRing2Initial by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Stitch Tool Sub-Navigation Strip
        Surface(
            color = studio.rail,
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolSection.entries.forEach { sec ->
                    val selected = activeTool == sec
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) studio.primary.copy(alpha = 0.18f) else studio.card,
                        border = BorderStroke(
                            1.dp,
                            if (selected) studio.primary else studio.border.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .testTag("tool_tab_${sec.key}")
                            .clickable { onSelectTool(sec) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                sec.icon,
                                contentDescription = null,
                                tint = if (selected) studio.primary else studio.inkMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = sec.label,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) studio.primary else studio.ink
                            )
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTool) {
                ToolSection.HUB -> ClinicalToolsHubLanding(
                    isTablet = isTablet,
                    totalQuestionCount = totalQuestionCount,
                    subjectProgressAggregates = subjectProgressAggregates,
                    progressList = progressList,
                    flashcards = flashcards,
                    articles = articles,
                    modules = modules,
                    storageStats = storageStats,
                    onLoadBuzzwords = onLoadBuzzwords,
                    onSelectTool = { sec ->
                        expandRing2Initial = false
                        onSelectTool(sec)
                    },
                    onOpenGraphRing2 = {
                        expandRing2Initial = true
                        onSelectTool(ToolSection.GRAPH)
                    },
                    onDrillWeakest = onDrillWeakest
                )

                ToolSection.ARTICLES -> ArticlesReaderPane(
                    isTablet = isTablet,
                    articles = articles,
                    onFetchUrl = onFetchArticle,
                    onPasteArticle = onPasteArticle,
                    onTogglePin = onTogglePinArticle,
                    onDelete = onDeleteArticle,
                    onMakeFlashcard = onCreateCardFromArticle
                )

                ToolSection.GRAPH -> SyndromeSpiderGraphPane(
                    isTablet = isTablet,
                    initialExpandRing2 = expandRing2Initial,
                    onLoadBuzzwords = onLoadBuzzwords,
                    flashcards = flashcards,
                    onLaunchConceptMcqs = { label, qIds ->
                        if (qIds.isNotEmpty()) onLaunchCustomBlock("Syndrome Drill: $label", qIds, false)
                    },
                    onPushConceptToFlashcard = onPushConceptToFlashcard
                )

                ToolSection.BUILDER -> CustomBlockBuilderPane(
                    subjectAggregates = subjectAggregates,
                    onCountCustomBlock = onCountCustomBlock,
                    onLaunchFiltered = onLaunchCustomBlockFiltered
                )

                ToolSection.ANALYTICS -> AnalyticsLabPane(
                    totalQuestionCount = totalQuestionCount,
                    subjectAggregates = subjectAggregates,
                    subjectProgressAggregates = subjectProgressAggregates,
                    progressList = progressList,
                    flashcards = flashcards,
                    errorTagAutopsy = errorTagAutopsy,
                    globalProgressSummary = globalProgressSummary,
                    onOpenSubject = onOpenSubjectInStudy,
                    onOpenBuzzword = onOpenBuzzword,
                    onDrillWeakest = { onDrillWeakest(null) },
                    onDrillQuestions = { title, ids -> onLaunchCustomBlock(title, ids, false) },
                    onLaunchAutopsyDrill = onLaunchAutopsyDrill
                )

                ToolSection.LIBRARY -> LibraryVaultPane(
                    modules = modules,
                    totalQuestionCount = totalQuestionCount,
                    flashcards = flashcards,
                    storageStats = storageStats,
                    downloadHistory = downloadHistory,
                    onOpenImport = onOpenImport,
                    onUpdateModule = onUpdateModuleMeta,
                    onDeleteModule = onDeleteModule,
                    onDeduplicate = onDeduplicate,
                    onExportVault = onExportVault,
                    onRestoreVault = onRestoreVault,
                    onOptimizeMemory = onOptimizeMemory,
                    onResetProgress = onResetProgress,
                    onWipeAll = onWipeAll
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 0. STITCH CLINICAL TOOLS HUB (Tablet-First Bento Mission Control, Zero Placeholders)
// -----------------------------------------------------------------------------
@Composable
private fun ClinicalToolsHubLanding(
    isTablet: Boolean,
    totalQuestionCount: Int,
    subjectProgressAggregates: List<SubjectProgressRow>,
    progressList: List<QuestionProgressEntity>,
    flashcards: List<FlashcardEntity>,
    articles: List<SavedArticleEntity>,
    modules: List<StudyModuleEntity>,
    storageStats: StorageStats,
    onLoadBuzzwords: suspend () -> List<QuestionBuzzwordProjection>,
    onSelectTool: (ToolSection) -> Unit,
    onOpenGraphRing2: () -> Unit,
    onDrillWeakest: (subjectId: String?) -> Unit
) {
    val studio = LocalStudioColors.current
    var topConceptLabel by remember { mutableStateOf("Syndrome Concept Graph") }
    var topConceptQs by remember { mutableIntStateOf(0) }
    var topConceptCards by remember { mutableIntStateOf(0) }

    LaunchedEffect(totalQuestionCount, flashcards.size) {
        val buzzRows = onLoadBuzzwords()
        val counts = HashMap<String, Int>()
        for (row in buzzRows) {
            row.buzzwordsCsv.split(",").forEach { raw ->
                val k = raw.trim()
                if (k.isNotEmpty()) counts[k] = (counts[k] ?: 0) + 1
            }
        }
        val topSeed = CurriculumCatalog.CLINICAL_CONCEPTS.maxByOrNull { counts[it.key] ?: 0 }
        if (topSeed != null && (counts[topSeed.key] ?: 0) > 0) {
            topConceptLabel = topSeed.label
            topConceptQs = counts[topSeed.key] ?: 0
            topConceptCards = flashcards.count {
                it.front.contains(topSeed.label, true) || it.back.contains(topSeed.label, true)
            }
        } else {
            topConceptLabel = if (totalQuestionCount > 0) "Clinical Concept Graph" else "Import QBank to Populate Graph"
            topConceptQs = 0
            topConceptCards = flashcards.size
        }
    }

    // Real weakest 2 subjects computed strictly from SQLite progress aggregates
    val weakestSubjects = remember(subjectProgressAggregates) {
        val progBySub = subjectProgressAggregates.groupBy { it.subjectId }
        CurriculumCatalog.SUBJECTS.mapNotNull { sub ->
            val rows = progBySub[sub.id].orEmpty()
            val att = rows.sumOf { it.attemptedCount }
            if (att == 0) null else {
                val hit = rows.sumOf { it.correctCount }
                val acc = ((hit * 100f) / att).toInt()
                Triple(sub, acc, att - hit)
            }
        }.sortedBy { it.second }.take(2)
    }

    val totalAttempted = remember(progressList) { progressList.count { it.selectedIndex >= 0 } }
    val totalCorrect = remember(progressList) { progressList.count { it.isCorrect } }
    val overallAcc = if (totalAttempted == 0) 0 else ((totalCorrect * 100f) / totalAttempted).toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isTablet) 22.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(studio.primary))
                    Text(
                        text = "DIAGNOSTIC MISSION CONTROL",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.Bold,
                        color = studio.primary
                    )
                }
                Text(
                    text = "Clinical Tools Hub",
                    fontFamily = NewsreaderFamily,
                    fontSize = if (isTablet) 34.sp else 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = studio.ink
                )
                Text(
                    text = "Syndrome graph, custom test builder, analytics & encrypted offline vault",
                    style = MaterialTheme.typography.bodyMedium,
                    color = studio.inkMuted
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = studio.card,
                border = BorderStroke(1.dp, studio.border.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Outlined.Storage, contentDescription = null, tint = studio.emerald, modifier = Modifier.size(13.dp))
                    Text(
                        text = "SQLite Active",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = studio.ink
                    )
                }
            }
        }

        // Live Interactive Syndrome Spider Matrix Preview Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = studio.card,
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.42f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = studio.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Hub, contentDescription = null, tint = studio.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column {
                            Text("Syndrome Spider Matrix", style = MaterialTheme.typography.titleMedium, color = studio.ink)
                            Text(
                                "Kinetic Differential Map · ${CurriculumCatalog.CLINICAL_CONCEPTS.size} Concept Nodes",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = studio.inkMuted
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = studio.primary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "LIVE SIM",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = studio.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Live Dotted Canvas Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isTablet) 210.dp else 185.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(studio.rail)
                        .clickable { onSelectTool(ToolSection.GRAPH) }
                ) {
                    AnimatedSyndromePreviewCanvas(modifier = Modifier.fillMaxSize())

                    // Bottom floating hub pill with live dynamic concept counts
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = studio.card.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, studio.border.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(studio.gold))
                                Column {
                                    Text(
                                        text = topConceptLabel,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = studio.gold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$topConceptQs Linked MCQs · $topConceptCards Flashcards",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.5.sp,
                                        color = studio.inkMuted
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = studio.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "CENTRAL HUB",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = studio.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onSelectTool(ToolSection.GRAPH) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hub_open_graph_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Hub, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Open Full Force Graph", fontFamily = JetBrainsMonoFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenGraphRing2,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        border = BorderStroke(1.dp, studio.border.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Expand 2° Rings", fontFamily = JetBrainsMonoFamily, fontSize = 11.5.sp, color = studio.ink)
                    }
                }
            }
        }

        // Clinical Modules Grid (2x2 on Tablets, Stacked on Phones)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CLINICAL MODULES",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                letterSpacing = 1.1.sp,
                fontWeight = FontWeight.Bold,
                color = studio.inkMuted
            )
            Text(
                text = "4 Units Offline-Ready",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                color = studio.primary
            )
        }

        val moduleTiles: List<@Composable (Modifier) -> Unit> = listOf(
            { mod ->
                HubModuleCard(
                    modifier = mod,
                    icon = Icons.Outlined.Tune,
                    iconTint = studio.primary,
                    badge = "Build Custom Block",
                    badgeColor = studio.primary,
                    title = "Custom Exam & Revision Builder",
                    desc = "Filter $totalQuestionCount MCQs by institute, error tags (Why-Missed), & PYQ vaults.",
                    footer = "Tutor & Timed (+4/-1) Simulation",
                    footerColor = studio.emerald,
                    onClick = { onSelectTool(ToolSection.BUILDER) }
                )
            },
            { mod ->
                HubModuleCard(
                    modifier = mod,
                    icon = Icons.Outlined.Analytics,
                    iconTint = studio.emerald,
                    badge = "19 Disciplines",
                    badgeColor = studio.inkMuted,
                    title = "Analytics Lab & Mastery Matrix",
                    desc = "19-Subject accuracy heatmap, error diagnostics, and high-yield buzzword drilldown.",
                    footer = if (totalAttempted > 0) "$overallAcc% Accuracy · $totalAttempted Attempted" else "Solve Qs to populate heatmap",
                    footerColor = studio.emerald,
                    onClick = { onSelectTool(ToolSection.ANALYTICS) }
                )
            },
            { mod ->
                HubModuleCard(
                    modifier = mod,
                    icon = Icons.Outlined.MenuBook,
                    iconTint = studio.primary,
                    badge = "Paper Engine",
                    badgeColor = studio.primary,
                    title = "Medical Article Reader & Clipper",
                    desc = "LITFL ECG, Radiopaedia & StatPearls offline clipper with 1-tap FSRS card export.",
                    footer = "${articles.size} clipped guides saved locally",
                    footerColor = studio.inkMuted,
                    onClick = { onSelectTool(ToolSection.ARTICLES) }
                )
            },
            { mod ->
                HubModuleCard(
                    modifier = mod,
                    icon = Icons.Outlined.Shield,
                    iconTint = studio.emerald,
                    badge = "AES-256-GCM",
                    badgeColor = studio.emerald,
                    title = "Library & Encrypted Vault Manager",
                    desc = "Local Room SQLite, 100% offline SAF import, deduplicator & PIN-encrypted backup.",
                    footer = "${modules.size} imported modules · ${flashcards.size} cards",
                    footerColor = studio.primary,
                    onClick = { onSelectTool(ToolSection.LIBRARY) }
                )
            }
        )

        if (isTablet) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    moduleTiles[0](Modifier.weight(1f))
                    moduleTiles[1](Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    moduleTiles[2](Modifier.weight(1f))
                    moduleTiles[3](Modifier.weight(1f))
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                moduleTiles.forEach { it(Modifier.fillMaxWidth()) }
            }
        }

        // Bottom Row: Attention Vectors + Local Repository Health (Side-by-side on Tablets!)
        val attentionCard: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                modifier = mod,
                shape = RoundedCornerShape(18.dp),
                color = studio.card,
                border = BorderStroke(1.dp, studio.rose.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = studio.rose, modifier = Modifier.size(16.dp))
                            Text(
                                text = "ATTENTION VECTORS",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold,
                                color = studio.rose
                            )
                        }
                        Text(
                            text = "$totalAttempted Attempted",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = studio.inkMuted
                        )
                    }

                    if (weakestSubjects.isEmpty()) {
                        Text(
                            text = "Answer questions across your imported subjects to automatically identify your lowest-accuracy disciplines here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = studio.inkMuted
                        )
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            weakestSubjects.forEach { (sub, acc, _) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = studio.cardAlt
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(sub.name, style = MaterialTheme.typography.labelLarge, color = studio.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Text("$acc%", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (acc < 55) studio.rose else studio.gold)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (acc / 100f).coerceIn(0.05f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                                            color = if (acc < 55) studio.rose else studio.gold,
                                            trackColor = studio.track
                                        )
                                    }
                                }
                            }
                        }

                        val weakCount = weakestSubjects.sumOf { it.third }.coerceAtMost(25)
                        if (weakCount > 0) {
                            Button(
                                onClick = { onDrillWeakest(weakestSubjects.firstOrNull()?.first?.id) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = studio.rose.copy(alpha = 0.18f),
                                    contentColor = studio.rose
                                ),
                                border = BorderStroke(1.dp, studio.rose.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Drill Weakest $weakCount Qs", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        val healthCard: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                modifier = mod,
                shape = RoundedCornerShape(18.dp),
                color = studio.card,
                border = BorderStroke(1.dp, studio.border.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = studio.emerald, modifier = Modifier.size(16.dp))
                            Text("Local Repository Health", style = MaterialTheme.typography.titleSmall, color = studio.ink)
                        }
                        Text(
                            text = "ZERO LATENCY",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = studio.emerald
                        )
                    }
                    Text(
                        text = "MedAtlasData: ${"%.1f".format(storageStats.totalDataMb)} MB cached (${storageStats.pdfCount} PDFs) · $totalQuestionCount MCQs · 100% Offline Durability",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        color = studio.inkMuted
                    )
                    // Real proportional segmented storage bar
                    val totalUnits = (storageStats.pdfCount.coerceAtLeast(1) + modules.size + articles.size + 2).toFloat()
                    val pdfFrac = (storageStats.pdfCount.coerceAtLeast(1) / totalUnits).coerceIn(0.12f, 0.7f)
                    val deckFrac = ((modules.size + 1) / totalUnits).coerceIn(0.15f, 0.5f)
                    val artFrac = ((articles.size + 1) / totalUnits).coerceIn(0.1f, 0.3f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(studio.track)
                    ) {
                        Box(Modifier.weight(pdfFrac).fillMaxHeight().background(studio.primary))
                        Box(Modifier.weight(deckFrac).fillMaxHeight().background(studio.emerald))
                        Box(Modifier.weight(artFrac).fillMaxHeight().background(studio.gold))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        LegendDot("PDFs (${storageStats.pdfCount})", studio.primary)
                        LegendDot("Decks (${flashcards.size})", studio.emerald)
                        LegendDot("Articles (${articles.size})", studio.gold)
                        LegendDot("SQLite", studio.inkMuted)
                    }
                }
            }
        }

        if (isTablet) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                attentionCard(Modifier.weight(1f))
                healthCard(Modifier.weight(1f))
            }
        } else {
            attentionCard(Modifier.fillMaxWidth())
            healthCard(Modifier.fillMaxWidth())
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun HubModuleCard(
    icon: ImageVector,
    iconTint: Color,
    badge: String,
    badgeColor: Color,
    title: String,
    desc: String,
    footer: String,
    footerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = studio.card,
        border = BorderStroke(1.dp, studio.border.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = studio.cardAlt,
                    border = BorderStroke(1.dp, studio.border.copy(alpha = 0.4f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badge,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = title,
                fontFamily = NewsreaderFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = studio.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = studio.inkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = footer,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    color = footerColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = studio.inkMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val studio = LocalStudioColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(label, fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = studio.inkMuted)
    }
}

// -----------------------------------------------------------------------------
// 1. MEDICAL ARTICLE READER (CRISP CLINICAL PAPER READING MODE)
// -----------------------------------------------------------------------------
@Composable
private fun ArticlesReaderPane(
    isTablet: Boolean,
    articles: List<SavedArticleEntity>,
    onFetchUrl: (String) -> Unit,
    onPasteArticle: (String, String, String) -> Unit,
    onTogglePin: (SavedArticleEntity) -> Unit,
    onDelete: (String) -> Unit,
    onMakeFlashcard: (front: String, back: String) -> Unit
) {
    val studio = LocalStudioColors.current
    val ctx = LocalContext.current
    val paper = LocalPaperColors.current
    var urlInput by remember { mutableStateOf("") }
    var activeId by remember { mutableStateOf<String?>(null) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var showCardDialog by remember { mutableStateOf(false) }

    val activeArticle = articles.firstOrNull { it.id == activeId } ?: articles.firstOrNull()

    val managerPane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .background(studio.rail)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("IMPORT CLINICAL ARTICLE", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    placeholder = { Text("https://litfl.com/…", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                )
                Button(
                    onClick = { onFetchUrl(urlInput); urlInput = "" },
                    enabled = urlInput.startsWith("http", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) { Text("Fetch", fontWeight = FontWeight.Bold) }
            }
            OutlinedButton(onClick = { showPasteDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Paste Webpage / Text")
            }

            HorizontalDivider(color = studio.border.copy(alpha = 0.4f))
            Text("SAVED ARTICLES (${articles.size})", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.emerald)

            if (articles.isEmpty()) {
                Text(
                    "No articles saved yet. Fetch a LITFL/StatPearls link or paste clinical notes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = studio.inkMuted
                )
            } else {
                articles.forEach { art ->
                    val selected = art.id == activeArticle?.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { activeId = art.id },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) studio.primary.copy(alpha = 0.14f) else studio.card,
                        border = BorderStroke(1.dp, if (selected) studio.primary else studio.border.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(art.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (art.sourceUrl.isNotBlank()) {
                                    Text(art.sourceUrl, style = MaterialTheme.typography.labelSmall, color = studio.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            IconButton(onClick = { onTogglePin(art) }) {
                                Icon(Icons.Outlined.PushPin, contentDescription = "Pin", tint = if (art.pinned) studio.gold else studio.inkMuted, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDelete(art.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = studio.rose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = studio.border.copy(alpha = 0.4f))
            Text("TRUSTED FREE REFERENCES", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.gold)
            CurriculumCatalog.FREE_MEDICAL_REFS.forEach { ref ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ref.url))) }
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = studio.card,
                    border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ref.name, style = MaterialTheme.typography.titleSmall, color = studio.ink)
                            Text(ref.desc, style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
                        }
                        Icon(Icons.Outlined.OpenInNew, contentDescription = "Open link", tint = studio.primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    val readerPane: @Composable (Modifier) -> Unit = { mod ->
        WarmPaperScope {
            Box(
                modifier = mod
                    .background(paper.background)
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                if (activeArticle == null) {
                    Surface(
                        modifier = Modifier.widthIn(max = 520.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = paper.sheet,
                        border = BorderStroke(1.dp, paper.border)
                    ) {
                        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Clinical Paper Article Reader", style = MaterialTheme.typography.headlineSmall, color = paper.ink)
                            Text(
                                "Fetch any free medical lesson (LITFL, Radiopaedia, StatPearls) or paste HTML/text to read distraction-free on crisp clinical paper and convert key pearls into FSRS flashcards.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = paper.muted
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 820.dp)
                            .fillMaxSize(),
                        shape = RoundedCornerShape(16.dp),
                        color = paper.sheet,
                        border = BorderStroke(1.dp, paper.border)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("OFFLINE CLINICAL ARTICLE", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = paper.pearlBorder, fontWeight = FontWeight.Bold)
                                Button(
                                    onClick = { showCardDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = paper.pearlBorder),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                    Spacer(Modifier.width(5.dp))
                                    Text("Excerpt → Card", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Text(
                                text = activeArticle.title,
                                fontFamily = NewsreaderFamily,
                                fontSize = 24.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = paper.ink
                            )
                            if (activeArticle.sourceUrl.isNotBlank()) {
                                Text(activeArticle.sourceUrl, style = MaterialTheme.typography.labelSmall, color = paper.coreBorder)
                            }
                            HorizontalDivider(color = paper.border)
                            Text(
                                text = activeArticle.bodyText,
                                style = MaterialTheme.typography.bodyLarge,
                                lineHeight = 26.sp,
                                color = paper.ink
                            )
                        }
                    }
                }
            }
        }
    }

    if (isTablet) {
        Row(modifier = Modifier.fillMaxSize()) {
            managerPane(Modifier.width(310.dp).fillMaxHeight())
            Box(Modifier.width(1.dp).fillMaxHeight().background(studio.border.copy(alpha = 0.35f)))
            readerPane(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            managerPane(Modifier.weight(0.45f).fillMaxWidth())
            HorizontalDivider(color = studio.border.copy(alpha = 0.35f))
            readerPane(Modifier.weight(0.55f).fillMaxWidth())
        }
    }

    if (showPasteDialog) {
        var t by remember { mutableStateOf("") }
        var u by remember { mutableStateOf("") }
        var b by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            containerColor = studio.card,
            title = { Text("Paste Medical Article") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = t, onValueChange = { t = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = u, onValueChange = { u = it }, label = { Text("Source URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = b, onValueChange = { b = it }, label = { Text("Article Text or HTML") }, minLines = 5, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onPasteArticle(t, u, b); showPasteDialog = false },
                    enabled = b.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary)
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCardDialog && activeArticle != null) {
        var front by remember { mutableStateOf("High-yield takeaway from ${activeArticle.title}:") }
        var back by remember { mutableStateOf(activeArticle.bodyText.take(220)) }
        AlertDialog(
            onDismissRequest = { showCardDialog = false },
            containerColor = studio.card,
            title = { Text("Create FSRS Card from Article") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = front, onValueChange = { front = it }, label = { Text("Question / Cloze") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = back, onValueChange = { back = it }, label = { Text("Clinical Answer") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onMakeFlashcard(front, back); showCardDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary)
                ) { Text("Save Card", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCardDialog = false }) { Text("Cancel") } }
        )
    }
}

// -----------------------------------------------------------------------------
// 2. STITCH SYNDROME CONNECTOR SPIDER GRAPH (Tablet Force Physics + Inspector)
// -----------------------------------------------------------------------------
private class PhysicsNode(
    val key: String,
    val label: String,
    val isDisease: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val linkedQuestionIds: List<String> = emptyList(),
    val linkedCardCount: Int = 0
)

private data class ConceptClinicalBrief(
    val category: String,
    val axis: String,
    val pearl: String,
    val showEcg: Boolean = false
)

private fun clinicalBriefFor(key: String, label: String, isDisease: Boolean): ConceptClinicalBrief = when (key) {
    "hyperkalemia", "peaked_t" -> ConceptClinicalBrief(
        category = "ECG / ELECTROLYTE PATHOLOGY",
        axis = "Serum K+ > 5.5 mEq/L partially depolarizes resting membrane potential, accelerating Phase 3 repolarization (IKr) -> tall tented T waves, PR prolongation, and widening QRS toward sine-wave arrest.",
        pearl = "IV Calcium Gluconate 10% stabilizes the cardiac membrane within 1–3 min WITHOUT lowering serum K+. Regular Insulin (10U) + D50W shifts K+ intracellularly within 15 min.",
        showEcg = true
    )
    "addison", "hyperpigmentation" -> ConceptClinicalBrief(
        category = "ENDOCRINE · ADRENAL CORTEX",
        axis = "Primary adrenal insufficiency causes loss of cortisol and aldosterone -> hyponatremia, hyperkalemia, NAGMA, hypotension, and elevated POMC/ACTH driving mucosal hyperpigmentation.",
        pearl = "Screen with morning cortisol + ACTH; confirm with Cosyntropin (ACTH) stimulation test. Treat adrenal crisis emergently with IV Hydrocortisone + 0.9% NS.",
        showEcg = false
    )
    "apml", "auer_rods" -> ConceptClinicalBrief(
        category = "HEMATOLOGY · ONCOLOGY",
        axis = "Balanced translocation t(15;17) creates PML-RARA fusion arresting myeloid maturation at the promyelocyte stage; hypergranular blasts packed with Auer rods trigger consumptive DIC.",
        pearl = "Initiate All-Trans Retinoic Acid (ATRA) + Arsenic Trioxide immediately upon morphologic suspicion before cytogenetics return to prevent fatal hemorrhage."
    )
    "nph", "magnetic_gait" -> ConceptClinicalBrief(
        category = "NEUROLOGY · CSF DYNAMICS",
        axis = "Communicating hydrocephalus with normal CSF opening pressure produces periventricular white matter stretch affecting frontal-subcortical gait & micturition tracts.",
        pearl = "Classic triad: Wet (urinary incontinence), Wobbly (magnetic broad-based gait — earliest & most responsive), Wacky (subcortical dementia). Confirm with high-volume LP tap test."
    )
    "wilson", "kayser_fleischer" -> ConceptClinicalBrief(
        category = "HEPATOLOGY · METABOLIC GENETICS",
        axis = "Autosomal recessive ATP7B mutation (Chr 13q) impairs biliary copper excretion and ceruloplasmin incorporation -> toxic copper deposition in liver, basal ganglia, and Descemet membrane.",
        pearl = "Look for low serum ceruloplasmin, elevated 24h urinary copper, and slit-lamp Kayser-Fleischer rings. Chelate with D-penicillamine or Trientine + oral Zinc."
    )
    "dka", "anion_gap" -> ConceptClinicalBrief(
        category = "ENDOCRINE EMERGENCY",
        axis = "Absolute insulin deficiency + glucagon surge drives unrestrained lipolysis and ketogenesis -> high anion gap metabolic acidosis, osmotic diuresis, and transcellular K+ shift.",
        pearl = "Always check serum K+ BEFORE starting insulin infusion. If K+ < 3.3 mEq/L, hold insulin and replete potassium first to prevent lethal ventricular arrhythmias.",
        showEcg = true
    )
    "mi", "st_elevation" -> ConceptClinicalBrief(
        category = "CARDIOLOGY · ACS",
        axis = "Plaque rupture with occlusive coronary thrombus causes transmural myocardial ischemia -> localized ST-segment elevation with reciprocal depressions and troponin rise.",
        pearl = "Door-to-balloon primary PCI target <= 90 minutes. Avoid nitrates in right ventricular MI (inferior leads II, III, aVF + V4R elevation).",
        showEcg = true
    )
    else -> ConceptClinicalBrief(
        category = if (isDisease) "CLINICAL SYNDROME HUB" else "PATHOGNOMONIC SIGN / FINDING",
        axis = "$label links across core pre-clinical and clinical organ systems in MedAtlas. Tap connected nodes to trace differential pathways and drill matching Room QBank questions.",
        pearl = "Cross-link $label with its connected syndrome hubs in active recall and convert tricky differentiators directly into FSRS flashcards."
    )
}

@Composable
private fun AnimatedSyndromePreviewCanvas(modifier: Modifier = Modifier) {
    val studio = LocalStudioColors.current
    var previewPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            previewPhase = (previewPhase + 0.025f) % 6.283185f
            delay(40L)
        }
    }
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.44f
        val rx = size.width * 0.28f
        val ry = size.height * 0.30f
        drawCircle(Color(0xFF1F2A40), radius = minOf(rx, ry) * 0.92f, center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
        drawCircle(Color(0xFF192234), radius = minOf(rx, ry) * 1.45f, center = Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))

        val ringNodes = listOf(
            Triple("Ring 1", studio.gold, 0f),
            Triple("Ring 2", studio.emerald, 1.3f),
            Triple("Ring 3", studio.primary, 2.5f),
            Triple("Ring 4", studio.rose, 3.8f),
            Triple("Ring 5", Color(0xFFA78BFA), 5.0f)
        )

        ringNodes.forEach { (_, col, baseAngle) ->
            val a = baseAngle + previewPhase * 0.35f
            val nx = cx + cos(a) * rx
            val ny = cy + sin(a) * ry
            drawLine(
                color = col.copy(alpha = 0.5f),
                start = Offset(cx, cy),
                end = Offset(nx, ny),
                strokeWidth = 1.6.dp.toPx()
            )
            drawCircle(col.copy(alpha = 0.22f), radius = 14.dp.toPx(), center = Offset(nx, ny))
            drawCircle(col, radius = 6.5.dp.toPx(), center = Offset(nx, ny))
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(studio.gold.copy(alpha = 0.36f), Color.Transparent),
                center = Offset(cx, cy),
                radius = 36.dp.toPx()
            ),
            radius = 36.dp.toPx(),
            center = Offset(cx, cy)
        )
        drawCircle(studio.gold, radius = 14.dp.toPx(), center = Offset(cx, cy))
    }
}

@Composable
private fun SyndromeSpiderGraphPane(
    isTablet: Boolean,
    initialExpandRing2: Boolean,
    onLoadBuzzwords: suspend () -> List<QuestionBuzzwordProjection>,
    flashcards: List<FlashcardEntity>,
    onLaunchConceptMcqs: (String, List<String>) -> Unit,
    onPushConceptToFlashcard: (label: String, pearl: String) -> Unit
) {
    val studio = LocalStudioColors.current
    var repulsion by remember { mutableFloatStateOf(1850f) }
    var linkDist by remember { mutableFloatStateOf(115f) }
    var nodeRadius by remember { mutableFloatStateOf(15f) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var expandRing2 by remember { mutableStateOf(initialExpandRing2) }
    var showLabels by remember { mutableStateOf(true) }
    var filterQuery by remember { mutableStateOf("") }
    var hubMenuOpen by remember { mutableStateOf(false) }

    var buzzRows by remember { mutableStateOf<List<QuestionBuzzwordProjection>>(emptyList()) }
    var availableSubjects by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedSubjectFilter by remember { mutableStateOf("all") }
    var isBuildingGraph by remember { mutableStateOf(true) }
    var nodes by remember { mutableStateOf<List<PhysicsNode>>(emptyList()) }
    var edges by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var selectedKey by remember { mutableStateOf<String>(CurriculumCatalog.CLINICAL_CONCEPTS.first().key) }
    var draggedKey by remember { mutableStateOf<String?>(null) }
    var resetCounter by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }

    // 1. Load buzzword projections on IO + extract available subjects off-thread
    LaunchedEffect(Unit) {
        val loaded = onLoadBuzzwords()
        val subs = withContext(Dispatchers.Default) {
            loaded.map { it.subjectId }.distinct().sorted()
        }
        buzzRows = loaded
        availableSubjects = subs
    }

    // 2. Build 100% dynamic nodes & co-occurrence edges from imported Chapters, Buzzwords & Anki Decks (off-thread!)
    LaunchedEffect(buzzRows, selectedSubjectFilter, resetCounter, flashcards.size) {
        isBuildingGraph = true
        val fcSnapshot = flashcards
        val (builtNodes, builtEdges) = withContext(Dispatchers.Default) {
            val filtered = if (selectedSubjectFilter == "all") buzzRows
            else buzzRows.filter { it.subjectId == selectedSubjectFilter }

            // Map topicKey -> (displayLabel, linkedQuestionIds, subjectIds, isDisease)
            val byKey = HashMap<String, MutableList<String>>(512)
            val labelByKey = HashMap<String, String>(512)
            val subjectByKey = HashMap<String, String>(512)
            val rowTopics = ArrayList<List<String>>(filtered.size)

            for (r in filtered) {
                val thisRowKeys = ArrayList<String>(8)
                // A. Dynamically index imported Chapter name
                val cleanChapter = r.chapter.trim()
                if (cleanChapter.length in 3..48 && !cleanChapter.equals("General", ignoreCase = true) && !cleanChapter.equals("Imported", ignoreCase = true)) {
                    val chKey = "ch_" + cleanChapter.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                    if (chKey.length > 4) {
                        labelByKey.putIfAbsent(chKey, cleanChapter)
                        subjectByKey.putIfAbsent(chKey, r.subjectId)
                        val list = byKey.getOrPut(chKey) { ArrayList(12) }
                        if (list.size < 250) list.add(r.id)
                        thisRowKeys.add(chKey)
                    }
                }
                // B. Dynamically index extracted Buzzwords
                val csv = r.buzzwordsCsv
                var start = 0
                while (start < csv.length) {
                    val comma = csv.indexOf(',', start).let { if (it < 0) csv.length else it }
                    val k = csv.substring(start, comma).trim()
                    if (k.isNotEmpty()) {
                        subjectByKey.putIfAbsent(k, r.subjectId)
                        val list = byKey.getOrPut(k) { ArrayList(8) }
                        if (list.size < 250) list.add(r.id)
                        thisRowKeys.add(k)
                    }
                    start = comma + 1
                }
                if (thisRowKeys.isNotEmpty()) rowTopics.add(thisRowKeys)
            }

            // C. Dynamically index Anki Flashcard sub-deck topics (capped scan to 1,500 cards)
            val fcSample = if (fcSnapshot.size > 1500) fcSnapshot.subList(0, 1500) else fcSnapshot
            val fcCountByKey = HashMap<String, Int>(256)
            for (fc in fcSample) {
                if (selectedSubjectFilter != "all" && fc.subjectId != selectedSubjectFilter) continue
                val subDeck = fc.deckName.substringAfterLast("::").trim()
                if (subDeck.length in 3..42 && !subDeck.equals("Default", ignoreCase = true)) {
                    val dkKey = "dk_" + subDeck.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                    if (dkKey.length > 4) {
                        labelByKey.putIfAbsent(dkKey, subDeck)
                        subjectByKey.putIfAbsent(dkKey, fc.subjectId)
                        fcCountByKey[dkKey] = (fcCountByKey[dkKey] ?: 0) + 1
                        byKey.putIfAbsent(dkKey, ArrayList())
                    }
                }
            }

            val presetByKey = CurriculumCatalog.CLINICAL_CONCEPTS.associateBy { it.key }
            val dynamicKeys: List<Triple<String, String, Boolean>> = if (byKey.isNotEmpty()) {
                byKey.entries
                    .sortedByDescending { (k, qs) -> qs.size * 3 + (fcCountByKey[k] ?: 0) }
                    .take(40)
                    .map { (key, _) ->
                        val preset = presetByKey[key]
                        val label = labelByKey[key] ?: preset?.label ?: key.removePrefix("ch_").removePrefix("dk_").split("_")
                            .filter { it.isNotBlank() }
                            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                        val isDisease = key.startsWith("ch_") || preset?.type == "disease" ||
                            key.contains("syndrome") || key.contains("disease") ||
                            key.contains("itis") || key.contains("oma") || key.contains("emia")
                        Triple(key, label, isDisease)
                    }
            } else {
                CurriculumCatalog.CLINICAL_CONCEPTS.take(28).map { Triple(it.key, it.label, it.type == "disease") }
            }

            val nodeList = ArrayList<PhysicsNode>(dynamicKeys.size)
            val nodeKeySet = HashSet<String>(dynamicKeys.size * 2)

            dynamicKeys.forEachIndexed { idx, (key, label, isDisease) ->
                nodeKeySet.add(key)
                val angle = (idx * 2.39996f)
                val rad = if (idx == 0) 0f else 68f + (idx * 5.2f)
                val linkedQs = byKey[key].orEmpty()
                var linkedFcs = fcCountByKey[key] ?: 0
                if (linkedFcs == 0 && !key.startsWith("dk_")) {
                    for (fc in fcSample) {
                        if (fc.front.contains(label, ignoreCase = true) || fc.back.contains(label, ignoreCase = true)) {
                            linkedFcs++
                        }
                    }
                }
                nodeList.add(
                    PhysicsNode(
                        key = key,
                        label = label,
                        isDisease = isDisease,
                        x = 340f + cos(angle) * rad,
                        y = 260f + sin(angle) * rad,
                        linkedQuestionIds = linkedQs,
                        linkedCardCount = linkedFcs
                    )
                )
            }

            // Build co-occurrence edges (chapter <-> buzzword & buzzword <-> buzzword)
            val pairWeight = HashMap<Pair<String, String>, Int>(256)
            for (keysInRow in rowTopics) {
                val valid = keysInRow.filter { it in nodeKeySet }.distinct()
                val lim = valid.size.coerceAtMost(8)
                for (i in 0 until lim) {
                    for (j in i + 1 until lim) {
                        val pair = if (valid[i] < valid[j]) valid[i] to valid[j] else valid[j] to valid[i]
                        pairWeight[pair] = (pairWeight[pair] ?: 0) + 1
                    }
                }
            }

            // Also connect sibling topics sharing the same imported Subject so every chapter/deck is linked in a constellation!
            val nodesBySubject = nodeList.groupBy { subjectByKey[it.key] ?: "general" }
            for ((_, group) in nodesBySubject) {
                if (group.size >= 2) {
                    val anchor = group.first().key
                    for (i in 1 until group.size.coerceAtMost(10)) {
                        val other = group[i].key
                        val pair = if (anchor < other) anchor to other else other to anchor
                        pairWeight.putIfAbsent(pair, 1)
                    }
                }
            }

            val dynamicEdges = pairWeight.entries
                .sortedByDescending { it.value }
                .take(100)
                .map { it.key }
                .toMutableList()

            if (dynamicEdges.isEmpty() && byKey.isEmpty()) {
                CurriculumCatalog.BASELINE_SYNDROME_EDGES.forEach { e ->
                    if (e.first in nodeKeySet && e.second in nodeKeySet) dynamicEdges += e
                }
            }

            nodeList to dynamicEdges.distinct()
        }

        nodes = builtNodes
        edges = builtEdges
        if (builtNodes.isNotEmpty() && builtNodes.none { it.key == selectedKey }) {
            selectedKey = builtNodes.first().key
        }
        isBuildingGraph = false
        tick++
    }

    // Determine focused cluster vs full Ring-2 expanded network
    val ring1Keys = remember(selectedKey, edges) {
        val set = HashSet<String>(16)
        set.add(selectedKey)
        for ((a, b) in edges) {
            if (a == selectedKey) set.add(b)
            if (b == selectedKey) set.add(a)
        }
        set
    }

    val visibleNodes = remember(nodes, filterQuery, expandRing2, ring1Keys) {
        val q = filterQuery.trim()
        nodes.filterIndexed { idx, n ->
            val matchFilter = q.isBlank() || n.label.contains(q, true)
            val matchRing = expandRing2 || q.isNotBlank() || n.key in ring1Keys || idx < 14
            matchFilter && matchRing
        }
    }

    val visibleNodeMap = remember(visibleNodes) { visibleNodes.associateBy { it.key } }

    // 3. 2-Tier Concentric Clinical Constellation Engine (Hub -> Ring-1 Orbit -> Ring-2 Orbit, ZERO overlaps & 0% idle CPU!)
    LaunchedEffect(nodes, edges, linkDist, selectedKey, resetCounter) {
        if (nodes.isEmpty()) return@LaunchedEffect
        val cx = 340f
        val cy = 260f
        val r1Radius = (linkDist * 1.35f).coerceIn(115f, 182f)
        val r2Radius = (linkDist * 2.22f).coerceIn(205f, 285f)

        val ring1List = nodes.filter { it.key != selectedKey && it.key in ring1Keys }
        val ring2List = nodes.filter { it.key != selectedKey && it.key !in ring1Keys }

        val targetPos = HashMap<String, Pair<Float, Float>>(nodes.size * 2)
        targetPos[selectedKey] = cx to cy

        val r1Count = ring1List.size.coerceAtLeast(1)
        ring1List.forEachIndexed { i, n ->
            val angle = (-Math.PI / 2.0 + (2.0 * Math.PI * i) / r1Count).toFloat()
            targetPos[n.key] = (cx + cos(angle) * r1Radius) to (cy + sin(angle) * r1Radius)
        }

        val r2Count = ring2List.size.coerceAtLeast(1)
        ring2List.forEachIndexed { i, n ->
            val angle = (-Math.PI / 2.0 + Math.PI / r2Count + (2.0 * Math.PI * i) / r2Count).toFloat()
            targetPos[n.key] = (cx + cos(angle) * r2Radius) to (cy + sin(angle) * r2Radius)
        }

        for (step in 0 until 26) {
            var maxDelta = 0f
            for (n in nodes) {
                if (n.key == draggedKey) continue
                val (tx, ty) = targetPos[n.key] ?: continue
                val dx = (tx - n.x) * 0.24f
                val dy = (ty - n.y) * 0.24f
                n.x += dx
                n.y += dy
                maxDelta = maxOf(maxDelta, abs(dx) + abs(dy))
            }
            tick++
            if (maxDelta < 0.35f) break
            delay(20L)
        }
    }

    val selectedNode = nodes.firstOrNull { it.key == selectedKey }
        ?: nodes.firstOrNull()
        ?: PhysicsNode(
            key = CurriculumCatalog.CLINICAL_CONCEPTS.first().key,
            label = CurriculumCatalog.CLINICAL_CONCEPTS.first().label,
            isDisease = true,
            x = 340f,
            y = 260f,
            linkedQuestionIds = emptyList(),
            linkedCardCount = 0
        )
    val selectedNeighbors = remember(selectedKey, edges, nodes) {
        val byKey = nodes.associateBy { it.key }
        edges.mapNotNull { (a, b) ->
            when (selectedKey) {
                a -> b
                b -> a
                else -> null
            }
        }.distinct().mapNotNull { k -> byKey[k] }
    }
    val brief = remember(selectedNode.key) { clinicalBriefFor(selectedNode.key, selectedNode.label, selectedNode.isDisease) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Stitch Top Command Header for Spider Graph
        Surface(
            color = studio.card,
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = studio.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Hub, contentDescription = null, tint = studio.primary, modifier = Modifier.size(19.dp))
                            }
                        }
                        Column {
                            Text(
                                text = "Syndrome Connector Spider Graph",
                                fontFamily = NewsreaderFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = studio.ink
                            )
                            Text(
                                text = "KINETIC DIFFERENTIAL ENGINE · ${visibleNodes.size} ACTIVE NODES · ${edges.size} EDGES",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.5.sp,
                                color = studio.emerald
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { expandRing2 = !expandRing2 },
                            border = BorderStroke(1.dp, if (expandRing2) studio.primary else studio.border.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (expandRing2) "Ring 2: ON" else "Expand Ring 2",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                color = if (expandRing2) studio.primary else studio.ink
                            )
                        }
                        IconButton(
                            onClick = { resetCounter++; zoomScale = 1f },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Reset Physics", tint = studio.inkMuted, modifier = Modifier.size(18.dp))
                        }
                        if (isTablet) {
                            Button(
                                onClick = {
                                    if (selectedNode.linkedQuestionIds.isNotEmpty()) {
                                        onLaunchConceptMcqs(selectedNode.label, selectedNode.linkedQuestionIds)
                                    }
                                },
                                enabled = selectedNode.linkedQuestionIds.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp)
                            ) {
                                Icon(Icons.Outlined.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "LAUNCH BLOCK (${selectedNode.linkedQuestionIds.size})",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Hub Selector + Filter + Verlet Physics Sliders
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = studio.cardAlt,
                            border = BorderStroke(1.dp, studio.gold.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable { hubMenuOpen = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(studio.gold))
                                Text(selectedNode.label, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = studio.gold, fontWeight = FontWeight.Bold)
                                Text("▾", color = studio.gold, fontSize = 11.sp)
                            }
                        }
                        DropdownMenu(expanded = hubMenuOpen, onDismissRequest = { hubMenuOpen = false }) {
                            nodes.forEach { n ->
                                DropdownMenuItem(
                                    text = { Text(n.label) },
                                    onClick = { selectedKey = n.key; hubMenuOpen = false }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = { Text("Filter nodes…", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.width(160.dp),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Text("REPULSION", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = studio.inkMuted)
                    Slider(value = repulsion, onValueChange = { repulsion = it }, valueRange = 600f..3600f, modifier = Modifier.width(88.dp))
                    Text("LINK DIST", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = studio.inkMuted)
                    Slider(value = linkDist, onValueChange = { linkDist = it }, valueRange = 70f..180f, modifier = Modifier.width(88.dp))
                    FilterChip(
                        selected = showLabels,
                        onClick = { showLabels = !showLabels },
                        label = { Text("Labels", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp) }
                    )
                }
                if (availableSubjects.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedSubjectFilter == "all",
                            onClick = { selectedSubjectFilter = "all" },
                            label = { Text("All Subjects (${buzzRows.size} Qs)", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp) }
                        )
                        availableSubjects.forEach { subId ->
                            val subName = CurriculumCatalog.SUBJECT_BY_ID[subId]?.name ?: subId.replaceFirstChar { it.uppercase() }
                            FilterChip(
                                selected = selectedSubjectFilter == subId,
                                onClick = { selectedSubjectFilter = subId },
                                label = { Text(subName, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            }
        }

        val graphCanvasPane: @Composable (Modifier) -> Unit = { mod ->
            val density = LocalDensity.current
            var synapsePhase by remember { mutableFloatStateOf(0f) }
            var tapRipple by remember(selectedKey) { mutableFloatStateOf(0f) }

            LaunchedEffect(Unit) {
                while (true) {
                    synapsePhase = (synapsePhase + 0.025f) % 1f
                    delay(40L)
                }
            }
            LaunchedEffect(selectedKey) {
                tapRipple = 0f
                repeat(20) {
                    tapRipple = (it + 1) / 20f
                    delay(20L)
                }
            }

            // Pre-allocated native drawing primitives (ZERO per-frame GC allocations!)
            val labelPaint = remember(density) {
                android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.parseColor("#E4E1F0")
                    textSize = with(density) { 11.sp.toPx() }
                }
            }
            val pillBgPaint = remember {
                android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.argb(215, 11, 14, 22)
                    style = android.graphics.Paint.Style.FILL
                }
            }
            val pillBorderPaint = remember(density) {
                android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.argb(150, 56, 217, 192)
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = with(density) { 1.dp.toPx() }
                }
            }
            val reusablePath = remember { Path() }
            val reusableRect = remember { android.graphics.RectF() }
            val accentCycle = remember(studio) { listOf(studio.primary, studio.emerald, Color(0xFFA78BFA), studio.rose, Color(0xFF38BDF8))
            }
            val primaryEdgeStroke = remember(density) {
                Stroke(width = with(density) { 2.0.dp.toPx() }, cap = StrokeCap.Round)
            }
            val secondaryEdgeStroke = remember(density) {
                Stroke(width = with(density) { 1.0.dp.toPx() }, cap = StrokeCap.Round)
            }
            val hubRingStroke = remember(density) {
                Stroke(width = with(density) { 1.4.dp.toPx() })
            }
            val rippleStroke = remember(density) {
                Stroke(width = with(density) { 2.0.dp.toPx() })
            }
            var panX by remember(resetCounter) { mutableFloatStateOf(0f) }
            var panY by remember(resetCounter) { mutableFloatStateOf(0f) }

            Box(
                modifier = mod
                    .clip(RoundedCornerShape(16.dp))
                    .background(studio.rail)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { }
                        .pointerInput(visibleNodes, zoomScale, panX, panY) {
                            detectTapGestures { offset ->
                                val cxCanvas = size.width / 2f + panX
                                val cyCanvas = size.height / 2f + panY
                                val sx = (size.width / 680f) * zoomScale
                                val sy = (size.height / 520f) * zoomScale
                                val hit = visibleNodes.minByOrNull { n ->
                                    val px = cxCanvas + (n.x - 340f) * sx
                                    val py = cyCanvas + (n.y - 260f) * sy
                                    hypot(px - offset.x, py - offset.y)
                                }
                                if (hit != null) {
                                    val px = cxCanvas + (hit.x - 340f) * sx
                                    val py = cyCanvas + (hit.y - 260f) * sy
                                    if (hypot(px - offset.x, py - offset.y) < 44.dp.toPx()) {
                                        selectedKey = hit.key
                                    }
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                zoomScale = (zoomScale * zoom).coerceIn(0.55f, 2.2f)
                                panX = (panX + pan.x).coerceIn(-420f, 420f)
                                panY = (panY + pan.y).coerceIn(-320f, 320f)
                            }
                        }
                ) {
                    val unusedTick = tick
                    val breath = 0.5f + 0.5f * sin(synapsePhase * 6.283185f)

                    val cxCanvas = size.width / 2f + panX
                    val cyCanvas = size.height / 2f + panY
                    val sx = (size.width / 680f) * zoomScale
                    val sy = (size.height / 520f) * zoomScale
                    val r1OrbitPx = (linkDist * 1.35f).coerceIn(115f, 182f) * minOf(sx, sy)
                    val r2OrbitPx = (linkDist * 2.22f).coerceIn(205f, 285f) * minOf(sx, sy)

                    // Crisp 4-call GPU Concentric Radar Constellation Backdrop
                    val axisColor = studio.border.copy(alpha = 0.72f)
                    drawLine(axisColor, Offset(0f, cyCanvas), Offset(size.width, cyCanvas), strokeWidth = 1f)
                    drawLine(axisColor, Offset(cxCanvas, 0f), Offset(cxCanvas, size.height), strokeWidth = 1f)
                    drawCircle(axisColor, radius = r1OrbitPx, center = Offset(cxCanvas, cyCanvas), style = secondaryEdgeStroke)
                    if (expandRing2) {
                        drawCircle(axisColor.copy(alpha = 0.7f), radius = r2OrbitPx, center = Offset(cxCanvas, cyCanvas), style = secondaryEdgeStroke)
                    }

                    val pulseOuterR = 6.5.dp.toPx()
                    val pulseInnerR = 2.5.dp.toPx()
                    val padH = 6.dp.toPx()
                    val padV = 4.dp.toPx()
                    val pillCorner = 8.dp.toPx()
                    val pillTopOffset = 9.dp.toPx()
                    val pillHeight = 17.dp.toPx()

                    edges.forEachIndexed { eIdx, (u, v) ->
                        val a = visibleNodeMap[u] ?: return@forEachIndexed
                        val b = visibleNodeMap[v] ?: return@forEachIndexed
                        val ax = cxCanvas + (a.x - 340f) * sx
                        val ay = cyCanvas + (a.y - 260f) * sy
                        val bx = cxCanvas + (b.x - 340f) * sx
                        val by = cyCanvas + (b.y - 260f) * sy
                        val isPrimary = selectedKey == u || selectedKey == v

                        val mx = (ax + bx) * 0.5f
                        val my = (ay + by) * 0.5f
                        val dx = bx - ax
                        val dy = by - ay
                        val curveSign = if (eIdx % 2 == 0) 1f else -1f
                        val cpx = mx - dy * 0.13f * curveSign
                        val cpy = my + dx * 0.13f * curveSign

                        reusablePath.reset()
                        reusablePath.moveTo(ax, ay)
                        reusablePath.quadraticBezierTo(cpx, cpy, bx, by)
                        drawPath(
                            path = reusablePath,
                            color = if (isPrimary) studio.primary.copy(alpha = 0.65f) else studio.border.copy(alpha = 0.24f),
                            style = if (isPrimary) primaryEdgeStroke else secondaryEdgeStroke
                        )

                        if (isPrimary) {
                            val fromX = if (selectedKey == u) ax else bx
                            val fromY = if (selectedKey == u) ay else by
                            val toX = if (selectedKey == u) bx else ax
                            val toY = if (selectedKey == u) by else ay
                            val t = (synapsePhase + (eIdx % 7) * 0.14f) % 1f
                            val omt = 1f - t
                            val pxPulse = omt * omt * fromX + 2f * omt * t * cpx + t * t * toX
                            val pyPulse = omt * omt * fromY + 2f * omt * t * cpy + t * t * toY
                            drawCircle(
                                color = studio.gold.copy(alpha = (1f - t) * 0.42f),
                                radius = pulseOuterR,
                                center = Offset(pxPulse, pyPulse)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = (1f - t) * 0.90f),
                                radius = pulseInnerR,
                                center = Offset(pxPulse, pyPulse)
                            )
                        }
                    }

                    visibleNodes.forEachIndexed { idx, n ->
                        val px = cxCanvas + (n.x - 340f) * sx
                        val py = cyCanvas + (n.y - 260f) * sy
                        val isHub = n.key == selectedKey
                        val isRing1 = n.key in ring1Keys
                        val fill = when {
                            isHub -> studio.gold
                            isRing1 -> accentCycle[idx % accentCycle.size]
                            else -> studio.inkMuted.copy(alpha = 0.55f)
                        }
                        val freqBoost = (n.linkedQuestionIds.size.coerceAtMost(40) / 10f)
                        val r = ((if (isHub) nodeRadius + 10f else if (isRing1) nodeRadius + 2f + freqBoost else nodeRadius - 3f)).dp.toPx() * 0.72f

                        if (isHub) {
                            drawCircle(
                                color = studio.gold.copy(alpha = 0.16f + breath * 0.08f),
                                radius = r * (2.2f + breath * 0.5f),
                                center = Offset(px, py)
                            )
                            drawCircle(
                                color = studio.gold.copy(alpha = 0.30f + breath * 0.22f),
                                radius = r * (1.6f + breath * 0.3f),
                                center = Offset(px, py),
                                style = hubRingStroke
                            )
                            if (tapRipple < 0.99f) {
                                drawCircle(
                                    color = studio.primary.copy(alpha = (1f - tapRipple) * 0.72f),
                                    radius = r * (1.2f + tapRipple * 3.5f),
                                    center = Offset(px, py),
                                    style = rippleStroke
                                )
                            }
                        } else if (isRing1) {
                            drawCircle(fill.copy(alpha = 0.15f), radius = r * 1.6f, center = Offset(px, py))
                        }

                        drawCircle(fill, radius = r, center = Offset(px, py))
                        drawCircle(studio.rail, radius = r * 0.42f, center = Offset(px, py))

                        if (showLabels && (isHub || isRing1 || zoomScale >= 1.15f)) {
                            val countSuffix = if (n.linkedQuestionIds.isNotEmpty()) " · ${n.linkedQuestionIds.size}" else ""
                            val text = n.label.take(18) + countSuffix
                            val tw = labelPaint.measureText(text)
                            val rxLeft = px + r + 5f
                            val ryTop = py - pillTopOffset
                            reusableRect.set(rxLeft, ryTop, rxLeft + tw + padH * 2f, ryTop + pillHeight)
                            drawContext.canvas.nativeCanvas.drawRoundRect(reusableRect, pillCorner, pillCorner, pillBgPaint)
                            if (isHub) {
                                drawContext.canvas.nativeCanvas.drawRoundRect(reusableRect, pillCorner, pillCorner, pillBorderPaint)
                            }
                            drawContext.canvas.nativeCanvas.drawText(
                                text,
                                rxLeft + padH,
                                py + padV,
                                labelPaint
                            )
                        }
                    }
                    if (unusedTick < 0) Unit
                }

                if (isBuildingGraph) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(studio.rail.copy(alpha = 0.75f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = studio.primary, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                            Text(
                                text = "SYNTHESIZING CLINICAL GRAPH…",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = studio.primary
                            )
                        }
                    }
                }

                // Floating Bottom-Left Zoom HUD (Matches Stitch Screen)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = studio.card.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, studio.border.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(1.8f) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.Add, contentDescription = "Zoom In", tint = studio.ink, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.65f) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Zoom Out", tint = studio.ink, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "${(zoomScale * 100).toInt()}%",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            color = studio.inkMuted,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(onClick = { zoomScale = 1f; resetCounter++ }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.CenterFocusStrong, contentDescription = "Recenter", tint = studio.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Right-Side Stitch Concept Inspector Panel
        val inspectorPane: @Composable (Modifier) -> Unit = { mod ->
            Surface(
                modifier = mod,
                shape = RoundedCornerShape(16.dp),
                color = studio.card,
                border = BorderStroke(1.dp, studio.border.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(studio.primary))
                                Text("INSPECTED CONCEPT NODE", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = studio.primary, fontWeight = FontWeight.Bold)
                            }
                            Surface(shape = RoundedCornerShape(6.dp), color = studio.gold.copy(alpha = 0.16f)) {
                                Text("HIGH YIELD", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = studio.gold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                            }
                        }

                        Text(
                            text = selectedNode.label,
                            fontFamily = NewsreaderFamily,
                            fontSize = 25.sp,
                            lineHeight = 31.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = studio.ink
                        )

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = studio.primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = brief.category,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = studio.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        // Pathophysiologic Axis Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = studio.cardAlt,
                            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Outlined.Bolt, contentDescription = null, tint = studio.primary, modifier = Modifier.size(14.dp))
                                    Text("PATHOPHYSIOLOGIC AXIS", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = studio.primary)
                                }
                                Text(brief.axis, style = MaterialTheme.typography.bodySmall, lineHeight = 20.sp, color = studio.ink)
                            }
                        }

                        // High-Yield Board Pearl Card
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = studio.gold.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, studio.gold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Outlined.StarOutline, contentDescription = null, tint = studio.gold, modifier = Modifier.size(14.dp))
                                    Text("HIGH-YIELD BOARD PEARL", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = studio.gold)
                                }
                                Text(brief.pearl, style = MaterialTheme.typography.bodySmall, lineHeight = 20.sp, color = studio.ink)
                            }
                        }

                        // Connected Kinetic Differentials
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("CONNECTED DIFFERENTIALS", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = studio.inkMuted)
                            Text("${selectedNeighbors.size} Linked", fontFamily = JetBrainsMonoFamily, fontSize = 9.5.sp, color = studio.emerald)
                        }
                        selectedNeighbors.forEach { nb ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedKey = nb.key },
                                shape = RoundedCornerShape(11.dp),
                                color = studio.cardAlt,
                                border = BorderStroke(1.dp, studio.border.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(if (nb.isDisease) studio.primary else studio.emerald))
                                        Text(nb.label, style = MaterialTheme.typography.titleSmall, color = studio.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text("${nb.linkedQuestionIds.size} MCQs", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.inkMuted)
                                }
                            }
                        }

                        // Subtle Native Canvas ECG Waveform Accent for Cardiac / Electrolyte Nodes
                        if (brief.showEcg) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = studio.rail,
                                border = BorderStroke(1.dp, studio.gold.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("LEAD V2 ECG WAVEFORM REFERENCE", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = studio.gold)
                                    Canvas(modifier = Modifier.fillMaxWidth().height(40.dp)) {
                                        val mid = size.height * 0.68f
                                        val w = size.width
                                        val path = Path().apply {
                                            moveTo(0f, mid)
                                            lineTo(w * 0.18f, mid)
                                            lineTo(w * 0.23f, mid - 5.dp.toPx())
                                            lineTo(w * 0.28f, mid)
                                            lineTo(w * 0.35f, mid)
                                            lineTo(w * 0.38f, mid + 6.dp.toPx())
                                            lineTo(w * 0.42f, mid - 20.dp.toPx())
                                            lineTo(w * 0.46f, mid + 8.dp.toPx())
                                            lineTo(w * 0.50f, mid)
                                            lineTo(w * 0.60f, mid - 22.dp.toPx()) // Tall tented T-wave
                                            lineTo(w * 0.70f, mid)
                                            lineTo(w, mid)
                                        }
                                        drawPath(path, color = studio.gold, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Inspector Action Buttons
                    HorizontalDivider(color = studio.border.copy(alpha = 0.35f))
                    val clusterQuestionIds = remember(selectedNode.key, selectedNeighbors) {
                        buildList {
                            addAll(selectedNode.linkedQuestionIds)
                            selectedNeighbors.forEach { nb -> addAll(nb.linkedQuestionIds) }
                        }.distinct().take(60)
                    }
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onLaunchConceptMcqs(selectedNode.label, selectedNode.linkedQuestionIds) },
                            enabled = selectedNode.linkedQuestionIds.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (selectedNode.linkedQuestionIds.isNotEmpty())
                                    "Drill ${selectedNode.label} (${selectedNode.linkedQuestionIds.size})"
                                else "Import QBank to Drill MCQs",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (clusterQuestionIds.size > selectedNode.linkedQuestionIds.size) {
                            OutlinedButton(
                                onClick = { onLaunchConceptMcqs("${selectedNode.label} Cluster", clusterQuestionIds) },
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, studio.gold.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Hub, contentDescription = null, modifier = Modifier.size(15.dp), tint = studio.gold)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Drill Entire Cluster (${clusterQuestionIds.size} MCQs)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = studio.gold
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { onPushConceptToFlashcard(selectedNode.label, brief.pearl) },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(15.dp), tint = studio.primary)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Push Pearl to FSRS (${selectedNode.linkedCardCount} linked)",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = studio.ink
                            )
                        }
                    }
                }
            }
        }

        if (isTablet) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                graphCanvasPane(Modifier.weight(1f).fillMaxHeight())
                inspectorPane(Modifier.width(356.dp).fillMaxHeight())
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                graphCanvasPane(Modifier.weight(1f).fillMaxWidth())
                inspectorPane(Modifier.weight(0.95f).fillMaxWidth())
            }
        }
    }
}

// -----------------------------------------------------------------------------
// 3. CUSTOM EXAM & REVISION BLOCK BUILDER
// -----------------------------------------------------------------------------
@Composable
private fun CustomBlockBuilderPane(
    subjectAggregates: List<SubjectAggregateRow>,
    onCountCustomBlock: suspend (subjectFilter: String, instFilter: String, vaultFilter: String, statusFilter: String) -> Int,
    onLaunchFiltered: (title: String, subjectFilter: String, instFilter: String, vaultFilter: String, statusFilter: String, limit: Int, timed: Boolean) -> Unit
) {
    val studio = LocalStudioColors.current
    val institutes = remember(subjectAggregates) {
        listOf("all") + subjectAggregates.map { it.institute }.distinct().sorted()
    }

    var inst by remember { mutableStateOf("all") }
    var vault by remember { mutableStateOf("all") }
    var status by remember { mutableStateOf("all") }
    var count by remember { mutableIntStateOf(25) }
    var timed by remember { mutableStateOf(false) }
    var selectedSubject by remember { mutableStateOf("all") }
    var matchingCount by remember { mutableIntStateOf(0) }

    val sqlStatus = when (status) {
        "unattempted" -> "unseen"
        "wrong" -> "incorrect"
        else -> status
    }

    LaunchedEffect(subjectAggregates, inst, vault, sqlStatus, selectedSubject) {
        matchingCount = onCountCustomBlock(selectedSubject, inst, vault, sqlStatus)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = studio.card,
            border = BorderStroke(1.dp, studio.border.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Custom Exam & Revision Block Builder", fontFamily = NewsreaderFamily, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = studio.ink)
                Text(
                    "Mix questions across institutes, subjects, vaults, or error tags — launch in Tutor or Timed (+4/-1) INI-CET simulation mode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = studio.inkMuted
                )

                Text("INSTITUTE", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    institutes.forEach { i ->
                        FilterChip(selected = inst == i, onClick = { inst = i }, label = { Text(if (i == "all") "All Institutes" else i) })
                    }
                }

                Text("VAULT", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all" to "All Vaults", "qbank" to "QBank", "pyq" to "PYQ Vault", "exam" to "GT / SWT").forEach { (k, l) ->
                        FilterChip(selected = vault == k, onClick = { vault = k }, label = { Text(l) })
                    }
                }

                Text("QUESTION POOL", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "all" to "All Matching",
                        "unattempted" to "Unattempted",
                        "wrong" to "Incorrect",
                        "bookmarked" to "Bookmarked",
                        "due" to "Due Today"
                    ).forEach { (k, l) ->
                        FilterChip(selected = status == k, onClick = { status = k }, label = { Text(l) })
                    }
                }

                Text("BLOCK SIZE & MODE", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 25, 50, 100, 200).forEach { n ->
                        FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n Qs") })
                    }
                    FilterChip(selected = !timed, onClick = { timed = false }, label = { Text("Tutor Mode") })
                    FilterChip(selected = timed, onClick = { timed = true }, label = { Text("Timed (+4/-1)") })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val subLabel = if (selectedSubject == "all") "ALL 19 SUBJECTS" else (CurriculumCatalog.SUBJECT_BY_ID[selectedSubject]?.name?.uppercase() ?: selectedSubject.uppercase())
                    Text("SUBJECT FILTER · $subLabel", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.primary)
                    TextButton(onClick = { selectedSubject = "all" }) { Text("All Subjects") }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CurriculumCatalog.SUBJECTS.chunked(4).forEach { rowSubs ->
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowSubs.forEach { s ->
                                val on = selectedSubject == s.id
                                FilterChip(
                                    selected = on,
                                    onClick = {
                                        selectedSubject = if (on) "all" else s.id
                                    },
                                    label = { Text(s.name) }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = studio.border.copy(alpha = 0.4f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$matchingCount matching Qs",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = studio.primary,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Button(
                        onClick = {
                            val blockSize = minOf(count, matchingCount).coerceAtLeast(1)
                            onLaunchFiltered(
                                "Custom Block ($blockSize Qs)",
                                selectedSubject,
                                inst,
                                vault,
                                sqlStatus,
                                count,
                                timed
                            )
                        },
                        enabled = matchingCount > 0,
                        modifier = Modifier.testTag("builder_launch_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Launch Block", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
