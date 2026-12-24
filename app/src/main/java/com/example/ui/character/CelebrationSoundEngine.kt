package com.example.ui.character

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, zero-permission PCM synthesizer that plays joyful celebratory marimba/bell music
 * when the user hits their daily hydration goal, with instant stop/mute support.
 */
object CelebrationSoundEngine {

    private const val SAMPLE_RATE = 22050
    private val soundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null
    @Volatile
    private var activeTrack: AudioTrack? = null

    private data class MelodyNote(
        val freqHz: Double,
        val startSec: Double,
        val durationSec: Double,
        val gain: Double = 0.28
    )

    // Triumphant upbeat daily-goal fanfare melody!
    private val goalFanfareMelody = listOf(
        MelodyNote(523.25, 0.00, 0.16, 0.26), // C5
        MelodyNote(659.25, 0.11, 0.16, 0.28), // E5
        MelodyNote(783.99, 0.22, 0.16, 0.30), // G5
        MelodyNote(1046.50, 0.33, 0.24, 0.32), // C6
        MelodyNote(880.00, 0.50, 0.16, 0.26), // A5
        MelodyNote(987.77, 0.61, 0.16, 0.28), // B5
        MelodyNote(1046.50, 0.74, 0.48, 0.34), // C6
        MelodyNote(1318.51, 0.74, 0.48, 0.22), // E6
        MelodyNote(1567.98, 0.94, 0.56, 0.28), // G6
        MelodyNote(1046.50, 0.94, 0.56, 0.22), // C6
        MelodyNote(2093.00, 1.18, 0.65, 0.24)  // C7 shimmer!
    )

    fun playGoalCelebrationMusic() {
        stop()
        activeJob = soundScope.launch {
            val pcm = synthesizeNotes(goalFanfareMelody, totalSeconds = 1.95)
            playPcm(pcm)
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        val track = activeTrack
        activeTrack = null
        try {
            track?.pause()
            track?.flush()
            track?.stop()
            track?.release()
        } catch (_: Exception) {
        }
    }

    private fun synthesizeNotes(notes: List<MelodyNote>, totalSeconds: Double): ShortArray {
        val totalSamples = (SAMPLE_RATE * totalSeconds).toInt()
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startIdx = (note.startSec * SAMPLE_RATE).toInt().coerceIn(0, totalSamples - 1)
            val durSamples = (note.durationSec * SAMPLE_RATE).toInt()
            val endIdx = (startIdx + durSamples).coerceAtMost(totalSamples)
            val attackSamples = (0.008 * SAMPLE_RATE).toInt().coerceAtLeast(1)

            for (i in startIdx until endIdx) {
                val localIdx = i - startIdx
                val t = localIdx.toDouble() / SAMPLE_RATE.toDouble()
                val attack = if (localIdx < attackSamples) {
                    localIdx.toDouble() / attackSamples.toDouble()
                } else {
                    1.0
                }
                val decay = exp(-5.0 * t / note.durationSec.coerceAtLeast(0.1))
                val envelope = attack * decay
                val fundamental = sin(2.0 * PI * note.freqHz * t)
                val secondHarmonic = 0.32 * sin(2.0 * PI * (note.freqHz * 2.0) * t) * exp(-9.0 * t)
                val thirdHarmonic = 0.12 * sin(2.0 * PI * (note.freqHz * 3.0) * t) * exp(-14.0 * t)
                mix[i] += (fundamental + secondHarmonic + thirdHarmonic) * note.gain * envelope
            }
        }

        val pcm = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val clamped = mix[i].coerceIn(-0.95, 0.95)
            pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    private fun playPcm(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            val bufferSizeBytes = pcm.size * 2
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bufferSizeBytes)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return
            }

            activeTrack = track
            track.write(pcm, 0, pcm.size)
            track.play()

            val durationMs = ((pcm.size.toDouble() / SAMPLE_RATE.toDouble()) * 1000.0).toLong() + 120L
            Thread.sleep(durationMs)
        } catch (_: Exception) {
            // Gracefully ignore interruptions or audio focus issues
        } finally {
            if (activeTrack === track) {
                activeTrack = null
            }
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }
}
