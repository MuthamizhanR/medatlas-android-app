package com.medatlas.qbank.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.medatlas.qbank.ui.components.oxygenSpringPress
import com.medatlas.qbank.ui.theme.LocalStudioColors

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoFixOff
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medatlas.qbank.data.InkPoint
import com.medatlas.qbank.data.PdfPageNote
import com.medatlas.qbank.data.PdfStroke
import com.medatlas.qbank.viewmodel.InkTool
import com.medatlas.qbank.viewmodel.PdfStudioViewModel
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun PdfStudioPane(
    pdfViewModel: PdfStudioViewModel,
    onRecordLog: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val ui by pdfViewModel.ui.collectAsStateWithLifecycle()
    var docMenuOpen by remember { mutableStateOf(false) }
    var pendingNotePlacement by remember { mutableStateOf<Triple<String, Float, Float>?>(null) }

    val localPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) pdfViewModel.importLocalPdf(uri)
    }

    LaunchedEffect(ui.statusMessage) {
        ui.statusMessage?.let {
            onToast(it)
            pdfViewModel.clearStatusMessage()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(studio.canvas)
    ) {
        // 1. Unified Samsung Notes Top Action Header (Single Clean Bar — Zero Duplicate Controls)
        Surface(
            color = studio.card,
            border = BorderStroke(1.dp, studio.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { pdfViewModel.toggleThumbRail() },
                            modifier = Modifier.testTag("pdf_thumb_toggle")
                        ) {
                            Icon(
                                Icons.Outlined.ViewSidebar,
                                contentDescription = "Toggle page rail",
                                tint = if (ui.showThumbRail) studio.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pdf_selector_button")
                                    .clickable { docMenuOpen = true },
                                shape = RoundedCornerShape(10.dp),
                                color = studio.cardAlt,
                                border = BorderStroke(1.dp, studio.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ui.activePdf?.title ?: "Select a Study PDF",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(" ▾", color = studio.primary)
                                }
                            }
                            DropdownMenu(
                                expanded = docMenuOpen,
                                onDismissRequest = { docMenuOpen = false },
                                modifier = Modifier.widthIn(max = 340.dp)
                            ) {
                                ui.allPdfs.forEach { doc ->
                                    DropdownMenuItem(
                                        text = { Text(doc.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        onClick = {
                                            docMenuOpen = false
                                            pdfViewModel.selectPdf(doc)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (pdfViewModel.hasPairedVariant()) {
                            OutlinedButton(
                                onClick = { pdfViewModel.toggleAnnotatedBlankVariant() },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.5f))
                            ) {
                                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp), tint = studio.primary)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (ui.activePdf?.variant == "annot") "Blank" else "Annot",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = studio.primary
                                )
                            }
                        }
                        Button(
                            onClick = { localPdfLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.testTag("pdf_open_local_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = Color(0xFF042F2E)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Local PDF", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Page nav + Mode + Zoom + Undo + Export strip
                if (ui.isCachedOffline && ui.pageCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = studio.emerald.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, studio.emerald.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "Offline · ${ui.pageCount}p",
                                style = MaterialTheme.typography.labelSmall,
                                color = studio.emerald,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        SmallToolbarBtn(Icons.AutoMirrored.Outlined.ArrowBack, "Prev page", enabled = ui.pageIndex > 0) {
                            pdfViewModel.goToPage(ui.pageIndex - 1)
                        }
                        Text(
                            text = "${ui.pageIndex + 1} / ${ui.pageCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SmallToolbarBtn(Icons.AutoMirrored.Outlined.ArrowForward, "Next page", enabled = ui.pageIndex < ui.pageCount - 1) {
                            pdfViewModel.goToPage(ui.pageIndex + 1)
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (ui.editMode) studio.primary.copy(alpha = 0.22f) else studio.cardAlt,
                            border = BorderStroke(1.dp, if (ui.editMode) studio.primary else studio.border),
                            modifier = Modifier
                                .testTag("pdf_edit_mode_toggle")
                                .clickable { pdfViewModel.toggleEditMode() }
                        ) {
                            Text(
                                text = if (ui.editMode) "S-Pen + Touch Edit" else "Read Only (S-Pen Still Draws)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ui.editMode) studio.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }

                        SmallToolbarBtn(Icons.Outlined.ZoomOut, "Zoom out") { pdfViewModel.zoomOut() }
                        Text("${(ui.zoomScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SmallToolbarBtn(Icons.Outlined.ZoomIn, "Zoom in") { pdfViewModel.zoomIn() }

                        SmallToolbarBtn(Icons.AutoMirrored.Outlined.Undo, "Undo ink", enabled = ui.canUndo) { pdfViewModel.undoStroke() }
                        SmallToolbarBtn(Icons.Outlined.DeleteOutline, "Clear page ink") { pdfViewModel.clearPageInk() }
                        SmallToolbarBtn(Icons.Outlined.SaveAlt, "Export PNG") { pdfViewModel.exportCurrentPagePng() }
                    }
                }
            }
        }

        // 2. Unified Pen Nib & Favorite Presets Ribbon (Only when PDF is loaded)
        if (ui.isCachedOffline && ui.pageCount > 0) {
            Surface(
                color = Color(0xFF10141F),
                border = BorderStroke(1.dp, studio.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        InkTool.FOUNTAIN to Icons.Outlined.Draw,
                        InkTool.BALLPOINT to Icons.Outlined.BorderColor,
                        InkTool.HIGHLIGHTER to Icons.Outlined.Brush,
                        InkTool.ARROW to Icons.Outlined.NorthEast,
                        InkTool.RECT to Icons.Outlined.CropSquare,
                        InkTool.TEXT to Icons.Outlined.TextFields,
                        InkTool.STICKY to Icons.Outlined.StickyNote2,
                        InkTool.ERASER to Icons.Outlined.AutoFixOff
                    ).forEach { (tool, icon) ->
                        val active = ui.activeTool == tool
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) studio.primary.copy(alpha = 0.2f) else Color.Transparent,
                            border = BorderStroke(1.dp, if (active) studio.primary else Color.Transparent),
                            modifier = Modifier.clickable { pdfViewModel.setTool(tool) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(icon, contentDescription = tool.label, modifier = Modifier.size(18.dp), tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(tool.label, style = MaterialTheme.typography.labelSmall, color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Box(Modifier.width(1.dp).height(28.dp).background(studio.border))

                    // Favorite Pen Presets
                    pdfViewModel.favoritePresets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = studio.cardAlt,
                            border = BorderStroke(1.dp, studio.border),
                            modifier = Modifier.clickable { pdfViewModel.applyPreset(preset) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(Color(preset.colorArgb)))
                                Text(preset.label, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Box(Modifier.width(1.dp).height(28.dp).background(studio.border))

                    // Color Swatches
                    pdfViewModel.colorSwatches.forEach { argb ->
                        val selected = ui.activeColorArgb == argb
                        Box(
                            modifier = Modifier
                                .size(if (selected) 26.dp else 22.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                                    shape = CircleShape
                                )
                                .clickable { pdfViewModel.setColor(argb) }
                        )
                    }

                    Slider(
                        value = ui.strokeWidthDp,
                        onValueChange = { pdfViewModel.setStrokeWidth(it) },
                        valueRange = 1.5f..16f,
                        modifier = Modifier.width(96.dp),
                        colors = SliderDefaults.colors(thumbColor = studio.primary, activeTrackColor = studio.primary)
                    )
                }
            }
        }

        // 3. Main PDF Workspace (Thumbnail Rail + Offline Gate or Rendered Page + S-Pen Ink Canvas)
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (ui.showThumbRail && ui.isCachedOffline && ui.pageCount > 0) {
                LazyColumn(
                    modifier = Modifier
                        .width(96.dp)
                        .fillMaxHeight()
                        .background(studio.card)
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(ui.pageCount) { idx ->
                        val active = idx == ui.pageIndex
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { pdfViewModel.goToPage(idx) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) studio.primary.copy(alpha = 0.22f) else studio.cardAlt,
                            border = BorderStroke(1.dp, if (active) studio.primary else studio.border)
                        ) {
                            Text(
                                text = "Page ${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }
                Box(Modifier.width(1.dp).fillMaxHeight().background(studio.border))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                if (!ui.isCachedOffline) {
                    // Non-Blocking Offline Download Gate Card
                    Surface(
                        modifier = Modifier
                            .padding(20.dp)
                            .widthIn(max = 430.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = studio.card,
                        border = BorderStroke(1.dp, studio.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                tint = studio.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = ui.activePdf?.title ?: "Offline PDF Required",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "MedAtlas downloads PDFs once in the background into MedAtlasData so you can annotate with S-Pen 100% offline — zero Google Drive redirects or UI freezes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (ui.isDownloading) {
                                LinearProgressIndicator(
                                    progress = { ui.downloadProgress.coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = studio.primary,
                                    trackColor = studio.cardAlt
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Downloading ${(ui.downloadProgress * 100).roundToInt()}%…",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = studio.primary
                                    )
                                    TextButton(onClick = { pdfViewModel.cancelOfflineDownload() }) {
                                        Text("Cancel", color = studio.rose)
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { pdfViewModel.startOfflineDownload(onRecordLog) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_download_offline_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = Color(0xFF042F2E))
                                ) {
                                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Download Offline Now", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (ui.downloadError.isNotBlank()) {
                                Text(
                                    text = ui.downloadError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = studio.rose
                                )
                            }
                        }
                    }
                } else if (ui.isRenderingPage && ui.currentBitmap == null) {
                    CircularProgressIndicator(color = studio.primary)
                } else {
                    val bmp = ui.currentBitmap
                    if (bmp != null) {
                        val cachedBitmap = remember(bmp) { bmp.asImageBitmap() }
                        val aspect = cachedBitmap.width.toFloat() / cachedBitmap.height.coerceAtLeast(1).toFloat()
                        val livePoints = remember { mutableStateListOf<InkPoint>() }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(16.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val baseWidth = (640f * ui.zoomScale).dp
                            BoxWithConstraints(
                                modifier = Modifier
                                    .width(baseWidth)
                                    .aspectRatio(aspect)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(1.dp, studio.border, RoundedCornerShape(8.dp))
                            ) {
                                val boxWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                                val boxHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

                                Image(
                                    bitmap = cachedBitmap,
                                    contentDescription = "PDF Page ${ui.pageIndex + 1}",
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Native S-Pen & Touch Quadratic Bezier Ink Layer
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(ui.editMode, ui.activeTool, ui.activeColorArgb, ui.strokeWidthDp, ui.pageIndex) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val isStylus = down.type == PointerType.Stylus || down.type == PointerType.Eraser
                                                // Palm rejection: in Read Only mode, ignore finger touches so scrolling works seamlessly while S-Pen still draws!
                                                if (!ui.editMode && !isStylus) return@awaitEachGesture

                                                val nx = (down.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                val ny = (down.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)

                                                if (ui.activeTool == InkTool.STICKY || ui.activeTool == InkTool.TEXT) {
                                                    down.consume()
                                                    pendingNotePlacement = Triple(ui.activeTool.key, nx, ny)
                                                    return@awaitEachGesture
                                                }

                                                down.consume()
                                                if (ui.activeTool == InkTool.ERASER || down.type == PointerType.Eraser) {
                                                    pdfViewModel.eraseNearPoint(nx, ny)
                                                } else {
                                                    livePoints.clear()
                                                    livePoints.add(InkPoint(nx, ny, if (isStylus) down.pressure.coerceIn(0.25f, 1.2f) else 0.72f))
                                                }

                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!change.pressed) break
                                                    change.consume()
                                                    val mx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    val my = (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                                    if (ui.activeTool == InkTool.ERASER || down.type == PointerType.Eraser) {
                                                        pdfViewModel.eraseNearPoint(mx, my)
                                                    } else {
                                                        livePoints.add(InkPoint(mx, my, if (isStylus) change.pressure.coerceIn(0.25f, 1.2f) else 0.72f))
                                                    }
                                                }

                                                if (livePoints.size >= 2 && ui.activeTool != InkTool.ERASER) {
                                                    pdfViewModel.commitStroke(
                                                        PdfStroke(
                                                            id = "st_${UUID.randomUUID().toString().take(6)}",
                                                            tool = ui.activeTool.key,
                                                            colorArgb = ui.activeColorArgb,
                                                            widthDp = ui.strokeWidthDp,
                                                            points = livePoints.toList()
                                                        )
                                                    )
                                                }
                                                livePoints.clear()
                                            }
                                        }
                                ) {
                                    ui.strokes.forEach { stroke -> drawPdfStroke(stroke) }
                                    if (livePoints.size >= 2) {
                                        drawPdfStroke(
                                            PdfStroke(
                                                id = "live",
                                                tool = ui.activeTool.key,
                                                colorArgb = ui.activeColorArgb,
                                                widthDp = ui.strokeWidthDp,
                                                points = livePoints.toList()
                                            )
                                        )
                                    }
                                }

                                // Persisted Sticky Notes & Text Labels Overlay
                                ui.notes.forEach { note ->
                                    val isSticky = note.type == "sticky"
                                    Surface(
                                        modifier = Modifier
                                            .offset {
                                                IntOffset(
                                                    (note.xNorm * boxWidthPx).roundToInt(),
                                                    (note.yNorm * boxHeightPx).roundToInt()
                                                )
                                            }
                                            .widthIn(min = 110.dp, max = 210.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSticky) Color(0xFFFEF9E7) else Color(0xD90B0E14),
                                        border = BorderStroke(1.dp, if (isSticky) studio.gold else studio.primary),
                                        shadowElevation = 4.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = note.content,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isSticky) Color(0xFF1C222D) else Color.White,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                Icons.Outlined.Close,
                                                contentDescription = "Delete note",
                                                tint = if (isSticky) Color(0xFF5B6575) else Color(0xFF94A3B8),
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { pdfViewModel.deletePageNote(note.id) }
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

    pendingNotePlacement?.let { (type, nx, ny) ->
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingNotePlacement = null },
            containerColor = studio.card,
            title = { Text(if (type == "sticky") "Add Sticky Pearl" else "Add Text Label") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Enter clinical annotation…") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pdfViewModel.addPageNote(type, nx, ny, text)
                        pendingNotePlacement = null
                    },
                    enabled = text.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = studio.primary, contentColor = Color(0xFF042F2E))
                ) { Text("Place Note", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingNotePlacement = null }) { Text("Cancel") }
            }
        )
    }
}

private fun DrawScope.drawPdfStroke(stroke: PdfStroke) {
    if (stroke.points.size < 2) return
    val w = size.width
    val h = size.height
    val baseW = stroke.widthDp.dp.toPx()
    val color = Color(stroke.colorArgb)

    when (stroke.tool) {
        "rect" -> {
            val a = stroke.points.first()
            val b = stroke.points.last()
            val left = minOf(a.x, b.x) * w
            val top = minOf(a.y, b.y) * h
            val rw = kotlin.math.abs(b.x - a.x) * w
            val rh = kotlin.math.abs(b.y - a.y) * h
            drawRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(rw, rh),
                style = Stroke(width = baseW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        "arrow" -> {
            val a = stroke.points.first()
            val b = stroke.points.last()
            val start = Offset(a.x * w, a.y * h)
            val end = Offset(b.x * w, b.y * h)
            drawLine(color = color, start = start, end = end, strokeWidth = baseW, cap = StrokeCap.Round)
            val ang = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
            val head = 16.dp.toPx()
            drawLine(
                color = color,
                start = end,
                end = Offset((end.x - head * cos(ang - 0.5)).toFloat(), (end.y - head * sin(ang - 0.5)).toFloat()),
                strokeWidth = baseW,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color,
                start = end,
                end = Offset((end.x - head * cos(ang + 0.5)).toFloat(), (end.y - head * sin(ang + 0.5)).toFloat()),
                strokeWidth = baseW,
                cap = StrokeCap.Round
            )
        }
        else -> {
            val path = Path().apply {
                val first = stroke.points.first()
                moveTo(first.x * w, first.y * h)
                for (i in 1 until stroke.points.size) {
                    val prev = stroke.points[i - 1]
                    val cur = stroke.points[i]
                    val midX = ((prev.x + cur.x) / 2f) * w
                    val midY = ((prev.y + cur.y) / 2f) * h
                    quadraticBezierTo(prev.x * w, prev.y * h, midX, midY)
                }
            }
            val isHi = stroke.tool == "highlighter"
            val avgPressure = if (stroke.tool == "fountain") {
                stroke.points.map { it.p }.average().toFloat().coerceIn(0.4f, 1.4f)
            } else 1f
            drawPath(
                path = path,
                color = if (isHi) color.copy(alpha = 0.34f) else color,
                style = Stroke(
                    width = if (isHi) baseW * 3.8f else baseW * avgPressure,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                ),
                blendMode = if (isHi) BlendMode.Multiply else BlendMode.SrcOver
            )
        }
    }
}

@Composable
private fun SmallToolbarBtn(
    icon: ImageVector,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val studio = LocalStudioColors.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = studio.cardAlt,
        border = BorderStroke(1.dp, studio.border),
        modifier = Modifier
            .size(44.dp)
            .oxygenSpringPress(interactionSource, pressedScale = 0.92f)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = description,
                modifier = Modifier.size(20.dp),
                tint = if (enabled) studio.ink else studio.inkMuted.copy(alpha = 0.45f)
            )
        }
    }
}
