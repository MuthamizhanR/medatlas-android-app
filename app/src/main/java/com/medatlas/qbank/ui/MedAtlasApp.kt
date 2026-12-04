package com.medatlas.qbank.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.medatlas.qbank.data.CoreBtrVideo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.medatlas.qbank.R
import com.medatlas.qbank.ui.components.BuzzwordCrossLinkDialog
import com.medatlas.qbank.ui.components.FocusForestDialog
import com.medatlas.qbank.ui.components.GlobalCommandSearchDialog
import com.medatlas.qbank.ui.components.ImageLightboxOverlay
import com.medatlas.qbank.ui.components.ImportFilesDialog
import com.medatlas.qbank.ui.screens.AtlasScreen
import com.medatlas.qbank.ui.screens.FlashcardsScreen
import com.medatlas.qbank.ui.screens.MediaScreen
import com.medatlas.qbank.ui.screens.StudyScreen
import com.medatlas.qbank.ui.screens.ToolSection
import com.medatlas.qbank.ui.screens.ToolsHubScreen
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.StitchContainer
import com.medatlas.qbank.ui.theme.StitchEmerald
import com.medatlas.qbank.ui.theme.StitchHigh
import com.medatlas.qbank.ui.theme.StitchLow
import com.medatlas.qbank.ui.theme.StitchLowest
import com.medatlas.qbank.ui.theme.StitchMintCore
import com.medatlas.qbank.ui.theme.StitchOnPrimary
import com.medatlas.qbank.ui.theme.StitchOnSurface
import com.medatlas.qbank.ui.theme.StitchOnSurfaceVariant
import com.medatlas.qbank.ui.theme.StitchOutlineVariant
import com.medatlas.qbank.ui.theme.StitchPrimaryGlow
import com.medatlas.qbank.ui.theme.StitchSurface
import com.medatlas.qbank.viewmodel.BackgroundTransferState
import com.medatlas.qbank.viewmodel.MedAtlasViewModel
import com.medatlas.qbank.viewmodel.PdfStudioViewModel

enum class PrimaryTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ATLAS("atlas", "Atlas", Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
    STUDY("study", "Study", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    CARDS("cards", "Cards", Icons.Filled.Style, Icons.Outlined.Style),
    MEDIA("media", "Media", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircleOutline),
    TOOLS("tools", "Tools", Icons.Filled.AutoAwesomeMosaic, Icons.Outlined.AutoAwesomeMosaic)
}

@Composable
fun MedAtlasApp(
    onEnterPip: () -> Unit,
    vm: MedAtlasViewModel = viewModel(),
    pdfVm: PdfStudioViewModel = viewModel()
) {
    val modules by vm.modules.collectAsStateWithLifecycle()
    val totalQuestionCount by vm.totalQuestionCount.collectAsStateWithLifecycle()
    val subjectAggregates by vm.subjectAggregates.collectAsStateWithLifecycle()
    val subjectProgressAggregates by vm.subjectProgressAggregates.collectAsStateWithLifecycle()
    val activeSubjectChapters by vm.activeSubjectChapters.collectAsStateWithLifecycle()
    val activeSessionQuestions by vm.activeSessionQuestions.collectAsStateWithLifecycle()
    val progressList by vm.progressList.collectAsStateWithLifecycle()
    val flashcards by vm.flashcards.collectAsStateWithLifecycle()
    val articles by vm.articles.collectAsStateWithLifecycle()
    val videoNotes by vm.videoNotes.collectAsStateWithLifecycle()
    val customVideos by vm.customVideos.collectAsStateWithLifecycle()
    val focusSessions by vm.focusSessions.collectAsStateWithLifecycle()
    val transfer by vm.transfer.collectAsStateWithLifecycle()
    val study by vm.study.collectAsStateWithLifecycle()
    val focus by vm.focus.collectAsStateWithLifecycle()
    val storageStats by vm.storageStats.collectAsStateWithLifecycle()
    val activeVideo by vm.activeVideo.collectAsStateWithLifecycle()
    val buzzSheet by vm.buzzSheet.collectAsStateWithLifecycle()
    val lightboxUrl by vm.lightboxUrl.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val downloadHistory by vm.downloadHistory.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(PrimaryTab.ATLAS) }
    var mediaSection by remember { mutableStateOf("videos") } // "videos" or "pdf"
    var activeTool by remember { mutableStateOf(ToolSection.HUB) }

    var showFocusDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    // Deterministic LIFO Back Navigation across every secondary screen, tool & overlay
    BackHandler(
        enabled = lightboxUrl != null ||
            buzzSheet != null ||
            showFocusDialog ||
            showSearchDialog ||
            showImportDialog ||
            (activeTab == PrimaryTab.TOOLS && activeTool != ToolSection.HUB) ||
            activeTab != PrimaryTab.ATLAS
    ) {
        when {
            lightboxUrl != null -> vm.closeImageLightbox()
            buzzSheet != null -> vm.closeBuzzword()
            showImportDialog -> showImportDialog = false
            showSearchDialog -> showSearchDialog = false
            showFocusDialog -> showFocusDialog = false
            activeTab == PrimaryTab.TOOLS && activeTool != ToolSection.HUB -> activeTool = ToolSection.HUB
            activeTab != PrimaryTab.ATLAS -> activeTab = PrimaryTab.ATLAS
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(StitchSurface)
    ) {
        val isTablet = maxWidth >= 600.dp
        val isExpandedTablet = maxWidth >= 840.dp

        Scaffold(
            containerColor = StitchSurface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                MedAtlasTopCommandBar(
                    isTablet = isTablet,
                    activeTab = activeTab,
                    activeTool = activeTool,
                    questionCount = totalQuestionCount,
                    focusRunning = focus.isRunning,
                    focusRemainingSec = focus.remainingSec,
                    transfer = transfer,
                    onGoHome = { activeTab = PrimaryTab.ATLAS },
                    onOpenSearch = { showSearchDialog = true },
                    onOpenFocus = { showFocusDialog = true },
                    onOpenImport = { showImportDialog = true }
                )
            },
            bottomBar = {
                if (!isTablet) {
                    Column(modifier = Modifier.background(StitchLowest)) {
                        HorizontalDivider(color = StitchOutlineVariant.copy(alpha = 0.35f))
                        NavigationBar(
                            containerColor = StitchLowest,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            PrimaryTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab == PrimaryTab.TOOLS && activeTab == PrimaryTab.TOOLS) {
                                            activeTool = ToolSection.HUB
                                        }
                                        activeTab = tab
                                    },
                                    modifier = Modifier.testTag("nav_bar_${tab.route}"),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = StitchPrimaryGlow,
                                        selectedTextColor = StitchPrimaryGlow,
                                        indicatorColor = StitchPrimaryGlow.copy(alpha = 0.14f),
                                        unselectedIconColor = StitchOnSurfaceVariant.copy(alpha = 0.72f),
                                        unselectedTextColor = StitchOnSurfaceVariant.copy(alpha = 0.72f)
                                    )
                                )
                            }
                        }
                    }
                } else if (isExpandedTablet) {
                    TabletTelemetryFooter(
                        questionCount = totalQuestionCount,
                        cardCount = flashcards.size,
                        storageMb = storageStats.totalDataMb
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTablet) {
                    StitchStudioNavigationRail(
                        activeTab = activeTab,
                        focusRunning = focus.isRunning,
                        focusRemainingSec = focus.remainingSec,
                        onSelectTab = { tab ->
                            if (tab == PrimaryTab.TOOLS && activeTab == PrimaryTab.TOOLS) {
                                activeTool = ToolSection.HUB
                            }
                            activeTab = tab
                        },
                        onOpenFocus = { showFocusDialog = true },
                        onOpenVault = {
                            activeTool = ToolSection.LIBRARY
                            activeTab = PrimaryTab.TOOLS
                        }
                    )
                    Box(
                        Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(StitchOutlineVariant.copy(alpha = 0.35f))
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "primary_tab_transition"
                    ) { currentTab ->
                    when (currentTab) {
                        PrimaryTab.ATLAS -> AtlasScreen(
                            isTablet = isTablet,
                            study = study,
                            modules = modules,
                            totalQuestionCount = totalQuestionCount,
                            subjectAggregates = subjectAggregates,
                            subjectProgressAggregates = subjectProgressAggregates,
                            progressList = progressList,
                            flashcards = flashcards,
                            focusSessions = focusSessions,
                            onOpenSubject = { subId ->
                                vm.openSubjectInStudy(subId)
                                activeTab = PrimaryTab.STUDY
                            },
                            onResumeStudy = { activeTab = PrimaryTab.STUDY },
                            onOpenImport = { showImportDialog = true },
                            onNavigateCards = { activeTab = PrimaryTab.CARDS },
                            onNavigateVideos = { mediaSection = "videos"; activeTab = PrimaryTab.MEDIA },
                            onNavigatePdf = { mediaSection = "pdf"; activeTab = PrimaryTab.MEDIA },
                            onNavigateArticles = { activeTool = ToolSection.ARTICLES; activeTab = PrimaryTab.TOOLS },
                            onNavigateBuilder = { activeTool = ToolSection.BUILDER; activeTab = PrimaryTab.TOOLS },
                            onNavigateGraph = { activeTool = ToolSection.GRAPH; activeTab = PrimaryTab.TOOLS },
                            onNavigateLibrary = { activeTool = ToolSection.LIBRARY; activeTab = PrimaryTab.TOOLS }
                        )

                        PrimaryTab.STUDY -> StudyScreen(
                            isTablet = isTablet,
                            study = study,
                            subjectChapters = activeSubjectChapters,
                            sessionQuestionMap = activeSessionQuestions,
                            progressList = progressList,
                            flashcards = flashcards,
                            onSelectSubject = { vm.openSubjectInStudy(it) },
                            onSelectChapterById = { s, c, t, sub -> vm.openChapterById(s, c, t, sub) },
                            onSelectIndex = { vm.setStudyIndex(it) },
                            onAnswerQuestion = { q, opt -> vm.answerQuestion(q, opt) },
                            onRetryQuestion = { vm.retryQuestion(it) },
                            onSendToFlashcard = { vm.sendQuestionToFlashcard(it) },
                            onToggleBookmark = { vm.toggleBookmark(it) },
                            onSetErrorTag = { qid, tag -> vm.setErrorTag(qid, tag) },
                            onSetTimedMode = { vm.setTimedMode(it) },
                            onSubmitExam = { vm.submitTimedExam() },
                            onToggleRapid = { vm.toggleRapidRevision() },
                            onToggleBuzzLinks = { vm.toggleBuzzLinks() },
                            onOpenBuzzword = { vm.openBuzzword(it) },
                            onOpenImage = { vm.openImageLightbox(it) },
                            onOpenImport = { showImportDialog = true },
                            onOpenVideoUrl = { title, url ->
                                vm.selectVideo(
                                    CoreBtrVideo(
                                        id = "qvid_${url.hashCode()}",
                                        title = title,
                                        blockId = "",
                                        subject = "QBank Explanation",
                                        driveId = "",
                                        size = "Explanation",
                                        customUrl = url
                                    )
                                )
                                mediaSection = "videos"
                                activeTab = PrimaryTab.MEDIA
                            }
                        )

                        PrimaryTab.CARDS -> FlashcardsScreen(
                            isTablet = isTablet,
                            flashcards = flashcards,
                            onRateCard = { card, grade -> vm.rateFlashcard(card, grade) },
                            onAddCard = { deck, sub, front, back -> vm.addFlashcard(deck, sub, front, back) },
                            onDeleteCard = { vm.deleteFlashcard(it) },
                            onResetDeck = { vm.resetFlashcardDeck(it) },
                            onOpenImport = { showImportDialog = true }
                        )

                        PrimaryTab.MEDIA -> MediaScreen(
                            isTablet = isTablet,
                            initialSection = mediaSection,
                            activeVideo = activeVideo,
                            customVideos = customVideos,
                            videoNotes = videoNotes,
                            pdfViewModel = pdfVm,
                            onSelectVideo = { vm.selectVideo(it) },
                            onAddCustomVideo = { t, s, u -> vm.addCustomVideo(t, s, u) },
                            onSaveVideoNote = { id, text -> vm.saveVideoNote(id, text) },
                            onAddVideoBookmark = { id, ts, lbl -> vm.addVideoBookmark(id, ts, lbl) },
                            onDownloadVideo = { vm.downloadVideoOffline(it) },
                            onEnterPip = onEnterPip,
                            onRecordLog = { vm.recordTransferLog(it) },
                            onToast = { vm.showToast(it) }
                        )

                        PrimaryTab.TOOLS -> ToolsHubScreen(
                            isTablet = isTablet,
                            activeTool = activeTool,
                            onSelectTool = { activeTool = it },
                            totalQuestionCount = totalQuestionCount,
                            subjectAggregates = subjectAggregates,
                            subjectProgressAggregates = subjectProgressAggregates,
                            progressList = progressList,
                            flashcards = flashcards,
                            articles = articles,
                            modules = modules,
                            storageStats = storageStats,
                            downloadHistory = downloadHistory,
                            onLoadBuzzwords = { vm.loadBuzzwordProjectionsAsync() },
                            onCountCustomBlock = { s, i, v, st -> vm.countCustomBlockAsync(s, i, v, st) },
                            onLaunchCustomBlockFiltered = { title, s, i, v, st, lim, timed ->
                                vm.launchCustomBlockFiltered(title, s, i, v, st, lim, timed) {
                                    activeTab = PrimaryTab.STUDY
                                }
                            },
                            onDrillWeakest = { subId ->
                                vm.launchWeakestDrill(subId) { activeTab = PrimaryTab.STUDY }
                            },
                            onFetchArticle = { vm.fetchArticleFromUrl(it) },
                            onPasteArticle = { t, u, b -> vm.savePastedArticle(t, u, b) },
                            onTogglePinArticle = { vm.toggleArticlePin(it) },
                            onDeleteArticle = { vm.deleteArticle(it) },
                            onCreateCardFromArticle = { f, b -> vm.addFlashcard("Medical Articles", "medicine", f, b) },
                            onPushConceptToFlashcard = { label, pearl -> vm.pushConceptToFlashcard(label, pearl) },
                            onLaunchCustomBlock = { title, ids, timed ->
                                vm.launchCustomBlock(title, ids, timed)
                                activeTab = PrimaryTab.STUDY
                            },
                            onOpenSubjectInStudy = { subId ->
                                vm.openSubjectInStudy(subId)
                                activeTab = PrimaryTab.STUDY
                            },
                            onOpenBuzzword = { vm.openBuzzword(it) },
                            onOpenImport = { showImportDialog = true },
                            onUpdateModuleMeta = { id, t, i, s, v -> vm.updateModuleMetadata(id, t, i, s, v) },
                            onDeleteModule = { vm.deleteModule(it) },
                            onDeduplicate = { vm.deduplicateQuestions() },
                            onExportVault = { uri, pin -> vm.exportEncryptedVault(uri, pin) },
                            onRestoreVault = { uri, pin -> vm.restoreEncryptedVault(uri, pin) },
                            onOptimizeMemory = { vm.optimizeMemoryCache() },
                            onResetProgress = { vm.resetProgressOnly() },
                            onWipeAll = { vm.wipeAllImportedData() }
                        )
                    }
                    }

                    // Non-Blocking Background Transfer Progress Pill (with Cancel button & bottom clearance)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = transfer.active,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 72.dp, start = 16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = StitchLow,
                            border = BorderStroke(1.dp, StitchPrimaryGlow.copy(alpha = 0.55f)),
                            shadowElevation = 10.dp,
                            modifier = Modifier.widthIn(min = 240.dp, max = 300.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        transfer.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StitchOnSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${(transfer.progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StitchPrimaryGlow,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Cancel",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFF6B6B),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { vm.cancelActiveImport() }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    transfer.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StitchOnSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                LinearProgressIndicator(
                                    progress = { transfer.progress.coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = StitchPrimaryGlow,
                                    trackColor = StitchHigh
                                )
                            }
                        }
                    }
                }
            }
        }

        // Global Overlays
        if (showFocusDialog) {
            FocusForestDialog(
                focus = focus,
                sessions = focusSessions,
                onDismiss = { showFocusDialog = false },
                onSetDuration = { vm.setFocusDuration(it) },
                onSetSpecies = { vm.setFocusSpecies(it) },
                onSetSound = { vm.setAmbientSound(it) },
                onToggleTimer = { vm.toggleFocusTimer() }
            )
        }

        if (showSearchDialog) {
            GlobalCommandSearchDialog(
                flashcards = flashcards,
                onSearchQuestions = { vm.searchQuestionsAsync(it) },
                onDismiss = { showSearchDialog = false },
                onOpenQuestion = { q -> vm.openSingleQuestion(q); activeTab = PrimaryTab.STUDY },
                onOpenBuzzword = { vm.openBuzzword(it) },
                onJumpCards = { activeTab = PrimaryTab.CARDS },
                onJumpPdf = { mediaSection = "pdf"; activeTab = PrimaryTab.MEDIA },
                onJumpVideos = { mediaSection = "videos"; activeTab = PrimaryTab.MEDIA },
                onOpenFocus = { showFocusDialog = true },
                onOpenImport = { showImportDialog = true },
                onEnterPip = onEnterPip
            )
        }

        if (showImportDialog) {
            ImportFilesDialog(
                onDismiss = { showImportDialog = false },
                onImportUris = { uris, i, s, v -> vm.importFilesInBackground(uris, i, s, v) },
                onImportPaste = { t, b, i, s, v -> vm.importPastedContent(t, b, i, s, v) }
            )
        }

        buzzSheet?.let { bs ->
            BuzzwordCrossLinkDialog(
                state = bs,
                flashcards = flashcards,
                onLoadQuestions = { ids -> vm.loadQuestionsByIdsAsync(ids) },
                onDismiss = { vm.closeBuzzword() },
                onPracticeMcqs = { title, ids ->
                    vm.launchCustomBlock(title, ids, false)
                    activeTab = PrimaryTab.STUDY
                },
                onOpenQuestion = { q ->
                    vm.openSingleQuestion(q)
                    activeTab = PrimaryTab.STUDY
                }
            )
        }

        lightboxUrl?.let { url ->
            ImageLightboxOverlay(url = url, onDismiss = { vm.closeImageLightbox() })
        }
    }
}

@Composable
private fun StitchStudioNavigationRail(
    activeTab: PrimaryTab,
    focusRunning: Boolean,
    focusRemainingSec: Int,
    onSelectTab: (PrimaryTab) -> Unit,
    onOpenFocus: () -> Unit,
    onOpenVault: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(88.dp)
            .fillMaxHeight()
            .background(StitchLowest)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Stitch Brand Mark
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF040A16),
                border = BorderStroke(1.dp, StitchPrimaryGlow.copy(alpha = 0.35f)),
                modifier = Modifier
                    .size(46.dp)
                    .clickable { onSelectTab(PrimaryTab.ATLAS) }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_medatlas_brand),
                    contentDescription = "MedAtlas OS",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                text = "MEDATLAS",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 8.5.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Bold,
                color = StitchPrimaryGlow
            )

            Spacer(Modifier.height(6.dp))

            PrimaryTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("nav_rail_${tab.route}")
                        .clickable { onSelectTab(tab) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) StitchMintCore else Color.Transparent
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(4.dp)
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = if (selected) StitchOnPrimary else StitchOnSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label.uppercase(),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) StitchOnPrimary else StitchOnSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Bottom Rail Telemetry Dock (Live Focus Pill + Vault Shield + Offline Badge)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val m = focusRemainingSec / 60
            val s = focusRemainingSec % 60
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rail_focus_pill")
                    .clickable(onClick = onOpenFocus),
                shape = RoundedCornerShape(10.dp),
                color = if (focusRunning) StitchEmerald.copy(alpha = 0.16f) else StitchLow,
                border = BorderStroke(
                    1.dp,
                    if (focusRunning) StitchEmerald.copy(alpha = 0.55f) else StitchOutlineVariant.copy(alpha = 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Forest,
                        contentDescription = "Focus Forest",
                        tint = StitchEmerald,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "%02d:%02d".format(m, s),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (focusRunning) StitchEmerald else StitchOnSurface
                    )
                }
            }

            IconButton(
                onClick = onOpenVault,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("rail_vault_button")
            ) {
                Icon(
                    Icons.Outlined.Shield,
                    contentDescription = "Library & AES-256 Vault",
                    tint = StitchOnSurfaceVariant.copy(alpha = 0.78f),
                    modifier = Modifier.size(20.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = StitchLow,
                border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = StitchEmerald,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "100%",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = StitchEmerald
                        )
                    }
                    Text(
                        text = "OFFLINE",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 7.5.sp,
                        color = StitchOnSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MedAtlasTopCommandBar(
    isTablet: Boolean,
    activeTab: PrimaryTab,
    activeTool: ToolSection,
    questionCount: Int,
    focusRunning: Boolean,
    focusRemainingSec: Int,
    transfer: BackgroundTransferState,
    onGoHome: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenImport: () -> Unit
) {
    Surface(
        color = StitchLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Brand / Breadcrumb
                Row(
                    modifier = Modifier.clickable(onClick = onGoHome),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    if (!isTablet) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = Color(0xFF040A16),
                            border = BorderStroke(1.dp, StitchPrimaryGlow.copy(alpha = 0.4f)),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_medatlas_brand),
                                contentDescription = "MedAtlas OS",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isTablet) "MedAtlas" else "MEDATLAS",
                            fontFamily = if (isTablet) NewsreaderFamily else JetBrainsMonoFamily,
                            fontSize = if (isTablet) 20.sp else 14.sp,
                            letterSpacing = if (isTablet) 0.sp else 1.1.sp,
                            color = StitchOnSurface,
                            fontWeight = FontWeight.Bold
                        )
                        if (isTablet) {
                            Text(
                                text = "/",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StitchOutlineVariant
                            )
                            val crumb = if (activeTab == PrimaryTab.TOOLS && activeTool != ToolSection.HUB) {
                                activeTool.label
                            } else {
                                activeTab.label
                            }
                            Text(
                                text = crumb,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 13.sp,
                                color = StitchPrimaryGlow,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = StitchPrimaryGlow.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, StitchPrimaryGlow.copy(alpha = 0.32f))
                            ) {
                                Text(
                                    text = "OS",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StitchPrimaryGlow,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }

                    if (isTablet) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = StitchEmerald.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, StitchEmerald.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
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
                                    text = "100% Offline · $questionCount Qs",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp,
                                    color = StitchEmerald,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Center Command Search Bar on Tablets
                if (isTablet) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 18.dp)
                            .widthIn(max = 420.dp)
                            .height(38.dp)
                            .testTag("topbar_search_button")
                            .clickable(onClick = onOpenSearch),
                        shape = RoundedCornerShape(10.dp),
                        color = StitchLow,
                        border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Outlined.Search,
                                    contentDescription = "Search",
                                    tint = StitchOnSurfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Search MCQs, FSRS cards, buzzwords…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StitchOnSurfaceVariant.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = StitchHigh
                            ) {
                                Text(
                                    text = "⌘K",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = StitchOnSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Right Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (transfer.active && isTablet) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = StitchPrimaryGlow.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StitchPrimaryGlow.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${transfer.title} ${(transfer.progress * 100).toInt()}%",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = StitchPrimaryGlow,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                maxLines = 1
                            )
                        }
                    }

                    // Focus Forest Live Pill
                    Surface(
                        modifier = Modifier
                            .testTag("topbar_focus_pill")
                            .clickable(onClick = onOpenFocus),
                        shape = RoundedCornerShape(999.dp),
                        color = if (focusRunning) StitchEmerald.copy(alpha = 0.18f) else StitchLow,
                        border = BorderStroke(
                            1.dp,
                            if (focusRunning) StitchEmerald else StitchOutlineVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Forest,
                                contentDescription = "Focus Forest",
                                tint = StitchEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            val m = focusRemainingSec / 60
                            val s = focusRemainingSec % 60
                            Text(
                                text = "%02d:%02d".format(m, s),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (focusRunning) StitchEmerald else StitchOnSurface
                            )
                        }
                    }

                    if (!isTablet) {
                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("topbar_search_button")
                                .clickable(onClick = onOpenSearch),
                            shape = RoundedCornerShape(10.dp),
                            color = StitchLow,
                            border = BorderStroke(1.dp, StitchOutlineVariant.copy(alpha = 0.45f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Search,
                                    contentDescription = "Global Search",
                                    tint = StitchOnSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .height(36.dp)
                            .clip(if (isTablet) RoundedCornerShape(10.dp) else CircleShape)
                            .testTag("topbar_import_button")
                            .clickable(onClick = onOpenImport),
                        color = StitchMintCore
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (isTablet) 12.dp else 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Import Study Files",
                                tint = StitchOnPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            if (isTablet) {
                                Text(
                                    text = "Import",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = StitchOnPrimary
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = StitchOutlineVariant.copy(alpha = 0.35f))
        }
    }
}

@Composable
private fun TabletTelemetryFooter(
    questionCount: Int,
    cardCount: Int,
    storageMb: Double
) {
    Surface(
        color = StitchLowest,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column {
            HorizontalDivider(color = StitchOutlineVariant.copy(alpha = 0.3f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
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
                            text = "ROOM SQLITE [LOCAL]",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            color = StitchOnSurfaceVariant
                        )
                    }
                    Text(
                        text = "$questionCount MCQS · $cardCount FSRS CARDS",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        color = StitchPrimaryGlow
                    )
                    Text(
                        text = "CACHE: ${"%.1f".format(storageMb)} MB · 0ms LATENCY",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        color = StitchOnSurfaceVariant.copy(alpha = 0.78f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = StitchEmerald,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "LOCAL STATE IMMUTABLE",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = StitchEmerald
                    )
                }
            }
        }
    }
}
