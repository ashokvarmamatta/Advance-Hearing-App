package com.thivyanstudios.hark.data.model

import com.thivyanstudios.hark.util.Constants

data class UserPreferences(
    val hapticFeedbackEnabled: Boolean = false,
    val keepScreenOn: Boolean = false,
    val disableHearingAidPriority: Boolean = false,
    val microphoneGain: Float = Constants.Preferences.DEFAULT_GAIN,
    val earBalance: Float = 0f, // -1 = full left, 0 = centre, +1 = full right
    val noiseSuppressionEnabled: Boolean = false,
    val dynamicsProcessingEnabled: Boolean = false,
    val noiseSuppressionLevel: Float = 0f, // 0..1 amount (Home slider)
    val dynamicsLevel: Float = 0f,         // 0..1 WDRC depth (Home slider)
    val extraLoudness: Float = 0f,         // 0..1 platform LoudnessEnhancer (>100% boost)
    val bypassBluetoothChecks: Boolean = false,
    val transcriptModeEnabled: Boolean = false,
    val whisperThreads: Int = 4,
    val whisperLanguage: String = "en",
    val whisperTranslate: Boolean = false,
    val silenceThreshold: Float = 0.005f,
    val transcriptionFontSize: Float = 22f,
    val selectedModelId: String = "ggml-base-q8_0"
)
