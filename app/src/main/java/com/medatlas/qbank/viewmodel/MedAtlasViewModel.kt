package com.medatlas.qbank.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.medatlas.qbank.data.AmbientSoundMode
import com.medatlas.qbank.data.ChapterSummaryRow
import com.medatlas.qbank.data.CoreBtrVideo
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.CustomVideoEntity
import com.medatlas.qbank.data.DeckSummaryRow
import com.medatlas.qbank.data.EncryptedVaultBackup
import com.medatlas.qbank.data.ErrorTagAutopsyRow
import com.medatlas.qbank.data.FlashcardEntity
import com.medatlas.qbank.data.FocusAudioEngine
import com.medatlas.qbank.data.FocusSessionEntity
import com.medatlas.qbank.data.GlobalProgressSummaryRow
import com.medatlas.qbank.data.ImportersAndCrypto
import com.medatlas.qbank.data.LocalPdfEntity
import com.medatlas.qbank.data.MedAtlasDatabase
import com.medatlas.qbank.data.OfflineMediaManager
import com.medatlas.qbank.data.QuestionBuzzwordProjection
import com.medatlas.qbank.data.QuestionEntity
import com.medatlas.qbank.data.QuestionProgressEntity
import com.medatlas.qbank.data.RetentionEngine
import com.medatlas.qbank.data.RetentionSnapshot
import com.medatlas.qbank.data.SavedArticleEntity
import com.medatlas.qbank.data.StorageStats
import com.medatlas.qbank.data.StudyModuleEntity
import com.medatlas.qbank.data.SubjectAggregateRow
import com.medatlas.qbank.data.SubjectCardCountRow
import com.medatlas.qbank.data.SubjectProgressRow
import com.medatlas.qbank.data.VideoBookmark
import com.medatlas.qbank.data.VideoNoteEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class BackgroundTransferState(
    val active: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val progress: Float = 0f
)

data class StudySessionState(
    val title: String = "Select or Import a Chapter",
    val subtitle: String = "Import HTML, JSON, or .apkg files to begin studying.",
    val subjectId: String = "medicine",
    val chapterId: String? = null,
    val questionIds: List<String> = emptyList(),
    val currentIndex: Int = 0,
    val isTimedMode: Boolean = false,
    val remainingSeconds: Int = 0,
    val examSubmitted: Boolean = false,
    val rapidRevision: Boolean = false,
    val buzzLinksEnabled: Boolean = true,
    val questionOpenedAtMs: Long = System.currentTimeMillis()
)

data class FocusForestState(
    val durationMins: Int = 25,
    val remainingSec: Int = 25 * 60,
    val isRunning: Boolean = false,
    val speciesIdx: Int = 0,
    val soundMode: AmbientSoundMode = AmbientSoundMode.OFF,
    val completionBanner: String = ""
)

data class BuzzwordSheetState(
    val conceptKey: String,
    val label: String,
    val questionIds: List<String>,
    val flashcardIds: List<String>
)

@OptIn(ExperimentalCoroutinesApi::class)
class MedAtlasViewModel(application: Application) : AndroidViewModel(application) {

    private val db = MedAtlasDatabase.getInstance(application)
    private val dao = db.dao()
    private val uiPrefs = application.getSharedPreferences("medatlas_ui_prefs", Context.MODE_PRIVATE)
    private val retentionEngine = RetentionEngine(application)
    private val jarvisEngine = com.medatlas.qbank.data.JarvisNimOrchestrator(application)
    val mediaManager = OfflineMediaManager(application)
    private val focusAudio = FocusAudioEngine(viewModelScope)

    private val _retention = MutableStateFlow(retentionEngine.snapshot())
    val retention: StateFlow<RetentionSnapshot> = _retention.asStateFlow()

    private val _jarvis = MutableStateFlow(jarvisEngine.loadInitialState())
    val jarvis: StateFlow<com.medatlas.qbank.data.JarvisOrchestratorState> = _jarvis.asStateFlow()
    private var mcqSinceLastSentinel = 0

    private fun buildJarvisTelemetry(): com.medatlas.qbank.data.JarvisTelemetryContext {
        val summary = globalProgressSummary.value
        val progBySub = subjectProgressAggregates.value.groupBy { it.subjectId }
        val weakest = CurriculumCatalog.ALL_SUBJECTS.mapNotNull { sub ->
            val rows = progBySub[sub.id].orEmpty()
            val att = rows.sumOf { it.attemptedCount }
            if (att == 0) null else {
                val hit = rows.sumOf { it.correctCount }
                Triple(sub.id, sub.name, ((hit * 100f) / att).toInt())
            }
        }.sortedBy { it.third }.take(3)
        val errTags = errorTagAutopsy.value.map { it.errorTag to it.errorCount }.take(4)
        val acc = if (summary.attemptedCount == 0) 0 else ((summary.correctCount * 100f) / summary.attemptedCount).toInt()
        return com.medatlas.qbank.data.JarvisTelemetryContext(
            totalQuestions = totalQuestionCount.value,
            attempted = summary.attemptedCount,
            accuracyPercent = acc,
            dueFlashcards = dueFlashcardCount.value,
            totalFlashcards = totalFlashcardCount.value,
            streakDays = _retention.value.streakDays,
            totalXp = _retention.value.totalXp,
            weakestSubjects = weakest,
            topErrorTags = errTags
        )
    }

    fun saveJarvisApiKeys(k1: String, k2: String, k3: String) {
        val slots = jarvisEngine.saveApiKeys(k1, k2, k3)
        _jarvis.update { it.copy(keySlots = slots) }
        val count = slots.count { it.isConfigured }
        showToast("Saved $count/3 NVIDIA NIM API keys to failover pool")
    }

    fun testJarvisApiKeys() {
        viewModelScope.launch {
            _jarvis.update { it.copy(isBusy = true, activeAgentBanner = "Pinging all 3 NVIDIA NIM API keys…") }
            val tested = jarvisEngine.testAllKeys(_jarvis.value.keySlots)
            val online = tested.count { it.status == "ONLINE" }
            _jarvis.update {
                it.copy(
                    keySlots = tested,
                    isBusy = false,
                    activeAgentBanner = "Key pool diagnostic complete: $online/${tested.count { s -> s.isConfigured }} keys ONLINE"
                )
            }
            showToast("NIM Pool: $online key(s) verified ONLINE")
        }
    }

    fun applyJarvisDirectLayout(next: com.medatlas.qbank.data.JarvisLiveLayoutState) {
        jarvisEngine.saveLayoutState(next)
        _jarvis.update { it.copy(layout = next) }
    }

    fun runJarvisSentinelAudit(silent: Boolean = false) {
        if (_jarvis.value.isBusy) return
        viewModelScope.launch {
            _jarvis.update { it.copy(isBusy = true, activeAgentBanner = "Sentinel Agent monitoring telemetry & recalibrating FSRS…") }
            val (nextLayout, presc, traces) = jarvisEngine.runSentinelAudit(
                keys = _jarvis.value.keySlots,
                currentLayout = _jarvis.value.layout,
                telemetry = buildJarvisTelemetry()
            )
            _jarvis.update { cur ->
                cur.copy(
                    layout = nextLayout,
                    lastPrescription = presc,
                    recommendedSubjectId = nextLayout.focusSubjectId,
                    traces = (traces + cur.traces).take(40),
                    totalNimCalls = cur.totalNimCalls + traces.size,
                    isBusy = false,
                    activeAgentBanner = ""
                )
            }
            if (!silent) showToast("JARVIS Sentinel recalibrated your study algorithm")
        }
    }

    fun runJarvisLiveRemodel(command: String) {
        viewModelScope.launch {
            val userMsg = com.medatlas.qbank.data.JarvisChatMessage(
                id = "ju_${System.currentTimeMillis()}",
                isUser = true,
                agentName = "You",
                text = "Remodel App: $command",
                timestampLabel = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
            )
            _jarvis.update { it.copy(isBusy = true, activeAgentBanner = "UI Remodeler Agent restructuring MedAtlas live…", messages = it.messages + userMsg) }
            val (nextLayout, summary, traces) = jarvisEngine.runLiveUiRemodel(
                keys = _jarvis.value.keySlots,
                currentLayout = _jarvis.value.layout,
                userCommand = command,
                telemetry = buildJarvisTelemetry()
            )
            val botMsg = com.medatlas.qbank.data.JarvisChatMessage(
                id = "jr_${System.currentTimeMillis()}",
                isUser = false,
                agentName = "JARVIS UI Remodeler",
                text = summary,
                modelUsed = traces.lastOrNull()?.model.orEmpty(),
                latencyMs = traces.lastOrNull()?.latencyMs ?: 0L,
                timestampLabel = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
            )
            _jarvis.update { cur ->
                cur.copy(
                    layout = nextLayout,
                    messages = (cur.messages + botMsg).takeLast(50),
                    traces = (traces + cur.traces).take(40),
                    totalNimCalls = cur.totalNimCalls + traces.size,
                    isBusy = false,
                    activeAgentBanner = ""
                )
            }
            showToast(summary)
        }
    }

    fun askJarvisChat(question: String, activeMcqContext: String? = null) {
        viewModelScope.launch {
            val userMsg = com.medatlas.qbank.data.JarvisChatMessage(
                id = "ju_${System.currentTimeMillis()}",
                isUser = true,
                agentName = "You",
                text = question,
                timestampLabel = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
            )
            _jarvis.update { it.copy(isBusy = true, activeAgentBanner = "Clinical Attending Agent reasoning via NIM…", messages = it.messages + userMsg) }
            val (reply, traces) = jarvisEngine.askClinicalAttending(
                keys = _jarvis.value.keySlots,
                userQuestion = question,
                telemetry = buildJarvisTelemetry(),
                activeMcqContext = activeMcqContext
            )
            _jarvis.update { cur ->
                cur.copy(
                    messages = (cur.messages + reply).takeLast(50),
                    traces = (traces + cur.traces).take(40),
                    totalNimCalls = cur.totalNimCalls + traces.size,
                    isBusy = false,
                    activeAgentBanner = ""
                )
            }
        }
    }

    fun askJarvisAboutQuestion(q: QuestionEntity, selectedIdx: Int, onReply: (String) -> Unit) {
        viewModelScope.launch {
            val options = runCatching { ImportersAndCrypto.json.decodeFromString<List<String>>(q.optionsJson) }.getOrDefault(emptyList())
            val ctx = buildString {
                append("Stem: ").append(q.stem).append("\n")
                options.forEachIndexed { i, opt -> append("${('A' + i)}) $opt\n") }
                append("Correct: ").append(options.getOrNull(q.correctIndex) ?: "#${q.correctIndex + 1}").append("\n")
                if (selectedIdx >= 0) append("Student selected: ").append(options.getOrNull(selectedIdx) ?: "#${selectedIdx + 1}").append("\n")
                if (q.clinicalPearl.isNotBlank()) append("Pearl: ").append(q.clinicalPearl)
            }
            _jarvis.update { it.copy(isBusy = true, activeAgentBanner = "JARVIS dissecting clinical vignette…") }
            val (reply, traces) = jarvisEngine.askClinicalAttending(
                keys = _jarvis.value.keySlots,
                userQuestion = "Dissect this vignette crisply: explain why the correct option wins, why the other distractors fail, and give 1 memorable 1-line clinical pearl.",
                telemetry = buildJarvisTelemetry(),
                activeMcqContext = ctx
            )
            _jarvis.update { cur ->
                cur.copy(
                    messages = (cur.messages + reply).takeLast(50),
                    traces = (traces + cur.traces).take(40),
                    totalNimCalls = cur.totalNimCalls + traces.size,
                    isBusy = false,
                    activeAgentBanner = ""
                )
            }
            onReply(reply.text)
        }
    }

    fun generateJarvisFlashcards(subjectId: String, topicHint: String) {
        viewModelScope.launch {
            _jarvis.update { it.copy(isBusy = true, activeAgentBanner = "Auto-Populator Agent synthesizing FSRS Cloze cards…") }
            val (cards, summary, traces) = jarvisEngine.generateTargetedFlashcards(
                keys = _jarvis.value.keySlots,
                subjectId = subjectId,
                topicHint = topicHint,
                count = 5
            )
            if (cards.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    val entities = cards.map { c ->
                        FlashcardEntity(
                            id = "jfc_${UUID.randomUUID().toString().take(8)}",
                            moduleId = "jarvis_ai",
                            deckName = c.deckName,
                            subjectId = c.subjectId,
                            institute = "JARVIS AI",
                            front = c.front,
                            back = c.back
                        )
                    }
                    dao.upsertFlashcards(entities)
                }
            }
            val botMsg = com.medatlas.qbank.data.JarvisChatMessage(
                id = "jp_${System.currentTimeMillis()}",
                isUser = false,
                agentName = "JARVIS Auto-Populator",
                text = summary,
                modelUsed = traces.lastOrNull()?.model.orEmpty(),
                latencyMs = traces.lastOrNull()?.latencyMs ?: 0L,
                timestampLabel = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
            )
            _jarvis.update { cur ->
                cur.copy(
                    messages = (cur.messages + botMsg).takeLast(50),
                    traces = (traces + cur.traces).take(40),
                    totalNimCalls = cur.totalNimCalls + traces.size,
                    isBusy = false,
                    activeAgentBanner = ""
                )
            }
            showToast(summary)
        }
    }

    fun signInFirebaseCloud(apiKey: String, email: String, password: String, createAccount: Boolean) {
        viewModelScope.launch {
            val res = retentionEngine.signInFirebaseRest(apiKey, email, password, createAccount)
            res.onSuccess { snap ->
                _retention.value = snap
                showToast("Firebase Cloud Auth connected (${snap.firebaseEmail})")
            }.onFailure { err ->
                showToast("Firebase Auth failed: ${err.message ?: "Check credentials"}")
            }
        }
    }

    fun signOutFirebaseCloud() {
        _retention.value = retentionEngine.signOutFirebase()
        showToast("Signed out of Firebase Cloud Sync")
    }

    private val _isPaperTheme = MutableStateFlow(uiPrefs.getBoolean("spatial_glass_light_v9", false))
    val isPaperTheme: StateFlow<Boolean> = _isPaperTheme.asStateFlow()

    fun toggleGlobalTheme() {
        val next = !_isPaperTheme.value
        _isPaperTheme.value = next
        uiPrefs.edit().putBoolean("spatial_glass_light_v9", next).apply()
    }

    val modules: StateFlow<List<StudyModuleEntity>> = dao.observeModules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalQuestionCount: StateFlow<Int> = dao.observeTotalQuestionCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val subjectAggregates: StateFlow<List<SubjectAggregateRow>> = dao.observeSubjectAggregates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjectProgressAggregates: StateFlow<List<SubjectProgressRow>> = dao.observeSubjectProgressAggregates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val dueClock = flow {
        while (currentCoroutineContext().isActive) {
            emit(System.currentTimeMillis() + 60_000L)
            delay(60_000L)
        }
    }.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    val totalFlashcardCount: StateFlow<Int> = dao.observeFlashcardTotalCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val dueFlashcardCount: StateFlow<Int> = dueClock
        .flatMapLatest { now -> dao.observeDueFlashcardCount(now) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val flashcardCountsBySubject: StateFlow<List<SubjectCardCountRow>> = dao.observeFlashcardCountsBySubject()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deckSummaries: StateFlow<List<DeckSummaryRow>> = dueClock
        .flatMapLatest { now -> dao.observeDeckSummaries(now) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val errorTagAutopsy: StateFlow<List<ErrorTagAutopsyRow>> = dao.observeErrorTagAutopsy()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val globalProgressSummary: StateFlow<GlobalProgressSummaryRow> = dao.observeGlobalProgressSummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GlobalProgressSummaryRow())

    val progressList: StateFlow<List<QuestionProgressEntity>> = dao.observeProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val flashcards: StateFlow<List<FlashcardEntity>> = dao.observeFlashcards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val articles: StateFlow<List<SavedArticleEntity>> = dao.observeArticles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val videoNotes: StateFlow<List<VideoNoteEntity>> = dao.observeVideoNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customVideos: StateFlow<List<CustomVideoEntity>> = dao.observeCustomVideos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val focusSessions: StateFlow<List<FocusSessionEntity>> = dao.observeFocusSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localPdfs: StateFlow<List<LocalPdfEntity>> = dao.observeLocalPdfs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Global & Feature UI States
    private val _transfer = MutableStateFlow(BackgroundTransferState())
    val transfer: StateFlow<BackgroundTransferState> = _transfer.asStateFlow()

    private val _study = MutableStateFlow(StudySessionState())
    val study: StateFlow<StudySessionState> = _study.asStateFlow()

    // Reactive per-subject chapter index & active-session-only questions + progress (zero OOM even with 150k+ MCQs!)
    val activeSubjectChapters: StateFlow<List<ChapterSummaryRow>> = _study
        .map { it.subjectId }
        .distinctUntilChanged()
        .flatMapLatest { subId -> dao.observeChaptersForSubject(subId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSessionProgress: StateFlow<List<QuestionProgressEntity>> = _study
        .map { it.questionIds }
        .distinctUntilChanged()
        .flatMapLatest { ids ->
            if (ids.isEmpty()) flow { emit(emptyList()) }
            else dao.observeProgressForIds(ids.take(900))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun observeFlashcardQueueFlow(deck: String, status: String, query: String, limit: Int = 250) =
        dueClock.flatMapLatest { now ->
            dao.observeFlashcardQueue(
                deck = deck,
                status = status,
                pattern = if (query.isBlank()) "" else "%${query.trim()}%",
                nowMs = now,
                limit = limit
            )
        }

    val activeSessionQuestions: StateFlow<Map<String, QuestionEntity>> = _study
        .map { it.questionIds }
        .distinctUntilChanged()
        .flatMapLatest { ids ->
            flow {
                if (ids.isEmpty()) {
                    emit(emptyMap())
                } else {
                    val map = LinkedHashMap<String, QuestionEntity>(ids.size)
                    ids.chunked(500).forEach { chunk ->
                        dao.getQuestionsByIds(chunk).forEach { q -> map[q.id] = q }
                    }
                    emit(map)
                }
            }.flowOn(Dispatchers.IO)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _focus = MutableStateFlow(FocusForestState())
    val focus: StateFlow<FocusForestState> = _focus.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats(0, 0.0, 0.0, mediaManager.getPersistentDataDir().absolutePath))
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _activeVideo = MutableStateFlow<CoreBtrVideo?>(null)
    val activeVideo: StateFlow<CoreBtrVideo?> = _activeVideo.asStateFlow()

    private val _buzzSheet = MutableStateFlow<BuzzwordSheetState?>(null)
    val buzzSheet: StateFlow<BuzzwordSheetState?> = _buzzSheet.asStateFlow()

    private val _lightboxUrl = MutableStateFlow<String?>(null)
    val lightboxUrl: StateFlow<String?> = _lightboxUrl.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _downloadHistory = MutableStateFlow<List<String>>(emptyList())
    val downloadHistory: StateFlow<List<String>> = _downloadHistory.asStateFlow()

    private var examTimerJob: Job? = null
    private var focusTimerJob: Job? = null
    private var importJob: Job? = null

    init {
        viewModelScope.launch {
            seedStarterFlashcardsIfEmpty()
            refreshStorageStats()
        }
    }

    private suspend fun seedStarterFlashcardsIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.getFlashcardCount() == 0) {
            val starters = listOf(
                FlashcardEntity(
                    id = "seed_nph",
                    moduleId = "builtin",
                    deckName = "High-Yield Clinical Pearls",
                    subjectId = "medicine",
                    institute = "MedAtlas",
                    front = "Classic Triad of {{c1::Normal Pressure Hydrocephalus (NPH)}}?",
                    back = "Wet (urinary incontinence), Wobbly (magnetic gait), Wacky (dementia). Normal CSF opening pressure with ventriculomegaly."
                ),
                FlashcardEntity(
                    id = "seed_hyperk",
                    moduleId = "builtin",
                    deckName = "High-Yield Clinical Pearls",
                    subjectId = "medicine",
                    institute = "MedAtlas",
                    front = "First-line cardiac membrane stabilizer in {{c1::Severe Hyperkalemia}} with peaked T waves?",
                    back = "IV Calcium Gluconate 10% (acts in 1–3 minutes; protects myocardium without lowering serum K+)."
                ),
                FlashcardEntity(
                    id = "seed_apml",
                    moduleId = "builtin",
                    deckName = "High-Yield Clinical Pearls",
                    subjectId = "pathology",
                    institute = "MedAtlas",
                    front = "{{c1::Auer rods}} and t(15;17) PML-RARA fusion are pathognomonic for which leukemia?",
                    back = "Acute Promyelocytic Leukemia (AML-M3). Treat emergently with All-Trans Retinoic Acid (ATRA) + Arsenic Trioxide to prevent DIC."
                ),
                FlashcardEntity(
                    id = "seed_wilson",
                    moduleId = "builtin",
                    deckName = "High-Yield Clinical Pearls",
                    subjectId = "biochemistry",
                    institute = "MedAtlas",
                    front = "Copper deposition in Descemet's membrane causing {{c1::Kayser-Fleischer rings}} occurs in?",
                    back = "Wilson Disease (ATP7B mutation on Chr 13q -> decreased ceruloplasmin, elevated urinary copper)."
                )
            )
            dao.upsertFlashcards(starters)
        }
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = mediaManager.computeStorageStats()
        }
    }

    // -------------------------------------------------------------------------
    // STUDY SESSION CONTROLS (SQLite-backed, 150k+ MCQ OOM-safe)
    // -------------------------------------------------------------------------
    fun openSubjectInStudy(subjectId: String) {
        stopExamTimer()
        val subName = CurriculumCatalog.SUBJECT_BY_ID[subjectId]?.name ?: "Study"
        viewModelScope.launch(Dispatchers.IO) {
            val firstQ = dao.getFirstQuestionForSubject(subjectId)
            val chIds = if (firstQ != null) dao.getQuestionIdsByChapter(firstQ.chapterId) else emptyList()
            _study.value = StudySessionState(
                title = firstQ?.chapterTitle ?: subName,
                subtitle = if (firstQ != null) "${firstQ.institute} · ${firstQ.vault.uppercase()} · ${chIds.size} Qs"
                else "No chapters imported for $subName yet.",
                subjectId = subjectId,
                chapterId = firstQ?.chapterId,
                questionIds = chIds,
                currentIndex = 0,
                isTimedMode = false,
                questionOpenedAtMs = System.currentTimeMillis()
            )
        }
    }

    fun openChapterById(subjectId: String, chapterId: String, chapterTitle: String, subtitle: String) {
        stopExamTimer()
        viewModelScope.launch(Dispatchers.IO) {
            val qIds = dao.getQuestionIdsByChapter(chapterId)
            _study.value = _study.value.copy(
                title = chapterTitle,
                subtitle = subtitle,
                subjectId = subjectId,
                chapterId = chapterId,
                questionIds = qIds,
                currentIndex = 0,
                isTimedMode = false,
                examSubmitted = false,
                remainingSeconds = 0,
                questionOpenedAtMs = System.currentTimeMillis()
            )
        }
    }

    fun openChapterInStudy(subjectId: String, chapterId: String, chapterTitle: String, qIds: List<String>, subtitle: String) {
        stopExamTimer()
        _study.value = _study.value.copy(
            title = chapterTitle,
            subtitle = subtitle,
            subjectId = subjectId,
            chapterId = chapterId,
            questionIds = qIds,
            currentIndex = 0,
            isTimedMode = false,
            examSubmitted = false,
            remainingSeconds = 0,
            questionOpenedAtMs = System.currentTimeMillis()
        )
    }

    fun launchCustomBlock(title: String, qIds: List<String>, timed: Boolean) {
        stopExamTimer()
        val totalSec = qIds.size * 54
        viewModelScope.launch(Dispatchers.IO) {
            val subId = qIds.firstOrNull()?.let { dao.getSubjectIdForQuestion(it) } ?: "medicine"
            _study.value = StudySessionState(
                title = title,
                subtitle = "${qIds.size} Questions · ${if (timed) "Timed (+4/-1)" else "Tutor Mode"}",
                subjectId = subId,
                chapterId = "custom_block",
                questionIds = qIds,
                currentIndex = 0,
                isTimedMode = timed,
                remainingSeconds = if (timed) totalSec else 0,
                examSubmitted = false,
                questionOpenedAtMs = System.currentTimeMillis()
            )
            if (timed && totalSec > 0) startExamTimer()
        }
    }

    fun launchCustomBlockFiltered(
        title: String,
        subjectFilter: String,
        instituteFilter: String,
        vaultFilter: String,
        statusFilter: String,
        limit: Int,
        timed: Boolean,
        onLaunched: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = dao.queryCustomBlockIds(
                subjectFilter = subjectFilter,
                instituteFilter = instituteFilter,
                vaultFilter = vaultFilter,
                statusFilter = statusFilter,
                nowMs = System.currentTimeMillis(),
                limit = limit.coerceIn(1, 200)
            )
            if (ids.isEmpty()) {
                showToast("No questions match the selected filters")
                return@launch
            }
            val shuffled = ids.shuffled()
            launchCustomBlock(title, shuffled, timed)
            withContext(Dispatchers.Main) { onLaunched() }
        }
    }

    fun launchWeakestDrill(subjectId: String? = null, limit: Int = 25, onLaunched: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = if (subjectId != null) {
                dao.getWeakQuestionIdsForSubject(subjectId, limit)
            } else {
                dao.getIncorrectQuestionIds(limit)
            }
            if (ids.isEmpty()) {
                showToast("No incorrect questions to drill yet")
                return@launch
            }
            val subName = subjectId?.let { CurriculumCatalog.SUBJECT_BY_ID[it]?.name } ?: "Weakest"
            launchCustomBlock("$subName ${ids.size}-Q Drill", ids, false)
            withContext(Dispatchers.Main) { onLaunched() }
        }
    }

    fun launchAdaptiveDailyQueue(limit: Int = 30, onLaunched: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = dao.getAdaptiveDailyQueueIds(System.currentTimeMillis(), limit)
            if (ids.isEmpty()) {
                showToast("Import a QBank first to generate Today's Rounds")
                return@launch
            }
            launchCustomBlock("Today's Rounds · Adaptive ${ids.size}Q", ids, false)
            withContext(Dispatchers.Main) { onLaunched() }
        }
    }

    fun launchErrorTagAutopsyDrill(errorTag: String, label: String, limit: Int = 30, onLaunched: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = dao.getQuestionIdsByErrorTag(errorTag, limit)
            if (ids.isEmpty()) {
                showToast("No incorrect questions tagged '$label' yet")
                return@launch
            }
            launchCustomBlock("Autopsy Drill · $label (${ids.size}Q)", ids, false)
            withContext(Dispatchers.Main) { onLaunched() }
        }
    }

    suspend fun searchQuestionsAsync(query: String, limit: Int = 40): List<QuestionEntity> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) emptyList() else dao.searchQuestions("%$q%", limit)
    }

    suspend fun loadQuestionsByIdsAsync(ids: List<String>): List<QuestionEntity> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val out = ArrayList<QuestionEntity>(ids.size)
        ids.chunked(500).forEach { chunk -> out += dao.getQuestionsByIds(chunk) }
        out
    }

    suspend fun searchFlashcardsAsync(query: String, limit: Int = 30): List<FlashcardEntity> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) emptyList() else dao.searchFlashcards("%$q%", limit)
    }

    suspend fun loadFlashcardsByIdsAsync(ids: List<String>): List<FlashcardEntity> = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext emptyList()
        val out = ArrayList<FlashcardEntity>(ids.size)
        ids.chunked(500).forEach { chunk -> out += dao.getFlashcardsByIds(chunk) }
        out
    }

    suspend fun countCustomBlockAsync(
        subjectFilter: String,
        instituteFilter: String,
        vaultFilter: String,
        statusFilter: String
    ): Int = withContext(Dispatchers.IO) {
        dao.countCustomBlockMatches(subjectFilter, instituteFilter, vaultFilter, statusFilter, System.currentTimeMillis())
    }

    suspend fun loadBuzzwordProjectionsAsync(limit: Int = 3000): List<QuestionBuzzwordProjection> = withContext(Dispatchers.IO) {
        dao.getBuzzwordProjections(limit)
    }

    suspend fun findConceptQuestionIdsAsync(conceptKey: String, label: String, limit: Int = 60): List<String> = withContext(Dispatchers.IO) {
        dao.findQuestionIdsByConcept("%$conceptKey%", "%$label%", limit)
    }

    fun openSingleQuestion(q: QuestionEntity) {
        stopExamTimer()
        viewModelScope.launch(Dispatchers.IO) {
            val chIds = dao.getQuestionIdsByChapter(q.chapterId)
            val ids = if (chIds.isNotEmpty()) chIds else listOf(q.id)
            val idx = ids.indexOf(q.id).coerceAtLeast(0)
            _study.value = _study.value.copy(
                title = q.chapterTitle,
                subtitle = "${q.institute} · ${q.vault.uppercase()} · ${ids.size} Qs",
                subjectId = q.subjectId,
                chapterId = q.chapterId,
                questionIds = ids,
                currentIndex = idx,
                isTimedMode = false,
                examSubmitted = false,
                questionOpenedAtMs = System.currentTimeMillis()
            )
        }
    }

    fun setStudyIndex(index: Int) {
        _study.update { s ->
            if (s.questionIds.isEmpty()) s
            else s.copy(
                currentIndex = index.coerceIn(0, s.questionIds.lastIndex),
                questionOpenedAtMs = System.currentTimeMillis()
            )
        }
    }

    fun setTimedMode(timed: Boolean) {
        stopExamTimer()
        val count = _study.value.questionIds.size
        val sec = if (timed) (count.coerceAtLeast(1) * 54) else 0
        _study.update { it.copy(isTimedMode = timed, remainingSeconds = sec, examSubmitted = false) }
        if (timed && sec > 0) startExamTimer()
    }

    fun submitTimedExam() {
        stopExamTimer()
        _study.update { it.copy(examSubmitted = true) }
        showToast("Timed block submitted — review explanations below")
    }

    fun toggleRapidRevision() {
        _study.update { it.copy(rapidRevision = !it.rapidRevision) }
    }

    fun toggleBuzzLinks() {
        _study.update { it.copy(buzzLinksEnabled = !it.buzzLinksEnabled) }
    }

    private fun startExamTimer() {
        examTimerJob?.cancel()
        examTimerJob = viewModelScope.launch {
            while (_study.value.remainingSeconds > 0 && _study.value.isTimedMode && !_study.value.examSubmitted) {
                delay(1000L)
                _study.update { it.copy(remainingSeconds = (it.remainingSeconds - 1).coerceAtLeast(0)) }
            }
            if (_study.value.isTimedMode && _study.value.remainingSeconds == 0 && !_study.value.examSubmitted) {
                _study.update { it.copy(examSubmitted = true) }
            }
        }
    }

    private fun stopExamTimer() {
        examTimerJob?.cancel()
        examTimerJob = null
    }

    fun answerQuestion(question: QuestionEntity, optionIndex: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val elapsed = (now - _study.value.questionOpenedAtMs).coerceIn(500L, 600_000L)
            val prev = dao.getProgressForQuestion(question.id)
            val correct = optionIndex == question.correctIndex
            val nextDue = now + if (correct) 3L * 86_400_000L else 12L * 3_600_000L
            dao.upsertProgress(
                QuestionProgressEntity(
                    questionId = question.id,
                    selectedIndex = optionIndex,
                    isCorrect = correct,
                    bookmarked = prev?.bookmarked ?: false,
                    errorTag = if (correct) "" else (prev?.errorTag ?: ""),
                    timeSpentMs = (prev?.timeSpentMs ?: 0L) + elapsed,
                    attempts = (prev?.attempts ?: 0) + 1,
                    lastAttemptAt = now,
                    dueAt = nextDue
                )
            )
            _retention.value = retentionEngine.recordMcqAttempt(correct)
            mcqSinceLastSentinel += 1
            if (mcqSinceLastSentinel >= 5 && _jarvis.value.layout.autoMonitorEnabled && _jarvis.value.configuredKeyCount > 0) {
                mcqSinceLastSentinel = 0
                runJarvisSentinelAudit(silent = true)
            }
        }
    }

    fun toggleBookmark(questionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val prev = dao.getProgressForQuestion(questionId)
                ?: QuestionProgressEntity(questionId = questionId)
            dao.upsertProgress(prev.copy(bookmarked = !prev.bookmarked))
        }
    }

    fun setErrorTag(questionId: String, tag: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val prev = dao.getProgressForQuestion(questionId)
                ?: QuestionProgressEntity(questionId = questionId)
            val nextTag = if (prev.errorTag == tag) "" else tag
            dao.upsertProgress(prev.copy(errorTag = nextTag))
        }
    }

    fun retryQuestion(questionId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val prev = dao.getProgressForQuestion(questionId) ?: return@launch
            dao.upsertProgress(
                prev.copy(
                    selectedIndex = -1,
                    isCorrect = false,
                    errorTag = ""
                )
            )
            _study.update { it.copy(questionOpenedAtMs = System.currentTimeMillis()) }
            showToast("Question reset — retry now")
        }
    }

    fun sendQuestionToFlashcard(q: QuestionEntity) {
        viewModelScope.launch {
            val options = runCatching {
                ImportersAndCrypto.json.decodeFromString<List<String>>(q.optionsJson)
            }.getOrDefault(emptyList())
            val correctAns = options.getOrNull(q.correctIndex).orEmpty()
            val subName = CurriculumCatalog.SUBJECT_BY_ID[q.subjectId]?.name ?: "Clinical"
            val backText = buildString {
                if (correctAns.isNotBlank()) append("Answer: $correctAns\n\n")
                if (q.clinicalPearl.isNotBlank()) append("Pearl: ${q.clinicalPearl}\n\n")
                if (q.explanation.isNotBlank()) append(q.explanation.take(420))
            }.trim().ifBlank { "Review ${q.chapterTitle}" }

            dao.upsertFlashcard(
                FlashcardEntity(
                    id = "qfc_${UUID.randomUUID().toString().take(8)}",
                    moduleId = q.moduleId,
                    deckName = "$subName — QBank Pearls",
                    subjectId = q.subjectId,
                    institute = q.institute,
                    front = q.stem.take(360),
                    back = backText
                )
            )
            showToast("Saved to $subName — QBank Pearls deck")
        }
    }

    fun pushConceptToFlashcard(label: String, pearl: String) {
        viewModelScope.launch {
            dao.upsertFlashcard(
                FlashcardEntity(
                    id = "syn_${UUID.randomUUID().toString().take(8)}",
                    moduleId = "syndrome_graph",
                    deckName = "Syndrome Connector Pearls",
                    subjectId = "medicine",
                    institute = "MedAtlas",
                    front = "High-yield clinical correlation & management for {{c1::$label}}?",
                    back = pearl
                )
            )
            showToast("Pushed $label to FSRS Flashcards")
        }
    }

    // -------------------------------------------------------------------------
    // UNIFIED FSRS FLASHCARDS
    // -------------------------------------------------------------------------
    fun rateFlashcard(card: FlashcardEntity, grade: Int) {
        viewModelScope.launch {
            val updated = ImportersAndCrypto.scheduleFsrs(card, grade)
            dao.upsertFlashcard(updated)
            _retention.value = retentionEngine.recordFlashcardReview(grade)
        }
    }

    fun addFlashcard(deckName: String, subjectId: String, front: String, back: String) {
        if (front.isBlank()) return
        viewModelScope.launch {
            dao.upsertFlashcard(
                FlashcardEntity(
                    id = "fc_${UUID.randomUUID().toString().take(8)}",
                    moduleId = "manual",
                    deckName = deckName.ifBlank { "My INI-CET Pearls" },
                    subjectId = subjectId,
                    institute = "Custom",
                    front = front.trim(),
                    back = back.trim().ifBlank { front.trim() }
                )
            )
            showToast("Flashcard added to ${deckName.ifBlank { "My INI-CET Pearls" }}")
        }
    }

    fun deleteFlashcard(cardId: String) {
        viewModelScope.launch {
            dao.deleteFlashcard(cardId)
            showToast("Flashcard deleted")
        }
    }

    fun resetFlashcardDeck(deckName: String) {
        viewModelScope.launch {
            dao.resetDeckProgress(deckName)
            showToast("Deck scheduling reset")
        }
    }

    // -------------------------------------------------------------------------
    // NON-BLOCKING MULTI-FORMAT FILE & PASTE IMPORTER
    // -------------------------------------------------------------------------
    fun cancelActiveImport() {
        importJob?.cancel()
        importJob = null
        _transfer.value = BackgroundTransferState(active = false)
        showToast("Import cancelled")
    }

    fun importFilesInBackground(
        uris: List<Uri>,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String
    ) {
        if (uris.isEmpty()) return
        importJob?.cancel()
        importJob = viewModelScope.launch(Dispatchers.IO) {
            val total = uris.size
            var importedQs = 0
            var importedCards = 0
            var importedModules = 0
            var failed = 0
            var firstError: String? = null
            var firstImportedQuestions: List<QuestionEntity>? = null

            uris.forEachIndexed { idx, uri ->
                ensureActive()
                val name = resolveDisplayName(uri)
                val baseProgress = idx.toFloat() / total.toFloat()
                val sliceWeight = 1f / total.toFloat()
                _transfer.value = BackgroundTransferState(
                    active = true,
                    title = "Importing ${idx + 1} / $total",
                    subtitle = name,
                    progress = (baseProgress + sliceWeight * 0.05f).coerceIn(0.05f, 0.95f)
                )
                runCatching {
                    val pendingQs = ArrayList<QuestionEntity>(4096)
                    val pendingFcs = ArrayList<FlashcardEntity>(2048)

                    fun flushPending(force: Boolean) {
                        if (pendingQs.size >= 4000 || (force && pendingQs.isNotEmpty())) {
                            val toWrite = pendingQs.toList()
                            pendingQs.clear()
                            kotlinx.coroutines.runBlocking {
                                db.withTransaction {
                                    toWrite.chunked(500).forEach { dao.upsertQuestions(it) }
                                }
                            }
                        }
                        if (pendingFcs.size >= 2000 || (force && pendingFcs.isNotEmpty())) {
                            val toWrite = pendingFcs.toList()
                            pendingFcs.clear()
                            kotlinx.coroutines.runBlocking {
                                db.withTransaction {
                                    toWrite.chunked(500).forEach { dao.upsertFlashcards(it) }
                                }
                            }
                        }
                    }

                    val outcome = ImportersAndCrypto.importUriStreaming(
                        context = getApplication(),
                        uri = uri,
                        displayName = name,
                        instituteOverride = instituteOverride,
                        subjectOverride = subjectOverride,
                        vaultOverride = vaultOverride,
                        onProgress = { pct, status ->
                            _transfer.value = BackgroundTransferState(
                                active = true,
                                title = "Importing ${idx + 1} / $total · $name",
                                subtitle = status,
                                progress = (baseProgress + sliceWeight * pct).coerceIn(0.05f, 0.98f)
                            )
                        },
                        onQuestionBatch = { batch ->
                            pendingQs.addAll(batch)
                            flushPending(force = false)
                        },
                        onFlashcardBatch = { batch ->
                            pendingFcs.addAll(batch)
                            flushPending(force = false)
                        }
                    )
                    flushPending(force = true)
                    db.withTransaction {
                        for (mod in outcome.modules) {
                            if (mod.itemCount > 0) {
                                dao.upsertModule(mod)
                                importedModules++
                            }
                        }
                    }
                    if (outcome.totalQuestions == 0 && outcome.totalFlashcards == 0) {
                        throw IllegalStateException("No MCQs or flashcards found in $name")
                    }
                    if (firstImportedQuestions == null && outcome.firstQuestions.isNotEmpty()) {
                        firstImportedQuestions = outcome.firstQuestions
                    }
                    importedQs += outcome.totalQuestions
                    importedCards += outcome.totalFlashcards
                    val logDetail = buildString {
                        append("Imported $name:")
                        if (outcome.totalQuestions > 0) append(" +${outcome.totalQuestions} MCQs")
                        if (outcome.totalFlashcards > 0) append(" +${outcome.totalFlashcards} cards")
                    }
                    recordTransferLog(logDetail)
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    failed++
                    val causeMsg = err.cause?.let { "${it.javaClass.simpleName}: ${it.message ?: ""}" }
                    val reason = (err.message ?: causeMsg ?: err.javaClass.simpleName).take(160)
                    if (firstError == null) firstError = reason
                    recordTransferLog("Import error ($name): $reason")
                }
            }
            _transfer.value = BackgroundTransferState(active = false)
            refreshStorageStats()

            // If no study session is currently loaded, auto-open the first newly imported chapter
            val autoQs = firstImportedQuestions
            if (_study.value.questionIds.isEmpty() && !autoQs.isNullOrEmpty()) {
                val firstQ = autoQs.first()
                val chapterQs = autoQs.filter { it.chapterId == firstQ.chapterId }
                _study.value = StudySessionState(
                    title = firstQ.chapterTitle,
                    subtitle = "${firstQ.institute} · ${firstQ.vault.uppercase()} · ${chapterQs.size} Qs",
                    subjectId = firstQ.subjectId,
                    chapterId = firstQ.chapterId,
                    questionIds = chapterQs.map { it.id },
                    currentIndex = 0,
                    isTimedMode = false,
                    questionOpenedAtMs = System.currentTimeMillis()
                )
            }

            val summary = buildString {
                if (importedQs > 0) append("+$importedQs MCQs ")
                if (importedCards > 0) append("+$importedCards cards ")
                if (importedModules > 1) append("($importedModules packs) ")
                if (failed > 0) {
                    append(if (importedQs == 0 && importedCards == 0) "Import failed: ${firstError ?: "$failed file(s)"}" else "· $failed failed (${firstError ?: "unreadable"})")
                }
            }.ifBlank { "No valid questions or flashcards detected in selected files" }
            showToast(summary.trim())
        }
    }

    fun importPastedContent(
        title: String,
        rawText: String,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String
    ) {
        if (rawText.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val label = title.ifBlank { "Custom Pack" }
            _transfer.value = BackgroundTransferState(true, "Importing pasted study content…", label, 0.45f)
            runCatching {
                val res = ImportersAndCrypto.importFromText(
                    title = title,
                    rawText = rawText,
                    instituteOverride = instituteOverride,
                    subjectOverride = subjectOverride,
                    vaultOverride = vaultOverride,
                    imagesDir = mediaManager.getImagesDir()
                )
                if (res.questions.isEmpty() && res.flashcards.isEmpty()) {
                    throw IllegalStateException("No MCQs or flashcards detected in pasted text")
                }
                dao.upsertModule(res.module)
                if (res.questions.isNotEmpty()) {
                    res.questions.chunked(500).forEach { dao.upsertQuestions(it) }
                    if (_study.value.questionIds.isEmpty()) {
                        val firstQ = res.questions.first()
                        val chQs = res.questions.filter { it.chapterId == firstQ.chapterId }
                        _study.value = StudySessionState(
                            title = firstQ.chapterTitle,
                            subtitle = "${firstQ.institute} · ${firstQ.vault.uppercase()} · ${chQs.size} Qs",
                            subjectId = firstQ.subjectId,
                            chapterId = firstQ.chapterId,
                            questionIds = chQs.map { it.id },
                            currentIndex = 0,
                            isTimedMode = false,
                            questionOpenedAtMs = System.currentTimeMillis()
                        )
                    }
                }
                if (res.flashcards.isNotEmpty()) {
                    res.flashcards.chunked(500).forEach { dao.upsertFlashcards(it) }
                }
                val msg = buildString {
                    append("Imported ")
                    if (res.questions.isNotEmpty()) append("${res.questions.size} MCQs")
                    if (res.questions.isNotEmpty() && res.flashcards.isNotEmpty()) append(" & ")
                    if (res.flashcards.isNotEmpty()) append("${res.flashcards.size} flashcards")
                }
                recordTransferLog("Pasted ($label): $msg")
                refreshStorageStats()
                showToast(msg)
            }.onFailure {
                val reason = it.message ?: "Unrecognized format"
                recordTransferLog("Paste import error: $reason")
                showToast("Import failed: $reason")
            }
            _transfer.value = BackgroundTransferState(active = false)
        }
    }

    private fun resolveDisplayName(uri: Uri): String {
        val resolver = getApplication<Application>().contentResolver
        return runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "study_file.html"
    }

    // -------------------------------------------------------------------------
    // VIDEOS & MEDICAL ARTICLES
    // -------------------------------------------------------------------------
    fun selectVideo(video: CoreBtrVideo?) {
        _activeVideo.value = video
    }

    fun addCustomVideo(title: String, subject: String, url: String) {
        if (title.isBlank() || url.isBlank()) return
        viewModelScope.launch {
            dao.upsertCustomVideo(
                CustomVideoEntity(
                    id = "cv_${UUID.randomUUID().toString().take(8)}",
                    title = title.trim(),
                    subject = subject,
                    url = url.trim()
                )
            )
            showToast("Video lecture added")
        }
    }

    fun saveVideoNote(videoId: String, text: String) {
        viewModelScope.launch {
            val prev = videoNotes.value.firstOrNull { it.videoId == videoId }
            dao.upsertVideoNote(
                VideoNoteEntity(
                    videoId = videoId,
                    notesText = text,
                    bookmarksJson = prev?.bookmarksJson ?: "[]"
                )
            )
        }
    }

    fun addVideoBookmark(videoId: String, timestampText: String, label: String) {
        viewModelScope.launch {
            val prev = videoNotes.value.firstOrNull { it.videoId == videoId }
            val list = runCatching {
                ImportersAndCrypto.json.decodeFromString<List<VideoBookmark>>(prev?.bookmarksJson ?: "[]")
            }.getOrDefault(emptyList()).toMutableList()
            list.add(0, VideoBookmark(label = label.ifBlank { "Key Pearl" }, timestampText = timestampText.ifBlank { "00:00" }))
            dao.upsertVideoNote(
                VideoNoteEntity(
                    videoId = videoId,
                    notesText = prev?.notesText ?: "",
                    bookmarksJson = ImportersAndCrypto.json.encodeToString(list.take(60))
                )
            )
            showToast("Timestamp bookmark saved")
        }
    }

    fun downloadVideoOffline(video: CoreBtrVideo) {
        val url = video.customUrl.ifBlank { "https://drive.google.com/uc?export=download&id=${video.driveId}" }
        val ok = mediaManager.enqueueBackgroundVideoDownload(url, video.title)
        if (ok) {
            _downloadHistory.update { (listOf("Video queued: ${video.title}") + it).take(30) }
            showToast("Background download started in Downloads/MedAtlas")
        } else {
            showToast("Unable to queue download")
        }
    }

    fun fetchArticleFromUrl(url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            _transfer.value = BackgroundTransferState(true, "Fetching Medical Article…", url.take(48), 0.35f)
            runCatching {
                val (title, body) = mediaManager.fetchMedicalArticle(url)
                val article = SavedArticleEntity(
                    id = "art_${UUID.randomUUID().toString().take(8)}",
                    title = title,
                    sourceUrl = url.trim(),
                    bodyText = body
                )
                dao.upsertArticle(article)
                showToast("Saved article: $title")
            }.onFailure {
                showToast("Could not fetch URL (${it.message}). Try Paste HTML/Text.")
            }
            _transfer.value = BackgroundTransferState(false)
        }
    }

    fun savePastedArticle(title: String, sourceUrl: String, bodyRaw: String) {
        if (bodyRaw.isBlank()) return
        viewModelScope.launch {
            val cleaned = ImportersAndCrypto.cleanAntiBotText(bodyRaw)
            dao.upsertArticle(
                SavedArticleEntity(
                    id = "art_${UUID.randomUUID().toString().take(8)}",
                    title = title.ifBlank { "Clinical Article" },
                    sourceUrl = sourceUrl.trim(),
                    bodyText = cleaned
                )
            )
            showToast("Article saved to MedAtlas Reader")
        }
    }

    fun toggleArticlePin(article: SavedArticleEntity) {
        viewModelScope.launch {
            dao.upsertArticle(article.copy(pinned = !article.pinned))
        }
    }

    fun deleteArticle(id: String) {
        viewModelScope.launch {
            dao.deleteArticle(id)
            showToast("Article removed")
        }
    }

    // -------------------------------------------------------------------------
    // FOCUS FOREST ENGINE (Timer + Procedural Audio + Room Log)
    // -------------------------------------------------------------------------
    fun setFocusDuration(mins: Int) {
        if (_focus.value.isRunning) return
        _focus.update { it.copy(durationMins = mins, remainingSec = mins * 60, completionBanner = "") }
    }

    fun setFocusSpecies(index: Int) {
        _focus.update { it.copy(speciesIdx = index.coerceIn(0, CurriculumCatalog.FOCUS_SPECIES.lastIndex)) }
    }

    fun setAmbientSound(mode: AmbientSoundMode) {
        _focus.update { it.copy(soundMode = mode) }
        if (_focus.value.isRunning) {
            focusAudio.setMode(mode)
        }
    }

    fun toggleFocusTimer() {
        if (_focus.value.isRunning) {
            focusTimerJob?.cancel()
            focusAudio.stop()
            _focus.update { it.copy(isRunning = false, remainingSec = it.durationMins * 60, completionBanner = "") }
            return
        }
        val mode = _focus.value.soundMode
        focusAudio.setMode(mode)
        _focus.update { it.copy(isRunning = true, completionBanner = "") }
        focusTimerJob?.cancel()
        focusTimerJob = viewModelScope.launch {
            while (_focus.value.remainingSec > 1 && _focus.value.isRunning) {
                delay(1000L)
                _focus.update { it.copy(remainingSec = (it.remainingSec - 1).coerceAtLeast(0)) }
            }
            if (_focus.value.isRunning) {
                focusAudio.stop()
                val snap = _focus.value
                val sp = CurriculumCatalog.FOCUS_SPECIES[snap.speciesIdx]
                val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                dao.insertFocusSession(
                    FocusSessionEntity(
                        dateKey = todayKey,
                        speciesId = sp.id,
                        durationMins = snap.durationMins
                    )
                )
                _focus.update {
                    it.copy(
                        isRunning = false,
                        remainingSec = it.durationMins * 60,
                        completionBanner = "${sp.name} planted in your Clinical Forest (${snap.durationMins}m)!"
                    )
                }
                showToast("${sp.name} planted! +${snap.durationMins}m focused")
            }
        }
    }

    // -------------------------------------------------------------------------
    // BUZZWORDS & LIGHTBOX
    // -------------------------------------------------------------------------
    fun openBuzzword(conceptKey: String) {
        val concept = CurriculumCatalog.CLINICAL_CONCEPTS.firstOrNull { it.key == conceptKey }
        val label = concept?.label ?: conceptKey.replace("_", " ").replaceFirstChar { it.uppercase() }
        val fcIds = flashcards.value.filter {
            it.front.contains(label, ignoreCase = true) || it.back.contains(label, ignoreCase = true)
        }.map { it.id }
        viewModelScope.launch(Dispatchers.IO) {
            val qIds = dao.findQuestionIdsByConcept("%$conceptKey%", "%$label%", 80)
            _buzzSheet.value = BuzzwordSheetState(conceptKey, label, qIds, fcIds)
        }
    }

    fun closeBuzzword() {
        _buzzSheet.value = null
    }

    fun openImageLightbox(url: String) {
        _lightboxUrl.value = url
    }

    fun closeImageLightbox() {
        _lightboxUrl.value = null
    }

    // -------------------------------------------------------------------------
    // LIBRARY, DEDUP & AES-256 ENCRYPTED VAULT
    // -------------------------------------------------------------------------
    fun updateModuleMetadata(moduleId: String, title: String, institute: String, subjectId: String, vault: String) {
        viewModelScope.launch {
            dao.updateModuleMeta(moduleId, title.trim(), institute, subjectId, vault)
            dao.updateQuestionsMetaForModule(moduleId, institute, subjectId, vault)
            showToast("Module updated")
        }
    }

    fun deleteModule(moduleId: String) {
        viewModelScope.launch {
            dao.deleteModule(moduleId)
            dao.deleteQuestionsByModule(moduleId)
            dao.deleteFlashcardsByModule(moduleId)
            showToast("Module removed")
        }
    }

    fun deduplicateQuestions() {
        viewModelScope.launch(Dispatchers.IO) {
            val all = dao.getAllQuestionStems()
            val seen = HashSet<String>(all.size)
            val dupIds = mutableListOf<String>()
            for (q in all) {
                val norm = q.stem.lowercase().replace(Regex("\\s+"), " ").take(140)
                if (!seen.add(norm)) dupIds += q.id
            }
            if (dupIds.isNotEmpty()) {
                dupIds.chunked(400).forEach { dao.deleteQuestionsByIds(it) }
                showToast("Removed ${dupIds.size} duplicate questions")
            } else {
                showToast("Library is already deduplicated")
            }
        }
    }

    fun exportEncryptedVault(targetUri: Uri, passphrase: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _transfer.value = BackgroundTransferState(true, "Encrypting AES-256 Vault…", "Deriving PBKDF2 key", 0.5f)
            runCatching {
                val backup = EncryptedVaultBackup(
                    exportedAt = System.currentTimeMillis(),
                    modules = dao.getAllModules(),
                    questions = dao.getAllQuestions(),
                    progress = dao.getAllProgress(),
                    flashcards = dao.getAllFlashcards(),
                    articles = dao.getAllArticles(),
                    videoNotes = dao.getAllVideoNotes(),
                    customVideos = dao.getAllCustomVideos(),
                    focusSessions = dao.getAllFocusSessions()
                )
                val payload = if (passphrase.isBlank()) {
                    ImportersAndCrypto.json.encodeToString(backup)
                } else {
                    ImportersAndCrypto.encryptVault(backup, passphrase)
                }
                getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
                showToast(if (passphrase.isBlank()) "JSON backup exported" else "AES-256 encrypted vault exported")
            }.onFailure {
                showToast("Export failed: ${it.message}")
            }
            _transfer.value = BackgroundTransferState(false)
        }
    }

    fun restoreEncryptedVault(sourceUri: Uri, passphrase: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _transfer.value = BackgroundTransferState(true, "Unlocking Vault Backup…", "Decrypting & restoring", 0.5f)
            runCatching {
                val raw = getApplication<Application>().contentResolver.openInputStream(sourceUri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: throw IllegalStateException("Cannot read backup file")
                val backup = ImportersAndCrypto.decryptVault(raw, passphrase)
                db.withTransaction {
                    backup.modules.forEach { dao.upsertModule(it) }
                    if (backup.questions.isNotEmpty()) backup.questions.chunked(500).forEach { dao.upsertQuestions(it) }
                    if (backup.progress.isNotEmpty()) backup.progress.chunked(500).forEach { dao.upsertProgressList(it) }
                    if (backup.flashcards.isNotEmpty()) backup.flashcards.chunked(500).forEach { dao.upsertFlashcards(it) }
                    if (backup.articles.isNotEmpty()) dao.upsertArticles(backup.articles)
                    if (backup.videoNotes.isNotEmpty()) dao.upsertVideoNotes(backup.videoNotes)
                    if (backup.customVideos.isNotEmpty()) dao.upsertCustomVideos(backup.customVideos)
                    if (backup.focusSessions.isNotEmpty()) dao.insertFocusSessions(backup.focusSessions)
                }
                showToast("Restored ${backup.questions.size} MCQs & ${backup.flashcards.size} cards")
            }.onFailure {
                showToast("Restore failed: check PIN or file format")
            }
            _transfer.value = BackgroundTransferState(false)
        }
    }

    fun optimizeMemoryCache() {
        mediaManager.clearBitmapCache()
        refreshStorageStats()
        showToast("PDF bitmap cache cleared & memory optimized")
    }

    fun resetProgressOnly() {
        viewModelScope.launch {
            dao.clearAllProgress()
            dao.resetDeckProgress("all")
            showToast("All study progress reset")
        }
    }

    fun wipeAllImportedData() {
        viewModelScope.launch {
            dao.clearModules()
            dao.clearQuestions()
            dao.clearAllProgress()
            dao.clearFlashcards()
            seedStarterFlashcardsIfEmpty()
            showToast("All imported modules and decks wiped")
        }
    }

    fun registerLocalPdf(pdfId: String, title: String) {
        viewModelScope.launch {
            dao.upsertLocalPdf(LocalPdfEntity(id = pdfId, title = title))
            refreshStorageStats()
        }
    }

    fun recordTransferLog(entry: String) {
        _downloadHistory.update { (listOf(entry) + it).take(30) }
    }

    override fun onCleared() {
        super.onCleared()
        focusAudio.stop()
        examTimerJob?.cancel()
        focusTimerJob?.cancel()
    }
}
