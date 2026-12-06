package com.medatlas.qbank.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.JarvisLiveLayoutState
import com.medatlas.qbank.data.JarvisOrchestratorState
import com.medatlas.qbank.ui.components.CrispVectorCard
import com.medatlas.qbank.ui.components.OxygenIconOrbButton
import com.medatlas.qbank.ui.components.OxygenPopButton
import com.medatlas.qbank.ui.components.OxygenPopOutlinedButton
import com.medatlas.qbank.ui.components.OxygenSegmentPill
import com.medatlas.qbank.ui.components.VectorSectionHeaderCard
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily

/**
 * MedAtlas OS v16.0.0 — Personal Medical JARVIS Command Center, Live UI Remodeler & 3-Key NIM Pool.
 */
@Composable
fun JarvisScreen(
    isTablet: Boolean,
    jarvis: JarvisOrchestratorState,
    onAskJarvis: (String) -> Unit,
    onRunSentinelAudit: () -> Unit,
    onRunLiveRemodel: (String) -> Unit,
    onApplyDirectLayout: (JarvisLiveLayoutState) -> Unit,
    onGenerateFlashcards: (subjectId: String, topic: String) -> Unit,
    onSaveKeys: (k1: String, k2: String, k3: String) -> Unit,
    onTestAllKeys: () -> Unit,
    onLaunchWeakestDrill: () -> Unit
) {
    val studio = LocalStudioColors.current
    var activeSubTab by remember { mutableStateOf("chat") } // "chat", "remodel", "keys"
    var chatDraft by remember { mutableStateOf("") }
    var remodelDraft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(studio.canvas)
            .imePadding()
            .padding(horizontal = if (isTablet) 24.dp else 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        VectorSectionHeaderCard(
            eyebrow = "NVIDIA NIM 4-AGENT ORCHESTRATOR · ${jarvis.configuredKeyCount}/3 KEYS ARMED",
            title = "Personal Medical JARVIS",
            subtitle = if (jarvis.activeAgentBanner.isNotBlank()) jarvis.activeAgentBanner else jarvis.lastPrescription,
            accent = studio.primary,
            motif = "vault",
            trailingAction = {
                OxygenPopButton(
                    text = if (jarvis.isBusy) "Running…" else "Sentinel Audit",
                    onClick = onRunSentinelAudit,
                    icon = Icons.Outlined.Radar,
                    accentColor = studio.emerald,
                    enabled = !jarvis.isBusy,
                    compact = true
                )
            }
        )

        // Sub-Tab Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OxygenSegmentPill(
                label = "JARVIS Attending Chat",
                selected = activeSubTab == "chat",
                onClick = { activeSubTab = "chat" },
                icon = Icons.Outlined.Psychology,
                accentColor = studio.primary
            )
            OxygenSegmentPill(
                label = "Live UI Remodeler",
                selected = activeSubTab == "remodel",
                onClick = { activeSubTab = "remodel" },
                icon = Icons.Outlined.AutoFixHigh,
                accentColor = studio.emerald
            )
            OxygenSegmentPill(
                label = "3-Key NIM Pool (${jarvis.configuredKeyCount}/3)",
                selected = activeSubTab == "keys",
                onClick = { activeSubTab = "keys" },
                icon = Icons.Outlined.Key,
                accentColor = studio.gold
            )
        }

        when (activeSubTab) {
            "chat" -> {
                // Quick Clinical & Auto-Population Action Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OxygenPopOutlinedButton(
                        text = "Audit My Weaknesses",
                        onClick = onRunSentinelAudit,
                        icon = Icons.Outlined.Radar,
                        accentColor = studio.emerald,
                        compact = true
                    )
                    OxygenPopOutlinedButton(
                        text = "Auto-Generate 5 Cloze Cards",
                        onClick = {
                            val targetSub = jarvis.recommendedSubjectId ?: jarvis.layout.focusSubjectId ?: "medicine"
                            onGenerateFlashcards(targetSub, "highest-yield exam traps and differentials")
                        },
                        icon = Icons.Outlined.Style,
                        accentColor = studio.gold,
                        compact = true
                    )
                    OxygenPopOutlinedButton(
                        text = "Drill Weakest Subject",
                        onClick = onLaunchWeakestDrill,
                        icon = Icons.Outlined.Bolt,
                        accentColor = studio.rose,
                        compact = true
                    )
                    OxygenPopOutlinedButton(
                        text = "Remodel for Exam Sprint",
                        onClick = { onRunLiveRemodel("Switch to compact crimson Exam Sprint mode prioritizing quick launch and weak subjects") },
                        icon = Icons.Outlined.AutoFixHigh,
                        accentColor = studio.primary,
                        compact = true
                    )
                }

                // Messages Feed
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    jarvis.messages.forEach { msg ->
                        val bg = if (msg.isUser) studio.primary.copy(alpha = 0.14f) else studio.card
                        val borderCol = if (msg.isUser) studio.primary.copy(alpha = 0.45f) else studio.border
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = bg,
                            border = BorderStroke(1.dp, borderCol),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (msg.isUser) "YOU" else msg.agentName.uppercase(),
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (msg.isUser) studio.primary else studio.emerald
                                    )
                                    val meta = buildString {
                                        if (msg.modelUsed.isNotBlank()) append("${msg.modelUsed} · ")
                                        if (msg.latencyMs > 0) append("${msg.latencyMs}ms · ")
                                        append(msg.timestampLabel)
                                    }
                                    Text(
                                        text = meta,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.sp,
                                        color = studio.inkMuted
                                    )
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 22.sp,
                                    color = studio.ink
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // Bottom Chat Input Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = chatDraft,
                        onValueChange = { chatDraft = it },
                        placeholder = { Text("Ask JARVIS any clinical differential, mnemonic, or say 'remodel...'") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OxygenPopButton(
                        text = "Send",
                        onClick = {
                            val q = chatDraft.trim()
                            if (q.isNotEmpty()) {
                                chatDraft = ""
                                if (q.lowercase().contains("remodel") || q.lowercase().contains("layout") || q.lowercase().contains("switch theme")) {
                                    onRunLiveRemodel(q)
                                } else {
                                    onAskJarvis(q)
                                }
                            }
                        },
                        icon = Icons.AutoMirrored.Outlined.Send,
                        accentColor = studio.primary,
                        enabled = !jarvis.isBusy && chatDraft.isNotBlank(),
                        compact = true
                    )
                }
            }

            "remodel" -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Natural Language Live App Remodeler
                    CrispVectorCard(accentColor = studio.emerald, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Natural-Language Live UI Remodeler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = studio.ink)
                            Text(
                                "Tell JARVIS how to restructure your workspace right now — it calls the UI Remodeler Agent (Nemotron Ultra → Super 120B) and mutates live layout order, density, theme accent, and focus subject immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = studio.inkMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = remodelDraft,
                                    onValueChange = { remodelDraft = it },
                                    placeholder = { Text("e.g. Compact emerald mode, put subjects first…") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                OxygenPopButton(
                                    text = "Remodel",
                                    onClick = {
                                        if (remodelDraft.isNotBlank()) {
                                            onRunLiveRemodel(remodelDraft.trim())
                                            remodelDraft = ""
                                        }
                                    },
                                    icon = Icons.Outlined.AutoFixHigh,
                                    accentColor = studio.emerald,
                                    enabled = !jarvis.isBusy && remodelDraft.isNotBlank(),
                                    compact = true
                                )
                            }

                            // 1-Tap Instant Remodel Presets
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "Balanced Command" to "Balanced cyan command layout with vector skyline first",
                                    "Exam Sprint" to "Switch to compact crimson Exam Sprint mode prioritizing quick launch and metrics",
                                    "Weak-Spot Sniper" to "Weak-Spot Sniper amber mode putting subject catalog and metrics on top",
                                    "Zen Minimalist" to "Zen minimalist violet mode hiding clutter and focusing strictly on subjects",
                                    "FSRS Rescue" to "Emerald FSRS rescue mode putting quick launch and flashcards first"
                                ).forEach { (label, cmd) ->
                                    OxygenSegmentPill(
                                        label = label,
                                        selected = jarvis.layout.modeName.equals(label, ignoreCase = true),
                                        onClick = { onRunLiveRemodel(cmd) },
                                        accentColor = studio.primary
                                    )
                                }
                            }
                        }
                    }

                    // Instant Direct Theme Accent & Density Controls
                    CrispVectorCard(accentColor = studio.primary, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Live Theme Accent & Layout Density", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = studio.ink)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple("cyan", "Surgical Cyan", Color(0xFF38BDF8)),
                                    Triple("emerald", "Clinical Emerald", Color(0xFF10B981)),
                                    Triple("amber", "Obsidian Gold", Color(0xFFF59E0B)),
                                    Triple("crimson", "Exam Crimson", Color(0xFFF43F5E)),
                                    Triple("violet", "Neural Violet", Color(0xFF8B5CF6))
                                ).forEach { (key, label, swatch) ->
                                    OxygenSegmentPill(
                                        label = label,
                                        selected = jarvis.layout.accentPreset == key,
                                        onClick = { onApplyDirectLayout(jarvis.layout.copy(accentPreset = key)) },
                                        accentColor = swatch
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("compact" to "Compact", "balanced" to "Balanced", "zen" to "Zen Focus").forEach { (k, lbl) ->
                                    OxygenSegmentPill(
                                        label = lbl,
                                        selected = jarvis.layout.layoutDensity == k,
                                        onClick = { onApplyDirectLayout(jarvis.layout.copy(layoutDensity = k)) },
                                        accentColor = studio.primary
                                    )
                                }
                            }
                            Text(
                                text = "Active Section Order: ${jarvis.layout.sectionOrder.joinToString(" → ")}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = studio.inkMuted
                            )
                            Text(
                                text = "Adaptive Algorithm: FSRS Retention ${(jarvis.layout.fsrsTargetRetention * 100).toInt()}% · Weak-Subject Weight ${(jarvis.layout.weakSubjectWeight * 100).toInt()}% · Daily Goal ${jarvis.layout.dailyMcqGoal} MCQs",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = studio.emerald
                            )
                        }
                    }

                    // Advanced JARVIS Capabilities Roadmap Card
                    CrispVectorCard(accentColor = studio.gold, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Active & Next-Gen JARVIS Capabilities", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = studio.ink)
                            listOf(
                                "LIVE · 3-Key NVIDIA NIM Failover Pool (Auto-rotates keys + falls back across Nemotron Ultra / Super 120B / Lightning / GLM / Gemma)",
                                "LIVE · Sentinel Activity Monitor (Auto-audits accuracy, error tags & due cards to retune FSRS & priority queues)",
                                "LIVE · Real-Time UI Remodeler (Mutates Home layout order, accent theme, density & focus tower dynamically)",
                                "LIVE · In-Question 'Ask JARVIS' Attending (Tap on any MCQ in Study to dissect all 4 distractors + save to FSRS)",
                                "LIVE · Auto-Populator (Synthesizes targeted Cloze {{c1::...}} flashcards straight into Room SQLite)",
                                "NEXT · S-Pen Ink OCR Concept Linker, Mistake-to-Audio Podcast Briefing & Trap-Mutator Question Rewriter"
                            ).forEach { line ->
                                Text("• $line", style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }

            else -> {
                // 3-Key NVIDIA NIM API Pool & Agent Trace Console
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NimThreeKeyPoolEditor(
                        jarvis = jarvis,
                        onSaveKeys = onSaveKeys,
                        onTestAllKeys = onTestAllKeys,
                        onApplyDirectLayout = onApplyDirectLayout
                    )

                    // Live Multi-Agent Execution Trace Log
                    CrispVectorCard(accentColor = studio.primary, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Live Multi-Agent Execution Trace (${jarvis.traces.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = studio.ink
                            )
                            if (jarvis.traces.isEmpty()) {
                                Text(
                                    "No agent calls recorded yet. Paste 1–3 NIM API keys above and tap 'Test All 3 Keys' or 'Sentinel Audit'.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = studio.inkMuted
                                )
                            } else {
                                jarvis.traces.take(15).forEach { tr ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = studio.elevated,
                                        border = BorderStroke(1.dp, if (tr.success) studio.emerald.copy(alpha = 0.35f) else studio.rose.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${tr.time} · ${tr.agent} · ${if (tr.keySlot > 0) "Key #${tr.keySlot}" else "Local"} · ${tr.model}",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (tr.success) studio.emerald else studio.rose
                                                )
                                                Text(
                                                    text = tr.summary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontSize = 11.sp,
                                                    color = studio.inkMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "${tr.latencyMs}ms",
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
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

/**
 * Reusable 3-Key NVIDIA NIM API Pool Editor (used inside JARVIS screen AND Top-Bar Settings Modal).
 */
@Composable
fun NimThreeKeyPoolEditor(
    jarvis: JarvisOrchestratorState,
    onSaveKeys: (k1: String, k2: String, k3: String) -> Unit,
    onTestAllKeys: () -> Unit,
    onApplyDirectLayout: (JarvisLiveLayoutState) -> Unit
) {
    val studio = LocalStudioColors.current
    var k1 by remember(jarvis.keySlots) { mutableStateOf(jarvis.keySlots.getOrNull(0)?.apiKey.orEmpty()) }
    var k2 by remember(jarvis.keySlots) { mutableStateOf(jarvis.keySlots.getOrNull(1)?.apiKey.orEmpty()) }
    var k3 by remember(jarvis.keySlots) { mutableStateOf(jarvis.keySlots.getOrNull(2)?.apiKey.orEmpty()) }
    var revealKeys by remember { mutableStateOf(false) }

    CrispVectorCard(accentColor = studio.gold, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "NVIDIA NIM 3-API-Key Failover Pool",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = studio.ink
                    )
                    Text(
                        "Paste up to 3 free nvapi-... keys from build.nvidia.com. Agents automatically rotate keys & fall back on 429/timeout.",
                        style = MaterialTheme.typography.bodySmall,
                        color = studio.inkMuted
                    )
                }
                IconButton(onClick = { revealKeys = !revealKeys }) {
                    Icon(
                        imageVector = if (revealKeys) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = "Toggle key visibility",
                        tint = studio.inkMuted
                    )
                }
            }

            val visual = if (revealKeys) VisualTransformation.None else PasswordVisualTransformation()
            val slotMeta = listOf(
                Triple(0, "NIM API Key #1 (Primary Attending / Ultra)", k1),
                Triple(1, "NIM API Key #2 (Failover / Sentinel)", k2),
                Triple(2, "NIM API Key #3 (Burst / Auto-Populator)", k3)
            )

            slotMeta.forEach { (idx, label, value) ->
                val slot = jarvis.keySlots.getOrNull(idx)
                val badgeColor = when (slot?.status) {
                    "ONLINE" -> studio.emerald
                    "READY" -> studio.primary
                    "RATE_LIMITED" -> studio.gold
                    "ERROR" -> studio.rose
                    else -> studio.inkMuted
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = studio.inkMuted, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${slot?.status ?: "UNSET"}${if (!slot?.lastMessage.isNullOrBlank()) " · ${slot?.lastMessage}" else ""}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                    OutlinedTextField(
                        value = value,
                        onValueChange = { next ->
                            when (idx) {
                                0 -> k1 = next
                                1 -> k2 = next
                                else -> k3 = next
                            }
                        },
                        placeholder = { Text("nvapi-xxxxxxxxxxxxxxxxxxxx") },
                        visualTransformation = visual,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OxygenPopButton(
                    text = "Save 3 Keys",
                    onClick = { onSaveKeys(k1, k2, k3) },
                    icon = Icons.Outlined.CheckCircle,
                    accentColor = studio.primary,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
                OxygenPopOutlinedButton(
                    text = if (jarvis.isBusy) "Testing…" else "Save & Test All 3",
                    onClick = {
                        onSaveKeys(k1, k2, k3)
                        onTestAllKeys()
                    },
                    icon = Icons.Outlined.Refresh,
                    accentColor = studio.emerald,
                    compact = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // Autonomous AI Behavior Switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Autonomous Sentinel Monitoring", style = MaterialTheme.typography.titleSmall, color = studio.ink)
                    Text("Auto-analyze your study accuracy & error patterns every 5 MCQs", style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
                }
                Switch(
                    checked = jarvis.layout.autoMonitorEnabled,
                    onCheckedChange = { onApplyDirectLayout(jarvis.layout.copy(autoMonitorEnabled = it)) }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Allow Live Real-Time UI Remodeling", style = MaterialTheme.typography.titleSmall, color = studio.ink)
                    Text("Let JARVIS dynamically adapt accent, section order & focus tower", style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
                }
                Switch(
                    checked = jarvis.layout.autoRemodelEnabled,
                    onCheckedChange = { onApplyDirectLayout(jarvis.layout.copy(autoRemodelEnabled = it)) }
                )
            }
        }
    }
}

/**
 * Quick Settings Modal Dialog accessible from the Top Command Bar (⚙️) on any screen.
 */
@Composable
fun JarvisSettingsModalDialog(
    jarvis: JarvisOrchestratorState,
    onDismiss: () -> Unit,
    onSaveKeys: (k1: String, k2: String, k3: String) -> Unit,
    onTestAllKeys: () -> Unit,
    onApplyDirectLayout: (JarvisLiveLayoutState) -> Unit,
    onOpenFullJarvis: () -> Unit
) {
    val studio = LocalStudioColors.current
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = studio.canvas,
            border = BorderStroke(1.dp, studio.border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Psychology, contentDescription = null, tint = studio.primary)
                        Text(
                            "JARVIS & NIM API Settings",
                            fontFamily = NewsreaderFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = studio.ink
                        )
                    }
                    OxygenIconOrbButton(icon = Icons.Outlined.Close, contentDescription = "Close Settings", onClick = onDismiss, size = 34.dp)
                }

                NimThreeKeyPoolEditor(
                    jarvis = jarvis,
                    onSaveKeys = onSaveKeys,
                    onTestAllKeys = onTestAllKeys,
                    onApplyDirectLayout = onApplyDirectLayout
                )

                OxygenPopButton(
                    text = "Open Full JARVIS Command Center",
                    onClick = {
                        onDismiss()
                        onOpenFullJarvis()
                    },
                    icon = Icons.Outlined.AutoAwesome,
                    accentColor = studio.primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
