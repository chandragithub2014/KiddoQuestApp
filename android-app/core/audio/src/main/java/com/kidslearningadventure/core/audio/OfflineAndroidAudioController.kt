package com.kidslearningadventure.core.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import com.kidslearningadventure.core.common.IoDispatcher
import com.kidslearningadventure.domain.model.AppSettings
import com.kidslearningadventure.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first Android TextToSpeech + PCM sound effect controller.
 * Automatically prefers offline TTS voices and falls back to synthesized chimes if
 * TTS voice packs are not yet installed on the device.
 */
@Singleton
class OfflineAndroidAudioController @Inject constructor(
    @ApplicationContext context: Context,
    settingsRepository: SettingsRepository,
    @IoDispatcher ioDispatcher: CoroutineDispatcher,
) : AdventureAudioController {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val synthesizer = OfflineSoundSynthesizer(ioDispatcher)
    private val backgroundMusicPlayer = OfflineBackgroundMusicPlayer()
    private val currentSettings = MutableStateFlow(AppSettings())

    @Volatile
    private var isTtsReady = false

    @Volatile
    private var lastSpokenText: String? = null

    @Volatile
    private var pendingUtterance: String? = null

    private var tts: TextToSpeech? = null

    init {
        scope.launch {
            settingsRepository.observeSettings().collect { settings ->
                currentSettings.value = settings
                backgroundMusicPlayer.updateSettings(
                    musicEnabled = settings.isMusicEnabled,
                    musicVolume = settings.musicVolume,
                )
                if (!settings.isVoiceEnabled) {
                    stopSpeech()
                }
            }
        }

        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureOfflineVoice()
                isTtsReady = true
                pendingUtterance?.let { queued ->
                    pendingUtterance = null
                    speak(queued, flushQueue = true)
                }
            } else {
                isTtsReady = false
            }
        }
    }

    private fun configureOfflineVoice() {
        val engine = tts ?: return
        engine.language = Locale.US
        engine.setSpeechRate(0.90f)
        engine.setPitch(1.06f)

        // Strictly prefer an offline English voice so audio works without internet
        runCatching {
            val offlineEnglishVoice = engine.voices
                ?.filter { voice ->
                    !voice.isNetworkConnectionRequired &&
                        voice.locale.language.equals(Locale.ENGLISH.language, ignoreCase = true)
                }
                ?.sortedByDescending { it.locale == Locale.US }
                ?.firstOrNull()

            if (offlineEnglishVoice != null) {
                engine.voice = offlineEnglishVoice
            }
        }
    }

    override fun speak(text: String, flushQueue: Boolean) {
        if (text.isBlank()) return
        lastSpokenText = text

        val settings = currentSettings.value
        if (!settings.isVoiceEnabled) return

        val engine = tts
        if (engine != null && isTtsReady) {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, settings.sfxVolume.coerceIn(0.3f, 1f))
            }
            val queueMode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val result = engine.speak(text, queueMode, params, UUID.randomUUID().toString())
            if (result == TextToSpeech.ERROR && settings.isSfxEnabled) {
                synthesizer.playVoiceFallbackCue(settings.sfxVolume)
            }
        } else {
            pendingUtterance = text
            if (settings.isSfxEnabled) {
                synthesizer.playVoiceFallbackCue(settings.sfxVolume)
            }
        }
    }

    override fun replayLastSpeech() {
        val text = lastSpokenText ?: return
        speak(text, flushQueue = true)
    }

    override fun stopSpeech() {
        runCatching { tts?.stop() }
    }

    override fun announceCorrect(customMessage: String?) {
        playCorrectSound()
        val phrase = customMessage ?: POSITIVE_PHRASES.random()
        speak(phrase, flushQueue = true)
    }

    override fun announceIncorrect(correctAnswerHint: String?) {
        playIncorrectSound()
        val phrase = if (!correctAnswerHint.isNullOrBlank()) {
            "Good try! The right answer is $correctAnswerHint."
        } else {
            "Good try! Let's try the next one."
        }
        speak(phrase, flushQueue = true)
    }

    override fun announceScoreAndResult(
        passed: Boolean,
        score: Int,
        maxScore: Int,
        starsAwarded: Int,
        finishPosition: Int?,
    ) {
        if (passed) {
            playCelebrationSound()
            val message = if (finishPosition != null && finishPosition > 0) {
                "Awesome job! You finished number $finishPosition and earned $starsAwarded stars!"
            } else {
                "Awesome job! You scored $score out of $maxScore and earned $starsAwarded stars!"
            }
            speak(message, flushQueue = true)
        } else {
            playIncorrectSound()
            val message = if (finishPosition != null && finishPosition > 0) {
                "Nice try! You finished number $finishPosition. Let's race again!"
            } else {
                "Nice try! You scored $score out of $maxScore. Let's try again!"
            }
            speak(message, flushQueue = true)
        }
    }

    override fun playTapSound() {
        val settings = currentSettings.value
        if (settings.isSfxEnabled) {
            synthesizer.playTap(settings.sfxVolume)
        }
    }

    override fun playCorrectSound() {
        val settings = currentSettings.value
        if (settings.isSfxEnabled) {
            synthesizer.playCorrectChime(settings.sfxVolume)
        }
    }

    override fun playIncorrectSound() {
        val settings = currentSettings.value
        if (settings.isSfxEnabled) {
            synthesizer.playIncorrectCue(settings.sfxVolume)
        }
    }

    override fun playPopSound() {
        val settings = currentSettings.value
        if (settings.isSfxEnabled) {
            synthesizer.playPop(settings.sfxVolume)
        }
    }

    override fun playCelebrationSound() {
        val settings = currentSettings.value
        if (settings.isSfxEnabled) {
            synthesizer.playCelebrationFanfare(settings.sfxVolume)
        }
    }

    override fun onAppResumed() {
        backgroundMusicPlayer.onAppResumed()
    }

    override fun onAppPaused() {
        backgroundMusicPlayer.onAppPaused()
        stopSpeech()
    }

    override fun release() {
        backgroundMusicPlayer.release()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isTtsReady = false
    }

    companion object {
        private val POSITIVE_PHRASES = listOf(
            "Great job!",
            "Awesome!",
            "You got it!",
            "Super star!",
            "Well done!",
        )
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AudioModule {

    @Binds
    @Singleton
    abstract fun bindAdventureAudioController(
        impl: OfflineAndroidAudioController,
    ): AdventureAudioController
}
