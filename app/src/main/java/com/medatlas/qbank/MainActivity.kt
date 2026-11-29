package com.medatlas.qbank

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.app.PictureInPictureParams
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.util.Base64
import android.util.Rational
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.FrameLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var rootContainer: FrameLayout
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private val openFilesLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        filePathCallback?.onReceiveValue(if (uris.isEmpty()) null else uris.toTypedArray())
        filePathCallback = null
    }

    private fun getPersistentDataDir(): File {
        val dir = File(getExternalFilesDir(null) ?: filesDir, "MedAtlasData")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getImageCacheDir(): File {
        val dir = File(getPersistentDataDir(), "img_cache")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getPdfCacheDir(): File {
        val dir = File(getPersistentDataDir(), "pdfs")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun safePdfFile(pdfId: String): File {
        val safe = pdfId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return File(getPdfCacheDir(), "$safe.pdf")
    }

    private fun md5(input: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    inner class MedAtlasBridge(private val ctx: Context) {
        @JavascriptInterface
        fun fetchUrl(targetUrl: String): String {
            return try {
                val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000
                    readTimeout = 15000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
                }
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } catch (_: Exception) {
                ""
            }
        }

        @JavascriptInterface
        fun fetchImageDataUrl(rawUrl: String): String {
            return try {
                if (rawUrl.isBlank()) return ""
                // Normalize Google Drive image links to direct lh3 endpoint
                var targetUrl = rawUrl.trim()
                val driveMatch = Regex("drive\\.google\\.com/(?:file/d/|open\\?id=|uc\\?(?:.*&)?id=)([a-zA-Z0-9_-]{15,})").find(targetUrl)
                if (driveMatch != null) {
                    targetUrl = "https://lh3.googleusercontent.com/d/${driveMatch.groupValues[1]}"
                }

                val cacheDir = getImageCacheDir()
                val key = md5(targetUrl)
                val cacheFile = File(cacheDir, "$key.bin")
                val mimeFile = File(cacheDir, "$key.mime")
                if (cacheFile.exists() && cacheFile.length() > 32) {
                    val mime = if (mimeFile.exists()) mimeFile.readText().ifBlank { "image/jpeg" } else "image/jpeg"
                    val b64 = Base64.encodeToString(cacheFile.readBytes(), Base64.NO_WRAP)
                    return "data:$mime;base64,$b64"
                }

                var currentUrl = targetUrl
                var conn: HttpURLConnection? = null
                for (hop in 0..4) {
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12000
                        readTimeout = 15000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                        setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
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
                if (conn == null || conn.responseCode !in 200..299) return ""
                val ct = (conn.contentType ?: "image/jpeg").substringBefore(';').trim()
                if (!ct.startsWith("image/") && ct != "application/octet-stream") return ""
                val bytes = conn.inputStream.use { it.readBytes() }
                if (bytes.size < 32 || bytes.size > 15 * 1024 * 1024) return ""
                val mime = if (ct.startsWith("image/")) ct else "image/jpeg"
                cacheFile.writeBytes(bytes)
                mimeFile.writeText(mime)
                val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                "data:$mime;base64,$b64"
            } catch (_: Exception) {
                ""
            }
        }

        @JavascriptInterface
        fun saveDataFile(filename: String, content: String): Boolean {
            return try {
                val safe = filename.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val file = File(getPersistentDataDir(), safe)
                file.writeText(content, Charsets.UTF_8)
                // Also mirror to public Documents/MedAtlasData when accessible
                try {
                    val pubDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "MedAtlasData")
                    if (!pubDir.exists()) pubDir.mkdirs()
                    if (pubDir.canWrite()) File(pubDir, safe).writeText(content, Charsets.UTF_8)
                } catch (_: Exception) {}
                true
            } catch (_: Exception) {
                false
            }
        }

        @JavascriptInterface
        fun loadDataFile(filename: String): String {
            return try {
                val safe = filename.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val primary = File(getPersistentDataDir(), safe)
                if (primary.exists()) return primary.readText(Charsets.UTF_8)
                val pub = File(File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), "MedAtlasData"), safe)
                if (pub.exists() && pub.canRead()) return pub.readText(Charsets.UTF_8)
                ""
            } catch (_: Exception) {
                ""
            }
        }

        @JavascriptInterface
        fun getDataDirPath(): String = getPersistentDataDir().absolutePath

        @JavascriptInterface
        fun isPdfCached(pdfId: String): Boolean {
            val f = safePdfFile(pdfId)
            return f.exists() && f.length() > 512
        }

        @JavascriptInterface
        fun downloadPdfOffline(rawUrl: String, pdfId: String): String {
            return try {
                val outFile = safePdfFile(pdfId)
                if (outFile.exists() && outFile.length() > 512) {
                    val pages = getPdfPageCount(pdfId)
                    if (pages > 0) return """{"ok":true,"pages":$pages,"cached":true}"""
                }
                var targetUrl = rawUrl.trim()
                val driveMatch = Regex("drive\\.google\\.com/(?:file/d/|open\\?id=|uc\\?(?:.*&)?id=)([a-zA-Z0-9_-]{15,})").find(targetUrl)
                if (driveMatch != null) {
                    val gid = driveMatch.groupValues[1]
                    targetUrl = "https://drive.usercontent.google.com/download?id=$gid&export=download&confirm=t"
                }

                var currentUrl = targetUrl
                var conn: HttpURLConnection? = null
                for (hop in 0..6) {
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 20000
                        readTimeout = 45000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; Tab S7 FE) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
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
                    return """{"ok":false,"error":"HTTP ${conn?.responseCode ?: 0}"}"""
                }
                val tmpFile = File(getPdfCacheDir(), "${outFile.name}.part")
                conn.inputStream.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buf = ByteArray(32768)
                        var n: Int
                        while (input.read(buf).also { n = it } != -1) {
                            output.write(buf, 0, n)
                        }
                    }
                }
                // Verify PDF magic header (%PDF)
                val header = ByteArray(8)
                val readLen = tmpFile.inputStream().use { it.read(header) }
                val headStr = if (readLen > 0) String(header, 0, readLen, Charsets.US_ASCII) else ""
                if (!headStr.contains("%PDF")) {
                    tmpFile.delete()
                    return """{"ok":false,"error":"Downloaded file is not a valid PDF (Drive permission or login required)"}"""
                }
                if (outFile.exists()) outFile.delete()
                tmpFile.renameTo(outFile)
                val pages = getPdfPageCount(pdfId)
                val mb = String.format("%.2f", outFile.length() / (1024.0 * 1024.0))
                """{"ok":true,"pages":$pages,"sizeMB":"$mb"}"""
            } catch (e: Exception) {
                """{"ok":false,"error":"${(e.message ?: "Download failed").replace("\"", "'")}"}"""
            }
        }

        @JavascriptInterface
        fun saveLocalPdfBase64(pdfId: String, b64: String): String {
            return try {
                val clean = b64.substringAfter("base64,", b64)
                val bytes = Base64.decode(clean, Base64.DEFAULT)
                val outFile = safePdfFile(pdfId)
                outFile.writeBytes(bytes)
                val pages = getPdfPageCount(pdfId)
                """{"ok":true,"pages":$pages}"""
            } catch (e: Exception) {
                """{"ok":false,"error":"${(e.message ?: "Save failed").replace("\"", "'")}"}"""
            }
        }

        @JavascriptInterface
        fun getPdfPageCount(pdfId: String): Int {
            return try {
                val f = safePdfFile(pdfId)
                if (!f.exists() || f.length() < 128) return 0
                ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        renderer.pageCount
                    }
                }
            } catch (_: Exception) { 0 }
        }

        @JavascriptInterface
        fun renderPdfPage(pdfId: String, pageIndex: Int, targetWidth: Int): String {
            return try {
                val f = safePdfFile(pdfId)
                if (!f.exists()) return ""
                ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex < 0 || pageIndex >= renderer.pageCount) return ""
                        renderer.openPage(pageIndex).use { page ->
                            val w = targetWidth.coerceIn(480, 2200)
                            val scale = w.toFloat() / page.width.coerceAtLeast(1)
                            val h = (page.height * scale).toInt().coerceIn(480, 3200)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bmp)
                            canvas.drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val baos = ByteArrayOutputStream()
                            bmp.compress(Bitmap.CompressFormat.JPEG, 90, baos)
                            bmp.recycle()
                            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                            "data:image/jpeg;base64,$b64"
                        }
                    }
                }
            } catch (_: Exception) { "" }
        }

        @JavascriptInterface
        fun downloadFile(url: String, filename: String) {
            try {
                val req = DownloadManager.Request(Uri.parse(url))
                    .setTitle(filename)
                    .setDescription("Downloading to MedAtlas offline library")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "MedAtlas/$filename")
                    .setAllowedOverMetered(true)
                    .setAllowedOverRoaming(true)
                val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(req)
            } catch (_: Exception) {}
        }

        @JavascriptInterface
        fun haptic(type: String) {
            runOnUiThread {
                val code = when (type) {
                    "confirm" -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
                    "error" -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
                    "heavy" -> HapticFeedbackConstants.LONG_PRESS
                    else -> HapticFeedbackConstants.CLOCK_TICK
                }
                webView.performHapticFeedback(code)
            }
        }

        @JavascriptInterface
        fun setBrightness(level: Float) {
            runOnUiThread {
                val lp = window.attributes
                lp.screenBrightness = level.coerceIn(0.05f, 1.0f)
                window.attributes = lp
            }
        }

        @JavascriptInterface
        fun getBrightness(): Float {
            val b = window.attributes.screenBrightness
            return if (b < 0f) 0.5f else b
        }

        @JavascriptInterface
        fun adjustVolume(percent: Int) {
            try {
                val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            } catch (_: Exception) {}
        }

        @JavascriptInterface
        fun getVolume(): Int {
            return try {
                val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                ((am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100f) / max).toInt()
            } catch (_: Exception) { 50 }
        }

        @JavascriptInterface
        fun enterPip() {
            runOnUiThread {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val params = PictureInPictureParams.Builder()
                            .setAspectRatio(Rational(16, 9))
                            .build()
                        enterPictureInPictureMode(params)
                    }
                } catch (_: Exception) {}
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // True Edge-to-Edge Full-Screen occupying status bar cleanly
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        rootContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0A0A14"))
        }
        webView = WebView(this).apply {
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
            }
        }
        rootContainer.addView(
            webView,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        setContentView(rootContainer)

        // Pass exact Android system status/navigation bar insets into CSS --safe-top / --safe-bottom
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { _, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val density = resources.displayMetrics.density
            val topDp = (sysBars.top / density).toInt()
            val bottomDp = (sysBars.bottom / density).toInt()
            webView.post {
                webView.evaluateJavascript(
                    "document.documentElement.style.setProperty('--safe-top','${topDp}px');document.documentElement.style.setProperty('--safe-bottom','${bottomDp}px');",
                    null
                )
            }
            insets
        }

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        val bridge = MedAtlasBridge(this)
        webView.addJavascriptInterface(bridge, "AndroidBridge")
        webView.addJavascriptInterface(bridge, "MedAtlasNative")

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, true)
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            loadsImagesAutomatically = true
            blockNetworkImage = false
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            builtInZoomControls = false
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            javaScriptCanOpenWindowsAutomatically = true
        }

        webView.webViewClient = object : WebViewClientCompat() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val resp = assetLoader.shouldInterceptRequest(request.url)
                if (resp != null && request.url.path?.endsWith(".wasm", ignoreCase = true) == true) {
                    resp.mimeType = "application/wasm"
                }
                return resp
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                return try {
                    openFilesLauncher.launch(arrayOf("*/*"))
                    true
                } catch (_: Exception) {
                    filePathCallback?.onReceiveValue(null)
                    filePathCallback = null
                    false
                }
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (customView != null) { callback?.onCustomViewHidden(); return }
                customView = view
                customViewCallback = callback
                rootContainer.addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                webView.visibility = View.GONE
            }

            override fun onHideCustomView() {
                customView?.let { rootContainer.removeView(it) }
                customView = null
                customViewCallback?.onCustomViewHidden()
                webView.visibility = View.VISIBLE
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (customView != null) {
                    webView.webChromeClient?.onHideCustomView()
                    return
                }
                webView.evaluateJavascript("(window.__medatlasHandleBack && window.__medatlasHandleBack()) ? '1' : '0'") { result ->
                    if (result != "\"1\"") {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        })

        webView.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
    }
}
