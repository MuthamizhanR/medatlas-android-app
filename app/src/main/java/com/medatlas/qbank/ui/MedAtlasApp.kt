package com.medatlas.qbank.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.medatlas.qbank.data.QuestionEntity
import com.medatlas.qbank.ui.horizon.HorizonCard
import com.medatlas.qbank.ui.horizon.HorizonFloatingDock
import com.medatlas.qbank.ui.horizon.HorizonIconPill
import com.medatlas.qbank.ui.horizon.HorizonPillButton
import com.medatlas.qbank.ui.horizon.HorizonSpotlightBar
import com.medatlas.qbank.ui.horizon.HorizonTab
import com.medatlas.qbank.ui.screens.HorizonCardsScreen
import com.medatlas.qbank.ui.screens.HorizonGraphScreen
import com.medatlas.qbank.ui.screens.HorizonHomeScreen
import com.medatlas.qbank.ui.screens.HorizonQBankScreen
import com.medatlas.qbank.ui.screens.HorizonTheaterScreen
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalHorizonColors
import com.medatlas.qbank.ui.theme.MedAtlasTheme
import com.medatlas.qbank.viewmodel.MedAtlasViewModel
import com.medatlas.qbank.viewmodel.PdfStudioViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedAtlasApp(
    onEnterPip: () -> Unit = {},
    vm: MedAtlasViewModel = viewModel(),
    pdfVm: PdfStudioViewModel = viewModel()
) {
    val isPaperTheme by vm.isPaperTheme.collectAsStateWithLifecycle()
    val transfer by vm.transfer.collectAsStateWithLifecycle()
    val focus by vm.focus.collectAsStateWithLifecycle()
    val lightboxUrl by vm.lightboxUrl.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(HorizonTab.HOME) }
    var showQuickSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    var showFocusDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            showImportSheet = false
            vm.importFilesInBackground(uris, "Auto", "auto", "qbank")
        }
    }

    BackHandler(enabled = lightboxUrl != null || showQuickSheet || showSearchSheet || showImportSheet || showFocusDialog || activeTab != HorizonTab.HOME) {
        when {
            lightboxUrl != null -> vm.closeImageLightbox()
            showImportSheet -> showImportSheet = false
            showSearchSheet -> showSearchSheet = false
            showQuickSheet -> showQuickSheet = false
            showFocusDialog -> showFocusDialog = false
            activeTab != HorizonTab.HOME -> activeTab = HorizonTab.HOME
        }
    }

    MedAtlasTheme(isPaperTheme = isPaperTheme) {
        val h = LocalHorizonColors.current
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(h.bg)) {
            val isTablet = maxWidth >= 600.dp

            Scaffold(
                containerColor = h.bg,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    HorizonSpotlightBar(
                        isTablet = isTablet,
                        activeTab = activeTab,
                        focusRunning = focus.isRunning,
                        focusRemainingSec = focus.remainingSec,
                        onGoHome = { activeTab = HorizonTab.HOME },
                        onOpenSearch = { showSearchSheet = true },
                        onOpenQuickMenu = { showQuickSheet = true }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn(tween(110)) togetherWith fadeOut(tween(80)) },
                        label = "horizon_tab_switch"
                    ) { tab ->
                        when (tab) {
                            HorizonTab.HOME -> {
                                val study by vm.study.collectAsStateWithLifecycle()
                                val modules by vm.modules.collectAsStateWithLifecycle()
                                val totalQs by vm.totalQuestionCount.collectAsStateWithLifecycle()
                                val totalCards by vm.totalFlashcardCount.collectAsStateWithLifecycle()
                                val dueCards by vm.dueFlashcardCount.collectAsStateWithLifecycle()
                                val cardsBySub by vm.flashcardCountsBySubject.collectAsStateWithLifecycle()
                                val subAggs by vm.subjectAggregates.collectAsStateWithLifecycle()
                                val subProg by vm.subjectProgressAggregates.collectAsStateWithLifecycle()
                                val focusSessions by vm.focusSessions.collectAsStateWithLifecycle()
                                HorizonHomeScreen(
                                    isTablet = isTablet,
                                    study = study,
                                    modules = modules,
                                    totalQuestionCount = totalQs,
                                    totalFlashcardCount = totalCards,
                                    dueFlashcardCount = dueCards,
                                    flashcardCountsBySubject = cardsBySub,
                                    subjectAggregates = subAggs,
                                    subjectProgressAggregates = subProg,
                                    focusSessions = focusSessions,
                                    onOpenSubject = { subId ->
                                        vm.openSubjectInStudy(subId)
                                        activeTab = HorizonTab.QBANK
                                    },
                                    onResumeStudy = { activeTab = HorizonTab.QBANK },
                                    onStartDailyRounds = { vm.launchAdaptiveDailyQueue(30) { activeTab = HorizonTab.QBANK } },
                                    onOpenImport = { showImportSheet = true },
                                    onOpenCards = { activeTab = HorizonTab.CARDS }
                                )
                            }

                            HorizonTab.QBANK -> {
                                val study by vm.study.collectAsStateWithLifecycle()
                                val chapters by vm.activeSubjectChapters.collectAsStateWithLifecycle()
                                val questions by vm.activeSessionQuestions.collectAsStateWithLifecycle()
                                val progress by vm.activeSessionProgress.collectAsStateWithLifecycle()
                                HorizonQBankScreen(
                                    isTablet = isTablet,
                                    study = study,
                                    chapters = chapters,
                                    sessionQuestions = questions,
                                    sessionProgress = progress,
                                    onSelectChapter = { ch -> vm.openChapterById(study.subjectId, ch.chapterId, ch.chapterTitle, ch.institute) },
                                    onSelectIndex = { vm.setStudyIndex(it) },
                                    onAnswer = { q, idx -> vm.answerQuestion(q, idx) },
                                    onToggleBookmark = { vm.toggleBookmark(it) },
                                    onSetErrorTag = { qid, tag -> vm.setErrorTag(qid, tag) },
                                    onRetry = { vm.retryQuestion(it) },
                                    onToggleRapid = { vm.toggleRapidRevision() },
                                    onToggleTimed = { vm.setTimedMode(it) },
                                    onSubmitTimed = { vm.submitTimedExam() },
                                    onSendToCard = { vm.sendQuestionToFlashcard(it) },
                                    onOpenLightbox = { vm.openImageLightbox(it) },
                                    onOpenImport = { showImportSheet = true }
                                )
                            }

                            HorizonTab.CARDS -> {
                                val totalCards by vm.totalFlashcardCount.collectAsStateWithLifecycle()
                                val dueCards by vm.dueFlashcardCount.collectAsStateWithLifecycle()
                                val decks by vm.deckSummaries.collectAsStateWithLifecycle()
                                HorizonCardsScreen(
                                    isTablet = isTablet,
                                    totalFlashcardCount = totalCards,
                                    dueFlashcardCount = dueCards,
                                    deckSummaries = decks,
                                    observeQueue = { d, s, q -> vm.observeFlashcardQueueFlow(d, s, q) },
                                    onRateCard = { c, g -> vm.rateFlashcard(c, g) },
                                    onAddCard = { d, sub, f, b -> vm.addFlashcard(d, sub, f, b) },
                                    onDeleteCard = { vm.deleteFlashcard(it) },
                                    onResetDeck = { vm.resetFlashcardDeck(it) },
                                    onOpenImport = { showImportSheet = true }
                                )
                            }

                            HorizonTab.THEATER -> {
                                val activeVideo by vm.activeVideo.collectAsStateWithLifecycle()
                                val customVideos by vm.customVideos.collectAsStateWithLifecycle()
                                val notes by vm.videoNotes.collectAsStateWithLifecycle()
                                HorizonTheaterScreen(
                                    isTablet = isTablet,
                                    activeVideo = activeVideo,
                                    customVideos = customVideos,
                                    videoNotes = notes,
                                    pdfViewModel = pdfVm,
                                    onSelectVideo = { vm.selectVideo(it) },
                                    onSaveNote = { id, txt -> vm.saveVideoNote(id, txt) },
                                    onAddBookmark = { id, ts, lbl -> vm.addVideoBookmark(id, ts, lbl) },
                                    onDownloadVideo = { vm.downloadVideoOffline(it) },
                                    onEnterPip = onEnterPip
                                )
                            }

                            HorizonTab.GRAPH -> {
                                val summary by vm.globalProgressSummary.collectAsStateWithLifecycle()
                                val autopsy by vm.errorTagAutopsy.collectAsStateWithLifecycle()
                                val modules by vm.modules.collectAsStateWithLifecycle()
                                val flashcards by vm.flashcards.collectAsStateWithLifecycle()
                                HorizonGraphScreen(
                                    isTablet = isTablet,
                                    globalSummary = summary,
                                    autopsyRows = autopsy,
                                    modules = modules,
                                    flashcards = flashcards,
                                    onLoadGraphRows = { vm.loadBuzzwordProjectionsAsync(5000) },
                                    onLaunchConceptMcqs = { title, ids ->
                                        vm.launchCustomBlock(title, ids, false)
                                        activeTab = HorizonTab.QBANK
                                    },
                                    onPushConceptToCard = { lbl, pearl -> vm.pushConceptToFlashcard(lbl, pearl) },
                                    onLaunchAutopsyDrill = { tag, lbl ->
                                        vm.launchErrorTagAutopsyDrill(tag, lbl) { activeTab = HorizonTab.QBANK }
                                    },
                                    onLaunchCustomBlock = { t, sub, inst, vlt, st, lim, timed ->
                                        vm.launchCustomBlockFiltered(t, sub, inst, vlt, st, lim, timed) { activeTab = HorizonTab.QBANK }
                                    },
                                    onDeleteModule = { vm.deleteModule(it) },
                                    onDeduplicate = { vm.deduplicateQuestions() },
                                    onWipeAll = { vm.wipeAllImportedData() }
                                )
                            }
                        }
                    }

                    // Background Import Progress Floating Pill
                    if (transfer.active) {
                        HorizonCard(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .widthIn(max = 460.dp),
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(transfer.title, style = MaterialTheme.typography.titleSmall, color = h.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text("Cancel", color = h.rose, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { vm.cancelActiveImport() })
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { transfer.progress.coerceIn(0.05f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                                color = h.metaBlue,
                                trackColor = h.track
                            )
                        }
                    }

                    // Floating Meta Horizon Bottom Pill Navigation Dock
                    HorizonFloatingDock(
                        activeTab = activeTab,
                        isTablet = isTablet,
                        onSelectTab = { activeTab = it },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }

            // Meta Horizon Slide-Up Universal Action Sheet
            if (showQuickSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showQuickSheet = false },
                    containerColor = h.surface
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Meta Horizon Menu", style = MaterialTheme.typography.titleLarge, color = h.ink)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizonPillButton(text = "Import Files", icon = Icons.Rounded.FolderOpen, onClick = { showQuickSheet = false; showImportSheet = true }, modifier = Modifier.weight(1f))
                            HorizonPillButton(
                                text = if (isPaperTheme) "Dark Mode" else "Light Mode",
                                icon = if (isPaperTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                primary = false,
                                onClick = { vm.toggleGlobalTheme() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizonPillButton(text = "Focus Timer", icon = Icons.Rounded.Timer, primary = false, onClick = { showQuickSheet = false; showFocusDialog = true }, modifier = Modifier.weight(1f))
                            HorizonPillButton(text = "Search All", icon = Icons.Rounded.Search, primary = false, onClick = { showQuickSheet = false; showSearchSheet = true }, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }

            // Meta Horizon Slide-Up Import Sheet
            if (showImportSheet) {
                var pasteTitle by remember { mutableStateOf("") }
                var pasteBody by remember { mutableStateOf("") }
                ModalBottomSheet(
                    onDismissRequest = { showImportSheet = false },
                    containerColor = h.surface
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Import QBank / Anki Vault", style = MaterialTheme.typography.titleLarge, color = h.ink)
                        Text("Supports HTML, JSON, TSV, CSV, and Anki .apkg files processed offline via Room SQLite.", style = MaterialTheme.typography.bodySmall, color = h.inkSecondary)
                        HorizonPillButton(
                            text = "Pick Files from Device",
                            icon = Icons.Rounded.Add,
                            onClick = { filePicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(value = pasteTitle, onValueChange = { pasteTitle = it }, label = { Text("Or Paste Pack Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = pasteBody, onValueChange = { pasteBody = it }, label = { Text("Paste HTML / JSON / TSV") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        if (pasteBody.isNotBlank()) {
                            HorizonPillButton(
                                text = "Import Pasted Content",
                                onClick = {
                                    vm.importPastedContent(pasteTitle, pasteBody, "Auto", "auto", "qbank")
                                    showImportSheet = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }

            // Meta Horizon Spotlight Search Sheet
            if (showSearchSheet) {
                var q by remember { mutableStateOf("") }
                var results by remember { mutableStateOf<List<QuestionEntity>>(emptyList()) }
                val scope = rememberCoroutineScope()
                ModalBottomSheet(
                    onDismissRequest = { showSearchSheet = false },
                    containerColor = h.surface
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = q,
                            onValueChange = { txt ->
                                q = txt
                                scope.launch { results = if (txt.length >= 2) vm.searchQuestionsAsync(txt, 25) else emptyList() }
                            },
                            placeholder = { Text("Search MCQs & clinical pearls...") },
                            singleLine = true,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(results, key = { it.id }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = h.surfaceElevated,
                                    border = BorderStroke(1.dp, h.border),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        vm.openSingleQuestion(item)
                                        showSearchSheet = false
                                        activeTab = HorizonTab.QBANK
                                    }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(item.chapterTitle, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = h.metaCyan)
                                        Text(item.stem, style = MaterialTheme.typography.bodySmall, color = h.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            // Focus Forest Timer Dialog
            if (showFocusDialog) {
                AlertDialog(
                    onDismissRequest = { showFocusDialog = false },
                    containerColor = h.surface,
                    title = { Text("Focus Forest Timer", color = h.ink) },
                    text = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "%02d:%02d".format(focus.remainingSec / 60, focus.remainingSec % 60),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = h.emerald
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 25, 45, 60).forEach { m ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (focus.durationMins == m) h.metaBlue else h.surfaceElevated,
                                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { vm.setFocusDuration(m) }
                                    ) {
                                        Text("${m}m", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (focus.durationMins == m) Color.White else h.ink, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        HorizonPillButton(
                            text = if (focus.isRunning) "Stop" else "Start Focus",
                            icon = Icons.Rounded.PlayArrow,
                            accent = if (focus.isRunning) h.rose else h.emerald,
                            onClick = { vm.toggleFocusTimer() }
                        )
                    },
                    dismissButton = { TextButton(onClick = { showFocusDialog = false }) { Text("Close") } }
                )
            }

            // Fullscreen High-Res Image Lightbox
            if (lightboxUrl != null) {
                Dialog(
                    onDismissRequest = { vm.closeImageLightbox() },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.94f)).clickable { vm.closeImageLightbox() }) {
                        AsyncImage(
                            model = lightboxUrl,
                            contentDescription = "Zoomed clinical image",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(16.dp)
                        )
                        HorizonIconPill(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close",
                            onClick = { vm.closeImageLightbox() },
                            modifier = Modifier.align(Alignment.TopEnd).padding(20.dp)
                        )
                    }
                }
            }
        }
    }
}
