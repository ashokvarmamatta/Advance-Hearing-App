package com.thivyanstudios.hark.presentation.settings

import com.thivyanstudios.hark.audio.AudioDeviceOption
import com.thivyanstudios.hark.core.Constants
import com.thivyanstudios.hark.data.whisper.WhisperModel

sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    data class Ready(
        val versionName: String = "",
        val hapticFeedbackEnabled: Boolean = false,
        val keepScreenOn: Boolean = false,
        val disableHearingAidPriority: Boolean = false,
        val bypassBluetoothChecks: Boolean = false,
        val transcriptModeEnabled: Boolean = false,
        val showTranscription: Boolean = true,
        val allowBackground: Boolean = true,
        val useBuiltInMicOnly: Boolean = true,
        val inputDeviceOptions: List<AudioDeviceOption> = emptyList(),
        val outputDeviceOptions: List<AudioDeviceOption> = emptyList(),
        val selectedInputDeviceId: Int = -1,
        val selectedOutputDeviceId: Int = -1,
        // Whisper
        val whisperThreads: Int = 4,
        val whisperLanguage: String = "en",
        val whisperTranslate: Boolean = false,
        val silenceThreshold: Float = 0.005f,
        val transcriptionFontSize: Float = 22f,
        val selectedModelId: String = Constants.Preferences.DEFAULT_MODEL_ID,
        val availableModels: List<WhisperModel> = emptyList(),
        val downloadedModelIds: Set<String> = emptySet(),
        val downloadProgress: Map<String, Float> = emptyMap(),
        val isDeveloperOptionsEnabled: Boolean = false,
    ) : SettingsUiState
}

/** Everything the Settings screen can ask for. The ViewModel implements it; previews pass a no-op. */
interface SettingsActions {
    fun setHapticFeedbackEnabled(isEnabled: Boolean)
    fun setKeepScreenOn(isEnabled: Boolean)
    fun setDisableHearingAidPriority(isEnabled: Boolean)
    fun setBypassBluetoothChecks(isEnabled: Boolean)
    fun setTranscriptModeEnabled(isEnabled: Boolean)
    fun setShowTranscription(isEnabled: Boolean)
    fun setAllowBackground(isEnabled: Boolean)
    fun setInputDeviceId(id: Int)
    fun setOutputDeviceId(id: Int)
    fun setWhisperThreads(threads: Int)
    fun setWhisperLanguage(language: String)
    fun setWhisperTranslate(isEnabled: Boolean)
    fun setSilenceThreshold(threshold: Float)
    fun setTranscriptionFontSize(size: Float)
    fun setSelectedModel(modelId: String)
    fun downloadModel(modelId: String)
    fun deleteModel(modelId: String)
    fun generateAndShareLog()

    object None : SettingsActions {
        override fun setHapticFeedbackEnabled(isEnabled: Boolean) = Unit
        override fun setKeepScreenOn(isEnabled: Boolean) = Unit
        override fun setDisableHearingAidPriority(isEnabled: Boolean) = Unit
        override fun setBypassBluetoothChecks(isEnabled: Boolean) = Unit
        override fun setTranscriptModeEnabled(isEnabled: Boolean) = Unit
        override fun setShowTranscription(isEnabled: Boolean) = Unit
        override fun setAllowBackground(isEnabled: Boolean) = Unit
        override fun setInputDeviceId(id: Int) = Unit
        override fun setOutputDeviceId(id: Int) = Unit
        override fun setWhisperThreads(threads: Int) = Unit
        override fun setWhisperLanguage(language: String) = Unit
        override fun setWhisperTranslate(isEnabled: Boolean) = Unit
        override fun setSilenceThreshold(threshold: Float) = Unit
        override fun setTranscriptionFontSize(size: Float) = Unit
        override fun setSelectedModel(modelId: String) = Unit
        override fun downloadModel(modelId: String) = Unit
        override fun deleteModel(modelId: String) = Unit
        override fun generateAndShareLog() = Unit
    }
}
