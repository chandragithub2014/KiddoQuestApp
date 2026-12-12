package com.kidslearningadventure.feature.adventure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val maxPossibleStars: Int = 30,
    val completedLevelsCount: Int = 0,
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
        AdventureMapUiState(
            isLoading = false,
            levels = overview.levels,
            currentPlayableLevel = overview.currentPlayableLevel,
            totalStarsEarned = overview.totalStarsEarned,
            maxPossibleStars = overview.maxPossibleStars,
            completedLevelsCount = overview.completedLevelsCount,
            lockedBannerMessage = lockedMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AdventureMapUiState(),
    )

    fun onLevelSelected(level: LevelSummary) {
        viewModelScope.launch {
            if (level.status == LevelStatus.LOCKED || !levelManager.canAccessLevel(level.levelNumber)) {
                val previousLevel = (level.levelNumber - 1).coerceAtLeast(1)
                lockedMessageFlow.value = "Finish Level $previousLevel to unlock Level ${level.levelNumber}!"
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
