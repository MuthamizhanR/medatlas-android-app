package com.medatlas.qbank.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.medatlas.qbank.data.CurriculumCatalog
import com.medatlas.qbank.data.ImportersAndCrypto
import com.medatlas.qbank.data.LocalPdfEntity
import com.medatlas.qbank.data.MedAtlasDatabase
import com.medatlas.qbank.data.OfflineMediaManager
import com.medatlas.qbank.data.PdfAnnotationEntity
import com.medatlas.qbank.data.PdfDocumentItem
import com.medatlas.qbank.data.PdfPageNote
import com.medatlas.qbank.data.PdfStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import java.util.UUID

enum class InkTool(val key: String, val label: String) {
    FOUNTAIN("fountain", "Fountain"),
    BALLPOINT("ballpoint", "Ballpoint"),
    HIGHLIGHTER("highlighter", "Highlight"),
    ARROW("arrow", "Arrow"),
    RECT("rect", "Box"),
    TEXT("text", "Text"),
    STICKY("sticky", "Sticky"),
    ERASER("eraser", "Eraser")
}

data class FavoritePenPreset(
    val label: String,
    val tool: InkTool,
    val colorArgb: Long,
    val widthDp: Float
)

data class PdfStudioUiState(
    val allPdfs: List<PdfDocumentItem> = CurriculumCatalog.buildCoreBtrPdfList(),
    val activePdf: PdfDocumentItem? = CurriculumCatalog.buildCoreBtrPdfList().firstOrNull(),
    val isCachedOffline: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadError: String = "",
    val pageIndex: Int = 0,
    val pageCount: Int = 0,
    val currentBitmap: Bitmap? = null,
    val isRenderingPage: Boolean = false,
    val zoomScale: Float = 1f,
    val editMode: Boolean = true, // true = S-Pen + finger draw; false = Read-only finger pan, S-Pen still draws!
    val showThumbRail: Boolean = false,
    val activeTool: InkTool = InkTool.FOUNTAIN,
    val activeColorArgb: Long = 0xFF1A5276L,
    val strokeWidthDp: Float = 3.0f,
    val strokes: List<PdfStroke> = emptyList(),
    val notes: List<PdfPageNote> = emptyList(),
    val canUndo: Boolean = false,
    val statusMessage: String? = null
)

class PdfStudioViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = MedAtlasDatabase.getInstance(application).dao()
    private val mediaManager = OfflineMediaManager(application)

    private val _ui = MutableStateFlow(PdfStudioUiState())
    val ui: StateFlow<PdfStudioUiState> = _ui.asStateFlow()

    private val undoStack = ArrayDeque<List<PdfStroke>>()
    private var downloadJob: Job? = null
    private var renderJob: Job? = null

    val favoritePresets = listOf(
        FavoritePenPreset("Blue Pen", InkTool.FOUNTAIN, 0xFF1A5276L, 2.6f),
        FavoritePenPreset("Yellow Hi", InkTool.HIGHLIGHTER, 0xFFFACC15L, 12f),
        FavoritePenPreset("Red Note", InkTool.BALLPOINT, 0xFFE74C3CL, 3.0f)
    )

    val colorSwatches = listOf(
        0xFF1A5276L,
        0xFFE74C3CL,
        0xFF1E8449L,
        0xFFFACC15L,
        0xFF884EA0L,
        0xFF111827L
    )

    init {
        viewModelScope.launch {
            dao.observeLocalPdfs().collect { locals ->
                val base = CurriculumCatalog.buildCoreBtrPdfList()
                val localItems = locals.map {
                    PdfDocumentItem(
                        id = it.id,
                        blockId = "",
                        variant = "local",
                        title = "${it.title} (Local)",
                        driveId = "",
                        downloadUrl = "",
                        isLocal = true
                    )
                }
                val merged = localItems + base
                val current = _ui.value.activePdf
                val nextActive = merged.firstOrNull { it.id == current?.id } ?: merged.firstOrNull()
                _ui.update { it.copy(allPdfs = merged) }
                if (nextActive != null && nextActive.id != current?.id) {
                    selectPdf(nextActive)
                } else if (nextActive != null && _ui.value.pageCount == 0 && !_ui.value.isDownloading) {
                    selectPdf(nextActive)
                }
            }
        }
    }

    fun selectPdfByBlock(blockId: String, preferAnnotated: Boolean = true) {
        val list = _ui.value.allPdfs
        val match = list.firstOrNull {
            it.blockId == blockId && it.variant == if (preferAnnotated) "annot" else "blank"
        } ?: list.firstOrNull { it.blockId == blockId }
        if (match != null) selectPdf(match)
    }

    fun toggleAnnotatedBlankVariant() {
        val cur = _ui.value.activePdf ?: return
        if (cur.blockId.isBlank()) return
        val targetVariant = if (cur.variant == "annot") "blank" else "annot"
        val paired = _ui.value.allPdfs.firstOrNull { it.blockId == cur.blockId && it.variant == targetVariant }
        if (paired != null) selectPdf(paired)
    }

    fun hasPairedVariant(): Boolean {
        val cur = _ui.value.activePdf ?: return false
        if (cur.blockId.isBlank()) return false
        val other = if (cur.variant == "annot") "blank" else "annot"
        return _ui.value.allPdfs.any { it.blockId == cur.blockId && it.variant == other }
    }

    fun selectPdf(pdf: PdfDocumentItem) {
        downloadJob?.cancel()
        renderJob?.cancel()
        undoStack.clear()
        _ui.update {
            it.copy(
                activePdf = pdf,
                pageIndex = 0,
                pageCount = 0,
                currentBitmap = null,
                isDownloading = false,
                downloadProgress = 0f,
                downloadError = "",
                strokes = emptyList(),
                notes = emptyList(),
                canUndo = false
            )
        }
        viewModelScope.launch {
            val cached = mediaManager.isPdfCached(pdf.id)
            if (cached) {
                val pages = mediaManager.getPdfPageCount(pdf.id)
                if (pages > 0) {
                    _ui.update { it.copy(isCachedOffline = true, pageCount = pages, pageIndex = 0) }
                    loadPage(pdf.id, 0)
                    return@launch
                }
            }
            _ui.update { it.copy(isCachedOffline = false, pageCount = 0) }
        }
    }

    fun startOfflineDownload(onCompletedLog: (String) -> Unit = {}) {
        val pdf = _ui.value.activePdf ?: return
        if (pdf.downloadUrl.isBlank()) return
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _ui.update { it.copy(isDownloading = true, downloadProgress = 0.05f, downloadError = "") }
            val result = mediaManager.downloadPdfOffline(pdf.id, pdf.downloadUrl) { p ->
                _ui.update { it.copy(downloadProgress = p) }
            }
            if (result.ok && result.pageCount > 0) {
                _ui.update {
                    it.copy(
                        isDownloading = false,
                        isCachedOffline = true,
                        downloadProgress = 1f,
                        pageCount = result.pageCount,
                        pageIndex = 0,
                        statusMessage = "Downloaded offline (${result.pageCount}p · ${result.sizeMb} MB)"
                    )
                }
                onCompletedLog("PDF cached: ${pdf.title} (${result.sizeMb} MB)")
                loadPage(pdf.id, 0)
            } else {
                _ui.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 0f,
                        downloadError = result.error.ifBlank { "Offline download failed" }
                    )
                }
            }
        }
    }

    fun cancelOfflineDownload() {
        downloadJob?.cancel()
        _ui.update { it.copy(isDownloading = false, downloadProgress = 0f) }
    }

    fun importLocalPdf(uri: Uri) {
        viewModelScope.launch {
            val name = runCatching {
                getApplication<Application>().contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull()?.substringBeforeLast(".") ?: "Local Study PDF"
            val id = "local_${UUID.randomUUID().toString().take(8)}"
            _ui.update { it.copy(isDownloading = true, downloadProgress = 0.5f, downloadError = "") }
            val res = mediaManager.saveLocalPdf(id, uri)
            if (res.ok) {
                dao.upsertLocalPdf(LocalPdfEntity(id = id, title = name))
                val item = PdfDocumentItem(id, "", "local", "$name (Local)", "", "", isLocal = true)
                selectPdf(item)
                _ui.update { it.copy(statusMessage = "Imported local PDF (${res.pageCount} pages)") }
            } else {
                _ui.update { it.copy(isDownloading = false, downloadError = res.error) }
            }
        }
    }

    fun goToPage(index: Int) {
        val pdf = _ui.value.activePdf ?: return
        val clamped = index.coerceIn(0, (_ui.value.pageCount - 1).coerceAtLeast(0))
        if (clamped == _ui.value.pageIndex && _ui.value.currentBitmap != null) return
        undoStack.clear()
        _ui.update { it.copy(pageIndex = clamped, canUndo = false) }
        loadPage(pdf.id, clamped)
    }

    private fun loadPage(pdfId: String, pageIdx: Int) {
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            _ui.update { it.copy(isRenderingPage = true) }
            val bmp = mediaManager.renderPdfPage(pdfId, pageIdx, 1350)
            val saved = dao.getPdfAnnotation(pdfId, pageIdx)
            val strokes = saved?.let {
                runCatching { ImportersAndCrypto.json.decodeFromString<List<PdfStroke>>(it.strokesJson) }.getOrDefault(emptyList())
            }.orEmpty()
            val notes = saved?.let {
                runCatching { ImportersAndCrypto.json.decodeFromString<List<PdfPageNote>>(it.notesJson) }.getOrDefault(emptyList())
            }.orEmpty()
            _ui.update {
                it.copy(
                    currentBitmap = bmp,
                    isRenderingPage = false,
                    strokes = strokes,
                    notes = notes
                )
            }
        }
    }

    private fun persistCurrentPage() {
        val pdf = _ui.value.activePdf ?: return
        val idx = _ui.value.pageIndex
        val strokesSnap = _ui.value.strokes
        val notesSnap = _ui.value.notes
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertPdfAnnotation(
                PdfAnnotationEntity(
                    pdfId = pdf.id,
                    pageIndex = idx,
                    strokesJson = ImportersAndCrypto.json.encodeToString(strokesSnap),
                    notesJson = ImportersAndCrypto.json.encodeToString(notesSnap)
                )
            )
        }
    }

    fun commitStroke(stroke: PdfStroke) {
        undoStack.addLast(_ui.value.strokes)
        if (undoStack.size > 30) undoStack.removeFirst()
        _ui.update { it.copy(strokes = it.strokes + stroke, canUndo = true) }
        persistCurrentPage()
    }

    fun eraseNearPoint(normX: Float, normY: Float, radius: Float = 0.038f) {
        val before = _ui.value.strokes
        val rSq = radius * radius
        val remaining = before.filterNot { stroke ->
            stroke.points.any { pt ->
                val dx = pt.x - normX
                val dy = pt.y - normY
                dx * dx + dy * dy <= rSq
            }
        }
        if (remaining.size != before.size) {
            undoStack.addLast(before)
            if (undoStack.size > 30) undoStack.removeFirst()
            _ui.update { it.copy(strokes = remaining, canUndo = true) }
            persistCurrentPage()
        }
    }

    fun undoStroke() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        _ui.update { it.copy(strokes = prev, canUndo = undoStack.isNotEmpty()) }
        persistCurrentPage()
    }

    fun clearPageInk() {
        if (_ui.value.strokes.isEmpty() && _ui.value.notes.isEmpty()) return
        undoStack.addLast(_ui.value.strokes)
        _ui.update { it.copy(strokes = emptyList(), notes = emptyList(), canUndo = true) }
        persistCurrentPage()
    }

    fun addPageNote(type: String, xNorm: Float, yNorm: Float, content: String) {
        if (content.isBlank()) return
        val note = PdfPageNote(
            id = "n_${UUID.randomUUID().toString().take(6)}",
            type = type,
            xNorm = xNorm.coerceIn(0.03f, 0.82f),
            yNorm = yNorm.coerceIn(0.03f, 0.88f),
            content = content.trim()
        )
        _ui.update { it.copy(notes = it.notes + note) }
        persistCurrentPage()
    }

    fun deletePageNote(noteId: String) {
        _ui.update { it.copy(notes = it.notes.filterNot { n -> n.id == noteId }) }
        persistCurrentPage()
    }

    fun exportCurrentPagePng() {
        val state = _ui.value
        val bmp = state.currentBitmap ?: return
        val title = state.activePdf?.title ?: "MedAtlas_Page"
        viewModelScope.launch {
            runCatching {
                val path = mediaManager.exportAnnotatedPagePng(title, state.pageIndex, bmp, state.strokes, state.notes)
                _ui.update { it.copy(statusMessage = "Exported PNG to $path") }
            }.onFailure { err ->
                _ui.update { it.copy(statusMessage = "Export failed: ${err.message}") }
            }
        }
    }

    fun setTool(tool: InkTool) = _ui.update { it.copy(activeTool = tool) }
    fun setColor(argb: Long) = _ui.update { it.copy(activeColorArgb = argb) }
    fun setStrokeWidth(w: Float) = _ui.update { it.copy(strokeWidthDp = w.coerceIn(1f, 18f)) }
    fun applyPreset(preset: FavoritePenPreset) = _ui.update {
        it.copy(activeTool = preset.tool, activeColorArgb = preset.colorArgb, strokeWidthDp = preset.widthDp)
    }
    fun toggleEditMode() = _ui.update { it.copy(editMode = !it.editMode) }
    fun toggleThumbRail() = _ui.update { it.copy(showThumbRail = !it.showThumbRail) }
    fun zoomIn() = _ui.update { it.copy(zoomScale = (it.zoomScale + 0.25f).coerceAtMost(2.5f)) }
    fun zoomOut() = _ui.update { it.copy(zoomScale = (it.zoomScale - 0.25f).coerceAtLeast(0.75f)) }
    fun clearStatusMessage() = _ui.update { it.copy(statusMessage = null) }
}
