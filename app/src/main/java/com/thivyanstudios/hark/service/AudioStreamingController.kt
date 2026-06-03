package com.thivyanstudios.hark.service

import com.thivyanstudios.hark.audio.model.OutputRoute
import com.thivyanstudios.hark.ui.SoundEvent
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface defining the capabilities of the Audio Streaming Service exposed to clients.
 * This improves encapsulation by hiding the Android Service lifecycle methods and implementation details.
 */
interface AudioStreamingController {
    val isStreaming: StateFlow<Boolean>

    /**
     * True when any usable audio output is connected. (Kept for backward compatibility;
     * the app no longer requires a hearing aid — any output works. Prefer [currentOutput].)
     */
    val hearingAidConnected: StateFlow<Boolean>

    /** The currently-active output route with its latency class / live-usability. */
    val currentOutput: StateFlow<OutputRoute>

    val transcription: StateFlow<String>
    val activeSoundEvents: StateFlow<List<SoundEvent>>
    val audioLevel: StateFlow<Float>
    val soundHue: StateFlow<Float>

    fun startStreaming()
    fun stopStreaming()
    fun clearTranscription()
}
