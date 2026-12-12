package com.kidslearningadventure.feature.rewards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.core.audio.AdventureAudioController
import com.kidslearningadventure.domain.model.Achievement
import com.kidslearningadventure.domain.model.AdventureOverview
import com.kidslearningadventure.domain.usecase.ObserveAdventureOverviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class RewardsUiState(
    val overview: AdventureOverview? = null,
    val isLoading: Boolean = true,
) {
    val isGrandTrophyUnlocked: Boolean
        get() {
            val data = overview ?: return false
            return data.totalLevelsCount > 0 && data.completedLevelsCount >= data.totalLevelsCount
        }
}

@HiltViewModel
class RewardsViewModel @Inject constructor(
    observeAdventureOverviewUseCase: ObserveAdventureOverviewUseCase,
    private val audioController: AdventureAudioController,
) : ViewModel() {

    val uiState: StateFlow<RewardsUiState> = observeAdventureOverviewUseCase()
        .map { overview ->
            RewardsUiState(
                overview = overview,
                isLoading = false,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RewardsUiState(),
        )

    fun onAchievementTapped(achievement: Achievement) {
        if (achievement.isUnlocked) {
            audioController.playCorrectSound()
            audioController.speak("You earned ${achievement.title}! ${achievement.description}")
        } else {
            audioController.playTapSound()
            audioController.speak("${achievement.title}. ${achievement.description}")
        }
    }

    fun onGrandTrophyTapped(isUnlocked: Boolean) {
        if (isUnlocked) {
            audioController.playCelebrationSound()
            audioController.speak("Hooray! You won the Grand Adventure Trophy by finishing all ten levels!")
        } else {
            audioController.playTapSound()
            audioController.speak("Complete all ten adventure levels to unlock the golden Grand Trophy!")
        }
    }
}
