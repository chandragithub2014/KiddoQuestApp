package com.kidslearningadventure.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pure offline PCM audio synthesizer using Android AudioTrack.
 * Generates cheerful kid-friendly sound effects and audio fallback cues with zero
 * network dependency and zero risk of missing external audio files.
 */
class OfflineSoundSynthesizer(
    ioDispatcher: CoroutineDispatcher,
) {
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    fun playTap(volume: Float) {
        playSequence(
            notes = listOf(Note(frequencyHz = 620.0, durationMs = 45)),
            volume = volume * 0.55f,
        )
    }

    fun playPop(volume: Float) {
        playSequence(
            notes = listOf(
                Note(frequencyHz = 420.0, durationMs = 35),
                Note(frequencyHz = 780.0, durationMs = 55),
            ),
            volume = volume * 0.7f,
        )
    }

    fun playCorrectChime(volume: Float) {
        playSequence(
            notes = listOf(
                Note(frequencyHz = 523.25, durationMs = 95),  // C5
                Note(frequencyHz = 659.25, durationMs = 95),  // E5
                Note(frequencyHz = 783.99, durationMs = 150), // G5
            ),
            volume = volume * 0.75f,
        )
    }

    fun playIncorrectCue(volume: Float) {
        playSequence(
            notes = listOf(
                Note(frequencyHz = 349.23, durationMs = 110), // F4
                Note(frequencyHz = 293.66, durationMs = 160), // D4
            ),
            volume = volume * 0.65f,
        )
    }

    fun playCelebrationFanfare(volume: Float) {
        playSequence(
            notes = listOf(
                Note(frequencyHz = 523.25, durationMs = 100),  // C5
                Note(frequencyHz = 659.25, durationMs = 100),  // E5
                Note(frequencyHz = 783.99, durationMs = 100),  // G5
                Note(frequencyHz = 1046.50, durationMs = 240), // C6
            ),
            volume = volume * 0.8f,
        )
    }

    fun playVoiceFallbackCue(volume: Float) {
        playSequence(
            notes = listOf(
                Note(frequencyHz = 440.0, durationMs = 70),
                Note(frequencyHz = 554.37, durationMs = 90),
            ),
            volume = volume * 0.5f,
        )
    }

    private fun playSequence(notes: List<Note>, volume: Float) {
        val clampedVolume = volume.coerceIn(0f, 1f)
        if (clampedVolume <= 0.01f) return

        scope.launch {
            runCatching {
                val sampleRate = 22_050
                val totalSamples = notes.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@runCatching

                val pcm = ShortArray(totalSamples)
                var offset = 0
                for (note in notes) {
                    val count = (sampleRate * note.durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate.toDouble()
                        // Smooth attack/decay envelope so tones sound soft and warm
                        val progress = i.toDouble() / count.toDouble()
                        val envelope = when {
                            progress < 0.08 -> progress / 0.08
                            progress > 0.75 -> (1.0 - progress) / 0.25
                            else -> 1.0
                        }.coerceIn(0.0, 1.0)

                        val wave = sin(2.0 * PI * note.frequencyHz * t) * 0.8 +
                            sin(4.0 * PI * note.frequencyHz * t) * 0.2
                        val sample = (wave * envelope * clampedVolume * Short.MAX_VALUE * 0.65)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[offset + i] = sample.toShort()
                    }
                    offset += count
                }

                val bufferSizeBytes = maxOf(
                    pcm.size * 2,
                    AudioTrack.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                    ),
                )

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferSizeBytes)
                    .build()

                try {
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    val sleepMs = notes.sumOf { it.durationMs }.toLong() + 40L
                    Thread.sleep(sleepMs)
                } finally {
                    runCatching { track.stop() }
                    track.release()
                }
            }
        }
    }

    private data class Note(
        val frequencyHz: Double,
        val durationMs: Int,
    )
}
