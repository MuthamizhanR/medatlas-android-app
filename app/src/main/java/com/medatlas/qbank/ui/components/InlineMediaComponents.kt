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
import kotlinx.coroutines.delay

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
    val audios = LinkedHashSet<String>(storedAudioUrls)
    val videos = LinkedHashSet<String>(storedVideoUrls)

    for (m in legacyAudioLineRegex.findAll(explanation)) {
        for (u in inlineUrlRegex.findAll(m.groupValues[1])) audios += u.value.trim()
    }
    for (m in legacyVideoLineRegex.findAll(explanation)) {
        for (u in inlineUrlRegex.findAll(m.groupValues[1])) videos += u.value.trim()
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

fun openExternalUrl(context: Context, url: String) {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return
    val normalized = when {
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("content://", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true) -> trimmed
        trimmed.startsWith("//") -> "https:$trimmed"
        else -> "https://$trimmed"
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

private fun formatMillis(ms: Long): String {
    val sec = (ms / 1000L).coerceAtLeast(0L)
    val m = sec / 60L
    val s = sec % 60L
    return "%02d:%02d".format(m, s)
}

/**
 * Native Media3 ExoPlayer inline audio explanation bar with Play/Pause, live scrubber,
 * playback speed cycling (1x / 1.25x / 1.5x / 2x), and External Open fallback.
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
    var isPlaying by remember(url) { mutableStateOf(false) }
    var positionMs by remember(url) { mutableLongStateOf(0L) }
    var durationMs by remember(url) { mutableLongStateOf(0L) }
    var speed by remember(url) { mutableFloatStateOf(1.0f) }
    var prepared by remember(url) { mutableStateOf(false) }

    val exoPlayer = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        durationMs = duration.coerceAtLeast(0L)
                    } else if (playbackState == Player.STATE_ENDED) {
                        seekTo(0L)
                        pause()
                    }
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
                            if (!prepared) {
                                exoPlayer.prepare()
                                prepared = true
                            }
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (isPlaying) "Pause audio" else "Play audio",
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
                        text = "${formatMillis(positionMs)} / ${if (durationMs > 0) formatMillis(durationMs) else "--:--"}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = studio.inkMuted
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
                    onClick = { openExternalUrl(context, url) },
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
                    text = url.removePrefix("https://").removePrefix("http://").take(48),
                    style = MaterialTheme.typography.labelSmall,
                    color = studio.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onPlayInApp != null) {
                Button(
                    onClick = { onPlayInApp(url) },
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
                onClick = { openExternalUrl(context, url) },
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

/**
 * Resilient clinical image loader supporting:
 * 1) Inline data:image/...;base64,... decoded natively to Bitmap
 * 2) Remote http/https URLs with mobile Chrome User-Agent header (prevents CDN 403 blocks)
 * 3) Local file:// and content:// URIs
 * 4) Explicit "Open Link" external browser fallback on load failure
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
    val trimmed = url.trim()

    if (trimmed.startsWith("data:image", ignoreCase = true) && trimmed.contains(",")) {
        val bitmap = remember(trimmed) {
            runCatching {
                val b64 = trimmed.substringAfter(",")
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

    val normalizedUrl = remember(trimmed) {
        when {
            trimmed.startsWith("http://", true) ||
                trimmed.startsWith("https://", true) ||
                trimmed.startsWith("file://", true) ||
                trimmed.startsWith("content://", true) -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> trimmed
        }
    }

    val request = remember(normalizedUrl) {
        ImageRequest.Builder(context)
            .data(normalizedUrl)
            .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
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
                    .clickable { openExternalUrl(context, normalizedUrl) }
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

