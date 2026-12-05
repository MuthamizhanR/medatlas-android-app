package com.medatlas.qbank.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.medatlas.qbank.data.ChapterSummaryRow
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.QuestionEntity
import com.medatlas.qbank.data.QuestionProgressEntity
import com.medatlas.qbank.ui.horizon.HorizonCard
import com.medatlas.qbank.ui.horizon.HorizonIconPill
import com.medatlas.qbank.ui.horizon.HorizonPillButton
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalHorizonColors
import com.medatlas.qbank.ui.theme.PlusJakartaFamily
import com.medatlas.qbank.viewmodel.StudySessionState
import kotlinx.serialization.json.Json

private val qbankJson = Json { ignoreUnknownKeys = true; isLenient = true }

private fun decodeJsonList(raw: String): List<String> =
    runCatching { qbankJson.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HorizonQBankScreen(
    isTablet: Boolean,
    study: StudySessionState,
    chapters: List<ChapterSummaryRow>,
    sessionQuestions: Map<String, QuestionEntity>,
    sessionProgress: List<QuestionProgressEntity>,
    onSelectChapter: (ChapterSummaryRow) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onAnswer: (QuestionEntity, Int) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onSetErrorTag: (String, String) -> Unit,
    onRetry: (String) -> Unit,
    onToggleRapid: () -> Unit,
    onToggleTimed: (Boolean) -> Unit,
    onSubmitTimed: () -> Unit,
    onSendToCard: (QuestionEntity) -> Unit,
    onOpenLightbox: (String) -> Unit,
    onOpenImport: () -> Unit
) {
    val h = LocalHorizonColors.current
    val ctx = LocalContext.current
    val progressMap = remember(sessionProgress) { sessionProgress.associateBy { it.questionId } }
    val currentQId = study.questionIds.getOrNull(study.currentIndex)
    val currentQ = currentQId?.let { sessionQuestions[it] }
    val currentProg = currentQId?.let { progressMap[it] }
    var struckSet by remember(currentQId) { mutableStateOf(emptySet<Int>()) }

    if (currentQ == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            HorizonCard(accentGlow = h.metaBlue, cornerRadius = 26.dp) {
                Text("No Active Clinical Block", style = MaterialTheme.typography.headlineSmall, color = h.ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Select any subject from Home or import QBank HTML, JSON, TSV, or .apkg files to begin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = h.inkSecondary
                )
                Spacer(Modifier.height(14.dp))
                HorizonPillButton(text = "Import Study Files", onClick = onOpenImport)
            }
        }
        return
    }

    val options = remember(currentQ.id, currentQ.optionsJson) { decodeJsonList(currentQ.optionsJson) }
    val questionImages = remember(currentQ.id, currentQ.imageUrlsJson) { decodeJsonList(currentQ.imageUrlsJson) }
    val explanationImages = remember(currentQ.id, currentQ.explanationImagesJson) { decodeJsonList(currentQ.explanationImagesJson) }
    val videoUrls = remember(currentQ.id, currentQ.videoUrlsJson) { decodeJsonList(currentQ.videoUrlsJson) }
    val audioUrls = remember(currentQ.id, currentQ.audioUrlsJson) { decodeJsonList(currentQ.audioUrlsJson) }

    val selectedIdx = currentProg?.selectedIndex ?: -1
    val revealed = study.rapidRevision || (selectedIdx >= 0 && (!study.isTimedMode || study.examSubmitted))

    val chapterSidebar: @Composable (Modifier) -> Unit = { mod ->
        Column(mod.padding(bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "CHAPTERS (${chapters.size})",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = h.inkSecondary
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(chapters, key = { it.chapterId }) { ch ->
                    val active = ch.chapterId == study.chapterId
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (active) h.metaBlue.copy(alpha = 0.18f) else h.surface,
                        border = BorderStroke(1.dp, if (active) h.metaBlue else h.border),
                        modifier = Modifier.fillMaxWidth().clickable { onSelectChapter(ch) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                ch.chapterTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (active) h.metaCyan else h.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("${ch.questionCount} MCQs · ${ch.institute}", style = MaterialTheme.typography.labelSmall, color = h.inkSecondary)
                        }
                    }
                }
            }
        }
    }

    val stagePane: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .verticalScroll(rememberScrollState())
                .padding(bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Mode & Question Number Scrubber Strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(999.dp), color = h.metaBlue.copy(alpha = 0.18f)) {
                    Text(
                        text = "Q ${study.currentIndex + 1} / ${study.questionIds.size}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = h.metaCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (study.rapidRevision) h.gold.copy(alpha = 0.22f) else h.surfaceElevated,
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onToggleRapid)
                ) {
                    Text(
                        text = if (study.rapidRevision) "Rapid Mode ON" else "Tutor Mode",
                        fontFamily = PlusJakartaFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (study.rapidRevision) h.gold else h.inkSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (study.isTimedMode) h.rose.copy(alpha = 0.22f) else h.surfaceElevated,
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { onToggleTimed(!study.isTimedMode) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = if (study.isTimedMode) h.rose else h.inkSecondary, modifier = Modifier.size(14.dp))
                        Text(
                            text = if (study.isTimedMode) "%02d:%02d".format(study.remainingSeconds / 60, study.remainingSeconds % 60) else "Timed",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (study.isTimedMode) h.rose else h.inkSecondary
                        )
                    }
                }
                if (study.isTimedMode && !study.examSubmitted) {
                    HorizonPillButton(text = "Submit", onClick = onSubmitTimed, accent = h.emerald)
                }
            }

            // Question Navigator Pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(study.questionIds.take(120)) { idx, qid ->
                    val p = progressMap[qid]
                    val active = idx == study.currentIndex
                    val pillColor = when {
                        active -> h.metaBlue
                        p != null && p.selectedIndex >= 0 && p.isCorrect -> h.emerald.copy(alpha = 0.22f)
                        p != null && p.selectedIndex >= 0 && !p.isCorrect -> h.rose.copy(alpha = 0.22f)
                        else -> h.surfaceElevated
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(pillColor)
                            .clickable { onSelectIndex(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else h.ink
                        )
                    }
                }
            }

            // Main Clinical Vignette Card
            HorizonCard(cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${CurriculumCatalog.SUBJECT_BY_ID[currentQ.subjectId]?.name ?: "Clinical"} · ${currentQ.chapterTitle}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.5.sp,
                        color = h.metaCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    HorizonIconPill(
                        icon = if (currentProg?.bookmarked == true) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "Bookmark",
                        onClick = { onToggleBookmark(currentQ.id) },
                        size = 36.dp,
                        active = currentProg?.bookmarked == true,
                        accent = h.gold
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = currentQ.stem,
                    style = MaterialTheme.typography.bodyLarge,
                    color = h.ink,
                    lineHeight = 25.sp
                )

                // Question-ONLY Images (strictly excludes explanationImagesJson!)
                if (questionImages.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(questionImages) { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = "Clinical image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(180.dp, 140.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenLightbox(url) }
                            )
                        }
                    }
                }
            }

            // Tactile Meta Horizon Option Pills (Long-press to strike through!)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                options.forEachIndexed { idx, optText ->
                    val isSel = selectedIdx == idx
                    val isRight = idx == currentQ.correctIndex
                    val struck = idx in struckSet && !revealed

                    val bg = when {
                        revealed && isRight -> h.emerald.copy(alpha = 0.16f)
                        revealed && isSel && !isRight -> h.rose.copy(alpha = 0.16f)
                        isSel -> h.metaBlue.copy(alpha = 0.20f)
                        else -> h.surface
                    }
                    val border = when {
                        revealed && isRight -> h.emerald
                        revealed && isSel && !isRight -> h.rose
                        isSel -> h.metaBlue
                        else -> h.border
                    }
                    val letter = ('A' + idx).toString()

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = bg,
                        border = BorderStroke(1.5.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("study_option_$idx")
                            .combinedClickable(
                                onClick = { onAnswer(currentQ, idx) },
                                onLongClick = {
                                    struckSet = if (idx in struckSet) struckSet - idx else struckSet + idx
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel || (revealed && isRight)) border else h.surfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel || (revealed && isRight)) Color.White else h.ink
                                )
                            }
                            Text(
                                text = optText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (struck) h.inkSecondary else h.ink,
                                textDecoration = if (struck) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f)
                            )
                            if (revealed && isRight) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = h.emerald, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            // Explanation & Post-Reveal Media Panel (ONLY visible after answer reveal or Rapid mode!)
            AnimatedVisibility(visible = revealed) {
                HorizonCard(accentGlow = h.emerald, cornerRadius = 24.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CLINICAL EXPLANATION", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = h.emerald)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizonIconPill(icon = Icons.Rounded.Style, contentDescription = "Send to Flashcard", onClick = { onSendToCard(currentQ) }, size = 34.dp, active = true, accent = h.gold)
                            HorizonIconPill(icon = Icons.Rounded.Refresh, contentDescription = "Retry", onClick = { onRetry(currentQ.id) }, size = 34.dp)
                        }
                    }

                    if (currentQ.clinicalPearl.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(shape = RoundedCornerShape(16.dp), color = h.metaBlue.copy(alpha = 0.14f), border = BorderStroke(1.dp, h.metaBlue.copy(alpha = 0.45f))) {
                            Text(
                                text = "★ PEARL: ${currentQ.clinicalPearl}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = h.ink,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = currentQ.explanation.ifBlank { "No detailed explanation attached." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = h.ink,
                        lineHeight = 22.sp
                    )

                    // Explanation Images (strictly shown ONLY here after reveal!)
                    if (explanationImages.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(explanationImages) { url ->
                                AsyncImage(
                                    model = url,
                                    contentDescription = "Explanation plate",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(200.dp, 150.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onOpenLightbox(url) }
                                )
                            }
                        }
                    }

                    // External Audio / Video Explanations
                    if (videoUrls.isNotEmpty() || audioUrls.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            videoUrls.forEachIndexed { i, url ->
                                HorizonPillButton(
                                    text = "Video ${i + 1}",
                                    icon = Icons.Rounded.PlayCircle,
                                    primary = false,
                                    onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
                                )
                            }
                            audioUrls.forEachIndexed { i, url ->
                                HorizonPillButton(
                                    text = "Audio ${i + 1}",
                                    icon = Icons.Rounded.Headphones,
                                    primary = false,
                                    onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
                                )
                            }
                        }
                    }

                    // Mistake Autopsy Tag Pills (if wrong)
                    if (selectedIdx >= 0 && selectedIdx != currentQ.correctIndex) {
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("err_concept" to "Concept Gap", "err_memory" to "Recall Slip", "err_misread" to "Misread", "err_silly" to "Silly Error").forEach { (tag, lbl) ->
                                val active = currentProg?.errorTag == tag
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) h.rose else h.surfaceElevated,
                                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable { onSetErrorTag(currentQ.id, tag) }
                                ) {
                                    Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (active) Color.White else h.inkSecondary, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Thumb-Zone Prev / Next Bar
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                HorizonPillButton(
                    text = "Previous",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    primary = false,
                    onClick = { if (study.currentIndex > 0) onSelectIndex(study.currentIndex - 1) }
                )
                HorizonPillButton(
                    text = "Next Question",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    primary = true,
                    onClick = { if (study.currentIndex < study.questionIds.lastIndex) onSelectIndex(study.currentIndex + 1) }
                )
            }
        }
    }

    if (isTablet) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            chapterSidebar(Modifier.width(250.dp).fillMaxHeight())
            stagePane(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        stagePane(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp))
    }
}
