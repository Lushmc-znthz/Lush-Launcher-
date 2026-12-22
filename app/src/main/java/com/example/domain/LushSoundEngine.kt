package com.example.domain

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.local.LushSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes original crystalline & sakura chime audio effects with zero external/copyrighted files.
 */
class LushSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var settings: LushSettings = LushSettings()

    fun updateSettings(next: LushSettings) {
        settings = next
    }

    fun playStartupChime() {
        if (settings.masterMute || !settings.startupSoundEnabled) return
        playNotes(
            freqs = listOf(523.25, 659.25, 783.99, 1046.50),
            noteMs = 150,
            overlapMs = 70,
            volume = settings.masterVolume * 0.42f
        )
    }

    fun playClick() {
        if (settings.masterMute || !settings.uiClickSoundEnabled) return
        playNotes(freqs = listOf(880.0), noteMs = 42, overlapMs = 0, volume = settings.masterVolume * 0.18f)
    }

    fun playNavigate() {
        if (settings.masterMute || !settings.navSoundEnabled) return
        playNotes(freqs = listOf(622.25, 783.99), noteMs = 48, overlapMs = 20, volume = settings.masterVolume * 0.16f)
    }

    fun playDownloadComplete() {
        if (settings.masterMute || !settings.downloadCompleteSoundEnabled) return
        playNotes(
            freqs = listOf(587.33, 880.0, 1174.66),
            noteMs = 120,
            overlapMs = 40,
            volume = settings.masterVolume * 0.3f
        )
    }

    fun playLaunch() {
        if (settings.masterMute || !settings.launchSoundEnabled) return
        playNotes(
            freqs = listOf(392.0, 523.25, 659.25, 1046.50, 1318.51),
            noteMs = 140,
            overlapMs = 55,
            volume = settings.masterVolume * 0.36f
        )
    }

    fun playError() {
        if (settings.masterMute) return
        playNotes(freqs = listOf(293.66, 220.0), noteMs = 110, overlapMs = 25, volume = settings.masterVolume * 0.25f)
    }

    private fun playNotes(freqs: List<Double>, noteMs: Int, overlapMs: Int, volume: Float) {
        if (volume <= 0.01f) return
        scope.launch {
            runCatching {
                val sampleRate = 24000
                val stepMs = (noteMs - overlapMs).coerceAtLeast(18)
                val totalMs = stepMs * freqs.size + overlapMs + 60
                val totalSamples = (sampleRate * totalMs) / 1000
                val buffer = ShortArray(totalSamples)

                freqs.forEachIndexed { idx, freq ->
                    val startSample = (sampleRate * idx * stepMs) / 1000
                    val lenSamples = (sampleRate * (noteMs + 60)) / 1000
                    for (i in 0 until lenSamples) {
                        val pos = startSample + i
                        if (pos >= totalSamples) break
                        val t = i.toDouble() / sampleRate
                        val attack = (i.toDouble() / (sampleRate * 0.008)).coerceIn(0.0, 1.0)
                        val decay = exp(-t * 9.0)
                        val harmonic = sin(2.0 * PI * freq * t) + 0.22 * sin(4.0 * PI * freq * t)
                        val sample = (harmonic * attack * decay * volume * 14000.0).toInt()
                        val mixed = (buffer[pos] + sample).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[pos] = mixed.toShort()
                    }
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(buffer.size * 2)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                Thread.sleep(totalMs.toLong() + 120L)
                track.release()
            }
        }
    }
}
