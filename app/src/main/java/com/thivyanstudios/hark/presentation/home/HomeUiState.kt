package com.thivyanstudios.hark.presentation.home

import com.thivyanstudios.hark.audio.AudioDeviceOption
import com.thivyanstudios.hark.audio.model.OutputRoute

sealed interface HomeUiState {
    data object Loading : HomeUiState

    /**
     * Everything Home shows except the live meter, which changes 20 times a second and is a
     * separate flow (HomeViewModel.meter) so that only the meter redraws, not the whole screen.
     */
    data class Ready(
        val isStreaming: Boolean = false,
        val currentOutput: OutputRoute = OutputRoute.NONE,
        val boostGainDb: Float = 0f,
        val micInputGain: Float = 0f,
        val earBalance: Float = 0f,
        val noiseSuppressionLevel: Float = 0f,
        val dynamicsLevel: Float = 0f,
        val ownVoiceLevel: Float = 0f,
        val extraLoudness: Float = 0f,
        val deviceVolume: Float = 0f,
        val proximityFocus: Float = 0.5f,
        val inputDeviceOptions: List<AudioDeviceOption> = emptyList(),
        val outputDeviceOptions: List<AudioDeviceOption> = emptyList(),
        val selectedInputDeviceId: Int = -1,
        val selectedOutputDeviceId: Int = -1,
        val hapticFeedbackEnabled: Boolean = false,
        val isWhisperActive: Boolean = false,
        val isRecording: Boolean = false,
    ) : HomeUiState
}
