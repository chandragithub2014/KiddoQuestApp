package com.kidslearningadventure.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.domain.model.AppSettings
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
    private val recordPlaytimeTickUseCase: RecordPlaytimeTickUseCase,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = observeSettingsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppSettings(),
        )

    fun recordForegroundPlaytime(seconds: Long) {
        viewModelScope.launch {
            recordPlaytimeTickUseCase(seconds)
        }
    }
}
