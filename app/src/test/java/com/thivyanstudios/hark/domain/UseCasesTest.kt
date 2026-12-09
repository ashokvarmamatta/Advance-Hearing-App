package com.thivyanstudios.hark.domain

import com.thivyanstudios.hark.audio.model.OutputRoute
import com.thivyanstudios.hark.data.preferences.UserPreferences
import com.thivyanstudios.hark.domain.model.AudioMeter
import com.thivyanstudios.hark.domain.model.SoundEvent
import com.thivyanstudios.hark.domain.usecase.ComputeEngineSettingsUseCase
import com.thivyanstudios.hark.domain.usecase.DetectSoundEventsUseCase
import com.thivyanstudios.hark.domain.usecase.ToggleStreamingUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DetectSoundEventsUseCaseTest {
    private val detect = DetectSoundEventsUseCase(lifetimeMs = 3_000)

    @Test fun `tags become events`() {
        val events = detect(emptyList(), "hello [Music] and [APPLAUSE]", now = 10_000)
        assertEquals(setOf("Music", "Applause"), events.map { it.label }.toSet())
    }

    @Test fun `an event heard again is refreshed, not duplicated`() {
        val events = detect(listOf(SoundEvent("Music", 9_000)), "♪ la la ♪", now = 10_000)
        assertEquals(listOf(SoundEvent("Music", 10_000)), events)
    }

    @Test fun `old events expire`() {
        assertTrue(detect(listOf(SoundEvent("Siren", 1_000)), "plain speech", now = 10_000).isEmpty())
    }
}

class ComputeEngineSettingsUseCaseTest {
    private val compute = ComputeEngineSettingsUseCase()

    @Test fun `gains are converted from dB`() {
        val s = compute(UserPreferences(microphoneGain = 20f, extraLoudness = 0f, micInputGain = -20f))
        assertTrue(abs(s.outputGain - 10f) < 1e-4f)
        assertTrue(abs(s.inputGain - 0.1f) < 1e-5f)
    }

    @Test fun `extra loudness adds up to 6 dB`() {
        val s = compute(UserPreferences(microphoneGain = 0f, extraLoudness = 1f))
        assertTrue(abs(s.outputGain - 1.9953f) < 1e-3f)
    }

    @Test fun `focus slider maps to the engine convention`() {
        assertEquals(1f, compute(UserPreferences(proximityFocus = 0f)).proximityFocus)   // near
        assertEquals(0f, compute(UserPreferences(proximityFocus = 0.5f)).proximityFocus) // neutral
        assertEquals(-1f, compute(UserPreferences(proximityFocus = 1f)).proximityFocus)  // far
    }
}

class ToggleStreamingUseCaseTest {
    private class FakeController(streaming: Boolean, output: OutputRoute) : StreamingController {
        override val isStreaming = MutableStateFlow(streaming)
        override val currentOutput = MutableStateFlow(output)
        override val transcription = MutableStateFlow("")
        override val activeSoundEvents = MutableStateFlow(emptyList<SoundEvent>())
        override val meter = MutableStateFlow(AudioMeter())
        override val captionStatus = MutableStateFlow(com.thivyanstudios.hark.domain.model.CaptionStatus.Off)
        var started = false; var stopped = false
        override fun startStreaming() { started = true }
        override fun stopStreaming() { stopped = true }
        override fun clearTranscription() = Unit
    }

    private val toggle = ToggleStreamingUseCase()
    private val wired = OutputRoute.fromConnectedTypes(listOf(android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES))

    @Test fun `stops when streaming`() {
        val c = FakeController(streaming = true, output = wired)
        assertEquals(ToggleStreamingUseCase.Result.Stopped, toggle(c, transcriptMode = false))
        assertTrue(c.stopped)
    }

    @Test fun `refuses live mode without an output`() {
        val c = FakeController(streaming = false, output = OutputRoute.NONE)
        assertEquals(ToggleStreamingUseCase.Result.NoOutput, toggle(c, transcriptMode = false))
        assertFalse(c.started)
    }

    @Test fun `transcript mode needs no output`() {
        val c = FakeController(streaming = false, output = OutputRoute.NONE)
        assertEquals(ToggleStreamingUseCase.Result.Started, toggle(c, transcriptMode = true))
        assertTrue(c.started)
    }

    @Test fun `no service, nothing happens`() {
        assertEquals(ToggleStreamingUseCase.Result.ServiceUnavailable, toggle(null, transcriptMode = false))
    }
}
