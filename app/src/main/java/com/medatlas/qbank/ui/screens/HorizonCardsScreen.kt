package com.medatlas.qbank.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medatlas.qbank.data.DeckSummaryRow
import com.medatlas.qbank.data.FlashcardEntity
import com.medatlas.qbank.ui.horizon.HorizonCard
import com.medatlas.qbank.ui.horizon.HorizonIconPill
import com.medatlas.qbank.ui.horizon.HorizonPillButton
import com.medatlas.qbank.ui.horizon.HorizonSegmentBar
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalHorizonColors
import kotlinx.coroutines.flow.Flow

private val clozePattern = Regex("\\{\\{c\\d+::([^\\}:]+)(?:::([^\\}]+))?\\}\\}")

private fun renderCloze(text: String, reveal: Boolean): String =
    clozePattern.replace(text) { m -> if (reveal) "[${m.groupValues[1]}]" else "[ ${m.groupValues[2].ifBlank { "..." }} ]" }

@Composable
fun HorizonCardsScreen(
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
    val h = LocalHorizonColors.current
    var selectedDeck by remember { mutableStateOf("all") }
    var statusFilter by remember { mutableStateOf("due") }
    var searchQuery by remember { mutableStateOf("") }
    var cardIndex by remember(selectedDeck, statusFilter, searchQuery) { mutableIntStateOf(0) }
    var flipped by remember(selectedDeck, statusFilter, cardIndex) { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var expandedRoots by remember { mutableStateOf(setOf<String>()) }

    val queueFlow = remember(selectedDeck, statusFilter, searchQuery) {
        observeQueue(selectedDeck, statusFilter, searchQuery)
    }
    val queue by queueFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeCard = queue.getOrNull(cardIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0)))

    // Group hierarchical Anki "::" decks
    val groupedDecks = remember(deckSummaries) {
        deckSummaries.groupBy { it.deckName.substringBefore("::").trim().ifBlank { "General" } }
            .entries
            .sortedByDescending { e -> e.value.sumOf { it.dueCount } }
    }

    val deckPane: @Composable (Modifier) -> Unit = { mod ->
        Column(mod.padding(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DECK TREE ($totalFlashcardCount)", fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = h.inkSecondary)
                HorizonIconPill(icon = Icons.Rounded.Add, contentDescription = "Add card", onClick = { showAddDialog = true }, size = 34.dp, active = true)
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (selectedDeck == "all") h.metaBlue.copy(alpha = 0.18f) else h.surface,
                border = BorderStroke(1.dp, if (selectedDeck == "all") h.metaBlue else h.border),
                modifier = Modifier.fillMaxWidth().clickable { selectedDeck = "all" }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("All Decks", style = MaterialTheme.typography.titleSmall, color = h.ink)
                    Text("$dueFlashcardCount due", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = h.gold)
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                groupedDecks.forEach { (root, rows) ->
                    val rootDue = rows.sumOf { it.dueCount }
                    val rootTotal = rows.sumOf { it.totalCount }
                    val hasChildren = rows.size > 1 || rows.first().deckName.contains("::")
                    val isExpanded = root in expandedRoots

                    item(key = "root_$root") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (!hasChildren && selectedDeck == rows.first().deckName) h.metaBlue.copy(alpha = 0.18f) else h.surface,
                            border = BorderStroke(1.dp, h.border),
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (hasChildren) {
                                    expandedRoots = if (isExpanded) expandedRoots - root else expandedRoots + root
                                } else {
                                    selectedDeck = rows.first().deckName
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (hasChildren) {
                                        if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore
                                    } else Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = h.metaCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(root, style = MaterialTheme.typography.titleSmall, color = h.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$rootTotal cards", style = MaterialTheme.typography.labelSmall, color = h.inkSecondary)
                                }
                                if (rootDue > 0) {
                                    Surface(shape = RoundedCornerShape(999.dp), color = h.gold.copy(alpha = 0.18f)) {
                                        Text("$rootDue", fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = h.gold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (hasChildren && isExpanded) {
                        items(rows, key = { "child_${it.deckName}" }) { child ->
                            val active = selectedDeck == child.deckName
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) h.metaBlue.copy(alpha = 0.20f) else h.surfaceElevated,
                                border = BorderStroke(1.dp, if (active) h.metaBlue else h.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp)
                                    .clickable { selectedDeck = child.deckName }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        child.deckName.substringAfter("::").ifBlank { child.deckName },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (active) h.metaCyan else h.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("${child.dueCount}/${child.totalCount}", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = h.inkSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val reviewStage: @Composable (Modifier) -> Unit = { mod ->
        val density = LocalDensity.current.density
        val flipAngle by animateFloatAsState(
            targetValue = if (flipped) 180f else 0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
            label = "fsrs_3d_flip"
        )
        Column(
            modifier = mod.verticalScroll(rememberScrollState()).padding(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizonSegmentBar(
                    items = listOf("due" to "Due ($dueFlashcardCount)", "all" to "All ($totalFlashcardCount)", "new" to "New"),
                    selectedKey = statusFilter,
                    onSelect = { statusFilter = it }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!isTablet) {
                        HorizonIconPill(icon = Icons.Rounded.Add, contentDescription = "Add card", onClick = { showAddDialog = true }, size = 38.dp, active = true)
                    }
                    if (selectedDeck != "all") {
                        HorizonIconPill(icon = Icons.Rounded.Refresh, contentDescription = "Reset deck", onClick = { onResetDeck(selectedDeck) }, size = 38.dp)
                    }
                }
            }

            if (activeCard == null) {
                HorizonCard(accentGlow = h.emerald, cornerRadius = 26.dp) {
                    Text(
                        text = if (totalFlashcardCount == 0) "No Flashcards Yet" else "All Caught Up!",
                        style = MaterialTheme.typography.headlineSmall,
                        color = h.ink
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (totalFlashcardCount == 0) "Import an Anki .apkg deck or create your first clinical FSRS card."
                        else "No cards match '$statusFilter' in this deck. Switch to All or pick another deck.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = h.inkSecondary
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizonPillButton(text = "New Card", icon = Icons.Rounded.Add, onClick = { showAddDialog = true })
                        HorizonPillButton(text = "Import .apkg", primary = false, onClick = onOpenImport)
                    }
                }
            } else {
                // GPU 3D Flip Spatial Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 260.dp)
                        .graphicsLayer {
                            rotationY = flipAngle
                            cameraDistance = 14f * density
                        }
                        .clickable { flipped = !flipped }
                ) {
                    val showBack = flipAngle > 90f
                    HorizonCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 260.dp)
                            .graphicsLayer { if (showBack) rotationY = 180f },
                        cornerRadius = 28.dp,
                        accentGlow = if (showBack) h.emerald else h.metaBlue,
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeCard.deckName.substringAfterLast("::").uppercase(),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showBack) h.emerald else h.metaCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            HorizonIconPill(
                                icon = Icons.Rounded.Delete,
                                contentDescription = "Delete card",
                                onClick = { onDeleteCard(activeCard.id) },
                                size = 32.dp
                            )
                        }

                        Spacer(Modifier.height(22.dp))
                        Text(
                            text = if (showBack) {
                                activeCard.back.ifBlank { renderCloze(activeCard.front, reveal = true) }
                            } else {
                                renderCloze(activeCard.front, reveal = false)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = h.ink,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(22.dp))
                        Text(
                            text = if (showBack) "ANSWER REVEALED · RATE RECALL BELOW" else "TAP CARD TO FLIP",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = h.inkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Meta Horizon FSRS Rating Dock
                if (!flipped) {
                    HorizonPillButton(
                        text = "Reveal Answer",
                        icon = Icons.Rounded.Visibility,
                        onClick = { flipped = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(1, "Again", h.rose),
                            Triple(2, "Hard", h.gold),
                            Triple(3, "Good", h.metaBlue),
                            Triple(4, "Easy", h.emerald)
                        ).forEach { (grade, lbl, col) ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = col.copy(alpha = 0.20f),
                                border = BorderStroke(1.dp, col),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        onRateCard(activeCard, grade)
                                        flipped = false
                                        if (cardIndex < queue.lastIndex) cardIndex++ else cardIndex = 0
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(lbl, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = col)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (isTablet) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            deckPane(Modifier.width(260.dp).fillMaxHeight())
            reviewStage(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        reviewStage(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp))
    }

    if (showAddDialog) {
        var deck by remember { mutableStateOf(if (selectedDeck == "all") "High-Yield Clinical" else selectedDeck) }
        var front by remember { mutableStateOf("") }
        var back by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = h.surface,
            title = { Text("Create FSRS Card", color = h.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = deck, onValueChange = { deck = it }, label = { Text("Deck Name") }, singleLine = true)
                    OutlinedTextField(value = front, onValueChange = { front = it }, label = { Text("Front (supports {{c1::cloze}})") }, minLines = 2)
                    OutlinedTextField(value = back, onValueChange = { back = it }, label = { Text("Back / Pearl") }, minLines = 2)
                }
            },
            confirmButton = {
                HorizonPillButton(
                    text = "Save Card",
                    onClick = {
                        if (front.isNotBlank()) {
                            onAddCard(deck.ifBlank { "Clinical" }, "medicine", front.trim(), back.trim())
                            showAddDialog = false
                        }
                    }
                )
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}
