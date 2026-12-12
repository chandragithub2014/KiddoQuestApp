package com.kidslearningadventure.core.common

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * High-level category for each of the ten adventure levels.
 */
enum class LevelCategory {
    ARCADE_GAME,
    EDUCATION,
    PUZZLE_HYBRID,
    RACING_GAME,
    EDUCATION_HYBRID,
}

/**
 * Defines how a level's score is evaluated against its configured threshold.
 */
enum class PassingRuleType {
    /** Score must be greater than or equal to passingThreshold (e.g., hits, correct answers, points). */
    MINIMUM_SCORE,

    /** Rank/position must be less than or equal to passingThreshold (e.g., Top 3 in racing). */
    MAX_FINISH_POSITION,
}

/**
 * Events emitted from dedicated game-rendering surfaces (LibGDX / SurfaceView / 3D)
 * back to Jetpack Compose screens and the shared Kotlin domain layer.
 */
sealed interface GameEngineEvent {
    data class ScoreUpdated(val levelNumber: Int, val currentScore: Int, val targetScore: Int) : GameEngineEvent
    data class SoundEffectRequested(val effectKey: String) : GameEngineEvent
    data class LevelFinished(
        val levelNumber: Int,
        val finalScore: Int,
        val maxScore: Int,
        val durationSeconds: Int,
        val finishPosition: Int? = null,
    ) : GameEngineEvent
}

/**
 * Lifecycle-safe event bridge connecting dedicated game-rendering layers with Compose ViewModels.
 */
@Singleton
class GameEventBridge @Inject constructor() {
    private val _events = MutableSharedFlow<GameEngineEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<GameEngineEvent> = _events.asSharedFlow()

    fun emit(event: GameEngineEvent) {
        _events.tryEmit(event)
    }
}
