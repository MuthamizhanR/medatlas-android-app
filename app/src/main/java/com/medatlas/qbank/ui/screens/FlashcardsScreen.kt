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
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.FlashcardEntity
import com.medatlas.qbank.data.ImportersAndCrypto
import com.medatlas.qbank.ui.theme.AmberGold
import com.medatlas.qbank.ui.theme.ClinicalEmerald
import com.medatlas.qbank.ui.theme.ClinicalRose
import com.medatlas.qbank.ui.theme.ClinicalTeal
import com.medatlas.qbank.ui.theme.DiagnosticCyan
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.ui.theme.SlateOutline
import com.medatlas.qbank.ui.theme.SlateSurface
import com.medatlas.qbank.ui.theme.SlateSurfaceElevated

private val clozeRegex = Regex("\\{\\{c\\d+::([^\\}:]+)(?:::([^\\}]+))?\\}\\}")

@Composable
fun FlashcardsScreen(
    isTablet: Boolean,
    flashcards: List<FlashcardEntity>,
    onRateCard: (FlashcardEntity, Int) -> Unit,
    onAddCard: (deckName: String, subjectId: String, front: String, back: String) -> Unit,
    onDeleteCard: (String) -> Unit,
    onResetDeck: (String) -> Unit,
    onOpenImport: () -> Unit
) {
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

    val decks = remember(flashcards) {
        flashcards.groupBy { it.deckName }.mapValues { it.value.size }.toList().sortedByDescending { it.second }
    }

    val now = remember(flashcards.size, selectedStatus, shuffleSeed) { System.currentTimeMillis() }
    val queue = remember(flashcards, selectedDeck, selectedStatus, search, shuffleSeed, now) {
        val base = flashcards.filter { c ->
            (selectedDeck == "all" || c.deckName == selectedDeck) &&
                when (selectedStatus) {
                    "due" -> c.dueAt <= now
                    "new" -> c.state == "new"
                    "review" -> c.state != "new"
                    else -> true
                } &&
                (search.isBlank() || c.front.contains(search, true) || c.back.contains(search, true))
        }
        if (shuffleSeed > 0) base.shuffled(kotlin.random.Random(shuffleSeed)) else base
    }

    val safeIndex = if (queue.isEmpty()) 0 else cardIndex.coerceIn(0, queue.lastIndex)
    val activeCard = queue.getOrNull(safeIndex)

    val dueCount = remember(flashcards, now) { flashcards.count { it.dueAt <= now } }
    val newCount = remember(flashcards) { flashcards.count { it.state == "new" } }
    val reviewCount = remember(flashcards) { flashcards.count { it.state == "review" } }

    Row(modifier = Modifier.fillMaxSize()) {
        if (isTablet) {
            // Persistent Deck Explorer Sidebar
            Column(
                modifier = Modifier
                    .width(250.dp)
                    .fillMaxHeight()
                    .background(SlateSurface)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "FSRS DECK EXPLORER",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClinicalTeal
                )
                HorizontalDivider(color = SlateOutline)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        DeckRowItem(
                            name = "All Decks",
                            count = flashcards.size,
                            selected = selectedDeck == "all",
                            onClick = { selectedDeck = "all"; cardIndex = 0; revealed = false }
                        )
                    }
                    items(decks, key = { it.first }) { (deck, cnt) ->
                        DeckRowItem(
                            name = deck,
                            count = cnt,
                            selected = selectedDeck == deck,
                            onClick = { selectedDeck = deck; cardIndex = 0; revealed = false }
                        )
                    }
                }
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(SlateOutline))
        }

        // Main Unified FSRS Stage
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // KPI Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    modifier = Modifier.weight(1f),
                    label = "DUE NOW",
                    value = dueCount.toString(),
                    sub = "Ready to recall",
                    accent = ClinicalTeal
                )
                KpiMetricCard(
                    modifier = Modifier.weight(1f),
                    label = "NEW",
                    value = newCount.toString(),
                    sub = "Unseen pearls",
                    accent = DiagnosticCyan
                )
                KpiMetricCard(
                    modifier = Modifier.weight(1f),
                    label = "MATURE",
                    value = reviewCount.toString(),
                    sub = "Scheduled FSRS",
                    accent = ClinicalEmerald
                )
                KpiMetricCard(
                    modifier = Modifier.weight(1f),
                    label = "TOTAL",
                    value = flashcards.size.toString(),
                    sub = "${decks.size} decks",
                    accent = AmberGold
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
                            label = { Text(if (selectedDeck == "all") "All Decks" else selectedDeck) }
                        )
                        DropdownMenu(expanded = deckDropdownOpen, onDismissRequest = { deckDropdownOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("All Decks (${flashcards.size})") },
                                onClick = { selectedDeck = "all"; deckDropdownOpen = false; cardIndex = 0; revealed = false }
                            )
                            decks.forEach { (d, cnt) ->
                                DropdownMenuItem(
                                    text = { Text("$d ($cnt)") },
                                    onClick = { selectedDeck = d; deckDropdownOpen = false; cardIndex = 0; revealed = false }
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
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Shuffle")
                }

                OutlinedButton(
                    onClick = { browseMode = !browseMode },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.FormatListBulleted, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (browseMode) "Study Mode" else "Browse")
                }

                Button(
                    onClick = { showNewCardDialog = true },
                    modifier = Modifier.testTag("fsrs_new_card_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicalTeal, contentColor = Color(0xFF042F2E)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("New Card", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenImport,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.FolderZip, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Import .apkg")
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it; cardIndex = 0; revealed = false },
                placeholder = { Text("Filter flashcards by keyword or cloze…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (browseMode) {
                // Browse Deck List
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Showing ${queue.size} cards — tap any card to review",
                            style = MaterialTheme.typography.labelMedium,
                            color = ClinicalTeal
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
                                shape = RoundedCornerShape(10.dp),
                                color = SlateSurfaceElevated,
                                border = BorderStroke(1.dp, SlateOutline)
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
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${card.deckName} · ${card.state.uppercase()} · ${card.reps} reps",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteCard(card.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete card", tint = ClinicalRose)
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeCard == null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.dp, SlateOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("All caught up in this queue!", style = MaterialTheme.typography.headlineSmall, color = ClinicalTeal)
                        Text(
                            "Switch status filter to 'All Cards', reset the deck, or create a new high-yield clinical pearl.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = { selectedStatus = "all" }) { Text("Show All Cards") }
                            OutlinedButton(onClick = { onResetDeck(selectedDeck) }) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reset Deck")
                            }
                        }
                    }
                }
            } else {
                // Active FSRS Study Card
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(
                        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Previous card")
                                }
                                Text(
                                    "${safeIndex + 1} / ${queue.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ClinicalTeal
                                )
                                IconButton(
                                    onClick = { if (safeIndex < queue.lastIndex) { cardIndex = safeIndex + 1; revealed = false } },
                                    enabled = safeIndex < queue.lastIndex
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Next card")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { onResetDeck(selectedDeck) }) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset")
                                }
                                IconButton(onClick = { onDeleteCard(activeCard.id); revealed = false }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete card", tint = ClinicalRose)
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 250.dp)
                                .testTag("fsrs_card_surface")
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    revealed = !revealed
                                },
                            shape = RoundedCornerShape(20.dp),
                            color = SlateSurface,
                            border = BorderStroke(1.2.dp, if (revealed) ClinicalTeal else SlateOutline)
                        ) {
                            AnimatedContent(
                                targetState = revealed,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "fsrsCardFlip"
                            ) { isRevealed ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "${activeCard.deckName} · ${CurriculumCatalog.SUBJECT_BY_ID[activeCard.subjectId]?.name ?: activeCard.subjectId}".uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DiagnosticCyan
                                    )

                                    Text(
                                        text = renderClozeAnnotatedString(activeCard.front, isRevealed),
                                        fontFamily = NewsreaderFamily,
                                        fontSize = 21.sp,
                                        lineHeight = 30.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )

                                    if (isRevealed) {
                                        HorizontalDivider(
                                            modifier = Modifier.width(64.dp),
                                            color = ClinicalTeal.copy(alpha = 0.5f)
                                        )
                                        Text(
                                            text = activeCard.back,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = Color(0xFFA7F3D0),
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        Spacer(Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = SlateSurfaceElevated
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = ClinicalTeal)
                                                Text("Tap card to reveal answer", style = MaterialTheme.typography.labelLarge, color = ClinicalTeal)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4-Grade FSRS Rating Row
                        if (revealed) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    Triple(1, "Again", ClinicalRose),
                                    Triple(2, "Hard", AmberGold),
                                    Triple(3, "Good", ClinicalEmerald),
                                    Triple(4, "Easy", DiagnosticCyan)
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
                                        shape = RoundedCornerShape(12.dp),
                                        color = accent.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 11.dp, horizontal = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
                                            Text(preview, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            defaultDeck = if (selectedDeck == "all") "My INI-CET Pearls" else selectedDeck,
            onDismiss = { showNewCardDialog = false },
            onSave = { deck, subId, front, back ->
                onAddCard(deck, subId, front, back)
                showNewCardDialog = false
            }
        )
    }
}

private fun renderClozeAnnotatedString(raw: String, revealed: Boolean) = buildAnnotatedString {
    var cursor = 0
    for (match in clozeRegex.findAll(raw)) {
        append(raw.substring(cursor, match.range.first))
        val answer = match.groupValues[1]
        val hint = match.groupValues.getOrNull(2).orEmpty()
        withStyle(
            SpanStyle(
                color = if (revealed) ClinicalTeal else DiagnosticCyan,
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
private fun DeckRowItem(name: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ClinicalTeal.copy(alpha = 0.16f) else SlateSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) ClinicalTeal else SlateOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = ClinicalTeal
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
    var deck by remember { mutableStateOf(defaultDeck) }
    var subjectId by remember { mutableStateOf("medicine") }
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var subMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = { Text("Create FSRS Flashcard", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = deck,
                    onValueChange = { deck = it },
                    label = { Text("Deck Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Box {
                    OutlinedButton(onClick = { subMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Subject: ${CurriculumCatalog.SUBJECT_BY_ID[subjectId]?.name ?: subjectId}")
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
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = back,
                    onValueChange = { back = it },
                    label = { Text("Back / Clinical Pearl") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(deck, subjectId, front, back) },
                enabled = front.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ClinicalTeal, contentColor = Color(0xFF042F2E))
            ) {
                Text("Save Card", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
