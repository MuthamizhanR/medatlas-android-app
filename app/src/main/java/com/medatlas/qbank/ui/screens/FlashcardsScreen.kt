package com.medatlas.qbank.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
    var selectedDeck by remember { mutableStateOf("all") }
    var selectedStatus by remember { mutableStateOf("due") }
    var search by remember { mutableStateOf("") }
    var shuffleSeed by remember { mutableIntStateOf(0) }
    var browseMode by remember { mutableStateOf(false) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var showNewCardDialog by remember { mutableStateOf(false) }
    var deckDropdownOpen by remember { mutableStateOf(false) }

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

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(studio.canvas)
    ) {
        if (isTablet) {
            // Clean Editorial Deck Explorer Sidebar
            Column(
                modifier = Modifier
                    .width(264.dp)
                    .fillMaxHeight()
                    .background(studio.rail)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Flashcard Decks",
                    fontFamily = NewsreaderFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = studio.ink
                )
                Text(
                    text = "${deckSummaries.size} decks · $totalFlashcardCount cards",
                    style = MaterialTheme.typography.bodySmall,
                    color = studio.inkMuted
                )
                HorizontalDivider(color = studio.border)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        DeckRowItem(
                            name = "All Decks",
                            dueCount = dueFlashcardCount,
                            totalCount = totalFlashcardCount,
                            selected = selectedDeck == "all",
                            onClick = { selectedDeck = "all"; cardIndex = 0; revealed = false }
                        )
                    }
                    items(deckSummaries, key = { it.deckName }) { deck ->
                        DeckRowItem(
                            name = deck.deckName,
                            dueCount = deck.dueCards,
                            totalCount = deck.totalCards,
                            selected = selectedDeck == deck.deckName,
                            onClick = { selectedDeck = deck.deckName; cardIndex = 0; revealed = false }
                        )
                    }
                }
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(studio.border))
        }

        // Main Unified FSRS Stage
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(if (isTablet) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Calm KPI Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Due Now",
                    value = dueFlashcardCount.toString(),
                    sub = "Ready for recall",
                    accent = studio.primary
                )
                KpiMetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Active Queue",
                    value = queue.size.toString(),
                    sub = if (queue.size >= 250) "Paginated (250)" else "In session",
                    accent = studio.emerald
                )
                KpiMetricCard(
                    modifier = Modifier.weight(1f),
                    label = "Total Cards",
                    value = totalFlashcardCount.toString(),
                    sub = "${deckSummaries.size} decks",
                    accent = studio.gold
                )
            }

            // Unified Controls Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isTablet) {
                    Box {
                        FilterChip(
                            selected = selectedDeck != "all",
                            onClick = { deckDropdownOpen = true },
                            label = { Text(if (selectedDeck == "all") "All Decks" else selectedDeck, maxLines = 1) }
                        )
                        DropdownMenu(expanded = deckDropdownOpen, onDismissRequest = { deckDropdownOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("All Decks ($totalFlashcardCount)") },
                                onClick = { selectedDeck = "all"; deckDropdownOpen = false; cardIndex = 0; revealed = false }
                            )
                            deckSummaries.forEach { d ->
                                DropdownMenuItem(
                                    text = { Text("${d.deckName} (${d.dueCards}/${d.totalCards})") },
                                    onClick = { selectedDeck = d.deckName; deckDropdownOpen = false; cardIndex = 0; revealed = false }
                                )
                            }
                        }
                    }
                }

                listOf("due" to "Due & New", "all" to "All Cards", "new" to "New", "review" to "Review").forEach { (k, lbl) ->
                    FilterChip(
                        selected = selectedStatus == k,
                        onClick = { selectedStatus = k; cardIndex = 0; revealed = false },
                        label = { Text(lbl) }
                    )
                }

                OutlinedButton(
                    onClick = { shuffleSeed++; cardIndex = 0; revealed = false },
                    border = BorderStroke(1.dp, studio.border),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.Shuffle, contentDescription = null, tint = studio.ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Shuffle", color = studio.ink)
                }

                OutlinedButton(
                    onClick = { browseMode = !browseMode },
                    border = BorderStroke(1.dp, studio.border),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.FormatListBulleted, contentDescription = null, tint = studio.ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (browseMode) "Study Mode" else "Browse", color = studio.ink)
                }

                Button(
                    onClick = { showNewCardDialog = true },
                    modifier = Modifier.testTag("fsrs_new_card_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("New Card", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = onOpenImport,
                    border = BorderStroke(1.dp, studio.border),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.FolderZip, contentDescription = null, tint = studio.ink, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Import .apkg", color = studio.ink)
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it; cardIndex = 0; revealed = false },
                placeholder = { Text("Search cards by keyword or cloze…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (browseMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = studio.card,
                    border = BorderStroke(1.dp, studio.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Showing ${queue.size} cards — tap any card to review",
                            style = MaterialTheme.typography.bodySmall,
                            color = studio.primary
                        )
                        queue.take(120).forEachIndexed { idx, card ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        cardIndex = idx
                                        revealed = false
                                        browseMode = false
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = studio.cardAlt,
                                border = BorderStroke(1.dp, studio.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = card.front.replace(clozeRegex) { it.groupValues[1] },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = studio.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${card.deckName} · ${card.state} · ${card.reps} reps",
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
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = studio.card,
                    border = BorderStroke(1.dp, studio.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "All caught up in this queue",
                            fontFamily = NewsreaderFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = studio.ink
                        )
                        Text(
                            "Switch filter to 'All Cards', reset the deck, or create a new clinical pearl.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = studio.inkMuted,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { selectedStatus = "all" },
                                border = BorderStroke(1.dp, studio.border),
                                shape = RoundedCornerShape(10.dp)
                            ) { Text("Show All Cards", color = studio.ink) }
                            OutlinedButton(
                                onClick = { onResetDeck(selectedDeck) },
                                border = BorderStroke(1.dp, studio.border),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = studio.ink, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reset Deck", color = studio.ink)
                            }
                        }
                    }
                }
            } else {
                // Active Editorial FSRS Card Stage
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        modifier = Modifier.widthIn(max = 740.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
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

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 270.dp)
                                .testTag("fsrs_card_surface")
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    revealed = !revealed
                                },
                            shape = RoundedCornerShape(20.dp),
                            color = studio.card,
                            border = BorderStroke(1.dp, if (revealed) studio.primary.copy(alpha = 0.55f) else studio.border)
                        ) {
                            AnimatedContent(
                                targetState = revealed,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "fsrsCardFlip"
                            ) { isRevealed ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    Text(
                                        text = "${activeCard.deckName} · ${CurriculumCatalog.SUBJECT_BY_ID[activeCard.subjectId]?.name ?: activeCard.subjectId}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = studio.inkMuted
                                    )

                                    Text(
                                        text = renderClozeAnnotatedString(activeCard.front, isRevealed, studio.primary, studio.gold),
                                        fontFamily = NewsreaderFamily,
                                        fontSize = 22.sp,
                                        lineHeight = 32.sp,
                                        color = studio.ink,
                                        textAlign = TextAlign.Center
                                    )

                                    if (isRevealed) {
                                        HorizontalDivider(
                                            modifier = Modifier.width(64.dp),
                                            color = studio.primary.copy(alpha = 0.4f)
                                        )
                                        Text(
                                            text = activeCard.back,
                                            style = MaterialTheme.typography.bodyLarge,
                                            lineHeight = 25.sp,
                                            color = if (studio.isLight) Color(0xFF1B4332) else Color(0xFFA7F3D0),
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        Spacer(Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = studio.cardAlt,
                                            border = BorderStroke(1.dp, studio.border)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = studio.primary)
                                                Text("Tap card to reveal answer", style = MaterialTheme.typography.labelLarge, color = studio.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4-Grade FSRS Rating Dock with Live Next-Interval Previews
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
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fsrs_grade_$grade")
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onRateCard(activeCard, grade)
                                                revealed = false
                                                if (selectedStatus != "due" && safeIndex < queue.lastIndex) {
                                                    cardIndex = safeIndex + 1
                                                }
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = accent.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.SemiBold)
                                            Text(preview, fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = studio.inkMuted)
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
private fun DeckRowItem(name: String, dueCount: Int, totalCount: Int, selected: Boolean, onClick: () -> Unit) {
    val studio = LocalStudioColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) studio.primary.copy(alpha = 0.14f) else studio.card,
        border = BorderStroke(1.dp, if (selected) studio.primary.copy(alpha = 0.5f) else studio.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) studio.primary else studio.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$dueCount/$totalCount",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = if (dueCount > 0) studio.primary else studio.inkMuted
            )
        }
    }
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
                    label = { Text("Deck Name") },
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
