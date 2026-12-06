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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.ui.components.AppleMusicNowStudyingBar
import com.medatlas.qbank.ui.components.BuzzwordCrossLinkDialog
import com.medatlas.qbank.ui.components.FocusForestDialog
import com.medatlas.qbank.ui.components.GlobalCommandSearchDialog
import com.medatlas.qbank.ui.components.ImageLightboxOverlay
import com.medatlas.qbank.ui.components.ImportFilesDialog
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.medatlas.qbank.ui.components.MedAtlasPulsePrismLogo
import com.medatlas.qbank.ui.components.oxygenSpringPress
import com.medatlas.qbank.ui.screens.AtlasScreen
import com.medatlas.qbank.ui.screens.FlashcardsScreen
import com.medatlas.qbank.ui.screens.JarvisScreen
import com.medatlas.qbank.ui.screens.JarvisSettingsModalDialog
import com.medatlas.qbank.ui.screens.MediaScreen
import com.medatlas.qbank.ui.screens.StudyScreen
import com.medatlas.qbank.ui.screens.ToolSection
import com.medatlas.qbank.ui.screens.ToolsHubScreen
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.MedAtlasTheme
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
    JARVIS("jarvis", "JARVIS", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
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
    val isPaperTheme by vm.isPaperTheme.collectAsStateWithLifecycle()
    val jarvis by vm.jarvis.collectAsStateWithLifecycle()
    val totalQuestionCount by vm.totalQuestionCount.collectAsStateWithLifecycle()
    val focusSessions by vm.focusSessions.collectAsStateWithLifecycle()
    val transfer by vm.transfer.collectAsStateWithLifecycle()
    val focus by vm.focus.collectAsStateWithLifecycle()
    val buzzSheet by vm.buzzSheet.collectAsStateWithLifecycle()
    val lightboxUrl by vm.lightboxUrl.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(PrimaryTab.ATLAS) }
    var mediaSection by remember { mutableStateOf("videos") } // "videos" or "pdf"
    var activeTool by remember { mutableStateOf(ToolSection.HUB) }

    var showFocusDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showJarvisSettings by remember { mutableStateOf(false) }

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
            showJarvisSettings ||
            showFocusDialog ||
            showSearchDialog ||
            showImportDialog ||
            (activeTab == PrimaryTab.TOOLS && activeTool != ToolSection.HUB) ||
            activeTab != PrimaryTab.ATLAS
    ) {
        when {
            lightboxUrl != null -> vm.closeImageLightbox()
            buzzSheet != null -> vm.closeBuzzword()
            showJarvisSettings -> showJarvisSettings = false
            showImportDialog -> showImportDialog = false
            showSearchDialog -> showSearchDialog = false
            showFocusDialog -> showFocusDialog = false
            activeTab == PrimaryTab.TOOLS && activeTool != ToolSection.HUB -> activeTool = ToolSection.HUB
            activeTab != PrimaryTab.ATLAS -> activeTab = PrimaryTab.ATLAS
        }
    }

    MedAtlasTheme(
        isPaperTheme = isPaperTheme,
        accentPreset = jarvis.layout.accentPreset
    ) {
    val studio = LocalStudioColors.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(studio.canvas)
    ) {
        val isTablet = maxWidth >= 600.dp

        Scaffold(
            containerColor = studio.canvas,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                MedAtlasTopCommandBar(
                    isTablet = isTablet,
                    isPaperTheme = isPaperTheme,
                    activeTab = activeTab,
                    activeTool = activeTool,
                    questionCount = totalQuestionCount,
                    jarvisKeysArmed = jarvis.configuredKeyCount,
                    jarvisBusy = jarvis.isBusy,
                    focusRunning = focus.isRunning,
                    focusRemainingSec = focus.remainingSec,
                    transfer = transfer,
                    onGoHome = { activeTab = PrimaryTab.ATLAS },
                    onToggleTheme = { vm.toggleGlobalTheme() },
                    onOpenSettings = { showJarvisSettings = true },
                    onOpenSearch = { showSearchDialog = true },
                    onOpenFocus = { showFocusDialog = true },
                    onOpenImport = { showImportDialog = true }
                )
            },
            bottomBar = {
                if (!isTablet) {
                    val dockShape = RoundedCornerShape(22.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(studio.canvas)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = dockShape,
                            color = studio.card,
                            border = BorderStroke(1.dp, studio.border),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val navHaptics = LocalHapticFeedback.current
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PrimaryTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    val tabInteraction = remember(tab) { MutableInteractionSource() }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .oxygenSpringPress(tabInteraction, pressedScale = 0.93f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (selected) studio.primary.copy(alpha = 0.16f) else Color.Transparent)
                                            .border(
                                                width = if (selected) 0.85.dp else 0.dp,
                                                color = if (selected) studio.primary.copy(alpha = 0.45f) else Color.Transparent,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clickable(
                                                interactionSource = tabInteraction,
                                                indication = null
                                            ) {
                                                navHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (tab == PrimaryTab.TOOLS && activeTab == PrimaryTab.TOOLS) {
                                                    activeTool = ToolSection.HUB
                                                }
                                                activeTab = tab
                                            }
                                            .padding(vertical = 7.dp)
                                            .testTag("nav_bar_${tab.route}"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                            tint = if (selected) studio.primary else studio.inkMuted,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) studio.primary else studio.inkMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                            .width(0.75.dp)
                            .fillMaxHeight()
                            .background(studio.border.copy(alpha = 0.6f))
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(90))
                        },
                        label = "primary_tab_transition"
                    ) { currentTab ->
                    val retention by vm.retention.collectAsStateWithLifecycle()
                    when (currentTab) {
                        PrimaryTab.ATLAS -> {
                            val study by vm.study.collectAsStateWithLifecycle()
                            val modules by vm.modules.collectAsStateWithLifecycle()
                            val totalFlashcardCount by vm.totalFlashcardCount.collectAsStateWithLifecycle()
                            val dueFlashcardCount by vm.dueFlashcardCount.collectAsStateWithLifecycle()
                            val flashcardCountsBySubject by vm.flashcardCountsBySubject.collectAsStateWithLifecycle()
                            val subjectAggregates by vm.subjectAggregates.collectAsStateWithLifecycle()
                            val subjectProgressAggregates by vm.subjectProgressAggregates.collectAsStateWithLifecycle()
                            val activeSessionProgress by vm.activeSessionProgress.collectAsStateWithLifecycle()
                            AtlasScreen(
                                isTablet = isTablet,
                                study = study,
                                modules = modules,
                                totalQuestionCount = totalQuestionCount,
                                totalFlashcardCount = totalFlashcardCount,
                                dueFlashcardCount = dueFlashcardCount,
                                flashcardCountsBySubject = flashcardCountsBySubject,
                                subjectAggregates = subjectAggregates,
                                subjectProgressAggregates = subjectProgressAggregates,
                                activeSessionProgress = activeSessionProgress,
                                focusSessions = focusSessions,
                                retention = retention,
                                jarvis = jarvis,
                                onOpenJarvis = { activeTab = PrimaryTab.JARVIS },
                                onRunSentinelAudit = { vm.runJarvisSentinelAudit(silent = false) },
                                onOpenSettings = { showJarvisSettings = true },
                                onOpenSubject = { subId ->
                                    vm.openSubjectInStudy(subId)
                                    activeTab = PrimaryTab.STUDY
                                },
                                onResumeStudy = { activeTab = PrimaryTab.STUDY },
                                onStartDailyRounds = {
                                    vm.launchAdaptiveDailyQueue { activeTab = PrimaryTab.STUDY }
                                },
                                onOpenImport = { showImportDialog = true },
                                onNavigateCards = { activeTab = PrimaryTab.CARDS },
                                onNavigateVideos = { mediaSection = "videos"; activeTab = PrimaryTab.MEDIA },
                                onNavigatePdf = { mediaSection = "pdf"; activeTab = PrimaryTab.MEDIA },
                                onNavigateArticles = { activeTool = ToolSection.ARTICLES; activeTab = PrimaryTab.TOOLS },
                                onNavigateBuilder = { activeTool = ToolSection.BUILDER; activeTab = PrimaryTab.TOOLS },
                                onNavigateGraph = { activeTool = ToolSection.ANALYTICS; activeTab = PrimaryTab.TOOLS },
                                onNavigateLibrary = { activeTool = ToolSection.LIBRARY; activeTab = PrimaryTab.TOOLS }
                            )
                        }

                        PrimaryTab.STUDY -> {
                            val study by vm.study.collectAsStateWithLifecycle()
                            val activeSubjectChapters by vm.activeSubjectChapters.collectAsStateWithLifecycle()
                            val activeSessionQuestions by vm.activeSessionQuestions.collectAsStateWithLifecycle()
                            val activeSessionProgress by vm.activeSessionProgress.collectAsStateWithLifecycle()
                            StudyScreen(
                                isTablet = isTablet,
                                study = study,
                                retention = retention,
                                subjectChapters = activeSubjectChapters,
                                sessionQuestionMap = activeSessionQuestions,
                                progressList = activeSessionProgress,
                                flashcards = emptyList(),
                                jarvisBusy = jarvis.isBusy,
                                onAskJarvisQuestion = { q, idx, cb -> vm.askJarvisAboutQuestion(q, idx, cb) },
                                onSelectSubject = { vm.openSubjectInStudy(it) },
                                onSelectChapterById = { s, c, t, sub -> vm.openChapterById(s, c, t, sub) },
                                onSelectIndex = { vm.setStudyIndex(it) },
                                onAnswerQuestion = { q, opt -> vm.answerQuestion(q, opt) },
                                onRetryQuestion = { vm.retryQuestion(it) },
                                onSendToFlashcard = { vm.sendQuestionToFlashcard(it) },
                                onCreateClozeCard = { deck, subId, front, back -> vm.addFlashcard(deck, subId, front, back) },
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
                        }

                        PrimaryTab.JARVIS -> {
                            JarvisScreen(
                                isTablet = isTablet,
                                jarvis = jarvis,
                                onAskJarvis = { vm.askJarvisChat(it) },
                                onRunSentinelAudit = { vm.runJarvisSentinelAudit(silent = false) },
                                onRunLiveRemodel = { vm.runJarvisLiveRemodel(it) },
                                onApplyDirectLayout = { vm.applyJarvisDirectLayout(it) },
                                onGenerateFlashcards = { subId, topic -> vm.generateJarvisFlashcards(subId, topic) },
                                onSaveKeys = { k1, k2, k3 -> vm.saveJarvisApiKeys(k1, k2, k3) },
                                onTestAllKeys = { vm.testJarvisApiKeys() },
                                onLaunchWeakestDrill = {
                                    val target = jarvis.layout.focusSubjectId ?: jarvis.recommendedSubjectId
                                    if (!target.isNullOrBlank()) {
                                        vm.launchWeakestDrill(target) { activeTab = PrimaryTab.STUDY }
                                    } else {
                                        vm.launchAdaptiveDailyQueue { activeTab = PrimaryTab.STUDY }
                                    }
                                }
                            )
                        }

                        PrimaryTab.CARDS -> {
                            val totalFlashcardCount by vm.totalFlashcardCount.collectAsStateWithLifecycle()
                            val dueFlashcardCount by vm.dueFlashcardCount.collectAsStateWithLifecycle()
                            val deckSummaries by vm.deckSummaries.collectAsStateWithLifecycle()
                            FlashcardsScreen(
                                isTablet = isTablet,
                                totalFlashcardCount = totalFlashcardCount,
                                dueFlashcardCount = dueFlashcardCount,
                                deckSummaries = deckSummaries,
                                observeQueue = { deck, status, query -> vm.observeFlashcardQueueFlow(deck, status, query) },
                                onRateCard = { card, grade -> vm.rateFlashcard(card, grade) },
                                onAddCard = { deck, sub, front, back -> vm.addFlashcard(deck, sub, front, back) },
                                onDeleteCard = { vm.deleteFlashcard(it) },
                                onResetDeck = { vm.resetFlashcardDeck(it) },
                                onOpenImport = { showImportDialog = true }
                            )
                        }

                        PrimaryTab.MEDIA -> {
                            val activeVideo by vm.activeVideo.collectAsStateWithLifecycle()
                            val customVideos by vm.customVideos.collectAsStateWithLifecycle()
                            val videoNotes by vm.videoNotes.collectAsStateWithLifecycle()
                            MediaScreen(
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
                        }

                        PrimaryTab.TOOLS -> {
                            val subjectAggregates by vm.subjectAggregates.collectAsStateWithLifecycle()
                            val subjectProgressAggregates by vm.subjectProgressAggregates.collectAsStateWithLifecycle()
                            val activeSessionProgress by vm.activeSessionProgress.collectAsStateWithLifecycle()
                            val errorTagAutopsy by vm.errorTagAutopsy.collectAsStateWithLifecycle()
                            val globalProgressSummary by vm.globalProgressSummary.collectAsStateWithLifecycle()
                            val articles by vm.articles.collectAsStateWithLifecycle()
                            val modules by vm.modules.collectAsStateWithLifecycle()
                            val storageStats by vm.storageStats.collectAsStateWithLifecycle()
                            val downloadHistory by vm.downloadHistory.collectAsStateWithLifecycle()
                            ToolsHubScreen(
                                isTablet = isTablet,
                                activeTool = activeTool,
                                onSelectTool = { activeTool = it },
                                totalQuestionCount = totalQuestionCount,
                                subjectAggregates = subjectAggregates,
                                subjectProgressAggregates = subjectProgressAggregates,
                                progressList = activeSessionProgress,
                                flashcards = emptyList(),
                                errorTagAutopsy = errorTagAutopsy,
                                globalProgressSummary = globalProgressSummary,
                                articles = articles,
                                modules = modules,
                                storageStats = storageStats,
                                downloadHistory = downloadHistory,
                                retention = retention,
                                onSignInFirebase = { apiKey, email, password, isSignUp ->
                                    vm.signInFirebaseCloud(apiKey, email, password, isSignUp)
                                },
                                onSignOutFirebase = { vm.signOutFirebaseCloud() },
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
                                onLaunchAutopsyDrill = { tag, label ->
                                    vm.launchErrorTagAutopsyDrill(tag, label) { activeTab = PrimaryTab.STUDY }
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
                            color = studio.card,
                            border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.55f)),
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
                                        color = studio.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${(transfer.progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = studio.primary,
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
                                    color = studio.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                LinearProgressIndicator(
                                    progress = { transfer.progress.coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = studio.primary,
                                    trackColor = studio.elevated
                                )
                            }
                        }
                    }

                    // Dismissible Floating "Now Studying" Pill
                    var resumeIslandDismissed by remember { mutableStateOf(false) }
                    if (activeTab == PrimaryTab.STUDY) {
                        resumeIslandDismissed = false
                    }
                    if (activeTab != PrimaryTab.STUDY && !resumeIslandDismissed) {
                        NowStudyingDockOverlay(
                            vm = vm,
                            onResume = { activeTab = PrimaryTab.STUDY },
                            onDismiss = { resumeIslandDismissed = true },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = if (isTablet) 24.dp else 14.dp, vertical = 10.dp)
                                .widthIn(max = 540.dp)
                        )
                    }
                }
            }
        }

        // Global Overlays
        if (showJarvisSettings) {
            JarvisSettingsModalDialog(
                jarvis = jarvis,
                onDismiss = { showJarvisSettings = false },
                onSaveKeys = { k1, k2, k3 -> vm.saveJarvisApiKeys(k1, k2, k3) },
                onTestAllKeys = { vm.testJarvisApiKeys() },
                onApplyDirectLayout = { vm.applyJarvisDirectLayout(it) },
                onOpenFullJarvis = { activeTab = PrimaryTab.JARVIS }
            )
        }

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
                onSearchQuestions = { vm.searchQuestionsAsync(it) },
                onSearchFlashcards = { vm.searchFlashcardsAsync(it) },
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
                onLoadQuestions = { ids -> vm.loadQuestionsByIdsAsync(ids) },
                onLoadFlashcards = { ids -> vm.loadFlashcardsByIdsAsync(ids) },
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
    val studio = LocalStudioColors.current
    val railHaptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .width(92.dp)
            .fillMaxHeight()
            .background(studio.canvas)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = studio.card.copy(alpha = 0.95f),
            border = BorderStroke(
                1.dp,
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), studio.border)
                )
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 14.dp, horizontal = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val logoInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .oxygenSpringPress(logoInteraction, pressedScale = 0.90f)
                            .clip(CircleShape)
                            .background(studio.elevated)
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .clickable(interactionSource = logoInteraction, indication = null) {
                                railHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(PrimaryTab.ATLAS)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        MedAtlasPulsePrismLogo(size = 34.dp)
                    }

                    Spacer(Modifier.height(6.dp))

                    PrimaryTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val railInteraction = remember(tab) { MutableInteractionSource() }
                        val itemShape = RoundedCornerShape(20.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .oxygenSpringPress(railInteraction, pressedScale = 0.91f)
                                .clip(itemShape)
                                .background(
                                    if (selected) {
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            listOf(studio.primary, studio.primary.copy(alpha = 0.76f))
                                        )
                                    } else {
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Transparent)
                                        )
                                    }
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) Color.White.copy(alpha = 0.38f) else Color.Transparent,
                                    shape = itemShape
                                )
                                .testTag("nav_rail_${tab.route}")
                                .clickable(interactionSource = railInteraction, indication = null) {
                                    railHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = if (selected) Color.White else studio.inkMuted,
                                    modifier = Modifier.size(21.dp)
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else studio.inkMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val m = focusRemainingSec / 60
                    val s = focusRemainingSec % 60
                    val focusInteraction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .oxygenSpringPress(focusInteraction, pressedScale = 0.92f)
                            .testTag("rail_focus_pill")
                            .clickable(interactionSource = focusInteraction, indication = null) {
                                railHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenFocus()
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = if (focusRunning) studio.emerald.copy(alpha = 0.20f) else studio.elevated,
                        border = BorderStroke(
                            1.dp,
                            if (focusRunning) studio.emerald else studio.border
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.Forest,
                                contentDescription = "Focus Forest",
                                tint = if (focusRunning) studio.emerald else studio.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "%02d:%02d".format(m, s),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (focusRunning) studio.emerald else studio.ink
                            )
                        }
                    }

                    val vaultInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .oxygenSpringPress(vaultInteraction, pressedScale = 0.90f)
                            .clip(CircleShape)
                            .background(studio.elevated)
                            .border(1.dp, studio.border, CircleShape)
                            .testTag("rail_vault_button")
                            .clickable(interactionSource = vaultInteraction, indication = null) {
                                railHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenVault()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = "Library & AES-256 Vault",
                            tint = studio.emerald,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NowStudyingDockOverlay(
    vm: MedAtlasViewModel,
    onResume: () -> Unit,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val study by vm.study.collectAsStateWithLifecycle()
    if (study.questionIds.isEmpty()) return
    val subMeta = CurriculumCatalog.SUBJECT_BY_ID[study.subjectId]
    val accent = subMeta?.color ?: LocalStudioColors.current.primary
    AppleMusicNowStudyingBar(
        title = study.title.ifBlank { subMeta?.name ?: "Active Clinical Block" },
        subtitle = subMeta?.name ?: study.subtitle,
        progressText = "Q ${study.currentIndex + 1} / ${study.questionIds.size}",
        accent = accent,
        onResume = onResume,
        onDismiss = onDismiss,
        modifier = modifier
    )
}

@Composable
private fun MedAtlasTopCommandBar(
    isTablet: Boolean,
    isPaperTheme: Boolean,
    activeTab: PrimaryTab,
    activeTool: ToolSection,
    questionCount: Int,
    jarvisKeysArmed: Int,
    jarvisBusy: Boolean,
    focusRunning: Boolean,
    focusRemainingSec: Int,
    transfer: BackgroundTransferState,
    onGoHome: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenImport: () -> Unit
) {
    val studio = LocalStudioColors.current
    Surface(
        color = studio.rail,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.clickable(onClick = onGoHome),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(studio.elevated)
                            .border(1.dp, studio.primary.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        MedAtlasPulsePrismLogo(size = 28.dp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = "MedAtlas",
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = if (isTablet) 20.sp else 18.sp,
                            color = studio.ink,
                            fontWeight = FontWeight.Bold
                        )
                        val crumb = if (activeTab == PrimaryTab.TOOLS && activeTool != ToolSection.HUB) {
                            activeTool.label
                        } else {
                            activeTab.label
                        }
                        if (isTablet) {
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.bodyMedium,
                                color = studio.inkMuted.copy(alpha = 0.55f)
                            )
                            Text(
                                text = crumb,
                                style = MaterialTheme.typography.titleSmall,
                                color = studio.inkMuted,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (isTablet) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 18.dp)
                            .widthIn(max = 420.dp)
                            .height(40.dp)
                            .testTag("topbar_search_button")
                            .clickable(onClick = onOpenSearch),
                        shape = RoundedCornerShape(999.dp),
                        color = studio.card,
                        border = BorderStroke(1.dp, studio.border)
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
                                    tint = studio.inkMuted.copy(alpha = 0.72f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Search MCQs, FSRS cards, buzzwords…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = studio.inkMuted.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = studio.elevated
                            ) {
                                Text(
                                    text = "⌘K",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = studio.inkMuted,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    if (transfer.active && isTablet) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = studio.primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "${transfer.title} ${(transfer.progress * 100).toInt()}%",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = studio.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                maxLines = 1
                            )
                        }
                    }

                    // JARVIS & 3-Key NIM API Settings Trigger (accessible from any screen)
                    Surface(
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("topbar_jarvis_settings")
                            .clickable(onClick = onOpenSettings),
                        shape = RoundedCornerShape(10.dp),
                        color = if (jarvisBusy) studio.primary.copy(alpha = 0.18f) else studio.card,
                        border = BorderStroke(
                            1.dp,
                            if (jarvisKeysArmed > 0) studio.emerald.copy(alpha = 0.6f) else studio.border
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (isTablet) 10.dp else 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "JARVIS & 3-Key NIM Settings",
                                tint = if (jarvisKeysArmed > 0) studio.emerald else studio.inkMuted,
                                modifier = Modifier.size(17.dp)
                            )
                            if (isTablet) {
                                Text(
                                    text = if (jarvisBusy) "NIM…" else "NIM $jarvisKeysArmed/3",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (jarvisKeysArmed > 0) studio.emerald else studio.inkMuted
                                )
                            }
                        }
                    }

                    // 1-Tap Global Dark / Light Theme Switcher
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("topbar_theme_toggle")
                            .clickable(onClick = onToggleTheme),
                        shape = RoundedCornerShape(10.dp),
                        color = studio.card,
                        border = BorderStroke(1.dp, studio.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPaperTheme) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                                contentDescription = if (isPaperTheme) "Switch to Dark" else "Switch to Light",
                                tint = if (isPaperTheme) studio.primary else studio.gold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .testTag("topbar_focus_pill")
                            .clickable(onClick = onOpenFocus),
                        shape = RoundedCornerShape(999.dp),
                        color = if (focusRunning) studio.emerald.copy(alpha = 0.16f) else studio.card,
                        border = BorderStroke(
                            1.dp,
                            if (focusRunning) studio.emerald else studio.border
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
                                tint = studio.emerald,
                                modifier = Modifier.size(15.dp)
                            )
                            val m = focusRemainingSec / 60
                            val s = focusRemainingSec % 60
                            Text(
                                text = "%02d:%02d".format(m, s),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (focusRunning) studio.emerald else studio.ink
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
                            color = studio.card,
                            border = BorderStroke(1.dp, studio.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.Search,
                                    contentDescription = "Global Search",
                                    tint = studio.ink,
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
                        color = studio.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = if (isTablet) 12.dp else 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = "Import Study Files",
                                tint = studio.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            if (isTablet) {
                                Text(
                                    text = "Import",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = studio.onPrimary
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = studio.border)
        }
    }
}

@Composable
private fun TabletTelemetryFooter(
    questionCount: Int,
    cardCount: Int,
    storageMb: Double
) {
    val studio = LocalStudioColors.current
    Surface(
        color = studio.rail,
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column {
            HorizontalDivider(color = studio.border.copy(alpha = 0.3f))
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
                                .background(studio.emerald)
                        )
                        Text(
                            text = "ROOM SQLITE [LOCAL]",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            color = studio.inkMuted
                        )
                    }
                    Text(
                        text = "$questionCount MCQS · $cardCount FSRS CARDS",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        color = studio.primary
                    )
                    Text(
                        text = "CACHE: ${"%.1f".format(storageMb)} MB · 0ms LATENCY",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        color = studio.inkMuted.copy(alpha = 0.78f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = studio.emerald,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "LOCAL STATE IMMUTABLE",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = studio.emerald
                    )
                }
            }
        }
    }
}
