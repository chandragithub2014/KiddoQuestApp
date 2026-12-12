package com.kidslearningadventure.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pure offline looping background melody synthesizer using Android AudioTrack MODE_STATIC.
 * Plays a gentle, cheerful pentatonic music-box loop that honors Parent Settings music
 * toggle, music volume, and Android lifecycle pause/resume.
 */
class OfflineBackgroundMusicPlayer {

    private var track: AudioTrack? = null
    private var isEnabled: Boolean = true
    private var isLifecyclePaused: Boolean = false
    private var volume: Float = 0.7f

    @Synchronized
    fun updateSettings(musicEnabled: Boolean, musicVolume: Float) {
        isEnabled = musicEnabled
        volume = musicVolume.coerceIn(0f, 1f)
        applyPlaybackState()
    }

    @Synchronized
    fun onAppResumed() {
        isLifecyclePaused = false
        applyPlaybackState()
    }

    @Synchronized
    fun onAppPaused() {
        isLifecyclePaused = true
        runCatching { track?.pause() }
    }

    @Synchronized
    fun release() {
        runCatching {
            track?.stop()
            track?.release()
        }
        track = null
    }

    private fun applyPlaybackState() {
        if (!isEnabled || volume <= 0.01f || isLifecyclePaused) {
            runCatching { track?.pause() }
            return
        }

        runCatching {
            val activeTrack = track ?: createLoopingTrack().also { track = it }
            activeTrack?.let { audioTrack ->
                val gain = (volume * 0.28f).coerceIn(0f, 1f)
                audioTrack.setVolume(gain)
                if (audioTrack.playState != AudioTrack.PLAYSTATE_PLAYING) {
                    audioTrack.play()
                }
            }
        }
    }

    private fun createLoopingTrack(): AudioTrack? {
        val sampleRate = 22_050
        // Gentle 8-beat C-major pentatonic music-box melody (~3.2 seconds seamless loop)
        val melodyHz = doubleArrayOf(
            523.25, // C5
            659.25, // E5
            783.99, // G5
            659.25, // E5
            587.33, // D5
            659.25, // E5
            523.25, // C5
            392.00, // G4
        )
        val samplesPerNote = (sampleRate * 400) / 1000
        val totalSamples = samplesPerNote * melodyHz.size
        val pcm = ShortArray(totalSamples)

        for (noteIdx in melodyHz.indices) {
            val freq = melodyHz[noteIdx]
            val baseOffset = noteIdx * samplesPerNote
            for (i in 0 until samplesPerNote) {
                val t = i.toDouble() / sampleRate.toDouble()
                val progress = i.toDouble() / samplesPerNote.toDouble()
                val envelope = when {
                    progress < 0.08 -> progress / 0.08
                    else -> (1.0 - progress) * (1.0 - progress)
                }.coerceIn(0.0, 1.0)
                val tone = sin(2.0 * PI * freq * t) * 0.75 + sin(2.0 * PI * (freq * 0.5) * t) * 0.25
                val sample = (tone * envelope * Short.MAX_VALUE * 0.35)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[baseOffset + i] = sample.toShort()
            }
        }

        val byteCount = pcm.size * 2
        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
            .setBufferSizeInBytes(byteCount)
            .build()

        audioTrack.write(pcm, 0, pcm.size)
        audioTrack.setLoopPoints(0, totalSamples, -1)
        return audioTrack
    }
}
