package com.thivyanstudios.hark.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thivyanstudios.hark.data.transcription.TranscriptionRepository
import com.thivyanstudios.hark.data.transcription.local.TranscriptionEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data class Ready(val items: List<TranscriptionEntity>) : HistoryUiState
}

class HistoryViewModel(private val history: TranscriptionRepository) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = history.allTranscriptions
        .map { HistoryUiState.Ready(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState.Loading)

    fun delete(id: Long) { viewModelScope.launch { history.delete(id) } }
    fun deleteAll() { viewModelScope.launch { history.deleteAll() } }
}
