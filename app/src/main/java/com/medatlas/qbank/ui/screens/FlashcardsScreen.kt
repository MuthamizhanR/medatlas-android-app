package com.medatlas.qbank.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import com.medatlas.qbank.ui.components.spatialTilt3D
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import com.medatlas.qbank.ui.components.OxygenPopButton
import com.medatlas.qbank.ui.components.oxygenSpringPress
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.DeckSummaryRow
import com.medatlas.qbank.data.FlashcardEntity
import com.medatlas.qbank.data.ImportersAndCrypto
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import kotlinx.coroutines.flow.Flow

private val clozeRegex = Regex("\\{\\{c\\d+::([^\\}:]+)(?:::([^\\}]+))?\\}\\}")

private data class DeckGroupNode(
    val rootName: String,
    val dueTotal: Int,
    val cardTotal: Int,
    val children: List<DeckSummaryRow>
)

@Composable
fun FlashcardsScreen(
    isTablet: Boolean,
    totalFlashcardCount: Int,
    dueFlashcardCount: Int,
    deckSummaries: List<DeckSummaryRow>,
    observeQueue: (deck: String, status: String, query: String) -> Flow<List<FlashcardEntity>>,
    onRateCard: (FlashcardEntity, Int) -> Unit,
    onAddCard: (deckName: String, subjectId: String, front: String, back: String) -> Unit,
    onDeleteCard: (String) -> Unit,
    onResetDeck: (String) -> Unit,
    onOpenImport: () -> Unit
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current.density

    var selectedDeck by remember { mutableStateOf("all") }
    var selectedStatus by remember { mutableStateOf("due") }
    var search by remember { mutableStateOf("") }
    var deckSearch by remember { mutableStateOf("") }
    var expandedGroups by remember { mutableStateOf(emptySet<String>()) }
    var shuffleSeed by remember { mutableIntStateOf(0) }
    var browseMode by remember { mutableStateOf(false) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var showNewCardDialog by remember { mutableStateOf(false) }
    var showDeckPickerDialog by remember { mutableStateOf(false) }

    // Sanitize raw APKG deck paths (fixes legacy \u001f, #AK_Step1_v12, numeric prefixes, underscores, HTML tags)
    fun formatCleanDeckSegment(raw: String): String {
        return raw.trim()
            .replace(Regex("<[^>]+>"), "")
            .replace(Regex("^[#!~^]+"), "")
            .replace(Regex("^\\d+[._\\-\\s]+(?=[A-Za-z])"), "")
            .replace("_", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun formatCleanDeckPath(raw: String): String {
        val parts = raw.replace("\u001f", "::")
            .split("::")
            .map { formatCleanDeckSegment(it) }
            .filter { it.isNotBlank() && !it.equals("Default", true) }
        return if (parts.isEmpty()) "Clinical Deck" else parts.joinToString(" › ")
    }

    // Build Clean Hierarchical Anki `::` Collapsible Deck Tree
    val deckGroups = remember(deckSummaries, deckSearch) {
        val q = deckSearch.trim()
        val filtered = if (q.isBlank()) deckSummaries
        else deckSummaries.filter {
            it.deckName.contains(q, ignoreCase = true) ||
                formatCleanDeckPath(it.deckName).contains(q, ignoreCase = true)
        }

        val grouped = LinkedHashMap<String, MutableList<DeckSummaryRow>>()
        for (d in filtered) {
            val cleanFull = d.deckName.replace("\u001f", "::")
            val rawRoot = cleanFull.substringBefore("::").trim().ifBlank { cleanFull }
            val cleanRoot = formatCleanDeckSegment(rawRoot).ifBlank { "Clinical Deck" }
            grouped.getOrPut(cleanRoot) { mutableListOf() }.add(d)
        }
        grouped.entries.map { (root, items) ->
            DeckGroupNode(
                rootName = root,
                dueTotal = items.sumOf { it.dueCards },
                cardTotal = items.sumOf { it.totalCards },
                children = items.sortedBy { formatCleanDeckPath(it.deckName) }
            )
        }.sortedByDescending { it.dueTotal }
    }

    // SQLite-paginated active queue (LIMIT 250) — instant even with 50,000+ Anki cards!
    val queueFlow = remember(selectedDeck, selectedStatus, search) {
        observeQueue(selectedDeck, selectedStatus, search)
    }
    val rawQueue by queueFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val queue = remember(rawQueue, shuffleSeed) {
        if (shuffleSeed > 0) rawQueue.shuffled(kotlin.random.Random(shuffleSeed)) else rawQueue
    }

    val safeIndex = if (queue.isEmpty()) 0 else cardIndex.coerceIn(0, queue.lastIndex)
    val activeCard = queue.getOrNull(safeIndex)

    // GPU-Accelerated 3D Flip Animation (0° = Front, 180° = Back)
    val flipRotation by animateFloatAsState(
        targetValue = if (revealed) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "fsrs3dFlip"
    )
    val sessionProgress by animateFloatAsState(
        targetValue = if (queue.isEmpty()) 0f else ((safeIndex + 1).toFloat() / queue.size.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "fsrsSessionProgress"
    )

    val deckIndexContent: @Composable (onPicked: () -> Unit) -> Unit = { onPicked ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Study All Due Hero Pill
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selectedDeck = "all"
                        selectedStatus = "due"
                        cardIndex = 0
                        revealed = false
                        onPicked()
                    },
                shape = RoundedCornerShape(14.dp),
                color = if (selectedDeck == "all") studio.primary.copy(alpha = 0.16f) else studio.card,
                border = BorderStroke(
                    1.dp,
                    if (selectedDeck == "all") studio.primary.copy(alpha = 0.65f) else studio.border
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(studio.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = studio.primary, modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text(
                                text = "All Decks",
                                style = MaterialTheme.typography.titleSmall,
                                color = studio.ink,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "$totalFlashcardCount cards · ${deckSummaries.size} decks",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = studio.inkMuted
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = studio.primary
                    ) {
                        Text(
                            text = "$dueFlashcardCount due",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = studio.onPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Inline Deck Filter Search
            OutlinedTextField(
                value = deckSearch,
                onValueChange = { deckSearch = it },
                placeholder = { Text("Filter decks…", style = MaterialTheme.typography.bodySmall) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = studio.inkMuted, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Hierarchical Collapsible Deck Tree
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(deckGroups, key = { it.rootName }) { group ->
                    val isSingleLeaf = group.children.size == 1 && !formatCleanDeckPath(group.children.first().deckName).contains(" › ")
                    if (isSingleLeaf) {
                        val leaf = group.children.first()
                        DeckTreeLeafRow(
                            label = formatCleanDeckPath(leaf.deckName),
                            dueCount = leaf.dueCards,
                            totalCount = leaf.totalCards,
                            indented = false,
                            selected = selectedDeck == leaf.deckName,
                            onClick = {
                                selectedDeck = leaf.deckName
                                cardIndex = 0
                                revealed = false
                                onPicked()
                            }
                        )
                    } else {
                        val isExpanded = group.rootName in expandedGroups || deckSearch.isNotBlank()
                        val masteryRatio = if (group.cardTotal == 0) 0f
                        else ((group.cardTotal - group.dueTotal).coerceAtLeast(0).toFloat() / group.cardTotal.toFloat()).coerceIn(0f, 1f)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedGroups = if (group.rootName in expandedGroups) expandedGroups - group.rootName
                                        else expandedGroups + group.rootName
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = studio.card,
                                border = BorderStroke(1.dp, studio.border)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = studio.inkMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = studio.gold,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = group.rootName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = studio.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${group.dueTotal}/${group.cardTotal}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (group.dueTotal > 0) studio.primary else studio.inkMuted
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { masteryRatio },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = studio.emerald,
                                        trackColor = studio.track
                                    )
                                }
                            }

                            if (isExpanded) {
                                group.children.forEach { child ->
                                    val cleanPath = formatCleanDeckPath(child.deckName)
                                    val shortLabel = cleanPath.substringAfter(" › ", cleanPath)
                                    DeckTreeLeafRow(
                                        label = shortLabel,
                                        dueCount = child.dueCards,
                                        totalCount = child.totalCards,
                                        indented = true,
                                        selected = selectedDeck == child.deckName,
                                        onClick = {
                                            selectedDeck = child.deckName
                                            cardIndex = 0
                                            revealed = false
                                            onPicked()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(studio.canvas)
    ) {
        if (isTablet) {
            Column(
                modifier = Modifier
                    .width(292.dp)
                    .fillMaxHeight()
                    .background(studio.rail)
            ) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)) {
                    Text(
                        text = "Deck Index",
                        fontFamily = NewsreaderFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = studio.ink
                    )
                    Text(
                        text = "Clean Hierarchical Anki & Pearl Decks",
                        style = MaterialTheme.typography.bodySmall,
                        color = studio.inkMuted
                    )
                }
                deckIndexContent {}
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(studio.border))
        }

        // Main GPU-Accelerated 3D Spatial FSRS Studio Stage
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(if (isTablet) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Photorealistic 3D Neural Memory Prism Hero Banner
            com.medatlas.qbank.ui.components.Spatial3DHeroStage(
                drawableRes = com.medatlas.qbank.R.drawable.render_neural_prism_3d,
                contentDescription = "3D Neural Memory Prism — FSRS Spaced Repetition",
                height = if (isTablet) 164.dp else 138.dp,
                accentColor = studio.emerald,
                cornerRadius = 24.dp
            ) { _ ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isTablet) 20.dp else 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "FSRS v4 NEURAL RETENTION PRISM",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        color = studio.emerald
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (selectedDeck == "all") "All Memory Decks" else formatCleanDeckPath(selectedDeck).substringAfterLast(" › "),
                            fontFamily = NewsreaderFamily,
                            fontSize = if (isTablet) 24.sp else 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$dueFlashcardCount due today · $totalFlashcardCount total clinical cards · Clean APKG index",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // VisionOS Frosted Controls Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isTablet) {
                    com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                        text = if (selectedDeck == "all") "All Decks ($dueFlashcardCount)" else formatCleanDeckPath(selectedDeck).substringAfterLast(" › "),
                        onClick = { showDeckPickerDialog = true },
                        icon = Icons.Outlined.Layers,
                        accentColor = studio.primary,
                        compact = true
                    )
                }

                listOf("due" to "Due & New", "all" to "All Cards", "new" to "New", "review" to "Review").forEach { (k, lbl) ->
                    com.medatlas.qbank.ui.components.OxygenSegmentPill(
                        label = lbl,
                        selected = selectedStatus == k,
                        onClick = { selectedStatus = k; cardIndex = 0; revealed = false },
                        accentColor = studio.primary
                    )
                }

                com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                    text = "Shuffle",
                    onClick = { shuffleSeed++; cardIndex = 0; revealed = false },
                    icon = Icons.Outlined.Shuffle,
                    accentColor = studio.gold,
                    compact = true
                )

                com.medatlas.qbank.ui.components.OxygenSegmentPill(
                    label = if (browseMode) "Study" else "Browse",
                    selected = browseMode,
                    onClick = { browseMode = !browseMode },
                    icon = Icons.Outlined.FormatListBulleted,
                    accentColor = studio.emerald
                )

                OxygenPopButton(
                    text = "New Card",
                    onClick = { showNewCardDialog = true },
                    icon = Icons.Outlined.Add,
                    accentColor = studio.primary,
                    compact = true,
                    modifier = Modifier.testTag("fsrs_new_card_button")
                )

                com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                    text = "Import .apkg",
                    onClick = onOpenImport,
                    icon = Icons.Outlined.FolderZip,
                    accentColor = studio.emerald,
                    compact = true
                )
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it; cardIndex = 0; revealed = false },
                placeholder = { Text("Search active deck cards…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = studio.primary, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(999.dp)
            )

            if (browseMode) {
                com.medatlas.qbank.ui.components.OxygenBentoCard(
                    accentColor = studio.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Showing ${queue.size} cards — tap any card to study",
                            style = MaterialTheme.typography.bodySmall,
                            color = studio.primary
                        )
                        queue.take(120).forEachIndexed { idx, card ->
                            val cleanPreview = remember(card.id, card.front) {
                                card.front
                                    .replace(clozeRegex) { it.groupValues[1] }
                                    .replace(Regex("\\[sound:[^\\]]+\\]", RegexOption.IGNORE_CASE), "")
                                    .replace(Regex("<[^>]+>"), " ")
                                    .replace(Regex("\\s+"), " ")
                                    .trim()
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        cardIndex = idx
                                        revealed = false
                                        browseMode = false
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = studio.elevated,
                                border = BorderStroke(1.dp, studio.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = cleanPreview.ifBlank { "Clinical Flashcard" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = studio.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatCleanDeckPath(card.deckName)} · ${card.state} · ${card.reps} reps",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = studio.inkMuted
                                        )
                                    }
                                    IconButton(onClick = { onDeleteCard(card.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete card", tint = studio.rose)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeCard == null) {
                com.medatlas.qbank.ui.components.OxygenBentoCard(
                    accentColor = studio.emerald,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Queue Complete",
                            fontFamily = NewsreaderFamily,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = studio.ink
                        )
                        Text(
                            "Switch filter to 'All Cards', pick another deck from the index, or create a new clinical pearl.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = studio.inkMuted,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OxygenPopButton(
                                text = "Show All Cards",
                                onClick = { selectedStatus = "all" },
                                accentColor = studio.primary,
                                compact = true
                            )
                            com.medatlas.qbank.ui.components.OxygenPopOutlinedButton(
                                text = "Reset Deck",
                                onClick = { onResetDeck(selectedDeck) },
                                icon = Icons.Outlined.Refresh,
                                accentColor = studio.rose,
                                compact = true
                            )
                        }
                    }
                }
            } else {
                // Active GPU 3D-Flip FSRS Stage
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        modifier = Modifier.widthIn(max = 740.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { sessionProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = studio.primary,
                            trackColor = studio.track
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (safeIndex > 0) { cardIndex = safeIndex - 1; revealed = false } },
                                    enabled = safeIndex > 0
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Previous card", tint = studio.ink)
                                }
                                Text(
                                    "${safeIndex + 1} / ${queue.size}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = studio.primary
                                )
                                IconButton(
                                    onClick = { if (safeIndex < queue.lastIndex) { cardIndex = safeIndex + 1; revealed = false } },
                                    enabled = safeIndex < queue.lastIndex
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Next card", tint = studio.ink)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { onResetDeck(selectedDeck) }) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = studio.inkMuted, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset", color = studio.inkMuted)
                                }
                                IconButton(onClick = { onDeleteCard(activeCard.id); revealed = false }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete card", tint = studio.rose)
                                }
                            }
                        }

                        // GPU 3D Flip + Live Gyroscope Tilt Card Surface
                        val showingBackFace = flipRotation > 90f
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 290.dp)
                                .spatialTilt3D(maxDegrees = 4f)
                                .graphicsLayer {
                                    rotationY = flipRotation
                                    cameraDistance = 16f * density
                                }
                                .testTag("fsrs_card_surface")
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    revealed = !revealed
                                },
                            shape = RoundedCornerShape(24.dp),
                            color = if (studio.isLight) Color.White.copy(alpha = 0.86f) else Color(0xFF111621).copy(alpha = 0.88f),
                            border = BorderStroke(
                                0.85.dp,
                                if (showingBackFace) studio.primary.copy(alpha = 0.65f) else Color.White.copy(alpha = if (studio.isLight) 0.7f else 0.16f)
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        if (showingBackFace) rotationY = 180f
                                    }
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (showingBackFace) studio.primary else studio.gold)
                                        )
                                        Text(
                                            text = "${formatCleanDeckPath(activeCard.deckName)} · ${CurriculumCatalog.SUBJECT_BY_ID[activeCard.subjectId]?.name ?: activeCard.subjectId}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = studio.inkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    val cleanFront = remember(activeCard.id, activeCard.front) {
                                        activeCard.front
                                            .replace(Regex("\\[sound:[^\\]]+\\]", RegexOption.IGNORE_CASE), "")
                                            .replace(Regex("<[^>]+>"), " ")
                                            .trim()
                                    }
                                    val cleanBack = remember(activeCard.id, activeCard.back) {
                                        activeCard.back
                                            .replace(Regex("\\[sound:[^\\]]+\\]", RegexOption.IGNORE_CASE), "")
                                            .replace(Regex("<[^>]+>"), " ")
                                            .trim()
                                    }

                                    Text(
                                        text = renderClozeAnnotatedString(cleanFront, showingBackFace, studio.primary, studio.gold),
                                        fontFamily = NewsreaderFamily,
                                        fontSize = 22.sp,
                                        lineHeight = 32.sp,
                                        color = studio.ink,
                                        textAlign = TextAlign.Center
                                    )

                                    if (showingBackFace) {
                                        HorizontalDivider(
                                            modifier = Modifier.width(72.dp),
                                            color = studio.primary.copy(alpha = 0.45f)
                                        )
                                        Text(
                                            text = cleanBack,
                                            style = MaterialTheme.typography.bodyLarge,
                                            lineHeight = 25.sp,
                                            color = if (studio.isLight) Color(0xFF14533C) else Color(0xFFA7F3D0),
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        Spacer(Modifier.height(6.dp))
                                        OxygenPopButton(
                                            text = "Reveal Answer",
                                            onClick = { revealed = true },
                                            icon = Icons.Outlined.Visibility,
                                            accentColor = studio.primary,
                                            compact = true
                                        )
                                    }
                                }
                            }
                        }

                        // 4-Grade OxygenOS 15 Luminous Pop FSRS Rating Dock
                        if (revealed) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                listOf(
                                    Triple(1, "Again", studio.rose),
                                    Triple(2, "Hard", studio.gold),
                                    Triple(3, "Good", studio.emerald),
                                    Triple(4, "Easy", studio.primary)
                                ).forEach { (grade, label, accent) ->
                                    val preview = ImportersAndCrypto.formatIntervalPreview(activeCard, grade)
                                    val btnInteraction = remember(grade) { MutableInteractionSource() }
                                    val pillShape = RoundedCornerShape(18.dp)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .oxygenSpringPress(btnInteraction, pressedScale = 0.93f)
                                            .drawBehind {
                                                drawRoundRect(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(accent.copy(alpha = 0.28f), Color.Transparent),
                                                        center = Offset(size.width * 0.5f, size.height * 0.6f),
                                                        radius = size.maxDimension * 0.75f
                                                    ),
                                                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                                                )
                                            }
                                            .clip(pillShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        accent.copy(alpha = 0.24f),
                                                        accent.copy(alpha = 0.12f)
                                                    )
                                                )
                                            )
                                            .border(
                                                1.15.dp,
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.White.copy(alpha = 0.34f),
                                                        accent.copy(alpha = 0.55f)
                                                    )
                                                ),
                                                pillShape
                                            )
                                            .testTag("fsrs_grade_$grade")
                                            .clickable(
                                                interactionSource = btnInteraction,
                                                indication = null
                                            ) {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onRateCard(activeCard, grade)
                                                revealed = false
                                                if (selectedStatus != "due" && safeIndex < queue.lastIndex) {
                                                    cardIndex = safeIndex + 1
                                                }
                                            }
                                            .padding(vertical = 13.dp, horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
                                            Text(preview, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = studio.ink)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeckPickerDialog) {
        AlertDialog(
            onDismissRequest = { showDeckPickerDialog = false },
            containerColor = studio.rail,
            title = {
                Text(
                    "Deck Index",
                    fontFamily = NewsreaderFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = studio.ink
                )
            },
            text = {
                Box(modifier = Modifier.heightIn(max = 460.dp).fillMaxWidth()) {
                    deckIndexContent { showDeckPickerDialog = false }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDeckPickerDialog = false }) {
                    Text("Close", color = studio.primary)
                }
            }
        )
    }

    if (showNewCardDialog) {
        NewFlashcardDialog(
            defaultDeck = if (selectedDeck == "all") "High-Yield Pearls" else selectedDeck,
            onDismiss = { showNewCardDialog = false },
            onSave = { deck, subId, front, back ->
                onAddCard(deck, subId, front, back)
                showNewCardDialog = false
            }
        )
    }
}

@Composable
private fun DeckTreeLeafRow(
    label: String,
    dueCount: Int,
    totalCount: Int,
    indented: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val studio = LocalStudioColors.current
    val mastery = if (totalCount == 0) 0f
    else ((totalCount - dueCount).coerceAtLeast(0).toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) 14.dp else 0.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) studio.primary.copy(alpha = 0.14f) else studio.card,
        border = BorderStroke(1.dp, if (selected) studio.primary.copy(alpha = 0.55f) else studio.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 12.5.sp,
                    color = if (selected) studio.primary else studio.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "$dueCount/$totalCount",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (dueCount > 0) studio.primary else studio.inkMuted
                )
            }
            LinearProgressIndicator(
                progress = { mastery },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (selected) studio.primary else studio.emerald,
                trackColor = studio.track
            )
        }
    }
}

private fun renderClozeAnnotatedString(raw: String, revealed: Boolean, primaryColor: Color, hintColor: Color) = buildAnnotatedString {
    var cursor = 0
    for (match in clozeRegex.findAll(raw)) {
        append(raw.substring(cursor, match.range.first))
        val answer = match.groupValues[1]
        val hint = match.groupValues.getOrNull(2).orEmpty()
        withStyle(
            SpanStyle(
                color = if (revealed) primaryColor else hintColor,
                fontWeight = FontWeight.Bold
            )
        ) {
            append(if (revealed) answer else if (hint.isNotBlank()) "[$hint]" else "[ … ]")
        }
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) append(raw.substring(cursor))
}

@Composable
private fun NewFlashcardDialog(
    defaultDeck: String,
    onDismiss: () -> Unit,
    onSave: (deck: String, subjectId: String, front: String, back: String) -> Unit
) {
    val studio = LocalStudioColors.current
    var deck by remember { mutableStateOf(defaultDeck) }
    var subjectId by remember { mutableStateOf("medicine") }
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var subMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = studio.card,
        title = {
            Text(
                "Create FSRS Flashcard",
                fontFamily = NewsreaderFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = studio.ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = deck,
                    onValueChange = { deck = it },
                    label = { Text("Deck Name (supports Parent::Child)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Box {
                    OutlinedButton(onClick = { subMenuOpen = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text("Subject: ${CurriculumCatalog.SUBJECT_BY_ID[subjectId]?.name ?: subjectId}", color = studio.ink)
                    }
                    DropdownMenu(expanded = subMenuOpen, onDismissRequest = { subMenuOpen = false }) {
                        CurriculumCatalog.SUBJECTS.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s.name) },
                                onClick = { subjectId = s.id; subMenuOpen = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = front,
                    onValueChange = { front = it },
                    label = { Text("Front (supports {{c1::cloze}})") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text("Back / Clinical Pearl") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(deck, subjectId, front, back) },
                enabled = front.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save Card", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = studio.inkMuted) }
        }
    )
}
