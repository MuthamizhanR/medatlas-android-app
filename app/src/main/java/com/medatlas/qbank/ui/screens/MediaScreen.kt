package com.medatlas.qbank.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircleOutline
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.medatlas.qbank.data.CoreBtrVideo
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.CustomVideoEntity
import com.medatlas.qbank.data.ImportersAndCrypto
import com.medatlas.qbank.data.VideoBookmark
import com.medatlas.qbank.data.VideoNoteEntity
import com.medatlas.qbank.ui.theme.AmberGold
import com.medatlas.qbank.ui.theme.ClinicalTeal
import com.medatlas.qbank.ui.theme.DiagnosticCyan
import com.medatlas.qbank.ui.theme.SlateOutline
import com.medatlas.qbank.ui.theme.SlateSurface
import com.medatlas.qbank.ui.theme.SlateSurfaceElevated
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
        Surface(
            color = SlateSurface,
            border = BorderStroke(1.dp, SlateOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    SegmentedButton(
                        selected = section == "videos",
                        onClick = { section = "videos" },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("media_tab_videos")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("CoreBTR Lectures (${allVideos.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    SegmentedButton(
                        selected = section == "pdf",
                        onClick = { section = "pdf" },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("media_tab_pdf")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Offline PDF Studio", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        if (section == "pdf") {
            PdfStudioPane(
                pdfViewModel = pdfViewModel,
                onRecordLog = onRecordLog,
                onToast = onToast,
                modifier = Modifier.weight(1f)
            )
        } else if (activeVideo != null) {
            // Active Split Lecture + Paired Notes Workspace
            LectureSplitWorkspace(
                isTablet = isTablet,
                video = activeVideo,
                noteEntity = videoNotes.firstOrNull { it.videoId == activeVideo.id },
                onClose = { onSelectVideo(null) },
                onSaveNote = { onSaveVideoNote(activeVideo.id, it) },
                onAddBookmark = { ts, lbl -> onAddVideoBookmark(activeVideo.id, ts, lbl) },
                onDownload = { onDownloadVideo(activeVideo) },
                onEnterPip = onEnterPip,
                onOpenPairedPdf = {
                    if (activeVideo.blockId.isNotBlank()) {
                        pdfViewModel.selectPdfByBlock(activeVideo.blockId, preferAnnotated = true)
                    }
                    section = "pdf"
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            // CoreBTR Catalog & 6-Week Schedule
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = videoSubTab == "lectures",
                            onClick = { videoSubTab = "lectures" },
                            label = { Text("All Lectures") }
                        )
                        FilterChip(
                            selected = videoSubTab == "schedule",
                            onClick = { videoSubTab = "schedule" },
                            leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("6-Week Schedule") }
                        )
                    }
                    Button(
                        onClick = { showAddVideoDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicalTeal, contentColor = Color(0xFF042F2E)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Link", fontWeight = FontWeight.Bold)
                    }
                }

                if (videoSubTab == "schedule") {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(CurriculumCatalog.COREBTR_SCHEDULE) { wk ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SlateSurface,
                                border = BorderStroke(1.dp, SlateOutline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(wk.week, style = MaterialTheme.typography.labelMedium, color = ClinicalTeal)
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
                                shape = RoundedCornerShape(14.dp),
                                color = SlateSurface,
                                border = BorderStroke(1.dp, SlateOutline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(vid.subject, style = MaterialTheme.typography.labelSmall, color = DiagnosticCyan)
                                        Text(vid.size, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = vid.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (hasPdf) {
                                            Surface(shape = RoundedCornerShape(6.dp), color = AmberGold.copy(alpha = 0.16f)) {
                                                Text(
                                                    "Paired PDF",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AmberGold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(Modifier.width(1.dp))
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = ClinicalTeal, modifier = Modifier.size(16.dp))
                                            Text("Open Studio", style = MaterialTheme.typography.labelLarge, color = ClinicalTeal)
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
            containerColor = SlateSurface,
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
                    colors = ButtonDefaults.buttonColors(containerColor = ClinicalTeal, contentColor = Color(0xFF042F2E))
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
    onClose: () -> Unit,
    onSaveNote: (String) -> Unit,
    onAddBookmark: (ts: String, label: String) -> Unit,
    onDownload: () -> Unit,
    onEnterPip: () -> Unit,
    onOpenPairedPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    var notesDraft by remember(video.id, noteEntity?.notesText) { mutableStateOf(noteEntity?.notesText ?: "") }
    var tsDraft by remember { mutableStateOf("") }
    var bmLabelDraft by remember { mutableStateOf("") }

    val bookmarks = remember(noteEntity?.bookmarksJson) {
        runCatching { ImportersAndCrypto.json.decodeFromString<List<VideoBookmark>>(noteEntity?.bookmarksJson ?: "[]") }
            .getOrDefault(emptyList())
    }

    val embedUrl = remember(video.id) {
        if (video.driveId.isNotBlank()) "https://drive.google.com/file/d/${video.driveId}/preview"
        else video.customUrl
    }

    val videoPane: @Composable (Modifier) -> Unit = { mod ->
        Column(mod, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(video.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${video.subject} · ${video.size}", style = MaterialTheme.typography.labelSmall, color = DiagnosticCyan)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onEnterPip, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Icon(Icons.Outlined.PictureInPictureAlt, contentDescription = "PiP", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(onClick = onDownload, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Icon(Icons.Outlined.Download, contentDescription = "Download video", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(onClick = onClose, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close lecture", modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Isolated Lightweight Embed Container strictly for Drive/Web video streaming
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewClient = WebViewClient()
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            loadUrl(embedUrl)
                        }
                    },
                    update = { wv ->
                        if (wv.url != embedUrl) wv.loadUrl(embedUrl)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (video.blockId.isNotBlank()) {
                Button(
                    onClick = onOpenPairedPdf,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = DiagnosticCyan, contentColor = Color(0xFF082F49))
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Paired Offline PDF in S-Pen Studio", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    val notesPane: @Composable (Modifier, Boolean) -> Unit = { mod, scrollInternally ->
        Surface(
            modifier = mod,
            shape = RoundedCornerShape(16.dp),
            color = SlateSurface,
            border = BorderStroke(1.dp, SlateOutline)
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .then(if (scrollInternally) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("LECTURE NOTES & TIMESTAMP PEARLS", style = MaterialTheme.typography.labelSmall, color = ClinicalTeal)
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = {
                        notesDraft = it
                        onSaveNote(it)
                    },
                    placeholder = { Text("Jot high-yield lecture takeaways (auto-saved to Room)…") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Text("TIMESTAMP BOOKMARKS", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = tsDraft,
                        onValueChange = { tsDraft = it },
                        placeholder = { Text("14:20") },
                        singleLine = true,
                        modifier = Modifier.width(86.dp)
                    )
                    OutlinedTextField(
                        value = bmLabelDraft,
                        onValueChange = { bmLabelDraft = it },
                        placeholder = { Text("ECG pearl…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddBookmark(tsDraft, bmLabelDraft)
                            tsDraft = ""
                            bmLabelDraft = ""
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ClinicalTeal, contentColor = Color(0xFF042F2E))
                    ) {
                        Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Save bookmark", modifier = Modifier.size(18.dp))
                    }
                }

                bookmarks.forEach { bm ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SlateSurfaceElevated,
                        border = BorderStroke(1.dp, SlateOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(bm.timestampText, style = MaterialTheme.typography.labelMedium, color = AmberGold, fontWeight = FontWeight.Bold)
                            Text(bm.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    if (isTablet) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            videoPane(Modifier.weight(1.25f).fillMaxHeight())
            notesPane(Modifier.weight(0.9f).fillMaxHeight(), true)
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            videoPane(Modifier.fillMaxWidth())
            notesPane(Modifier.fillMaxWidth(), false)
        }
    }
}
