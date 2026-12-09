package com.thivyanstudios.hark.presentation.transcribe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thivyanstudios.hark.data.preferences.UserPreferencesRepository
import com.thivyanstudios.hark.data.transcription.TranscriptionRepository
import com.thivyanstudios.hark.domain.model.CaptionStatus
import com.thivyanstudios.hark.domain.model.SoundEvent
import com.thivyanstudios.hark.service.AudioServiceManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TranscribeUiState {
    data object Loading : TranscribeUiState
    data class Ready(
        val isStreaming: Boolean = false,
        val transcription: String = "",
        val activeSoundEvents: List<SoundEvent> = emptyList(),
        val fontSize: Float = 22f,
        val captionStatus: CaptionStatus = CaptionStatus.Off,
    ) : TranscribeUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class TranscribeViewModel(
    private val serviceManager: AudioServiceManager,
    preferences: UserPreferencesRepository,
    private val history: TranscriptionRepository,
) : ViewModel() {

    private val service = serviceManager.service

    val uiState: StateFlow<TranscribeUiState> = combine(
        service.flatMapLatest { it?.isStreaming ?: flowOf(false) },
        service.flatMapLatest { it?.transcription ?: flowOf("") },
        service.flatMapLatest { it?.activeSoundEvents ?: flowOf(emptyList()) },
        preferences.userPreferencesFlow,
        service.flatMapLatest { it?.captionStatus ?: flowOf(CaptionStatus.Off) },
    ) { streaming, text, events, prefs, status ->
        TranscribeUiState.Ready(streaming, text, events, prefs.transcriptionFontSize, status)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TranscribeUiState.Loading)

    /** Keeps the current text in History, then clears the live transcript. */
    fun save() {
        val text = (uiState.value as? TranscribeUiState.Ready)?.transcription.orEmpty()
        if (text.isNotBlank()) viewModelScope.launch { history.insert(text) }
        serviceManager.service.value?.clearTranscription()
    }

    /** Throws the live transcript away without saving it (the screen asks first). */
    fun discard() {
        serviceManager.service.value?.clearTranscription()
    }
}
