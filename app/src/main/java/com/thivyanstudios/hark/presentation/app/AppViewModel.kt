package com.thivyanstudios.hark.presentation.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thivyanstudios.hark.audio.AudioEngine
import com.thivyanstudios.hark.core.UserMessages
import com.thivyanstudios.hark.core.log.HarkLog
import com.thivyanstudios.hark.data.preferences.UserPreferencesRepository
import com.thivyanstudios.hark.data.whisper.WhisperModelManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

sealed interface AppUiState {
    data object Loading : AppUiState
    data class Ready(
        val keepScreenOn: Boolean,
        val hapticFeedbackEnabled: Boolean,
        /** Transcribe + History tabs: a model is downloaded AND the user has not hidden them. */
        val showTranscriptionTabs: Boolean,
    ) : AppUiState
}

/** App-wide state: window flags, which tabs exist, and the snackbar queue. */
class AppViewModel(
    preferences: UserPreferencesRepository,
    whisperModels: WhisperModelManager,
    audioEngine: AudioEngine,
    userMessages: UserMessages,
) : ViewModel() {

    val uiState: StateFlow<AppUiState> = combine(
        preferences.userPreferencesFlow,
        whisperModels.modelStoreUpdateTrigger,
    ) { prefs, _ ->
        AppUiState.Ready(
            keepScreenOn = prefs.keepScreenOn,
            hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
            showTranscriptionTabs = prefs.showTranscription && whisperModels.anyModelDownloaded(),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState.Loading)

    val messages: Flow<String> = merge(audioEngine.errorEvents, userMessages.messages)
        .onEach { HarkLog.w("AppViewModel", "User message: $it") }
}
