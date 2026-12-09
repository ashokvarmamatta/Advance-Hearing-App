package com.thivyanstudios.hark.domain.usecase

import com.thivyanstudios.hark.data.preferences.UserPreferences
import kotlin.math.pow

/** The values the native engine is driven with, derived from the user's settings. */
data class EngineSettings(
    val outputGain: Float,       // linear
    val inputGain: Float,        // linear
    val proximityFocus: Float,   // -1 far .. +1 near (engine convention)
    val earBalance: Float,
    val noiseSuppression: Float,
    val dynamics: Float,
    val ownVoice: Float,
    val transcriptMode: Boolean,
)

class ComputeEngineSettingsUseCase {
    operator fun invoke(p: UserPreferences): EngineSettings = EngineSettings(
        // Boost and Extra loudness are both makeup gain in dB, applied in our own DSP
        // (the platform LoudnessEnhancer was unreliable on the Oboe path).
        outputGain = dbToLinear(p.microphoneGain + p.extraLoudness * 6f),
        inputGain = dbToLinear(p.micInputGain),
        // Slider: 0 = NEAR, 0.5 = neutral, 1 = FAR. Engine: +1 = near, -1 = far.
        proximityFocus = (0.5f - p.proximityFocus) * 2f,
        earBalance = p.earBalance,
        noiseSuppression = p.noiseSuppressionLevel,
        dynamics = p.dynamicsLevel,
        ownVoice = p.ownVoiceLevel,
        transcriptMode = p.transcriptModeEnabled,
    )

    private fun dbToLinear(db: Float) = 10.0.pow(db / 20.0).toFloat()
}
