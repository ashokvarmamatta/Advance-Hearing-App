package com.thivyanstudios.hark.domain

import com.thivyanstudios.hark.audio.model.OutputRoute
import com.thivyanstudios.hark.domain.model.AudioMeter
import com.thivyanstudios.hark.domain.model.CaptionStatus
import com.thivyanstudios.hark.domain.model.SoundEvent
import kotlinx.coroutines.flow.StateFlow

/**
 * What the UI may see and do with the running audio service. The Android Service lifecycle
 * stays hidden behind it, and tests can fake it.
 */
interface StreamingController {
    val isStreaming: StateFlow<Boolean>

    /** The currently-active output route with its latency class / live-usability. */
    val currentOutput: StateFlow<OutputRoute>

    val transcription: StateFlow<String>
    val activeSoundEvents: StateFlow<List<SoundEvent>>

    /** Whether captions are off, waiting for a model, loading, running or failed. */
    val captionStatus: StateFlow<CaptionStatus>

    /** Input level and sound hue, ~20 updates a second while streaming. Collect it only where drawn. */
    val meter: StateFlow<AudioMeter>

    fun startStreaming()
    fun stopStreaming()
    fun clearTranscription()
}
