package com.kidslearningadventure.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.domain.model.AdventureOverview
import com.kidslearningadventure.domain.model.AppSettings
import com.kidslearningadventure.domain.usecase.ObserveAdventureOverviewUseCase
import com.kidslearningadventure.domain.usecase.ObserveSettingsUseCase
import com.kidslearningadventure.domain.usecase.RecordPlaytimeTickUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainAppViewModel @Inject constructor(
    observeSettingsUseCase: ObserveSettingsUseCase,
    observeAdventureOverviewUseCase: ObserveAdventureOverviewUseCase,
    private val recordPlaytimeTickUseCase: RecordPlaytimeTickUseCase,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = observeSettingsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppSettings(),
        )

    val overview: StateFlow<AdventureOverview?> = observeAdventureOverviewUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    fun canOpenLevel(levelNumber: Int): Boolean {
        val currentOverview = overview.value ?: return levelNumber == 1
        val allCompleted = currentOverview.totalLevelsCount > 0 &&
            currentOverview.completedLevelsCount >= currentOverview.totalLevelsCount
        if (allCompleted) return levelNumber in 1..currentOverview.totalLevelsCount
        return levelNumber == currentOverview.currentPlayableLevel
    }

    fun recordForegroundPlaytime(seconds: Long) {
        viewModelScope.launch {
            recordPlaytimeTickUseCase(seconds)
        }
    }
}
