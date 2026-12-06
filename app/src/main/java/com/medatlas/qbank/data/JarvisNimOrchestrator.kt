package com.medatlas.qbank.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * MedAtlas OS v16.0.0 — Personal Medical JARVIS Multi-Agent NVIDIA NIM Orchestrator.
 *
 * Features:
 * - 3-Slot NVIDIA NIM API Key Pool (round-robin + automatic 429/401/503/timeout failover)
 * - 4 Specialized AI Agents with explicit NIM model fallback chains:
 *     1. Sentinel Monitor Agent (live telemetry analysis & algorithm weight tuning)
 *     2. Live UI Remodeler Agent (real-time Compose layout, section order, density & theme mutation)
 *     3. Clinical Socratic Attending Agent (in-question MCQ dissection + personal JARVIS chat)
 *     4. Auto-Populator Agent (generates targeted Cloze FSRS flashcards directly into Room DB)
 * - 100% graceful offline heuristic fallback when no keys are configured or device is offline.
 */

data class JarvisKeySlot(
    val slotIndex: Int, // 0, 1, 2
    val apiKey: String = "",
    val status: String = "UNSET", // UNSET, READY, ONLINE, ERROR, RATE_LIMITED
    val latencyMs: Long = 0L,
    val lastMessage: String = ""
) {
    val isConfigured: Boolean get() = apiKey.trim().length >= 12
    val maskedPreview: String
        get() = if (apiKey.length <= 12) apiKey else "${apiKey.take(8)}••••${apiKey.takeLast(4)}"
}

data class JarvisLiveLayoutState(
    val modeName: String = "Balanced Command",
    val accentPreset: String = "cyan", // cyan, emerald, amber, crimson, violet
    val layoutDensity: String = "balanced", // compact, balanced, zen
    val sectionOrder: List<String> = listOf("jarvis_pulse", "vector_skyline", "quick_launch", "metrics_strip", "subject_catalog"),
    val pinnedDirective: String = "Sentinel standing by — paste 1–3 NVIDIA NIM keys in Settings to unlock live multi-agent adaptation.",
    val focusSubjectId: String? = null,
    val showSkyline: Boolean = true,
    val showMetrics: Boolean = true,
    val fsrsTargetRetention: Float = 0.90f,
    val weakSubjectWeight: Float = 0.65f,
    val dailyMcqGoal: Int = 20,
    val autoMonitorEnabled: Boolean = true,
    val autoRemodelEnabled: Boolean = true
)

data class JarvisChatMessage(
    val id: String,
    val isUser: Boolean,
    val agentName: String,
    val text: String,
    val modelUsed: String = "",
    val latencyMs: Long = 0L,
    val timestampLabel: String = ""
)

data class JarvisAgentTrace(
    val time: String,
    val agent: String,
    val keySlot: Int,
    val model: String,
    val latencyMs: Long,
    val success: Boolean,
    val summary: String
)

data class JarvisGeneratedCard(
    val deckName: String,
    val subjectId: String,
    val front: String,
    val back: String
)

data class JarvisTelemetryContext(
    val totalQuestions: Int,
    val attempted: Int,
    val accuracyPercent: Int,
    val dueFlashcards: Int,
    val totalFlashcards: Int,
    val streakDays: Int,
    val totalXp: Int,
    val weakestSubjects: List<Triple<String, String, Int>>, // id, name, accuracy%
    val topErrorTags: List<Pair<String, Int>>
)

data class JarvisOrchestratorState(
    val keySlots: List<JarvisKeySlot> = listOf(JarvisKeySlot(0), JarvisKeySlot(1), JarvisKeySlot(2)),
    val layout: JarvisLiveLayoutState = JarvisLiveLayoutState(),
    val messages: List<JarvisChatMessage> = emptyList(),
    val traces: List<JarvisAgentTrace> = emptyList(),
    val activeAgentBanner: String = "",
    val isBusy: Boolean = false,
    val lastPrescription: String = "Complete a few MCQs or tap 'Run Sentinel Audit' so JARVIS can calibrate your study algorithm.",
    val recommendedSubjectId: String? = null,
    val totalNimCalls: Int = 0
) {
    val configuredKeyCount: Int get() = keySlots.count { it.isConfigured }
}

class JarvisNimOrchestrator(context: Context) {

    private val prefs = context.getSharedPreferences("medatlas_jarvis_v16", Context.MODE_PRIVATE)
    private val keyCursor = AtomicInteger(0)
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    companion object {
        private const val NIM_ENDPOINT = "https://integrate.api.nvidia.com/v1/chat/completions"

        // Verified live NVIDIA NIM model fallback chains
        val SENTINEL_MODELS = listOf(
            "nvidia/nemotron-3.5-lightning-30b-a3b",
            "z-ai/glm-5.3-flash",
            "google/gemma-3-12b-it"
        )
        val ATTENDING_MODELS = listOf(
            "nvidia/nemotron-3.5-super-vl-120b-a12b",
            "nvidia/nemotron-3-ultra-550b-a55b",
            "nvidia/nemotron-3.5-lightning-30b-a3b",
            "google/gemma-3-12b-it"
        )
        val REMODELER_MODELS = listOf(
            "nvidia/nemotron-3-ultra-550b-a55b",
            "nvidia/nemotron-3.5-super-vl-120b-a12b",
            "nvidia/nemotron-3.5-lightning-30b-a3b"
        )
    }

    fun loadInitialState(): JarvisOrchestratorState {
        val slots = (0..2).map { idx ->
            val k = prefs.getString("nim_key_$idx", "")?.trim().orEmpty()
            JarvisKeySlot(
                slotIndex = idx,
                apiKey = k,
                status = if (k.length >= 12) "READY" else "UNSET",
                lastMessage = if (k.length >= 12) "Ready in failover pool" else "Not configured"
            )
        }
        val orderCsv = prefs.getString("layout_order", "") ?: ""
        val order = orderCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf("jarvis_pulse", "vector_skyline", "quick_launch", "metrics_strip", "subject_catalog") }

        val layout = JarvisLiveLayoutState(
            modeName = prefs.getString("layout_mode", "Balanced Command") ?: "Balanced Command",
            accentPreset = prefs.getString("layout_accent", "cyan") ?: "cyan",
            layoutDensity = prefs.getString("layout_density", "balanced") ?: "balanced",
            sectionOrder = order,
            pinnedDirective = prefs.getString("layout_directive", null)
                ?: if (slots.any { it.isConfigured }) "JARVIS NIM Multi-Agent Engine armed (${slots.count { it.isConfigured }}/3 keys ready)."
                else "Paste 1–3 NVIDIA NIM API keys in Settings (⚙️) to activate live multi-agent JARVIS.",
            focusSubjectId = prefs.getString("layout_focus_sub", null)?.takeIf { it.isNotBlank() },
            showSkyline = prefs.getBoolean("layout_show_skyline", true),
            showMetrics = prefs.getBoolean("layout_show_metrics", true),
            fsrsTargetRetention = prefs.getFloat("algo_fsrs_ret", 0.90f),
            weakSubjectWeight = prefs.getFloat("algo_weak_wt", 0.65f),
            dailyMcqGoal = prefs.getInt("algo_daily_goal", 20),
            autoMonitorEnabled = prefs.getBoolean("auto_monitor", true),
            autoRemodelEnabled = prefs.getBoolean("auto_remodel", true)
        )

        val welcome = JarvisChatMessage(
            id = "jarvis_welcome",
            isUser = false,
            agentName = "JARVIS Core",
            text = if (slots.any { it.isConfigured }) {
                "Online with ${slots.count { it.isConfigured }}/3 NVIDIA NIM keys armed. Ask me to dissect any clinical concept, run a weakness audit, auto-generate FSRS flashcards, or remodel the app layout in real time."
            } else {
                "Ready in local heuristic mode. Open Settings (⚙️) or the Key Pool tab below to paste up to 3 NVIDIA NIM API keys (nvapi-...) to unleash the 4-Agent Nemotron/GLM/Gemma failover engine."
            },
            timestampLabel = nowTime()
        )

        return JarvisOrchestratorState(
            keySlots = slots,
            layout = layout,
            messages = listOf(welcome),
            lastPrescription = prefs.getString("last_prescription", "Tap 'Run Sentinel Audit' to calibrate your weak spots & FSRS weights.") ?: ""
        )
    }

    fun saveApiKeys(key1: String, key2: String, key3: String): List<JarvisKeySlot> {
        val cleaned = listOf(key1.trim(), key2.trim(), key3.trim())
        prefs.edit()
            .putString("nim_key_0", cleaned[0])
            .putString("nim_key_1", cleaned[1])
            .putString("nim_key_2", cleaned[2])
            .apply()
        return cleaned.mapIndexed { idx, k ->
            JarvisKeySlot(
                slotIndex = idx,
                apiKey = k,
                status = if (k.length >= 12) "READY" else "UNSET",
                lastMessage = if (k.length >= 12) "Saved in pool" else "Not configured"
            )
        }
    }

    fun saveLayoutState(layout: JarvisLiveLayoutState) {
        prefs.edit()
            .putString("layout_mode", layout.modeName)
            .putString("layout_accent", layout.accentPreset)
            .putString("layout_density", layout.layoutDensity)
            .putString("layout_order", layout.sectionOrder.joinToString(","))
            .putString("layout_directive", layout.pinnedDirective)
            .putString("layout_focus_sub", layout.focusSubjectId ?: "")
            .putBoolean("layout_show_skyline", layout.showSkyline)
            .putBoolean("layout_show_metrics", layout.showMetrics)
            .putFloat("algo_fsrs_ret", layout.fsrsTargetRetention)
            .putFloat("algo_weak_wt", layout.weakSubjectWeight)
            .putInt("algo_daily_goal", layout.dailyMcqGoal)
            .putBoolean("auto_monitor", layout.autoMonitorEnabled)
            .putBoolean("auto_remodel", layout.autoRemodelEnabled)
            .apply()
    }

    fun savePrescription(text: String) {
        prefs.edit().putString("last_prescription", text).apply()
    }

    private fun nowTime(): String = timeFmt.format(Date())

    private data class NimCallResult(
        val content: String,
        val model: String,
        val keySlot: Int,
        val latencyMs: Long
    )

    /**
     * Core Multi-Key + Multi-Model Failover Dispatcher against NVIDIA NIM REST API.
     */
    private suspend fun callNimWithFallback(
        agentName: String,
        models: List<String>,
        keys: List<JarvisKeySlot>,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int = 900,
        temperature: Double = 0.25
    ): Pair<Result<NimCallResult>, List<JarvisAgentTrace>> = withContext(Dispatchers.IO) {
        val activeKeys = keys.filter { it.isConfigured }
        val traces = mutableListOf<JarvisAgentTrace>()
        if (activeKeys.isEmpty()) {
            traces += JarvisAgentTrace(nowTime(), agentName, -1, "local-heuristic", 2L, false, "No NIM keys configured")
            return@withContext Result.failure<NimCallResult>(IllegalStateException("NO_NIM_KEYS")) to traces
        }

        var lastError: Throwable? = null
        val startOffset = keyCursor.getAndIncrement()

        for (model in models) {
            for (attempt in activeKeys.indices) {
                val slot = activeKeys[(startOffset + attempt) % activeKeys.size]
                val t0 = System.currentTimeMillis()
                try {
                    val reply = executeSingleNimCall(
                        apiKey = slot.apiKey,
                        model = model,
                        systemPrompt = systemPrompt,
                        userPrompt = userPrompt,
                        maxTokens = maxTokens,
                        temperature = temperature,
                        timeoutMs = 24_000
                    )
                    val elapsed = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                    traces += JarvisAgentTrace(
                        time = nowTime(),
                        agent = agentName,
                        keySlot = slot.slotIndex + 1,
                        model = model.substringAfterLast("/"),
                        latencyMs = elapsed,
                        success = true,
                        summary = "OK (${reply.length} chars)"
                    )
                    return@withContext Result.success(
                        NimCallResult(reply, model, slot.slotIndex + 1, elapsed)
                    ) to traces
                } catch (e: Exception) {
                    val elapsed = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                    lastError = e
                    traces += JarvisAgentTrace(
                        time = nowTime(),
                        agent = agentName,
                        keySlot = slot.slotIndex + 1,
                        model = model.substringAfterLast("/"),
                        latencyMs = elapsed,
                        success = false,
                        summary = (e.message ?: "Error").take(46)
                    )
                }
            }
        }
        Result.failure<NimCallResult>(lastError ?: IllegalStateException("All NIM models & keys failed")) to traces
    }

    private fun executeSingleNimCall(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int,
        temperature: Double,
        timeoutMs: Int
    ): String {
        val url = URL(NIM_ENDPOINT)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12_000
            readTimeout = timeoutMs
            doOutput = true
            setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
        }

        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", temperature)
            put("max_tokens", maxTokens)
            put("stream", false)
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userPrompt))
                }
            )
        }

        conn.outputStream.use { os ->
            os.write(payload.toString().toByteArray(Charsets.UTF_8))
        }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val rawBody = stream?.use { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
        conn.disconnect()

        if (code !in 200..299) {
            throw IllegalStateException("HTTP $code: ${rawBody.take(120)}")
        }

        val json = JSONObject(rawBody)
        val msg = json.getJSONArray("choices").getJSONObject(0).getJSONObject("message")
        val content = msg.optString("content", "").trim()
        val reasoning = msg.optString("reasoning_content", "").trim()
        return content.ifBlank { reasoning }.ifBlank { throw IllegalStateException("Empty NIM response") }
    }

    /**
     * Pings all 3 pasted keys in parallel to verify health & latency.
     */
    suspend fun testAllKeys(slots: List<JarvisKeySlot>): List<JarvisKeySlot> = coroutineScope {
        slots.map { slot ->
            async(Dispatchers.IO) {
                if (!slot.isConfigured) {
                    slot.copy(status = "UNSET", latencyMs = 0L, lastMessage = "Paste nvapi-... key")
                } else {
                    val t0 = System.currentTimeMillis()
                    try {
                        executeSingleNimCall(
                            apiKey = slot.apiKey,
                            model = SENTINEL_MODELS.first(),
                            systemPrompt = "Reply with OK.",
                            userPrompt = "Ping",
                            maxTokens = 8,
                            temperature = 0.0,
                            timeoutMs = 15_000
                        )
                        val ms = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                        slot.copy(status = "ONLINE", latencyMs = ms, lastMessage = "Active · ${ms}ms")
                    } catch (e: Exception) {
                        val ms = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
                        val msg = e.message ?: "Failed"
                        val st = if (msg.contains("429")) "RATE_LIMITED" else "ERROR"
                        slot.copy(status = st, latencyMs = ms, lastMessage = msg.take(40))
                    }
                }
            }
        }.awaitAll()
    }

    /**
     * AGENT 1: Sentinel Telemetry Monitor — analyzes live activity & prescribes algorithm weights + focus subject.
     */
    suspend fun runSentinelAudit(
        keys: List<JarvisKeySlot>,
        currentLayout: JarvisLiveLayoutState,
        telemetry: JarvisTelemetryContext
    ): Triple<JarvisLiveLayoutState, String, List<JarvisAgentTrace>> {
        val weakestDesc = telemetry.weakestSubjects.joinToString(", ") { "${it.second} (${it.first}: ${it.third}%)" }
            .ifBlank { "None attempted yet" }
        val errorDesc = telemetry.topErrorTags.joinToString(", ") { "${it.first}:${it.second}" }
            .ifBlank { "No errors tagged" }

        val sys = """
            You are JARVIS Sentinel, an autonomous medical exam telemetry AI for INI-CET / NEET-PG / USMLE.
            Respond ONLY with valid compact JSON (no markdown fences) matching:
            {
              "prescription": "1-2 sharp sentences diagnosing study state and exact next move",
              "pinnedDirective": "short <=85 char live command bar directive",
              "focusSubjectId": "subject id from weakest list or empty string",
              "fsrsTargetRetention": 0.90,
              "weakSubjectWeight": 0.70,
              "dailyMcqGoal": 25,
              "recommendedAccent": "cyan|emerald|amber|crimson|violet"
            }
        """.trimIndent()

        val prompt = """
            Live Student Telemetry:
            - Total MCQs in Vault: ${telemetry.totalQuestions}
            - Attempted: ${telemetry.attempted} | Overall Accuracy: ${telemetry.accuracyPercent}%
            - Flashcards Due: ${telemetry.dueFlashcards} / ${telemetry.totalFlashcards}
            - Streak: ${telemetry.streakDays}d | XP: ${telemetry.totalXp}
            - Weakest Subjects: $weakestDesc
            - Top Error Tags: $errorDesc
            Calibrate the study algorithm now.
        """.trimIndent()

        val (res, traces) = callNimWithFallback(
            agentName = "Sentinel",
            models = SENTINEL_MODELS,
            keys = keys,
            systemPrompt = sys,
            userPrompt = prompt,
            maxTokens = 420,
            temperature = 0.2
        )

        res.onSuccess { nim ->
            val obj = extractJsonObject(nim.content)
            if (obj != null) {
                val focusId = obj.optString("focusSubjectId", "").trim().takeIf { it.isNotBlank() && CurriculumCatalog.SUBJECT_BY_ID.containsKey(it) }
                    ?: telemetry.weakestSubjects.firstOrNull()?.first
                val updated = currentLayout.copy(
                    pinnedDirective = obj.optString("pinnedDirective", currentLayout.pinnedDirective).take(110),
                    focusSubjectId = focusId,
                    fsrsTargetRetention = obj.optDouble("fsrsTargetRetention", 0.90).toFloat().coerceIn(0.82f, 0.96f),
                    weakSubjectWeight = obj.optDouble("weakSubjectWeight", 0.65).toFloat().coerceIn(0.3f, 0.95f),
                    dailyMcqGoal = obj.optInt("dailyMcqGoal", 20).coerceIn(10, 120),
                    accentPreset = if (currentLayout.autoRemodelEnabled) {
                        normalizeAccent(obj.optString("recommendedAccent", currentLayout.accentPreset))
                    } else currentLayout.accentPreset
                )
                val presc = obj.optString("prescription", updated.pinnedDirective)
                saveLayoutState(updated)
                savePrescription(presc)
                return Triple(updated, presc, traces)
            }
        }

        // Instant zero-lag local heuristic fallback when offline or keys unset
        val weakest = telemetry.weakestSubjects.firstOrNull()
        val heuristicPresc = when {
            telemetry.totalQuestions == 0 -> "Vault is empty — import your INI-CET or USMLE QBank files first to unlock adaptive drills."
            telemetry.dueFlashcards >= 15 -> "${telemetry.dueFlashcards} FSRS flashcards are due. Clear a 10-minute recall sweep before starting new MCQs."
            weakest != null && weakest.third < 65 -> "Priority bottleneck: ${weakest.second} (${weakest.third}% accuracy). JARVIS raised weak-subject weight to 85% and targeted ${weakest.second}."
            else -> "Accuracy steady at ${telemetry.accuracyPercent}%. Push a 20-MCQ timed exam sprint to expand speed under pressure."
        }
        val heuristicLayout = currentLayout.copy(
            pinnedDirective = heuristicPresc.take(105),
            focusSubjectId = weakest?.first ?: currentLayout.focusSubjectId,
            fsrsTargetRetention = if (telemetry.accuracyPercent in 1..64) 0.93f else 0.90f,
            weakSubjectWeight = if (weakest != null && weakest.third < 65) 0.85f else 0.65f,
            sectionOrder = if (telemetry.dueFlashcards >= 15) {
                listOf("jarvis_pulse", "quick_launch", "vector_skyline", "metrics_strip", "subject_catalog")
            } else currentLayout.sectionOrder
        )
        saveLayoutState(heuristicLayout)
        savePrescription(heuristicPresc)
        return Triple(heuristicLayout, heuristicPresc, traces)
    }

    /**
     * AGENT 2: Live UI Remodeler Agent — actively restructures the app layout, density, section order & theme in real time!
     */
    suspend fun runLiveUiRemodel(
        keys: List<JarvisKeySlot>,
        currentLayout: JarvisLiveLayoutState,
        userCommand: String,
        telemetry: JarvisTelemetryContext
    ): Triple<JarvisLiveLayoutState, String, List<JarvisAgentTrace>> {
        val sys = """
            You are JARVIS Live UI Remodeler inside MedAtlas Android OS.
            Translate the user's request into a LIVE UI mutation JSON (ONLY valid JSON, no markdown):
            {
              "modeName": "2-3 word mode title",
              "accentPreset": "cyan|emerald|amber|crimson|violet",
              "layoutDensity": "compact|balanced|zen",
              "sectionOrder": ["jarvis_pulse","vector_skyline","quick_launch","metrics_strip","subject_catalog"],
              "showSkyline": true,
              "showMetrics": true,
              "pinnedDirective": "concise active directive <= 90 chars",
              "focusSubjectId": "optional subject id like pathology/medicine/usmle_cardio or empty",
              "summary": "1 concise sentence confirming the live remodel applied"
            }
            Allowed sectionOrder tokens ONLY: jarvis_pulse, vector_skyline, quick_launch, metrics_strip, subject_catalog.
        """.trimIndent()

        val prompt = """
            Current Layout: mode=${currentLayout.modeName}, accent=${currentLayout.accentPreset}, density=${currentLayout.layoutDensity}, order=${currentLayout.sectionOrder}
            Weakest subject: ${telemetry.weakestSubjects.firstOrNull()?.let { "${it.second} (${it.first}, ${it.third}%)" } ?: "none"}
            User Remodel Command: "$userCommand"
        """.trimIndent()

        val (res, traces) = callNimWithFallback(
            agentName = "UI Remodeler",
            models = REMODELER_MODELS,
            keys = keys,
            systemPrompt = sys,
            userPrompt = prompt,
            maxTokens = 450,
            temperature = 0.2
        )

        val allowedSections = setOf("jarvis_pulse", "vector_skyline", "quick_launch", "metrics_strip", "subject_catalog")

        res.onSuccess { nim ->
            val obj = extractJsonObject(nim.content)
            if (obj != null) {
                val rawOrder = obj.optJSONArray("sectionOrder")
                val parsedOrder = mutableListOf<String>()
                if (rawOrder != null) {
                    for (i in 0 until rawOrder.length()) {
                        val s = rawOrder.optString(i).trim()
                        if (s in allowedSections && s !in parsedOrder) parsedOrder += s
                    }
                }
                allowedSections.forEach { if (it !in parsedOrder) parsedOrder += it }

                val focusSub = obj.optString("focusSubjectId", "").trim()
                    .takeIf { it.isNotBlank() && CurriculumCatalog.SUBJECT_BY_ID.containsKey(it) }

                val next = currentLayout.copy(
                    modeName = obj.optString("modeName", "Adaptive Mode").ifBlank { "Adaptive Mode" },
                    accentPreset = normalizeAccent(obj.optString("accentPreset", currentLayout.accentPreset)),
                    layoutDensity = normalizeDensity(obj.optString("layoutDensity", currentLayout.layoutDensity)),
                    sectionOrder = parsedOrder,
                    showSkyline = obj.optBoolean("showSkyline", true),
                    showMetrics = obj.optBoolean("showMetrics", true),
                    pinnedDirective = obj.optString("pinnedDirective", "Live layout remodeled by JARVIS.").take(110),
                    focusSubjectId = focusSub ?: currentLayout.focusSubjectId
                )
                saveLayoutState(next)
                val summary = obj.optString("summary", "Remodeled UI to ${next.modeName} (${next.accentPreset} · ${next.layoutDensity}).")
                return Triple(next, summary, traces)
            }
        }

        // Fast deterministic local remodel parser when offline / no keys
        val lower = userCommand.lowercase(Locale.US)
        val nextAccent = when {
            "emerald" in lower || "green" in lower -> "emerald"
            "amber" in lower || "gold" in lower -> "amber"
            "crimson" in lower || "red" in lower || "sprint" in lower || "exam" in lower -> "crimson"
            "violet" in lower || "purple" in lower -> "violet"
            "cyan" in lower || "blue" in lower -> "cyan"
            else -> currentLayout.accentPreset
        }
        val nextDensity = when {
            "zen" in lower || "minimal" in lower || "clean" in lower -> "zen"
            "compact" in lower || "dense" in lower || "sprint" in lower -> "compact"
            else -> "balanced"
        }
        val nextOrder = when {
            "weak" in lower || "sniper" in lower -> listOf("jarvis_pulse", "metrics_strip", "subject_catalog", "quick_launch", "vector_skyline")
            "sprint" in lower || "exam" in lower -> listOf("jarvis_pulse", "quick_launch", "metrics_strip", "subject_catalog", "vector_skyline")
            "zen" in lower || "minimal" in lower -> listOf("jarvis_pulse", "subject_catalog", "quick_launch", "vector_skyline", "metrics_strip")
            else -> listOf("jarvis_pulse", "vector_skyline", "quick_launch", "metrics_strip", "subject_catalog")
        }
        val nextMode = when {
            "sprint" in lower || "exam" in lower -> "Exam Sprint"
            "weak" in lower || "sniper" in lower -> "Weak-Spot Sniper"
            "zen" in lower || "minimal" in lower -> "Zen Minimalist"
            "fsrs" in lower || "card" in lower -> "FSRS Rescue"
            else -> "Balanced Command"
        }
        val next = currentLayout.copy(
            modeName = nextMode,
            accentPreset = nextAccent,
            layoutDensity = nextDensity,
            sectionOrder = nextOrder,
            showSkyline = "zen" !in lower && "hide skyline" !in lower,
            showMetrics = "minimal" !in lower,
            pinnedDirective = "Live Remodel Active: $nextMode ($nextAccent · $nextDensity)",
            focusSubjectId = telemetry.weakestSubjects.firstOrNull()?.first ?: currentLayout.focusSubjectId
        )
        saveLayoutState(next)
        return Triple(next, "Applied live remodel: $nextMode ($nextAccent palette, $nextDensity density, sections reordered).", traces)
    }

    /**
     * AGENT 3: Clinical Socratic Attending Agent — answers clinical doubts & dissects active QBank MCQs.
     */
    suspend fun askClinicalAttending(
        keys: List<JarvisKeySlot>,
        userQuestion: String,
        telemetry: JarvisTelemetryContext,
        activeMcqContext: String? = null
    ): Pair<JarvisChatMessage, List<JarvisAgentTrace>> {
        val sys = """
            You are JARVIS Clinical Attending — an elite medical professor for INI-CET, NEET-PG, and USMLE Step 1/2 CK.
            Be razor-sharp, high-yield, structured with concise bullet points, pathognomonic buzzwords, and distractor differentiation.
            Never waffle. Keep responses crisp (under 220 words) so they scan cleanly on a medical tablet.
        """.trimIndent()

        val prompt = buildString {
            if (!activeMcqContext.isNullOrBlank()) {
                append("ACTIVE MCQ CONTEXT:\n").append(activeMcqContext.take(1800)).append("\n\n")
            }
            append("STUDENT TELEMETRY: Acc=${telemetry.accuracyPercent}%, Weakest=${telemetry.weakestSubjects.firstOrNull()?.second ?: "N/A"}, DueCards=${telemetry.dueFlashcards}\n")
            append("USER REQUEST: ").append(userQuestion)
        }

        val (res, traces) = callNimWithFallback(
            agentName = "Attending",
            models = ATTENDING_MODELS,
            keys = keys,
            systemPrompt = sys,
            userPrompt = prompt,
            maxTokens = 700,
            temperature = 0.25
        )

        return res.fold(
            onSuccess = { nim ->
                JarvisChatMessage(
                    id = "jm_${System.currentTimeMillis()}",
                    isUser = false,
                    agentName = "JARVIS Attending · Key #${nim.keySlot}",
                    text = nim.content,
                    modelUsed = nim.model.substringAfterLast("/"),
                    latencyMs = nim.latencyMs,
                    timestampLabel = nowTime()
                ) to traces
            },
            onFailure = { err ->
                val offlineMsg = if (err.message == "NO_NIM_KEYS") {
                    "No NVIDIA NIM API key pasted yet. Tap the Settings (⚙️) icon in the top bar or switch to the '3-Key Pool' tab below to paste 1–3 free NIM keys (nvapi-...) for live Nemotron-Ultra & Super-120B clinical tutoring."
                } else {
                    "All configured NIM keys/models were unreachable (${err.message?.take(80)}). Check internet or add a backup key in Settings (⚙️)."
                }
                JarvisChatMessage(
                    id = "jm_${System.currentTimeMillis()}",
                    isUser = false,
                    agentName = "JARVIS Core (Offline Fallback)",
                    text = offlineMsg,
                    timestampLabel = nowTime()
                ) to traces
            }
        )
    }

    /**
     * AGENT 4: Auto-Populator Agent — synthesizes targeted high-yield Cloze FSRS flashcards directly into Room DB.
     */
    suspend fun generateTargetedFlashcards(
        keys: List<JarvisKeySlot>,
        subjectId: String,
        topicHint: String,
        count: Int = 5
    ): Triple<List<JarvisGeneratedCard>, String, List<JarvisAgentTrace>> {
        val subName = CurriculumCatalog.SUBJECT_BY_ID[subjectId]?.name ?: "Internal Medicine"
        val sys = """
            You are JARVIS Auto-Populator for high-yield INI-CET & USMLE FSRS flashcards.
            Return ONLY a JSON object (no markdown fences):
            {
              "cards": [
                {"front": "Question with {{c1::key answer}} cloze", "back": "Concise 1-2 line clinical pearl & mechanism"}
              ]
            }
        """.trimIndent()
        val prompt = "Generate $count ultra-high-yield exam-tested Cloze flashcards for $subName focusing on: ${topicHint.ifBlank { "highest-yield exam traps and differentials" }}."

        val (res, traces) = callNimWithFallback(
            agentName = "Populator",
            models = ATTENDING_MODELS,
            keys = keys,
            systemPrompt = sys,
            userPrompt = prompt,
            maxTokens = 1000,
            temperature = 0.3
        )

        res.onSuccess { nim ->
            val obj = extractJsonObject(nim.content)
            val arr = obj?.optJSONArray("cards")
            if (arr != null && arr.length() > 0) {
                val out = mutableListOf<JarvisGeneratedCard>()
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val f = item.optString("front", "").trim()
                    val b = item.optString("back", "").trim()
                    if (f.isNotBlank()) {
                        out += JarvisGeneratedCard(
                            deckName = "JARVIS AI · $subName",
                            subjectId = subjectId,
                            front = f,
                            back = b.ifBlank { f }
                        )
                    }
                }
                if (out.isNotEmpty()) {
                    return Triple(out, "JARVIS Auto-Populator injected ${out.size} Cloze cards into 'JARVIS AI · $subName' (${nim.model.substringAfterLast("/")}).", traces)
                }
            }
        }

        return Triple(
            emptyList(),
            "Paste at least 1 NVIDIA NIM key in Settings (⚙️) to auto-populate AI flashcards into Room DB.",
            traces
        )
    }

    private fun extractJsonObject(raw: String): JSONObject? {
        val cleaned = raw.trim()
            .removePrefix("```json").removePrefix("```")
            .removeSuffix("```").trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching { JSONObject(cleaned.substring(start, end + 1)) }.getOrNull()
    }

    private fun normalizeAccent(raw: String): String = when (raw.lowercase(Locale.US).trim()) {
        "emerald", "green" -> "emerald"
        "amber", "gold" -> "amber"
        "crimson", "red", "rose" -> "crimson"
        "violet", "purple", "indigo" -> "violet"
        else -> "cyan"
    }

    private fun normalizeDensity(raw: String): String = when (raw.lowercase(Locale.US).trim()) {
        "compact" -> "compact"
        "zen", "minimal" -> "zen"
        else -> "balanced"
    }
}
