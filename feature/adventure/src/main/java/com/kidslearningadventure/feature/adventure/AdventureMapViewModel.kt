package com.kidslearningadventure.feature.adventure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.domain.model.LevelStatus
import com.kidslearningadventure.domain.model.LevelSummary
import com.kidslearningadventure.domain.progression.LevelManager
import com.kidslearningadventure.domain.usecase.EnsureInitialDataUseCase
import com.kidslearningadventure.domain.usecase.ObserveAdventureOverviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AdventureMapUiState(
    val isLoading: Boolean = true,
    val levels: List<LevelSummary> = emptyList(),
    val currentPlayableLevel: Int = 1,
    val totalStarsEarned: Int = 0,
    val maxPossibleStars: Int = 33,
    val completedLevelsCount: Int = 0,
    val isAllLevelsCompleted: Boolean = false,
    val lockedBannerMessage: String? = null,
)

sealed interface AdventureMapEvent {
    data class OpenLevel(val levelNumber: Int) : AdventureMapEvent
}

@HiltViewModel
class AdventureMapViewModel @Inject constructor(
    private val ensureInitialDataUseCase: EnsureInitialDataUseCase,
    observeAdventureOverviewUseCase: ObserveAdventureOverviewUseCase,
    private val levelManager: LevelManager,
    private val audioController: AdventureAudioController,
) : ViewModel() {

    private val lockedMessageFlow = MutableStateFlow<String?>(null)
    private val _events = MutableSharedFlow<AdventureMapEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<AdventureMapEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            ensureInitialDataUseCase()
        }
    }

    val uiState: StateFlow<AdventureMapUiState> = combine(
        observeAdventureOverviewUseCase(),
        lockedMessageFlow,
    ) { overview, lockedMessage ->
        val allCompleted = overview.totalLevelsCount > 0 &&
            overview.completedLevelsCount >= overview.totalLevelsCount
        AdventureMapUiState(
            isLoading = false,
            levels = overview.levels,
            currentPlayableLevel = overview.currentPlayableLevel,
            totalStarsEarned = overview.totalStarsEarned,
            maxPossibleStars = overview.maxPossibleStars,
            completedLevelsCount = overview.completedLevelsCount,
            isAllLevelsCompleted = allCompleted,
            lockedBannerMessage = lockedMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AdventureMapUiState(),
    )

    fun onLevelSelected(level: LevelSummary) {
        viewModelScope.launch {
            val state = uiState.value
            val currentLevel = state.levels.firstOrNull { it.levelNumber == state.currentPlayableLevel }
            val currentLabel = currentLevel?.let { "Level ${it.levelNumber} (${it.title})" }
                ?: "Level ${state.currentPlayableLevel}"

            val allowed = levelManager.canAccessLevel(
                levelNumber = level.levelNumber,
                allowReplayEarlierCompleted = false,
            )

            if (!allowed) {
                audioController.playIncorrectSound()
                lockedMessageFlow.value = if (level.status == LevelStatus.COMPLETED && !state.isAllLevelsCompleted) {
                    val totalLevels = state.levels.size.coerceAtLeast(LevelManager.TOTAL_LEVELS)
                    "Complete $currentLabel first! Earlier levels open for replay once all $totalLevels levels are finished."
                } else {
                    "Complete $currentLabel first to unlock Level ${level.levelNumber}!"
                }
            } else {
                lockedMessageFlow.value = null
                _events.emit(AdventureMapEvent.OpenLevel(level.levelNumber))
            }
        }
    }

    fun dismissLockedMessage() {
        lockedMessageFlow.value = null
    }
}
