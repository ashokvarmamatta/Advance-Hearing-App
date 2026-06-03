package com.thivyanstudios.hark.ui.viewmodel

import app.cash.turbine.test
import com.thivyanstudios.hark.audio.AudioEngine
import com.thivyanstudios.hark.audio.model.LatencyClass
import com.thivyanstudios.hark.audio.model.OutputRoute
import com.thivyanstudios.hark.data.TranscriptionRepository
import com.thivyanstudios.hark.data.UserPreferencesRepository
import com.thivyanstudios.hark.data.WhisperModelManager
import com.thivyanstudios.hark.data.local.TranscriptionEntity
import com.thivyanstudios.hark.data.model.UserPreferences
import com.thivyanstudios.hark.service.AudioServiceManager
import com.thivyanstudios.hark.service.AudioStreamingController
import com.thivyanstudios.hark.ui.SoundEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var audioServiceManager: AudioServiceManager
    private lateinit var userPreferencesRepository: UserPreferencesRepository
    private lateinit var transcriptionRepository: TranscriptionRepository
    private lateinit var whisperModelManager: WhisperModelManager
    private lateinit var audioEngine: AudioEngine
    private lateinit var viewModel: MainViewModel

    private val serviceFlow = MutableStateFlow<AudioStreamingController?>(null)
    private val prefsFlow = MutableStateFlow(UserPreferences())
    private val historyFlow = MutableStateFlow<List<TranscriptionEntity>>(emptyList())
    private val modelTriggerFlow = MutableStateFlow(0L)
    private val errorEvents = MutableSharedFlow<String>()

    private val liveRoute = OutputRoute(
        type = 2,
        label = "Wired headset",
        latencyClass = LatencyClass.LIVE,
        approxLatencyMs = "~15–30 ms",
        isLiveUsable = true
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        audioServiceManager = mock { on { service } doReturn serviceFlow }
        userPreferencesRepository = mock { on { userPreferencesFlow } doReturn prefsFlow }
        transcriptionRepository = mock { on { allTranscriptions } doReturn historyFlow }
        whisperModelManager = mock {
            on { modelStoreUpdateTrigger } doReturn modelTriggerFlow
            on { availableModels } doReturn emptyList()
        }
        audioEngine = mock { on { errorEvents } doReturn errorEvents }

        viewModel = MainViewModel(
            audioServiceManager,
            userPreferencesRepository,
            transcriptionRepository,
            whisperModelManager,
            audioEngine
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Fully-stubbed controller so the uiState combine can read every flow. */
    private fun fullMockService(
        streaming: Boolean = false,
        output: OutputRoute = liveRoute
    ) = mock<AudioStreamingController> {
        on { isStreaming } doReturn MutableStateFlow(streaming)
        on { hearingAidConnected } doReturn MutableStateFlow(output.isConnected)
        on { currentOutput } doReturn MutableStateFlow(output)
        on { transcription } doReturn MutableStateFlow("")
        on { activeSoundEvents } doReturn MutableStateFlow<List<SoundEvent>>(emptyList())
        on { audioLevel } doReturn MutableStateFlow(0f)
        on { soundHue } doReturn MutableStateFlow(0f)
    }

    @Test
    fun `toggleStreaming stops streaming if already streaming`() = runTest {
        val mockService = mock<AudioStreamingController> {
            on { isStreaming } doReturn MutableStateFlow(true)
        }
        serviceFlow.value = mockService

        viewModel.toggleStreaming("No output")

        verify(mockService).stopStreaming()
    }

    @Test
    fun `toggleStreaming starts streaming when an output is connected`() = runTest {
        val mockService = mock<AudioStreamingController> {
            on { isStreaming } doReturn MutableStateFlow(false)
            on { currentOutput } doReturn MutableStateFlow(liveRoute)
        }
        serviceFlow.value = mockService

        viewModel.toggleStreaming("No output")

        verify(mockService).startStreaming()
    }

    @Test
    fun `toggleStreaming shows message and does not start when no output is connected`() = runTest {
        val mockService = mock<AudioStreamingController> {
            on { isStreaming } doReturn MutableStateFlow(false)
            on { currentOutput } doReturn MutableStateFlow(OutputRoute.NONE)
        }
        serviceFlow.value = mockService

        viewModel.snackbarEvents.test {
            viewModel.toggleStreaming("No output")

            assertEquals("No output", awaitItem())
            verify(mockService, org.mockito.kotlin.never()).startStreaming()
        }
    }

    @Test
    fun `uiState correctly merges service and preference states`() = runTest {
        val mockService = fullMockService(streaming = true, output = liveRoute)

        viewModel.uiState.test {
            awaitItem() // Initial empty state

            serviceFlow.value = mockService
            var item = awaitItem()
            assertEquals(true, item.isStreaming)
            assertEquals(liveRoute, item.currentOutput)

            prefsFlow.value = UserPreferences(hapticFeedbackEnabled = true)
            item = awaitItem()
            assertEquals(true, item.hapticFeedbackEnabled)
            assertEquals(true, item.isStreaming)
        }
    }
}
