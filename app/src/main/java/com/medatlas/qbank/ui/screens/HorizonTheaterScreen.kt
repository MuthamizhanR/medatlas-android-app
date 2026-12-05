package com.medatlas.qbank.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.medatlas.qbank.data.CoreBtrVideo
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.CustomVideoEntity
import com.medatlas.qbank.data.VideoNoteEntity
import com.medatlas.qbank.ui.horizon.HorizonCard
import com.medatlas.qbank.ui.horizon.HorizonIconPill
import com.medatlas.qbank.ui.horizon.HorizonPillButton
import com.medatlas.qbank.ui.horizon.HorizonSegmentBar
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalHorizonColors
import com.medatlas.qbank.viewmodel.PdfStudioViewModel
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class TsBookmark(val time: String, val label: String)

private val theaterJson = Json { ignoreUnknownKeys = true; isLenient = true }

private fun parseTsSeconds(ts: String): Long {
    val parts = ts.split(":").mapNotNull { it.trim().toLongOrNull() }
    return when (parts.size) {
        2 -> parts[0] * 60L + parts[1]
        3 -> parts[0] * 3600L + parts[1] * 60L + parts[2]
        else -> 0L
    }
}

@Composable
fun HorizonTheaterScreen(
    isTablet: Boolean,
    activeVideo: CoreBtrVideo?,
    customVideos: List<CustomVideoEntity>,
    videoNotes: List<VideoNoteEntity>,
    pdfViewModel: PdfStudioViewModel,
    onSelectVideo: (CoreBtrVideo?) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onAddBookmark: (String, String, String) -> Unit,
    onDownloadVideo: (CoreBtrVideo) -> Unit,
    onEnterPip: () -> Unit
) {
    val h = LocalHorizonColors.current
    val ctx = LocalContext.current
    val pdfUi by pdfViewModel.ui.collectAsStateWithLifecycle()

    val allVideos = remember(customVideos) {
        customVideos.map {
            CoreBtrVideo(id = it.id, title = it.title, subject = it.subject, driveId = "", size = "Custom", blockId = "", customUrl = it.url)
        } + CurriculumCatalog.COREBTR_VIDEOS
    }

    var searchQuery by remember { mutableStateOf("") }
    val filteredVideos = remember(allVideos, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) allVideos else allVideos.filter { it.title.contains(q, true) || it.subject.contains(q, true) }
    }

    if (activeVideo == null) {
        // Meta Horizon Spatial Lecture Catalog
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = if (isTablet) 24.dp else 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${allVideos.size} lectures by subject or topic...") },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredVideos, key = { it.id }) { vid ->
                    HorizonCard(
                        cornerRadius = 22.dp,
                        accentGlow = h.metaBlue,
                        contentPadding = PaddingValues(16.dp),
                        onClick = { onSelectVideo(vid) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(vid.subject.uppercase(), fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = h.metaCyan)
                                Text(vid.title, style = MaterialTheme.typography.titleMedium, color = h.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(vid.size, style = MaterialTheme.typography.labelSmall, color = h.inkSecondary)
                            }
                            Spacer(Modifier.width(12.dp))
                            HorizonIconPill(icon = Icons.Rounded.PlayArrow, contentDescription = "Play", onClick = { onSelectVideo(vid) }, active = true)
                        }
                    }
                }
            }
        }
        return
    }

    // Active Meta Horizon Cinema Player + Split Notes & PDF Studio
    val rawUrl = activeVideo.customUrl.ifBlank { "https://drive.google.com/file/d/${activeVideo.driveId}/preview" }
    val isDirectStream = rawUrl.endsWith(".mp4", true) || rawUrl.endsWith(".mkv", true) || rawUrl.endsWith(".m3u8", true) || rawUrl.startsWith("file://") || rawUrl.startsWith("content://")
    val exoPlayer = remember(activeVideo.id, isDirectStream) {
        if (isDirectStream) {
            ExoPlayer.Builder(ctx).build().apply {
                setMediaItem(MediaItem.fromUri(rawUrl))
                prepare()
            }
        } else null
    }
    DisposableEffect(exoPlayer) { onDispose { exoPlayer?.release() } }

    var isPlaying by remember(exoPlayer) { mutableStateOf(false) }
    var speed by remember(exoPlayer) { mutableFloatStateOf(1.0f) }
    var companionTab by remember { mutableStateOf("notes") }
    val noteEntity = videoNotes.firstOrNull { it.videoId == activeVideo.id }
    var noteDraft by remember(activeVideo.id, noteEntity?.notesText) { mutableStateOf(noteEntity?.notesText.orEmpty()) }
    var tsDraft by remember { mutableStateOf("") }
    var tsLabel by remember { mutableStateOf("") }
    val bookmarks = remember(noteEntity?.bookmarksJson) {
        runCatching { theaterJson.decodeFromString<List<TsBookmark>>(noteEntity?.bookmarksJson ?: "[]") }.getOrDefault(emptyList())
    }

    val playerPane: @Composable (Modifier) -> Unit = { mod ->
        Column(mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(activeVideo.title, style = MaterialTheme.typography.titleMedium, color = h.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${activeVideo.subject} · ${activeVideo.size}", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, color = h.metaCyan)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizonIconPill(icon = Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "External", onClick = { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))) } }, size = 36.dp)
                    HorizonIconPill(icon = Icons.Rounded.PictureInPictureAlt, contentDescription = "PiP", onClick = onEnterPip, size = 36.dp)
                    HorizonIconPill(icon = Icons.Rounded.Download, contentDescription = "Download", onClick = { onDownloadVideo(activeVideo) }, size = 36.dp)
                    HorizonIconPill(icon = Icons.Rounded.Close, contentDescription = "Close", onClick = { onSelectVideo(null) }, size = 36.dp)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black)
            ) {
                if (exoPlayer != null) {
                    AndroidView(
                        factory = { c -> PlayerView(c).apply { player = exoPlayer; useController = true; keepScreenOn = true } },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AndroidView(
                        factory = { c ->
                            WebView(c).apply {
                                webViewClient = WebViewClient()
                                webChromeClient = WebChromeClient()
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                tag = rawUrl
                                loadUrl(rawUrl)
                            }
                        },
                        update = { wv -> if (wv.tag != rawUrl) { wv.tag = rawUrl; wv.loadUrl(rawUrl) } },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Floating Meta Horizon Transport Pill
            Surface(shape = RoundedCornerShape(999.dp), color = h.surface, border = BorderStroke(1.dp, h.border), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (exoPlayer != null) {
                        HorizonIconPill(icon = Icons.Rounded.Replay10, contentDescription = "-10s", onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) }, size = 36.dp)
                        HorizonIconPill(
                            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            onClick = {
                                if (exoPlayer.isPlaying) { exoPlayer.pause(); isPlaying = false } else { exoPlayer.play(); isPlaying = true }
                            },
                            size = 40.dp,
                            active = true
                        )
                        HorizonIconPill(icon = Icons.Rounded.Forward10, contentDescription = "+10s", onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) }, size = 36.dp)
                        listOf(1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                            val act = speed == spd
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (act) h.metaBlue else h.surfaceElevated,
                                modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                    speed = spd
                                    exoPlayer.playbackParameters = PlaybackParameters(spd)
                                }
                            ) {
                                Text("${spd}x", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (act) Color.White else h.inkSecondary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                        HorizonPillButton(
                            text = "+ Stamp",
                            icon = Icons.Rounded.BookmarkAdd,
                            primary = false,
                            onClick = {
                                val sec = (exoPlayer.currentPosition / 1000L).coerceAtLeast(0L)
                                tsDraft = "%02d:%02d".format(sec / 60L, sec % 60L)
                                companionTab = "notes"
                            }
                        )
                    }
                    if (activeVideo.blockId.isNotBlank()) {
                        HorizonPillButton(
                            text = if (companionTab == "pdf") "Notes" else "Paired PDF",
                            primary = companionTab == "pdf",
                            onClick = {
                                pdfViewModel.selectPdfByBlock(activeVideo.blockId, preferAnnotated = true)
                                companionTab = if (companionTab == "pdf") "notes" else "pdf"
                            }
                        )
                    }
                }
            }
        }
    }

    val companionPane: @Composable (Modifier) -> Unit = { mod ->
        HorizonCard(modifier = mod, cornerRadius = 24.dp, contentPadding = PaddingValues(14.dp)) {
            HorizonSegmentBar(
                items = listOf("notes" to "Live Notes", "pdf" to "Paired PDF"),
                selectedKey = companionTab,
                onSelect = { companionTab = it }
            )
            Spacer(Modifier.height(10.dp))
            if (companionTab == "notes") {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (bookmarks.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            bookmarks.forEach { bm ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = h.emerald.copy(alpha = 0.16f),
                                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                                        exoPlayer?.seekTo(parseTsSeconds(bm.time) * 1000L)
                                    }
                                ) {
                                    Text("[${bm.time}] ${bm.label}", fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, color = h.emerald, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = tsDraft, onValueChange = { tsDraft = it }, placeholder = { Text("12:30") }, singleLine = true, modifier = Modifier.width(86.dp))
                        OutlinedTextField(value = tsLabel, onValueChange = { tsLabel = it }, placeholder = { Text("Timestamp note...") }, singleLine = true, modifier = Modifier.weight(1f))
                        HorizonIconPill(
                            icon = Icons.Rounded.BookmarkAdd,
                            contentDescription = "Add bookmark",
                            onClick = {
                                if (tsDraft.isNotBlank()) {
                                    onAddBookmark(activeVideo.id, tsDraft.trim(), tsLabel.trim().ifBlank { "Key Point" })
                                    tsDraft = ""; tsLabel = ""
                                }
                            },
                            active = true,
                            accent = h.emerald
                        )
                    }
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = {
                            noteDraft = it
                            onSaveNote(activeVideo.id, it)
                        },
                        placeholder = { Text("Take live lecture notes while watching...") },
                        minLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(pdfUi.activePdf?.title ?: "No PDF selected", style = MaterialTheme.typography.titleSmall, color = h.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizonIconPill(icon = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Prev page", onClick = { pdfViewModel.goToPage((pdfUi.pageIndex - 1).coerceAtLeast(0)) }, size = 34.dp)
                            HorizonIconPill(icon = Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page", onClick = { pdfViewModel.goToPage(pdfUi.pageIndex + 1) }, size = 34.dp)
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(h.bg), contentAlignment = Alignment.Center) {
                        val bmp = pdfUi.currentBitmap
                        if (bmp != null) {
                            Image(bitmap = bmp.asImageBitmap(), contentDescription = "PDF Page", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                        } else {
                            Text("Page ${pdfUi.pageIndex + 1} / ${pdfUi.pageCount.coerceAtLeast(1)}", color = h.inkSecondary)
                        }
                    }
                }
            }
        }
    }

    if (isTablet) {
        Row(modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 96.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            playerPane(Modifier.weight(0.58f).fillMaxHeight())
            companionPane(Modifier.weight(0.42f).fillMaxHeight())
        }
    } else {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            playerPane(Modifier.fillMaxWidth())
            companionPane(Modifier.fillMaxWidth().height(360.dp))
        }
    }
}
