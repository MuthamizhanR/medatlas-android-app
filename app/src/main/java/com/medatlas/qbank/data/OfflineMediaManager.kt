package com.medatlas.qbank.data

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class PdfDownloadResult(
    val ok: Boolean,
    val pageCount: Int = 0,
    val sizeMb: String = "0.00",
    val error: String = ""
)

data class StorageStats(
    val pdfCount: Int,
    val pdfSizeMb: Double,
    val totalDataMb: Double,
    val dataPath: String
)

class OfflineMediaManager(private val context: Context) {

    private val pdfMutex = Mutex()
    private val pageCache = object : LruCache<String, Bitmap>(12) {}

    fun getPersistentDataDir(): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "MedAtlasData")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getPdfDir(): File {
        val dir = File(getPersistentDataDir(), "pdfs")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getImagesDir(): File {
        val dir = File(getPersistentDataDir(), "images")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getPdfFile(pdfId: String): File {
        val safe = pdfId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(getPdfDir(), "$safe.pdf")
    }

    fun isPdfCached(pdfId: String): Boolean {
        val f = getPdfFile(pdfId)
        return f.exists() && f.length() > 512
    }

    suspend fun getPdfPageCount(pdfId: String): Int = withContext(Dispatchers.IO) {
        pdfMutex.withLock {
            val f = getPdfFile(pdfId)
            if (!f.exists() || f.length() < 128) return@withLock 0
            runCatching {
                ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { it.pageCount }
                }
            }.getOrDefault(0)
        }
    }

    suspend fun renderPdfPage(pdfId: String, pageIndex: Int, targetWidth: Int = 1280): Bitmap? = withContext(Dispatchers.IO) {
        val key = "${pdfId}_${pageIndex}_$targetWidth"
        pageCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withContext it }

        pdfMutex.withLock {
            pageCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withLock it }
            val f = getPdfFile(pdfId)
            if (!f.exists()) return@withLock null
            runCatching {
                ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex !in 0 until renderer.pageCount) return@runCatching null
                        renderer.openPage(pageIndex).use { page ->
                            val w = targetWidth.coerceIn(600, 2000)
                            val scale = w.toFloat() / page.width.coerceAtLeast(1)
                            val h = (page.height * scale).toInt().coerceIn(600, 3000)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bmp)
                            canvas.drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            pageCache.put(key, bmp)
                            bmp
                        }
                    }
                }
            }.getOrNull()
        }
    }

    fun clearBitmapCache() {
        pageCache.evictAll()
    }

    suspend fun downloadPdfOffline(
        pdfId: String,
        rawUrl: String,
        onProgress: (Float) -> Unit
    ): PdfDownloadResult = withContext(Dispatchers.IO) {
        val outFile = getPdfFile(pdfId)
        if (outFile.exists() && outFile.length() > 512) {
            val pages = getPdfPageCount(pdfId)
            if (pages > 0) {
                onProgress(1f)
                val mb = String.format("%.2f", outFile.length() / (1024.0 * 1024.0))
                return@withContext PdfDownloadResult(true, pages, mb)
            }
        }

        var targetUrl = rawUrl.trim()
        val driveMatch = Regex("drive\\.google\\.com/(?:file/d/|open\\?id=|uc\\?(?:.*&)?id=)([a-zA-Z0-9_-]{15,})").find(targetUrl)
        if (driveMatch != null) {
            val gid = driveMatch.groupValues[1]
            targetUrl = "https://drive.usercontent.google.com/download?id=$gid&export=download&confirm=t"
        }

        try {
            var currentUrl = targetUrl
            var conn: HttpURLConnection? = null
            for (hop in 0..6) {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20_000
                    readTimeout = 45_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; Tab S7 FE) AppleWebKit/537.36 Chrome/124.0 Safari/537.36")
                }
                val code = conn.responseCode
                if (code in 301..308) {
                    val loc = conn.getHeaderField("Location") ?: break
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    conn.disconnect()
                } else {
                    break
                }
            }
            if (conn == null || conn.responseCode !in 200..299) {
                return@withContext PdfDownloadResult(false, error = "HTTP ${conn?.responseCode ?: 0}")
            }

            val totalBytes = conn.contentLengthLong
            val tmpFile = File(getPdfDir(), "${outFile.name}.part")
            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buf = ByteArray(32_768)
                    var readTotal = 0L
                    var n: Int
                    while (input.read(buf).also { n = it } != -1) {
                        output.write(buf, 0, n)
                        readTotal += n
                        if (totalBytes > 0) {
                            onProgress((readTotal.toFloat() / totalBytes.toFloat()).coerceIn(0.05f, 0.98f))
                        } else {
                            onProgress(((readTotal % 1_000_000L) / 1_000_000f).coerceIn(0.15f, 0.85f))
                        }
                    }
                }
            }

            val header = ByteArray(8)
            val len = tmpFile.inputStream().use { it.read(header) }
            val headStr = if (len > 0) String(header, 0, len, Charsets.US_ASCII) else ""
            if (!headStr.contains("%PDF")) {
                tmpFile.delete()
                return@withContext PdfDownloadResult(
                    false,
                    error = "File is not a valid PDF (Drive permission or sign-in required). Try Open Local PDF."
                )
            }

            if (outFile.exists()) outFile.delete()
            tmpFile.renameTo(outFile)
            val pages = getPdfPageCount(pdfId)
            val mb = String.format("%.2f", outFile.length() / (1024.0 * 1024.0))
            onProgress(1f)
            PdfDownloadResult(pages > 0, pages, mb, if (pages <= 0) "Unable to parse PDF pages" else "")
        } catch (e: Exception) {
            PdfDownloadResult(false, error = e.message ?: "Offline download failed")
        }
    }

    suspend fun saveLocalPdf(pdfId: String, uri: Uri): PdfDownloadResult = withContext(Dispatchers.IO) {
        try {
            val outFile = getPdfFile(pdfId)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            } ?: return@withContext PdfDownloadResult(false, error = "Could not open selected PDF")
            val pages = getPdfPageCount(pdfId)
            val mb = String.format("%.2f", outFile.length() / (1024.0 * 1024.0))
            if (pages > 0) PdfDownloadResult(true, pages, mb)
            else PdfDownloadResult(false, error = "Selected file is not a readable PDF")
        } catch (e: Exception) {
            PdfDownloadResult(false, error = e.message ?: "Local PDF import failed")
        }
    }

    suspend fun exportAnnotatedPagePng(
        title: String,
        pageIndex: Int,
        pageBitmap: Bitmap,
        strokes: List<PdfStroke>,
        notes: List<PdfPageNote>
    ): String = withContext(Dispatchers.IO) {
        val out = Bitmap.createBitmap(pageBitmap.width, pageBitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawBitmap(pageBitmap, 0f, 0f, null)

        val w = out.width.toFloat()
        val h = out.height.toFloat()
        val scale = w / 360f

        for (s in strokes) {
            if (s.points.isEmpty()) continue
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = s.colorArgb.toInt()
                strokeWidth = s.widthDp * scale
                if (s.tool == "highlighter") {
                    alpha = 85
                    strokeWidth = s.widthDp * scale * 3.8f
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                }
            }
            when (s.tool) {
                "rect" -> {
                    val a = s.points.first()
                    val b = s.points.last()
                    canvas.drawRect(RectF(a.x * w, a.y * h, b.x * w, b.y * h), paint)
                }
                "arrow" -> {
                    val a = s.points.first()
                    val b = s.points.last()
                    val ax = a.x * w; val ay = a.y * h; val bx = b.x * w; val by = b.y * h
                    canvas.drawLine(ax, ay, bx, by, paint)
                    val ang = atan2((by - ay).toDouble(), (bx - ax).toDouble())
                    val head = 16f * scale
                    canvas.drawLine(bx, by, (bx - head * cos(ang - 0.5)).toFloat(), (by - head * sin(ang - 0.5)).toFloat(), paint)
                    canvas.drawLine(bx, by, (bx - head * cos(ang + 0.5)).toFloat(), (by - head * sin(ang + 0.5)).toFloat(), paint)
                }
                else -> {
                    val path = Path()
                    val first = s.points.first()
                    path.moveTo(first.x * w, first.y * h)
                    for (i in 1 until s.points.size) {
                        val prev = s.points[i - 1]
                        val cur = s.points[i]
                        val midX = ((prev.x + cur.x) / 2f) * w
                        val midY = ((prev.y + cur.y) / 2f) * h
                        path.quadTo(prev.x * w, prev.y * h, midX, midY)
                    }
                    canvas.drawPath(path, paint)
                }
            }
        }

        // Composite sticky notes and text labels onto exported PNG
        for (note in notes) {
            val nx = (note.xNorm * w).coerceIn(16f, w - 220f)
            val ny = (note.yNorm * h).coerceIn(16f, h - 80f)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (note.type == "sticky") Color.parseColor("#FEF9E7") else Color.parseColor("#CC0B0E14")
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f * scale * 0.5f
                color = if (note.type == "sticky") Color.parseColor("#D4AC0D") else Color.parseColor("#2DD4BF")
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (note.type == "sticky") Color.parseColor("#1C222D") else Color.WHITE
                textSize = 13f * scale
            }
            val boxW = (200f * scale * 0.6f).coerceAtMost(w - nx - 12f)
            val boxH = 54f * scale * 0.6f
            val rect = RectF(nx, ny, nx + boxW, ny + boxH)
            canvas.drawRoundRect(rect, 12f, 12f, bgPaint)
            canvas.drawRoundRect(rect, 12f, 12f, borderPaint)
            canvas.drawText(note.content.take(34), nx + 14f, ny + boxH * 0.62f, textPaint)
        }

        val safeTitle = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
        val fileName = "${safeTitle}_p${pageIndex + 1}_${System.currentTimeMillis() % 10000}.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "image/png")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MedAtlas")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    out.compress(Bitmap.CompressFormat.PNG, 95, stream)
                }
                out.recycle()
                return@withContext "Downloads/MedAtlas/$fileName"
            }
        }

        val exportDir = File(getPersistentDataDir(), "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        FileOutputStream(file).use { out.compress(Bitmap.CompressFormat.PNG, 95, it) }
        out.recycle()
        file.absolutePath
    }

    suspend fun fetchMedicalArticle(url: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val conn = (URL(url.trim()).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 18_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36")
        }
        val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val titleMatch = Regex("<title[^>]*>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE).find(html)
        val title = ImportersAndCrypto.cleanAntiBotText(titleMatch?.groupValues?.get(1)).ifBlank {
            URL(url).host
        }
        val noScripts = html
            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<nav[\\s\\S]*?</nav>", RegexOption.IGNORE_CASE), "")
            .replace(Regex("<footer[\\s\\S]*?</footer>", RegexOption.IGNORE_CASE), "")
        val articleBody = Regex("<(?:article|main)[^>]*>([\\s\\S]*?)</(?:article|main)>", RegexOption.IGNORE_CASE)
            .find(noScripts)?.groupValues?.get(1) ?: noScripts
        val cleaned = ImportersAndCrypto.cleanAntiBotText(articleBody)
        title to cleaned
    }

    fun enqueueBackgroundVideoDownload(rawUrl: String, title: String): Boolean {
        return runCatching {
            val driveMatch = Regex("drive\\.google\\.com/(?:file/d/|open\\?id=|uc\\?(?:.*&)?id=)([a-zA-Z0-9_-]{15,})").find(rawUrl)
            val targetUrl = if (driveMatch != null) {
                "https://drive.usercontent.google.com/download?id=${driveMatch.groupValues[1]}&export=download&confirm=t"
            } else rawUrl
            val safeName = title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(50) + ".mp4"
            val req = DownloadManager.Request(Uri.parse(targetUrl))
                .setTitle(title)
                .setDescription("Downloading lecture to MedAtlas offline library")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "MedAtlas/$safeName")
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(req)
            true
        }.getOrDefault(false)
    }

    suspend fun computeStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val pdfFiles = getPdfDir().listFiles()?.filter { it.extension.equals("pdf", true) }.orEmpty()
        val pdfBytes = pdfFiles.sumOf { it.length() }
        val totalBytes = getPersistentDataDir().walkTopDown().filter { it.isFile }.sumOf { it.length() }
        StorageStats(
            pdfCount = pdfFiles.size,
            pdfSizeMb = pdfBytes / (1024.0 * 1024.0),
            totalDataMb = totalBytes / (1024.0 * 1024.0),
            dataPath = getPersistentDataDir().absolutePath
        )
    }
}
