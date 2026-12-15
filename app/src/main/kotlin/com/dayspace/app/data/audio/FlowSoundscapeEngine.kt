package com.dayspace.app.data.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class FlowSoundMode(
    val labelVi: String,
    val labelEn: String,
    val shortBadge: String
) {
    OFF("Tắt âm", "Mute", ""),
    BROWN_NOISE("Nhiễu nâu", "Brown", "Brown"),
    GENTLE_RAIN("Mưa đêm", "Rain", "Rain"),
    CALM_OCEAN("Sóng tĩnh", "Ocean", "Ocean")
}

/**
 * Pure Kotlin procedural ambient soundscape engine powered by Android AudioTrack.
 * Uses Dispatchers.IO and a Mutex so rapid mode switches never create overlapping AudioTracks.
 */
class FlowSoundscapeEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val audioMutex = Mutex()
    private var playJob: Job? = null

    @Volatile
    private var currentMode: FlowSoundMode = FlowSoundMode.OFF

    @Volatile
    private var activeTrack: AudioTrack? = null

    fun setMode(mode: FlowSoundMode) {
        if (currentMode == mode && playJob?.isActive == true) return
        currentMode = mode
        playJob?.cancel()
        playJob = null
        // Unblock any pending AudioTrack.write immediately
        runCatching {
            activeTrack?.pause()
            activeTrack?.flush()
            activeTrack?.stop()
        }
        if (mode == FlowSoundMode.OFF) return

        playJob = scope.launch {
            runProceduralLoop(mode)
        }
    }

    fun stop() {
        currentMode = FlowSoundMode.OFF
        playJob?.cancel()
        playJob = null
        runCatching {
            activeTrack?.pause()
            activeTrack?.flush()
            activeTrack?.stop()
        }
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private suspend fun CoroutineScope.runProceduralLoop(mode: FlowSoundMode) {
        audioMutex.withLock {
            if (!isActive || currentMode != mode) return@withLock
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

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
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@withLock

            activeTrack = track
            val chunkSize = 1024
            val pcm = ShortArray(chunkSize)
            val rng = Random(System.nanoTime())
            var brownState = 0.0
            var lowPass = 0.0
            var oceanPhase = 0.0
            var dropEnvelope = 0.0

            try {
                track.play()
                while (isActive && currentMode == mode) {
                    for (i in 0 until chunkSize) {
                        val white = rng.nextDouble(-1.0, 1.0)
                        val sample = when (mode) {
                            FlowSoundMode.OFF -> 0.0
                            FlowSoundMode.BROWN_NOISE -> {
                                brownState = (brownState + (0.025 * white)) / 1.022
                                (brownState * 3.1).coerceIn(-0.8, 0.8) * 0.22
                            }
                            FlowSoundMode.GENTLE_RAIN -> {
                                lowPass = (lowPass * 0.86) + (white * 0.14)
                                if (rng.nextInt(900) == 0) dropEnvelope = 0.45
                                dropEnvelope *= 0.992
                                val patter = (lowPass * 1.9 + white * 0.10 + dropEnvelope * white * 0.5)
                                patter.coerceIn(-0.8, 0.8) * 0.20
                            }
                            FlowSoundMode.CALM_OCEAN -> {
                                brownState = (brownState + (0.028 * white)) / 1.024
                                oceanPhase += (2.0 * PI) / (sampleRate * 8.5)
                                if (oceanPhase > 2.0 * PI) oceanPhase -= 2.0 * PI
                                val swell = 0.45 + 0.55 * (0.5 + 0.5 * sin(oceanPhase))
                                (brownState * 3.0 * swell).coerceIn(-0.8, 0.8) * 0.24
                            }
                        }
                        pcm[i] = (sample * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                    val written = track.write(pcm, 0, chunkSize)
                    if (written < 0) break
                }
            } finally {
                activeTrack = null
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                    track.release()
                }
            }
        }
    }
}
