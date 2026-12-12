package com.kidslearningadventure.core.audio

/**
 * Offline audio contract for reading questions/instructions aloud, replaying audio,
 * announcing feedback/scores, and playing child-friendly sound effects.
 */
interface AdventureAudioController {
    fun speak(text: String, flushQueue: Boolean = true)
    fun replayLastSpeech()
    fun stopSpeech()

    fun announceCorrect(customMessage: String? = null)
    fun announceIncorrect(correctAnswerHint: String? = null)
    fun announceScoreAndResult(
        passed: Boolean,
        score: Int,
        maxScore: Int,
        starsAwarded: Int,
        finishPosition: Int? = null,
    )

    fun playTapSound()
    fun playCorrectSound()
    fun playIncorrectSound()
    fun playPopSound()
    fun playCelebrationSound()

    fun onAppResumed()
    fun onAppPaused()

    fun release()
}
