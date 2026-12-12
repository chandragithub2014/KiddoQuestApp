package com.kidslearningadventure.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kidslearningadventure.domain.model.AdventureOverview
import com.kidslearningadventure.domain.usecase.EnsureInitialDataUseCase
import com.kidslearningadventure.domain.usecase.ObserveAdventureOverviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val ensureInitialDataUseCase: EnsureInitialDataUseCase,
) : ViewModel() {

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    init {
        viewModelScope.launch {
            ensureInitialDataUseCase()
            delay(1500L)
            _isReady.value = true
        }
    }
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val overview: AdventureOverview? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val ensureInitialDataUseCase: EnsureInitialDataUseCase,
    observeAdventureOverviewUseCase: ObserveAdventureOverviewUseCase,
) : ViewModel() {

    init {
        viewModelScope.launch {
            ensureInitialDataUseCase()
        }
    }

    val uiState: StateFlow<HomeUiState> = observeAdventureOverviewUseCase()
        .map { overview ->
            HomeUiState(
                isLoading = false,
                overview = overview,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HomeUiState(),
        )
}
