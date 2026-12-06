package com.medatlas.qbank.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.medatlas.qbank.ui.components.OxygenBentoCard
import com.medatlas.qbank.ui.components.OxygenPopButton
import com.medatlas.qbank.ui.components.OxygenSegmentPill
import com.medatlas.qbank.ui.components.OxygenPopOutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush as ComposeBrush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.medatlas.qbank.ui.components.SpringGlassIconButton
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import com.medatlas.qbank.data.CoreBtrVideo
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.CustomVideoEntity
import com.medatlas.qbank.data.ImportersAndCrypto
import com.medatlas.qbank.data.VideoBookmark
import com.medatlas.qbank.data.VideoNoteEntity
import com.medatlas.qbank.ui.components.normalizeVideoEmbedUrl
import com.medatlas.qbank.ui.components.openExternalUrl
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.NewsreaderFamily
import com.medatlas.qbank.viewmodel.PdfStudioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaScreen(
    isTablet: Boolean,
    initialSection: String, // "videos" or "pdf"
    activeVideo: CoreBtrVideo?,
    customVideos: List<CustomVideoEntity>,
    videoNotes: List<VideoNoteEntity>,
    pdfViewModel: PdfStudioViewModel,
    onSelectVideo: (CoreBtrVideo?) -> Unit,
    onAddCustomVideo: (title: String, subject: String, url: String) -> Unit,
    onSaveVideoNote: (videoId: String, text: String) -> Unit,
    onAddVideoBookmark: (videoId: String, ts: String, label: String) -> Unit,
    onDownloadVideo: (CoreBtrVideo) -> Unit,
    onEnterPip: () -> Unit,
    onRecordLog: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val studio = LocalStudioColors.current
    var section by remember(initialSection) { mutableStateOf(initialSection) }
    var videoSubTab by remember { mutableStateOf("lectures") } // "lectures" or "schedule"
    var search by remember { mutableStateOf("") }
    var showAddVideoDialog by remember { mutableStateOf(false) }

    if (section == "videos" && activeVideo != null) {
        BackHandler { onSelectVideo(null) }
    }

    val allVideos = remember(customVideos) {
        val customMapped = customVideos.map {
            CoreBtrVideo(
                id = it.id,
                title = it.title,
                blockId = "",
                subject = it.subject,
                driveId = "",
                size = "Custom",
                customUrl = it.url
            )
        }
        customMapped + CurriculumCatalog.COREBTR_VIDEOS
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Clean Segmented Switch: CoreBTR Lectures | Offline PDF Studio
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OxygenSegmentPill(
                label = "CoreBTR Lectures (${allVideos.size})",
                selected = section == "videos",
                onClick = { section = "videos" },
                icon = Icons.Outlined.PlayCircleOutline,
                accentColor = studio.primary,
                modifier = Modifier.weight(1f).testTag("media_tab_videos")
            )
            OxygenSegmentPill(
                label = "S-Pen PDF Studio",
                selected = section == "pdf",
                onClick = { section = "pdf" },
                icon = Icons.Outlined.PictureAsPdf,
                accentColor = studio.emerald,
                modifier = Modifier.weight(1f).testTag("media_tab_pdf")
            )
        }

        if (section == "pdf") {
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                com.medatlas.qbank.ui.components.Spatial3DHeroStage(
                    drawableRes = com.medatlas.qbank.R.drawable.render_spen_folio_3d,
                    contentDescription = "3D Titanium S-Pen & Frosted Glass Anatomy Folio",
                    height = if (isTablet) 118.dp else 98.dp,
                    accentColor = studio.gold,
                    cornerRadius = 20.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                ) { _ ->
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "S-PEN SPATIAL PDF FOLIO",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = studio.gold
                        )
                        Text(
                            text = "Zero-Lag Stylus Ink & Offline PDF Library",
                            fontFamily = NewsreaderFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
                PdfStudioPane(
                    pdfViewModel = pdfViewModel,
                    onRecordLog = onRecordLog,
                    onToast = onToast,
                    modifier = Modifier.weight(1f)
                )
            }
        } else if (activeVideo != null) {
            // Active Split Lecture + Simultaneous Notes & Paired PDF Workspace
            LectureSplitWorkspace(
                isTablet = isTablet,
                video = activeVideo,
                noteEntity = videoNotes.firstOrNull { it.videoId == activeVideo.id },
                pdfViewModel = pdfViewModel,
                onClose = { onSelectVideo(null) },
                onSaveNote = { onSaveVideoNote(activeVideo.id, it) },
                onAddBookmark = { ts, lbl -> onAddVideoBookmark(activeVideo.id, ts, lbl) },
                onDownload = { onDownloadVideo(activeVideo) },
                onEnterPip = onEnterPip,
                onRecordLog = onRecordLog,
                onToast = onToast,
                modifier = Modifier.weight(1f)
            )
        } else {
            // CoreBTR Catalog & 6-Week Schedule with 3D Cinema Theater Hero Stage
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                com.medatlas.qbank.ui.components.Spatial3DHeroStage(
                    drawableRes = com.medatlas.qbank.R.drawable.render_cinema_hall_3d,
                    contentDescription = "3D Surgical Cinema & Spatial Lecture Hall",
                    height = if (isTablet) 162.dp else 132.dp,
                    accentColor = studio.primary,
                    cornerRadius = 24.dp
                ) { _ ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isTablet) 20.dp else 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "MEDIA3 SPATIAL LECTURE CINEMA",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = studio.primary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Clinical Video Theater & Live Notes",
                                fontFamily = NewsreaderFamily,
                                fontSize = if (isTablet) 24.sp else 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = "${allVideos.size} lectures · Split View, Theater, Full Notes Focus & S-Pen PDF",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OxygenSegmentPill(
                            label = "All Lectures",
                            selected = videoSubTab == "lectures",
                            onClick = { videoSubTab = "lectures" },
                            accentColor = studio.primary,
                            modifier = Modifier.testTag("video_sub_tab_lectures")
                        )
                        OxygenSegmentPill(
                            label = "6-Week Schedule",
                            selected = videoSubTab == "schedule",
                            onClick = { videoSubTab = "schedule" },
                            icon = Icons.Outlined.CalendarMonth,
                            accentColor = studio.emerald,
                            modifier = Modifier.testTag("video_sub_tab_schedule")
                        )
                    }
                    OxygenPopButton(
                        text = "Add Link",
                        onClick = { showAddVideoDialog = true },
                        icon = Icons.Outlined.Add,
                        accentColor = studio.primary,
                        compact = true
                    )
                }

                if (videoSubTab == "schedule") {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(CurriculumCatalog.COREBTR_SCHEDULE) { wk ->
                            OxygenBentoCard(
                                accentColor = studio.primary,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(wk.week, style = MaterialTheme.typography.labelMedium, color = studio.primary)
                                    Text(wk.title, style = MaterialTheme.typography.titleLarge)
                                    Text(wk.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Filter lectures by subject or title…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    val filtered = remember(allVideos, search) {
                        allVideos.filter {
                            search.isBlank() || it.title.contains(search, true) || it.subject.contains(search, true)
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 250.dp),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filtered, key = { it.id }) { vid ->
                            val hasPdf = vid.blockId.isNotBlank()
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectVideo(vid) },
                                shape = RoundedCornerShape(16.dp),
                                color = studio.card,
                                border = BorderStroke(1.dp, studio.border.copy(alpha = 0.65f))
                            ) {
                                Column {
                                    // Cinema Gradient Thumbnail Header
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        Color(0xFF0E1726),
                                                        studio.primary.copy(alpha = 0.22f),
                                                        Color(0xFF131B2E)
                                                    )
                                                )
                                            )
                                            .padding(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xAA090B10),
                                            modifier = Modifier.align(Alignment.TopStart)
                                        ) {
                                            Text(
                                                vid.subject.uppercase(),
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = studio.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xAA090B10),
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        ) {
                                            Text(
                                                vid.size,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 9.5.sp,
                                                color = studio.inkMuted,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(studio.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Outlined.PlayArrow,
                                                contentDescription = "Play lecture",
                                                tint = studio.onPrimary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = vid.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = studio.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (hasPdf) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = studio.gold.copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, studio.gold.copy(alpha = 0.35f))
                                                ) {
                                                    Text(
                                                        "Video + PDF Split",
                                                        fontFamily = JetBrainsMonoFamily,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = studio.gold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            } else {
                                                Spacer(Modifier.width(1.dp))
                                            }
                                            Text(
                                                "Open Studio →",
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = studio.primary
                                            )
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

    if (showAddVideoDialog) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Medicine") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddVideoDialog = false },
            containerColor = studio.card,
            title = { Text("Add Video Lecture Link", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Lecture Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Google Drive or MP4 URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAddCustomVideo(title, subject, url); showAddVideoDialog = false },
                    enabled = title.isNotBlank() && url.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = Color(0xFF042F2E))
                ) { Text("Add", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddVideoDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LectureSplitWorkspace(
    isTablet: Boolean,
    video: CoreBtrVideo,
    noteEntity: VideoNoteEntity?,
    pdfViewModel: PdfStudioViewModel,
    onClose: () -> Unit,
    onSaveNote: (String) -> Unit,
    onAddBookmark: (ts: String, label: String) -> Unit,
    onDownload: () -> Unit,
    onEnterPip: () -> Unit,
    onRecordLog: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var notesDraft by remember(video.id, noteEntity?.notesText) { mutableStateOf(noteEntity?.notesText ?: "") }
    var tsDraft by remember { mutableStateOf("") }
    var bmLabelDraft by remember { mutableStateOf("") }
    var rightPaneTab by remember(video.id) { mutableStateOf("notes") } // "notes" or "pdf"
    var splitMode by remember { mutableStateOf("split_60") } // "split_50", "split_60", "theater", "notes_full", "pdf_full"
    var playbackSpeed by remember(video.id) { mutableFloatStateOf(1.0f) }
    var currentPosMs by remember(video.id) { mutableLongStateOf(0L) }
    var totalDurMs by remember(video.id) { mutableLongStateOf(0L) }
    var isPlayingUi by remember(video.id) { mutableStateOf(false) }

    val bookmarks = remember(noteEntity?.bookmarksJson) {
        runCatching { ImportersAndCrypto.json.decodeFromString<List<VideoBookmark>>(noteEntity?.bookmarksJson ?: "[]") }
            .getOrDefault(emptyList())
    }

    val embedUrl = remember(video.id, video.driveId, video.customUrl) {
        if (video.driveId.isNotBlank()) "https://drive.google.com/file/d/${video.driveId.trim()}/preview"
        else normalizeVideoEmbedUrl(video.customUrl)
    }

    val isDirectStream = remember(embedUrl) {
        val l = embedUrl.lowercase()
        l.startsWith("file://") ||
            l.contains(".mp4") ||
            l.contains(".m3u8") ||
            l.contains(".webm") ||
            l.contains(".mkv") ||
            l.contains(".mp3") ||
            l.contains(".m4a")
    }

    val exoPlayer = remember(embedUrl, isDirectStream) {
        if (isDirectStream) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(embedUrl))
                prepare()
                playWhenReady = true
            }
        } else null
    }

    LaunchedEffect(exoPlayer) {
        if (exoPlayer == null) return@LaunchedEffect
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            totalDurMs = exoPlayer.duration.coerceAtLeast(0L)
            isPlayingUi = exoPlayer.isPlaying
            delay(400L)
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer?.release() }
    }

    fun formatDurationLabel(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    val workspaceModeBar: @Composable () -> Unit = {
        val studio = LocalStudioColors.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OxygenSegmentPill(
                label = if (isTablet) "Split 60/40" else "Split View",
                selected = splitMode == "split_60" || splitMode == "split_50",
                onClick = { splitMode = if (isTablet && splitMode == "split_60") "split_50" else "split_60" },
                accentColor = studio.primary
            )
            OxygenSegmentPill(
                label = "Video Theater",
                selected = splitMode == "theater",
                onClick = { splitMode = "theater" },
                icon = Icons.Outlined.PlayCircleOutline,
                accentColor = studio.primary
            )
            OxygenSegmentPill(
                label = "Full Notes Focus",
                selected = splitMode == "notes_full",
                onClick = {
                    rightPaneTab = "notes"
                    splitMode = "notes_full"
                },
                icon = Icons.Outlined.EditNote,
                accentColor = studio.emerald
            )
            OxygenSegmentPill(
                label = "Full S-Pen PDF",
                selected = splitMode == "pdf_full",
                onClick = {
                    if (video.blockId.isNotBlank()) {
                        pdfViewModel.selectPdfByBlock(video.blockId, preferAnnotated = true)
                    }
                    rightPaneTab = "pdf"
                    splitMode = "pdf_full"
                },
                icon = Icons.Outlined.PictureAsPdf,
                accentColor = studio.gold
            )
        }
    }

    val videoPane: @Composable (Modifier) -> Unit = { mod ->
        val studio = LocalStudioColors.current
        Column(mod, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Compact Studio Header + Action Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        video.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = studio.ink
                    )
                    Text(
                        "${video.subject} · ${video.size} · ${if (isDirectStream) "Native Media3 Cinema" else "Embedded Stream"}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = studio.primary,
                        maxLines = 1
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpringGlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = "Open external",
                        onClick = { openExternalUrl(context, embedUrl) },
                        size = 38.dp
                    )
                    SpringGlassIconButton(
                        icon = Icons.Outlined.PictureInPictureAlt,
                        contentDescription = "PiP",
                        onClick = onEnterPip,
                        size = 38.dp
                    )
                    SpringGlassIconButton(
                        icon = Icons.Outlined.Download,
                        contentDescription = "Download video",
                        onClick = onDownload,
                        size = 38.dp
                    )
                    SpringGlassIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close lecture",
                        onClick = onClose,
                        size = 38.dp,
                        tint = studio.rose
                    )
                }
            }

            // Spatial Cinema Video Stage (Apple Music ambient color-bleed glow + 24dp specular squircle)
            val cinemaShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (splitMode == "theater") Modifier.weight(1f)
                        else Modifier.aspectRatio(16f / 9f)
                    )
                    .drawBehind {
                        val r = (size.width * 0.65f).coerceAtLeast(180f)
                        drawCircle(
                            brush = ComposeBrush.radialGradient(
                                colors = listOf(studio.primary.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(size.width * 0.22f, size.height * 0.5f),
                                radius = r
                            ),
                            radius = r,
                            center = Offset(size.width * 0.22f, size.height * 0.5f)
                        )
                    }
                    .clip(cinemaShape)
                    .border(
                        1.dp,
                        ComposeBrush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), studio.border)),
                        cinemaShape
                    )
                    .background(Color.Black)
            ) {
                if (exoPlayer != null) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = true
                                keepScreenOn = true
                            }
                        },
                        update = { pv -> if (pv.player !== exoPlayer) pv.player = exoPlayer },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewClient = WebViewClient()
                                webChromeClient = WebChromeClient()
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                settings.loadsImagesAutomatically = true
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                tag = embedUrl
                                loadUrl(embedUrl)
                            }
                        },
                        update = { wv ->
                            // Compare against tag (NOT wv.url which Drive redirects!) so typing notes NEVER reloads video!
                            if (wv.tag != embedUrl) {
                                wv.tag = embedUrl
                                wv.loadUrl(embedUrl)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Liquid Glass Cinema Transport Dock with Live Scrubbing Slider
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = studio.card.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, studio.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (exoPlayer != null && totalDurMs > 0L) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatDurationLabel(currentPosMs),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = studio.primary
                            )
                            Slider(
                                value = currentPosMs.toFloat().coerceIn(0f, totalDurMs.toFloat()),
                                onValueChange = { target ->
                                    currentPosMs = target.toLong()
                                    exoPlayer.seekTo(target.toLong())
                                },
                                valueRange = 0f..totalDurMs.toFloat().coerceAtLeast(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = studio.primary,
                                    activeTrackColor = studio.primary,
                                    inactiveTrackColor = studio.track
                                ),
                                modifier = Modifier.weight(1f).height(26.dp)
                            )
                            Text(
                                text = formatDurationLabel(totalDurMs),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = studio.inkMuted
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (exoPlayer != null) {
                            SpringGlassIconButton(
                                icon = Icons.Outlined.Replay10,
                                contentDescription = "Back 10s",
                                onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) },
                                size = 38.dp
                            )
                            SpringGlassIconButton(
                                icon = if (isPlayingUi) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (isPlayingUi) "Pause" else "Play",
                                onClick = {
                                    if (exoPlayer.isPlaying) {
                                        exoPlayer.pause()
                                        isPlayingUi = false
                                    } else {
                                        exoPlayer.play()
                                        isPlayingUi = true
                                    }
                                },
                                size = 42.dp,
                                active = true,
                                accent = studio.primary
                            )
                            SpringGlassIconButton(
                                icon = Icons.Outlined.Forward10,
                                contentDescription = "Forward 10s",
                                onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L) },
                                size = 38.dp
                            )
                            listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).forEach { spd ->
                                val active = playbackSpeed == spd
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) studio.primary.copy(alpha = 0.22f) else studio.elevated,
                                    border = BorderStroke(1.dp, if (active) studio.primary else studio.border.copy(alpha = 0.45f)),
                                    modifier = Modifier.clickable {
                                        playbackSpeed = spd
                                        exoPlayer.playbackParameters = PlaybackParameters(spd)
                                    }
                                ) {
                                    Text(
                                        "${spd}x",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) studio.primary else studio.inkMuted,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = studio.emerald.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, studio.emerald.copy(alpha = 0.55f)),
                                modifier = Modifier.clickable {
                                    val stamp = formatDurationLabel(exoPlayer.currentPosition)
                                    tsDraft = stamp
                                    val next = if (notesDraft.isBlank()) "[$stamp] " else "$notesDraft\n[$stamp] "
                                    notesDraft = next
                                    onSaveNote(next)
                                    rightPaneTab = "notes"
                                }
                            ) {
                                Text(
                                    "+ Stamp",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = studio.emerald,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (video.blockId.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (rightPaneTab == "pdf") studio.primary.copy(alpha = 0.22f) else studio.elevated,
                                border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable {
                                    pdfViewModel.selectPdfByBlock(video.blockId, preferAnnotated = true)
                                    rightPaneTab = if (rightPaneTab == "pdf") "notes" else "pdf"
                                    if (splitMode == "theater") splitMode = "split_60"
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = studio.primary, modifier = Modifier.size(13.dp))
                                    Text(
                                        if (rightPaneTab == "pdf") "Show Notes" else "Paired PDF",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = studio.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val companionPane: @Composable (Modifier) -> Unit = { mod ->
        val studio = LocalStudioColors.current
        Surface(
            modifier = mod.imePadding(),
            shape = RoundedCornerShape(24.dp),
            color = studio.card.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, studio.border)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // OxygenOS Luminous Tab Switcher: Live Notes | Paired PDF + Fullscreen Expand Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OxygenSegmentPill(
                        label = "Live Notes",
                        selected = rightPaneTab == "notes",
                        onClick = { rightPaneTab = "notes" },
                        icon = Icons.Outlined.EditNote,
                        accentColor = studio.emerald
                    )
                    OxygenSegmentPill(
                        label = "Paired PDF",
                        selected = rightPaneTab == "pdf",
                        onClick = {
                            if (video.blockId.isNotBlank()) {
                                pdfViewModel.selectPdfByBlock(video.blockId, preferAnnotated = true)
                            }
                            rightPaneTab = "pdf"
                        },
                        icon = Icons.Outlined.PictureAsPdf,
                        accentColor = studio.gold
                    )
                    OxygenPopOutlinedButton(
                        text = if (splitMode == "notes_full" || splitMode == "pdf_full") "Restore Split" else "Expand Fullscreen",
                        onClick = {
                            splitMode = if (splitMode == "notes_full" || splitMode == "pdf_full") {
                                "split_60"
                            } else if (rightPaneTab == "pdf") {
                                "pdf_full"
                            } else {
                                "notes_full"
                            }
                        },
                        accentColor = studio.primary,
                        compact = true
                    )
                }

                if (rightPaneTab == "pdf") {
                    PdfStudioPane(
                        pdfViewModel = pdfViewModel,
                        onRecordLog = onRecordLog,
                        onToast = onToast,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    val noteTimestamps = remember(notesDraft) {
                        Regex("\\b(\\d{1,2}:\\d{2}(?::\\d{2})?)\\b")
                            .findAll(notesDraft)
                            .map { it.groupValues[1] }
                            .distinct()
                            .take(12)
                            .toList()
                    }
                    fun parseTsMs(raw: String): Long? {
                        val parts = raw.trim().split(":").mapNotNull { it.toLongOrNull() }
                        return when (parts.size) {
                            2 -> (parts[0] * 60L + parts[1]) * 1000L
                            3 -> (parts[0] * 3600L + parts[1] * 60L + parts[2]) * 1000L
                            else -> null
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Quick Formatting & Timestamp Toolbar (never cramped!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (exoPlayer != null) {
                                OxygenPopOutlinedButton(
                                    text = "+ Stamp ${formatDurationLabel(currentPosMs)}",
                                    onClick = {
                                        val stamp = formatDurationLabel(exoPlayer.currentPosition)
                                        val next = if (notesDraft.isBlank()) "[$stamp] " else "$notesDraft\n[$stamp] "
                                        notesDraft = next
                                        onSaveNote(next)
                                        tsDraft = stamp
                                    },
                                    accentColor = studio.primary,
                                    compact = true
                                )
                            }
                            OxygenPopOutlinedButton(
                                text = "• Bullet",
                                onClick = {
                                    val next = if (notesDraft.isBlank()) "• " else "$notesDraft\n• "
                                    notesDraft = next
                                    onSaveNote(next)
                                },
                                accentColor = studio.emerald,
                                compact = true
                            )
                            OxygenPopOutlinedButton(
                                text = "★ Pearl",
                                onClick = {
                                    val next = if (notesDraft.isBlank()) "★ HIGH-YIELD: " else "$notesDraft\n★ HIGH-YIELD: "
                                    notesDraft = next
                                    onSaveNote(next)
                                },
                                accentColor = studio.gold,
                                compact = true
                            )
                        }

                        // Spacious 16sp Full-Readability Editorial Notes Field
                        OutlinedTextField(
                            value = notesDraft,
                            onValueChange = {
                                notesDraft = it
                                onSaveNote(it)
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp,
                                lineHeight = 25.sp,
                                color = studio.ink
                            ),
                            placeholder = {
                                Text(
                                    "Write crisp high-yield clinical notes here (auto-saved; type 12:30 for instant clickable video seek chips)…",
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp
                                )
                            },
                            minLines = if (splitMode == "notes_full") 14 else 8,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        )

                        if (noteTimestamps.isNotEmpty() && exoPlayer != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Jump:", style = MaterialTheme.typography.bodySmall, color = studio.inkMuted)
                                noteTimestamps.forEach { ts ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = studio.primary.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.4f)),
                                        modifier = Modifier.clickable {
                                            parseTsMs(ts)?.let { ms ->
                                                exoPlayer.seekTo(ms)
                                                exoPlayer.playWhenReady = true
                                                onToast("Jumped to $ts")
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = "▶ $ts",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = studio.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text("Timestamp Bookmarks", style = MaterialTheme.typography.titleSmall, color = studio.gold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = tsDraft,
                                onValueChange = { tsDraft = it },
                                placeholder = { Text("14:20") },
                                singleLine = true,
                                modifier = Modifier.width(86.dp),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = bmLabelDraft,
                                onValueChange = { bmLabelDraft = it },
                                placeholder = { Text("ECG pearl…") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Button(
                                onClick = {
                                    onAddBookmark(tsDraft, bmLabelDraft)
                                    tsDraft = ""
                                    bmLabelDraft = ""
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = studio.onPrimary),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Save bookmark", modifier = Modifier.size(18.dp))
                            }
                        }

                        bookmarks.forEach { bm ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = studio.cardAlt,
                                border = BorderStroke(1.dp, studio.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val ms = parseTsMs(bm.timestampText)
                                        if (exoPlayer != null && ms != null) {
                                            exoPlayer.seekTo(ms)
                                            exoPlayer.playWhenReady = true
                                            onToast("Seeked to ${bm.timestampText}")
                                        } else {
                                            onToast("Bookmark: ${bm.timestampText} — ${bm.label}")
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (exoPlayer != null) "▶ ${bm.timestampText}" else bm.timestampText,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 11.5.sp,
                                        color = studio.gold,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(bm.label, style = MaterialTheme.typography.bodySmall, color = studio.ink, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }

    // Mini Liquid Glass Playback Strip shown at the top during Full Notes / Full PDF Focus
    val miniPlaybackStrip: @Composable () -> Unit = {
        val studio = LocalStudioColors.current
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = studio.card.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (exoPlayer != null) {
                    SpringGlassIconButton(
                        icon = if (isPlayingUi) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (isPlayingUi) "Pause" else "Play",
                        onClick = {
                            if (exoPlayer.isPlaying) { exoPlayer.pause(); isPlayingUi = false }
                            else { exoPlayer.play(); isPlayingUi = true }
                        },
                        size = 36.dp,
                        active = true,
                        accent = studio.primary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(video.title, style = MaterialTheme.typography.titleSmall, color = studio.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (exoPlayer != null && totalDurMs > 0L) "${formatDurationLabel(currentPosMs)} / ${formatDurationLabel(totalDurMs)} · ${playbackSpeed}x" else "${video.subject} · Audio active",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = studio.primary
                    )
                }
                OxygenPopOutlinedButton(
                    text = "Show Video",
                    onClick = { splitMode = "split_60" },
                    accentColor = studio.primary,
                    compact = true
                )
                SpringGlassIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Close lecture",
                    onClick = onClose,
                    size = 34.dp,
                    tint = studio.rose
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = if (isTablet) 14.dp else 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        workspaceModeBar()

        when (splitMode) {
            "theater" -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    videoPane(Modifier.fillMaxSize())
                }
            }
            "notes_full", "pdf_full" -> {
                miniPlaybackStrip()
                companionPane(Modifier.weight(1f).fillMaxWidth())
            }
            else -> {
                if (isTablet) {
                    val leftW = if (splitMode == "split_50") 1f else 1.25f
                    val rightW = if (splitMode == "split_50") 1f else 0.85f
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        videoPane(Modifier.weight(leftW).fillMaxHeight())
                        companionPane(Modifier.weight(rightW).fillMaxHeight())
                    }
                } else {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        videoPane(Modifier.fillMaxWidth())
                        companionPane(Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
        }
    }
}
