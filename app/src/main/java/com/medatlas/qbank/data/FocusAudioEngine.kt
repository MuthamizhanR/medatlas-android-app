package com.medatlas.qbank.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AmbientSoundMode(val label: String) {
    OFF("Silent"),
    RAIN("Rain"),
    BROWN("Brown Noise")
}

class FocusAudioEngine(private val scope: CoroutineScope) {
    private var playJob: Job? = null

    fun setMode(mode: AmbientSoundMode) {
        stop()
        if (mode == AmbientSoundMode.OFF) return
        playJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            try {
                val samples = ShortArray(minBuf / 2)
                var lastOut = 0.0
                track.play()
                while (isActive) {
                    for (i in samples.indices) {
                        val white = Random.nextDouble() * 2.0 - 1.0
                        val sample = if (mode == AmbientSoundMode.BROWN) {
                            lastOut = (lastOut + 0.02 * white) / 1.02
                            (lastOut * 2.6).coerceIn(-0.9, 0.9)
                        } else {
                            lastOut = lastOut * 0.72 + white * 0.28
                            (lastOut * 0.55).coerceIn(-0.9, 0.9)
                        }
                        samples[i] = (sample * 4500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    track.write(samples, 0, samples.size)
                }
            } catch (_: Exception) {
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
    }
}
