package com.medatlas.qbank.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.ErrorTagAutopsyRow
import com.medatlas.qbank.data.FlashcardEntity
import com.medatlas.qbank.data.GlobalProgressSummaryRow
import com.medatlas.qbank.data.QuestionBuzzwordProjection
import com.medatlas.qbank.data.StudyModuleEntity
import com.medatlas.qbank.ui.horizon.HorizonCard
import com.medatlas.qbank.ui.horizon.HorizonIconPill
import com.medatlas.qbank.ui.horizon.HorizonPillButton
import com.medatlas.qbank.ui.horizon.HorizonSegmentBar
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalHorizonColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class GraphTopicNode(
    val key: String,
    val label: String,
    val x: Float,
    val y: Float,
    val questionIds: List<String>,
    val cardCount: Int
)

@Composable
fun HorizonGraphScreen(
    isTablet: Boolean,
    globalSummary: GlobalProgressSummaryRow,
    autopsyRows: List<ErrorTagAutopsyRow>,
    modules: List<StudyModuleEntity>,
    flashcards: List<FlashcardEntity>,
    onLoadGraphRows: suspend () -> List<QuestionBuzzwordProjection>,
    onLaunchConceptMcqs: (String, List<String>) -> Unit,
    onPushConceptToCard: (String, String) -> Unit,
    onLaunchAutopsyDrill: (String, String) -> Unit,
    onLaunchCustomBlock: (title: String, subject: String, inst: String, vault: String, status: String, limit: Int, timed: Boolean) -> Unit,
    onDeleteModule: (String) -> Unit,
    onDeduplicate: () -> Unit,
    onWipeAll: () -> Unit
) {
    val h = LocalHorizonColors.current
    var section by remember { mutableStateOf("graph") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isTablet) 24.dp else 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizonSegmentBar(
            items = listOf(
                "graph" to "Graph",
                "analytics" to "Analytics",
                "exam" to "Exam Builder",
                "vault" to "Vault (${modules.size})"
            ),
            selectedKey = section,
            onSelect = { section = it },
            scrollable = true
        )

        when (section) {
            "graph" -> DynamicKnowledgeGraphPane(
                isTablet = isTablet,
                flashcards = flashcards,
                onLoadGraphRows = onLoadGraphRows,
                onLaunchConceptMcqs = onLaunchConceptMcqs,
                onPushConceptToCard = onPushConceptToCard,
                modifier = Modifier.weight(1f)
            )
            "analytics" -> HorizonAnalyticsPane(
                summary = globalSummary,
                autopsyRows = autopsyRows,
                onLaunchAutopsyDrill = onLaunchAutopsyDrill,
                modifier = Modifier.weight(1f)
            )
            "exam" -> HorizonExamBuilderPane(
                onLaunchCustomBlock = onLaunchCustomBlock,
                modifier = Modifier.weight(1f)
            )
            "vault" -> HorizonVaultPane(
                modules = modules,
                onDeleteModule = onDeleteModule,
                onDeduplicate = onDeduplicate,
                onWipeAll = onWipeAll,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DynamicKnowledgeGraphPane(
    isTablet: Boolean,
    flashcards: List<FlashcardEntity>,
    onLoadGraphRows: suspend () -> List<QuestionBuzzwordProjection>,
    onLaunchConceptMcqs: (String, List<String>) -> Unit,
    onPushConceptToCard: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val h = LocalHorizonColors.current
    val density = LocalDensity.current
    var rows by remember { mutableStateOf<List<QuestionBuzzwordProjection>>(emptyList()) }
    var subjects by remember { mutableStateOf<List<String>>(emptyList()) }
    var subjectFilter by remember { mutableStateOf("all") }
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var nodes by remember { mutableStateOf<List<GraphTopicNode>>(emptyList()) }
    var edges by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var selectedKey by remember { mutableStateOf("") }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val loaded = onLoadGraphRows()
        rows = loaded
        subjects = withContext(Dispatchers.Default) { loaded.map { it.subjectId }.distinct().sorted() }
    }

    LaunchedEffect(rows, subjectFilter, flashcards.size) {
        loading = true
        val fcSnap = flashcards
        val (builtNodes, builtEdges) = withContext(Dispatchers.Default) {
            val filtered = if (subjectFilter == "all") rows else rows.filter { it.subjectId == subjectFilter }
            val byKey = HashMap<String, MutableList<String>>(512)
            val labelByKey = HashMap<String, String>(512)
            val subByKey = HashMap<String, String>(512)
            val rowKeys = ArrayList<List<String>>(filtered.size)

            for (r in filtered) {
                val keys = ArrayList<String>(6)
                val ch = r.chapter.trim()
                if (ch.length in 3..46 && !ch.equals("General", true) && !ch.equals("Imported", true)) {
                    val ck = "ch_" + ch.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                    if (ck.length > 4) {
                        labelByKey.putIfAbsent(ck, ch)
                        subByKey.putIfAbsent(ck, r.subjectId)
                        byKey.getOrPut(ck) { ArrayList(8) }.apply { if (size < 250) add(r.id) }
                        keys.add(ck)
                    }
                }
                if (r.buzzwordsCsv.isNotBlank()) {
                    r.buzzwordsCsv.split(",").forEach { raw ->
                        val k = raw.trim()
                        if (k.isNotEmpty()) {
                            subByKey.putIfAbsent(k, r.subjectId)
                            byKey.getOrPut(k) { ArrayList(8) }.apply { if (size < 250) add(r.id) }
                            keys.add(k)
                        }
                    }
                }
                if (keys.isNotEmpty()) rowKeys.add(keys)
            }

            val fcCounts = HashMap<String, Int>(256)
            val fcSample = if (fcSnap.size > 1500) fcSnap.subList(0, 1500) else fcSnap
            for (fc in fcSample) {
                if (subjectFilter != "all" && fc.subjectId != subjectFilter) continue
                val dk = fc.deckName.substringAfterLast("::").trim()
                if (dk.length in 3..40 && !dk.equals("Default", true)) {
                    val key = "dk_" + dk.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
                    if (key.length > 4) {
                        labelByKey.putIfAbsent(key, dk)
                        subByKey.putIfAbsent(key, fc.subjectId)
                        fcCounts[key] = (fcCounts[key] ?: 0) + 1
                        byKey.putIfAbsent(key, ArrayList())
                    }
                }
            }

            val topKeys = if (byKey.isNotEmpty()) {
                byKey.entries.sortedByDescending { (k, qs) -> qs.size * 3 + (fcCounts[k] ?: 0) }.take(34).map { it.key }
            } else {
                CurriculumCatalog.CLINICAL_CONCEPTS.take(24).map {
                    labelByKey[it.key] = it.label
                    it.key
                }
            }

            val keySet = topKeys.toHashSet()
            val outNodes = topKeys.mapIndexed { idx, key ->
                val label = labelByKey[key] ?: key.removePrefix("ch_").removePrefix("dk_").split("_")
                    .filter { it.isNotBlank() }.joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                val ring = if (idx == 0) 0 else if (idx <= 10) 1 else 2
                val rad = when (ring) { 0 -> 0f; 1 -> 145f; else -> 240f }
                val angle = when (ring) {
                    0 -> 0f
                    1 -> (-Math.PI / 2.0 + 2.0 * Math.PI * (idx - 1) / 10.0).toFloat()
                    else -> (-Math.PI / 2.0 + 2.0 * Math.PI * (idx - 11) / (topKeys.size - 11).coerceAtLeast(1)).toFloat()
                }
                GraphTopicNode(key, label, 340f + cos(angle) * rad, 260f + sin(angle) * rad, byKey[key].orEmpty(), fcCounts[key] ?: 0)
            }

            val weights = HashMap<Pair<String, String>, Int>(256)
            for (ks in rowKeys) {
                val v = ks.filter { it in keySet }.distinct()
                val lim = v.size.coerceAtMost(8)
                for (i in 0 until lim) for (j in i + 1 until lim) {
                    val p = if (v[i] < v[j]) v[i] to v[j] else v[j] to v[i]
                    weights[p] = (weights[p] ?: 0) + 1
                }
            }
            val bySub = outNodes.groupBy { subByKey[it.key] ?: "gen" }
            bySub.values.forEach { grp ->
                if (grp.size >= 2) {
                    val anchor = grp.first().key
                    grp.drop(1).take(9).forEach { n ->
                        val p = if (anchor < n.key) anchor to n.key else n.key to anchor
                        weights.putIfAbsent(p, 1)
                    }
                }
            }
            val outEdges = weights.entries.sortedByDescending { it.value }.take(80).map { it.key }
            outNodes to outEdges
        }
        nodes = builtNodes
        edges = builtEdges
        if (builtNodes.isNotEmpty() && builtNodes.none { it.key == selectedKey }) {
            selectedKey = builtNodes.first().key
        }
        loading = false
    }

    val visibleNodes = remember(nodes, query) {
        val q = query.trim()
        if (q.isBlank()) nodes else nodes.filter { it.label.contains(q, true) }
    }
    val nodeMap = remember(visibleNodes) { visibleNodes.associateBy { it.key } }
    val selectedNode = nodeMap[selectedKey] ?: visibleNodes.firstOrNull()

    val infinite = rememberInfiniteTransition(label = "graph_pulse")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse_phase"
    )
    val sharedPath = remember { Path() }
    val labelPaint = remember(density, h) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.argb(235, (h.ink.red * 255).toInt(), (h.ink.green * 255).toInt(), (h.ink.blue * 255).toInt())
            textSize = with(density) { 10.5.sp.toPx() }
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }

    Column(modifier = modifier.padding(bottom = 92.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter ${nodes.size} dynamically indexed topics...") },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f)
            )
            HorizonIconPill(icon = Icons.Rounded.Refresh, contentDescription = "Reset view", onClick = { zoom = 1f; panX = 0f; panY = 0f })
        }

        if (subjects.isNotEmpty()) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("all") + subjects).forEach { subId ->
                    val active = subjectFilter == subId
                    val label = if (subId == "all") "All Subjects" else CurriculumCatalog.SUBJECT_BY_ID[subId]?.name ?: subId
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) h.metaBlue else h.surfaceElevated,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { subjectFilter = subId }
                    ) {
                        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) Color.White else h.inkSecondary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(h.surface)
        ) {
            if (loading) {
                CircularProgressIndicator(color = h.metaBlue, modifier = Modifier.align(Alignment.Center))
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { }
                        .pointerInput(visibleNodes, zoom, panX, panY) {
                            detectTapGestures { pos ->
                                val cx = size.width / 2f + panX
                                val cy = size.height / 2f + panY
                                val sx = (size.width / 680f) * zoom
                                val sy = (size.height / 520f) * zoom
                                val hit = visibleNodes.minByOrNull { n ->
                                    hypot(cx + (n.x - 340f) * sx - pos.x, cy + (n.y - 260f) * sy - pos.y)
                                }
                                if (hit != null && hypot(cx + (hit.x - 340f) * sx - pos.x, cy + (hit.y - 260f) * sy - pos.y) < 42.dp.toPx()) {
                                    selectedKey = hit.key
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, z, _ ->
                                zoom = (zoom * z).coerceIn(0.6f, 2.4f)
                                panX = (panX + pan.x).coerceIn(-360f, 360f)
                                panY = (panY + pan.y).coerceIn(-280f, 280f)
                            }
                        }
                ) {
                    val cx = size.width / 2f + panX
                    val cy = size.height / 2f + panY
                    val sx = (size.width / 680f) * zoom
                    val sy = (size.height / 520f) * zoom
                    val edgeStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)

                    edges.forEachIndexed { idx, (u, v) ->
                        val a = nodeMap[u] ?: return@forEachIndexed
                        val b = nodeMap[v] ?: return@forEachIndexed
                        val ax = cx + (a.x - 340f) * sx
                        val ay = cy + (a.y - 260f) * sy
                        val bx = cx + (b.x - 340f) * sx
                        val by = cy + (b.y - 260f) * sy
                        val primary = u == selectedKey || v == selectedKey
                        val cpx = (ax + bx) * 0.5f - (by - ay) * 0.12f * (if (idx % 2 == 0) 1f else -1f)
                        val cpy = (ay + by) * 0.5f + (bx - ax) * 0.12f * (if (idx % 2 == 0) 1f else -1f)

                        sharedPath.reset()
                        sharedPath.moveTo(ax, ay)
                        sharedPath.quadraticBezierTo(cpx, cpy, bx, by)
                        drawPath(sharedPath, color = if (primary) h.metaBlue.copy(alpha = 0.72f) else h.border.copy(alpha = 0.42f), style = edgeStroke)

                        if (primary) {
                            val t = (phase + (idx % 5) * 0.18f) % 1f
                            val omt = 1f - t
                            val px = omt * omt * ax + 2f * omt * t * cpx + t * t * bx
                            val py = omt * omt * ay + 2f * omt * t * cpy + t * t * by
                            drawCircle(h.metaCyan, radius = 3.5.dp.toPx(), center = Offset(px, py))
                        }
                    }

                    visibleNodes.forEach { n ->
                        val px = cx + (n.x - 340f) * sx
                        val py = cy + (n.y - 260f) * sy
                        val isHub = n.key == selectedKey
                        val r = (if (isHub) 16f else 9f).dp.toPx()
                        if (isHub) {
                            drawCircle(h.metaBlue.copy(alpha = 0.24f), radius = r * 1.9f, center = Offset(px, py))
                        }
                        drawCircle(if (isHub) h.metaBlue else h.metaCyan.copy(alpha = 0.85f), radius = r, center = Offset(px, py))
                        drawContext.canvas.nativeCanvas.drawText(n.label.take(20), px, py + r + 13.dp.toPx(), labelPaint)
                    }
                }
            }
        }

        if (selectedNode != null) {
            HorizonCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(selectedNode.label, style = MaterialTheme.typography.titleMedium, color = h.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${selectedNode.questionIds.size} MCQs · ${selectedNode.cardCount} FSRS cards", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = h.metaCyan)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (selectedNode.questionIds.isNotEmpty()) {
                            HorizonPillButton(text = "Drill MCQs", icon = Icons.Rounded.Bolt, onClick = { onLaunchConceptMcqs(selectedNode.label, selectedNode.questionIds) })
                        }
                        HorizonIconPill(icon = Icons.Rounded.Style, contentDescription = "Make card", onClick = { onPushConceptToCard(selectedNode.label, "High-yield clinical node: ${selectedNode.label}") }, active = true, accent = h.gold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizonAnalyticsPane(
    summary: GlobalProgressSummaryRow,
    autopsyRows: List<ErrorTagAutopsyRow>,
    onLaunchAutopsyDrill: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val h = LocalHorizonColors.current
    val acc = if (summary.attemptedCount == 0) 0 else ((summary.correctCount * 100f) / summary.attemptedCount).toInt()
    Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizonCard(accentGlow = h.emerald, cornerRadius = 24.dp) {
            Text("LIFETIME PERFORMANCE", fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = h.emerald)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Text("${summary.attemptedCount}", fontFamily = JetBrainsMonoFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = h.ink); Text("Attempted", style = MaterialTheme.typography.labelSmall, color = h.inkSecondary) }
                Column { Text("$acc%", fontFamily = JetBrainsMonoFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = h.emerald); Text("Accuracy", style = MaterialTheme.typography.labelSmall, color = h.inkSecondary) }
                Column { Text("${summary.bookmarkedCount}", fontFamily = JetBrainsMonoFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = h.gold); Text("Bookmarks", style = MaterialTheme.typography.labelSmall, color = h.inkSecondary) }
            }
        }
        Text("MISTAKE AUTOPSY LAB", fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = h.inkSecondary)
        if (autopsyRows.isEmpty()) {
            HorizonCard(cornerRadius = 20.dp) { Text("Tag wrong answers in QBank (Concept Gap, Recall Slip, Misread) to unlock targeted Mistake Autopsy drills.", style = MaterialTheme.typography.bodySmall, color = h.inkSecondary) }
        } else {
            autopsyRows.forEach { row ->
                HorizonCard(cornerRadius = 20.dp, onClick = { onLaunchAutopsyDrill(row.errorTag, row.errorTag) }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(row.errorTag.removePrefix("err_").replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium, color = h.ink)
                            Text("${row.errorCount} tagged mistakes", style = MaterialTheme.typography.bodySmall, color = h.rose)
                        }
                        HorizonPillButton(text = "Drill", icon = Icons.Rounded.Bolt, onClick = { onLaunchAutopsyDrill(row.errorTag, row.errorTag) })
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizonExamBuilderPane(
    onLaunchCustomBlock: (String, String, String, String, String, Int, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val h = LocalHorizonColors.current
    var status by remember { mutableStateOf("all") }
    var count by remember { mutableIntStateOf(30) }
    var timed by remember { mutableStateOf(false) }

    Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HorizonCard(accentGlow = h.metaBlue, cornerRadius = 24.dp) {
            Text("CUSTOM EXAM BUILDER", fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = h.metaCyan)
            Spacer(Modifier.height(10.dp))
            HorizonSegmentBar(
                items = listOf("all" to "All", "unseen" to "Unseen", "incorrect" to "Wrong", "bookmarked" to "Saved"),
                selectedKey = status,
                onSelect = { status = it },
                scrollable = true
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 50, 100).forEach { n ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (count == n) h.metaBlue else h.surfaceElevated,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { count = n }
                    ) {
                        Text("$n Qs", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (count == n) Color.White else h.inkSecondary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizonSegmentBar(
                items = listOf("tutor" to "Tutor Mode", "timed" to "Timed Exam (+4/-1)"),
                selectedKey = if (timed) "timed" else "tutor",
                onSelect = { timed = it == "timed" }
            )
            Spacer(Modifier.height(16.dp))
            HorizonPillButton(
                text = "Launch $count-Question Block",
                icon = Icons.Rounded.Bolt,
                onClick = { onLaunchCustomBlock("Custom $count Qs ($status)", "all", "all", "all", status, count, timed) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HorizonVaultPane(
    modules: List<StudyModuleEntity>,
    onDeleteModule: (String) -> Unit,
    onDeduplicate: () -> Unit,
    onWipeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val h = LocalHorizonColors.current
    Column(modifier = modifier.padding(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HorizonPillButton(text = "Deduplicate", icon = Icons.Rounded.CleaningServices, primary = false, onClick = onDeduplicate)
            HorizonPillButton(text = "Wipe All", icon = Icons.Rounded.Delete, primary = true, accent = h.rose, onClick = onWipeAll)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(modules, key = { it.id }) { mod ->
                HorizonCard(cornerRadius = 20.dp, contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mod.title, style = MaterialTheme.typography.titleSmall, color = h.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${mod.questionCount} MCQs · ${mod.cardCount} cards · ${mod.institute}", style = MaterialTheme.typography.labelSmall, color = h.inkSecondary)
                        }
                        HorizonIconPill(icon = Icons.Rounded.Delete, contentDescription = "Delete module", onClick = { onDeleteModule(mod.id) }, size = 34.dp)
                    }
                }
            }
        }
    }
}
