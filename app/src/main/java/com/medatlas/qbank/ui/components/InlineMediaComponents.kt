package com.medatlas.qbank.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.medatlas.qbank.ui.theme.LocalStudioColors
import com.medatlas.qbank.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private val legacyAudioLineRegex = Regex("(?im)^\\s*Audio\\s*Ref\\s*:\\s*(.+)$")
private val legacyVideoLineRegex = Regex("(?im)^\\s*Video\\s*Ref\\s*:\\s*(.+)$")
private val inlineUrlRegex = Regex("https?://[^\\s,<>\"']+", RegexOption.IGNORE_CASE)

data class ParsedExplanationMedia(
    val cleanedText: String,
    val audioUrls: List<String>,
    val videoUrls: List<String>
)

fun mergeAndExtractExplanationMedia(
    explanation: String,
    storedAudioUrls: List<String>,
    storedVideoUrls: List<String>
): ParsedExplanationMedia {
    val audios = LinkedHashSet<String>()
    val videos = LinkedHashSet<String>()

    storedAudioUrls.forEach { raw ->
        val clean = sanitizeMediaUrl(raw)
        if (clean.isNotBlank()) audios += clean
    }
    storedVideoUrls.forEach { raw ->
        val clean = sanitizeMediaUrl(raw)
        if (clean.isNotBlank()) videos += clean
    }

    for (m in legacyAudioLineRegex.findAll(explanation)) {
        for (u in inlineUrlRegex.findAll(m.groupValues[1])) {
            val clean = sanitizeMediaUrl(u.value)
            if (clean.isNotBlank()) audios += clean
        }
    }
    for (m in legacyVideoLineRegex.findAll(explanation)) {
        for (u in inlineUrlRegex.findAll(m.groupValues[1])) {
            val clean = sanitizeMediaUrl(u.value)
            if (clean.isNotBlank()) videos += clean
        }
    }

    val cleaned = explanation
        .replace(legacyAudioLineRegex, "")
        .replace(legacyVideoLineRegex, "")
        .trim()

    return ParsedExplanationMedia(
        cleanedText = cleaned,
        audioUrls = audios.toList(),
        videoUrls = videos.toList()
    )
}

private val driveFileIdRegex = Regex("drive\\.google\\.com/(?:file/d/|open\\?id=|uc\\?.*?id=)([a-zA-Z0-9_-]{15,})")

fun sanitizeMediaUrl(raw: String, asDirectImage: Boolean = false): String {
    var s = raw.trim()
    if (s.isBlank()) return ""
    if (s.startsWith("data:", ignoreCase = true)) return s
    // Decode common HTML entities leaked from Turrit/iframe srcdoc exports
    s = s.replace("&amp;", "&")
        .replace("&quot;", "")
        .replace("&#39;", "")
        .replace("&lt;", "")
        .replace("&gt;", "")
    // Cut off any trailing HTML/JSON/bracket garbage stuck to URL
    val cutIdx = s.indexOfAny(charArrayOf('"', '\'', '<', '>', ' ', '\n', '\r', '\t'))
    if (cutIdx > 0) s = s.substring(0, cutIdx)
    s = s.trimEnd(']', ')', ',', ';', '\\', '.')
    if (s.startsWith("//")) s = "https:$s"
    if (asDirectImage) {
        val m = driveFileIdRegex.find(s)
        if (m != null) {
            return "https://lh3.googleusercontent.com/d/${m.groupValues[1]}"
        }
    }
    return s
}

fun extractEmbeddedExternalLinks(text: String): List<String> {
    if (text.isBlank()) return emptyList()
    val out = LinkedHashSet<String>()
    for (m in inlineUrlRegex.findAll(text)) {
        val clean = sanitizeMediaUrl(m.value)
        if (clean.length > 10 &&
            !clean.endsWith(".png", true) &&
            !clean.endsWith(".jpg", true) &&
            !clean.endsWith(".jpeg", true) &&
            !clean.endsWith(".webp", true) &&
            !clean.endsWith(".gif", true)
        ) {
            out += clean
        }
    }
    return out.toList()
}

fun openExternalUrl(context: Context, url: String) {
    val clean = sanitizeMediaUrl(url)
    if (clean.isBlank()) return
    val normalized = when {
        clean.startsWith("http://", ignoreCase = true) ||
            clean.startsWith("https://", ignoreCase = true) ||
            clean.startsWith("content://", ignoreCase = true) ||
            clean.startsWith("file://", ignoreCase = true) -> clean
        else -> "https://$clean"
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            val chooser = Intent.createChooser(intent, "Open link with").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}

private val youtubeWatchRegex = Regex("(?:youtube\\.com/watch\\?.*?v=|youtu\\.be/|youtube\\.com/shorts/)([a-zA-Z0-9_-]{11})")

fun normalizeVideoEmbedUrl(raw: String): String {
    val clean = sanitizeMediaUrl(raw)
    if (clean.isBlank()) return ""
    val driveMatch = driveFileIdRegex.find(clean)
    if (driveMatch != null) {
        return "https://drive.google.com/file/d/${driveMatch.groupValues[1]}/preview"
    }
    val ytMatch = youtubeWatchRegex.find(clean)
    if (ytMatch != null && !clean.contains("/embed/")) {
        return "https://www.youtube.com/embed/${ytMatch.groupValues[1]}?playsinline=1"
    }
    return clean
}

private fun formatMillis(ms: Long): String {
    val sec = (ms / 1000L).coerceAtLeast(0L)
    val m = sec / 60L
    val s = sec % 60L
    return "%02d:%02d".format(m, s)
}

/**
 * Native Media3 ExoPlayer inline audio explanation bar with Play/Pause, live scrubber,
 * playback speed cycling (1x / 1.25x / 1.5x / 2x), error detection, and External Open fallback.
 */
@Composable
fun InlineAudioExplanationPlayer(
    url: String,
    label: String = "Audio Explanation",
    accentColor: Color = LocalStudioColors.current.emerald,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val context = LocalContext.current
    val cleanUrl = remember(url) { sanitizeMediaUrl(url) }
    var isPlaying by remember(cleanUrl) { mutableStateOf(false) }
    var positionMs by remember(cleanUrl) { mutableLongStateOf(0L) }
    var durationMs by remember(cleanUrl) { mutableLongStateOf(0L) }
    var speed by remember(cleanUrl) { mutableFloatStateOf(1.0f) }
    var prepared by remember(cleanUrl) { mutableStateOf(false) }
    var hasPlaybackError by remember(cleanUrl) { mutableStateOf(false) }

    val exoPlayer = remember(cleanUrl) {
        ExoPlayer.Builder(context).build().apply {
            if (cleanUrl.isNotBlank()) {
                setMediaItem(MediaItem.fromUri(cleanUrl))
            }
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    if (playing) hasPlaybackError = false
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        durationMs = duration.coerceAtLeast(0L)
                        hasPlaybackError = false
                    } else if (playbackState == Player.STATE_ENDED) {
                        seekTo(0L)
                        pause()
                    }
                }
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    hasPlaybackError = true
                    isPlaying = false
                }
            })
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    LaunchedEffect(isPlaying, exoPlayer) {
        while (isPlaying) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (durationMs <= 0L) durationMs = exoPlayer.duration.coerceAtLeast(0L)
            delay(250L)
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = studio.card,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .clickable {
                            if (hasPlaybackError) {
                                openExternalUrl(context, cleanUrl)
                            } else {
                                if (!prepared) {
                                    exoPlayer.prepare()
                                    prepared = true
                                }
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hasPlaybackError) Icons.AutoMirrored.Outlined.OpenInNew else if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (hasPlaybackError) "Open externally" else if (isPlaying) "Pause audio" else "Play audio",
                        tint = studio.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                        Text(
                            text = label,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = studio.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (hasPlaybackError) "Stream unavailable inline · Tap to open externally"
                        else "${formatMillis(positionMs)} / ${if (durationMs > 0) formatMillis(durationMs) else "--:--"}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = if (hasPlaybackError) studio.gold else studio.inkMuted
                    )
                }

                // Speed cycle pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = studio.elevated,
                    modifier = Modifier.clickable {
                        speed = when (speed) {
                            1.0f -> 1.25f
                            1.25f -> 1.5f
                            1.5f -> 2.0f
                            else -> 1.0f
                        }
                        exoPlayer.playbackParameters = PlaybackParameters(speed)
                    }
                ) {
                    Text(
                        text = "${speed}x",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }

                IconButton(
                    onClick = { openExternalUrl(context, cleanUrl) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = "Open audio externally",
                        tint = studio.inkMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            if (durationMs > 0L) {
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                    onValueChange = {
                        positionMs = it.toLong()
                        exoPlayer.seekTo(positionMs)
                    },
                    valueRange = 0f..durationMs.toFloat(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = studio.elevated
                    )
                )
            }
        }
    }
}

/**
 * Video explanation launcher card supporting both In-App Studio playback and External App open.
 */
@Composable
fun VideoExplanationCard(
    url: String,
    title: String = "Video Explanation",
    onPlayInApp: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioColors.current
    val context = LocalContext.current
    val cleanUrl = remember(url) { sanitizeMediaUrl(url) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = studio.card,
        border = BorderStroke(1.dp, studio.primary.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.PlayCircleOutline,
                contentDescription = null,
                tint = studio.primary,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = studio.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = cleanUrl.removePrefix("https://").removePrefix("http://").take(48),
                    style = MaterialTheme.typography.labelSmall,
                    color = studio.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onPlayInApp != null) {
                Button(
                    onClick = { onPlayInApp(cleanUrl) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = studio.primary,
                        contentColor = studio.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Watch", fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = { openExternalUrl(context, cleanUrl) },
                border = BorderStroke(1.dp, studio.border.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open external", modifier = Modifier.size(14.dp), tint = studio.gold)
                Spacer(Modifier.width(4.dp))
                Text("External", fontFamily = JetBrainsMonoFamily, fontSize = 10.5.sp, color = studio.gold)
            }
        }
    }
}

private const val MOBILE_CHROME_UA =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private fun offlineImageCacheFile(context: Context, cleanUrl: String): File {
    val dir = File(context.filesDir, "medatlas_img_cache")
    if (!dir.exists()) dir.mkdirs()
    val digest = MessageDigest.getInstance("SHA-256").digest(cleanUrl.toByteArray())
    val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
    return File(dir, "$hex.img")
}

private suspend fun downloadAndCacheImageOffline(context: Context, cleanUrl: String): File? = withContext(Dispatchers.IO) {
    val target = offlineImageCacheFile(context, cleanUrl)
    if (target.exists() && target.length() > 64L) return@withContext target
    runCatching {
        val parsed = URL(cleanUrl)
        val conn = (parsed.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", MOBILE_CHROME_UA)
            setRequestProperty("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
            setRequestProperty("Referer", "${parsed.protocol}://${parsed.host}/")
        }
        try {
            if (conn.responseCode in 200..299) {
                val bytes = conn.inputStream.use { input ->
                    val buf = java.io.ByteArrayOutputStream()
                    val chunk = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val n = input.read(chunk)
                        if (n <= 0) break
                        total += n
                        if (total > 8 * 1024 * 1024) return@withContext null
                        buf.write(chunk, 0, n)
                    }
                    buf.toByteArray()
                }
                if (bytes.size > 64) {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    if (opts.outWidth > 0 && opts.outHeight > 0) {
                        val tmp = File(target.parentFile, "${target.name}.tmp")
                        tmp.writeBytes(bytes)
                        if (tmp.renameTo(target)) return@withContext target
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
        null
    }.getOrNull()
}

/**
 * Batch-downloads and caches a list of remote clinical image URLs into internal storage
 * so they open 100% offline. Returns count of successfully cached images.
 */
suspend fun prefetchImagesOffline(
    context: Context,
    urls: List<String>,
    onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }
): Int = withContext(Dispatchers.IO) {
    val remoteUrls = urls
        .map { sanitizeMediaUrl(it, asDirectImage = true) }
        .filter { it.startsWith("http://", true) || it.startsWith("https://", true) }
        .distinct()
    val total = remoteUrls.size
    if (total == 0) return@withContext 0
    var cached = 0
    remoteUrls.forEachIndexed { idx, u ->
        if (downloadAndCacheImageOffline(context, u) != null) cached++
        onProgress(idx + 1, total)
    }
    cached
}

/**
 * Resilient clinical image loader supporting:
 * 1) Inline data:image/...;base64,... decoded natively to Bitmap
 * 2) Automatic offline disk caching in filesDir/medatlas_img_cache/ (survives offline mode & expiring CDN links)
 * 3) Remote http/https URLs sanitized of Turrit HTML entities with mobile Chrome User-Agent & Referer headers
 * 4) Local file:// and content:// URIs
 * 5) Explicit "Open Link" external browser fallback on load failure
 */
@Composable
fun ResilientClinicalImage(
    url: String,
    contentDescription: String,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val studio = LocalStudioColors.current
    val cleanUrl = remember(url) { sanitizeMediaUrl(url, asDirectImage = true) }

    if (cleanUrl.startsWith("data:image", ignoreCase = true) && cleanUrl.contains(",")) {
        val bitmap = remember(cleanUrl) {
            runCatching {
                val b64 = cleanUrl.substringAfter(",")
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        } else {
            Box(modifier = modifier.background(studio.cardAlt), contentAlignment = Alignment.Center) {
                Text("Inline image decode error", style = MaterialTheme.typography.labelSmall, color = studio.inkMuted)
            }
        }
        return
    }

    val isRemoteHttp = cleanUrl.startsWith("http://", true) || cleanUrl.startsWith("https://", true)
    var cachedFile by remember(cleanUrl) {
        mutableStateOf<File?>(
            if (isRemoteHttp) {
                val f = offlineImageCacheFile(context, cleanUrl)
                if (f.exists() && f.length() > 64L) f else null
            } else null
        )
    }

    LaunchedEffect(cleanUrl) {
        if (isRemoteHttp && cachedFile == null) {
            val downloaded = downloadAndCacheImageOffline(context, cleanUrl)
            if (downloaded != null) cachedFile = downloaded
        }
    }

    val request = remember(cleanUrl, cachedFile) {
        val dataSource: Any = cachedFile ?: cleanUrl
        ImageRequest.Builder(context)
            .data(dataSource)
            .addHeader("User-Agent", MOBILE_CHROME_UA)
            .addHeader("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
            .crossfade(true)
            .build()
    }

    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
        error = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(studio.cardAlt)
                    .clickable { openExternalUrl(context, cleanUrl) }
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = studio.primary, modifier = Modifier.size(20.dp))
                    Text("Tap to Open Image", fontFamily = JetBrainsMonoFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = studio.primary)
                }
            }
        }
    )
}

