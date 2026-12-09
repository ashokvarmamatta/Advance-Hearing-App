package com.thivyanstudios.hark.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thivyanstudios.hark.audio.AudioEngine
import com.thivyanstudios.hark.audio.model.OutputRoute
import com.thivyanstudios.hark.core.UserMessages
import com.thivyanstudios.hark.core.log.HarkLog
import com.thivyanstudios.hark.data.device.AudioDeviceRepository
import com.thivyanstudios.hark.data.device.AudioDevices
import com.thivyanstudios.hark.data.preferences.UserPreferences
import com.thivyanstudios.hark.data.preferences.UserPreferencesRepository
import com.thivyanstudios.hark.data.whisper.WhisperModelManager
import com.thivyanstudios.hark.domain.model.AudioMeter
import com.thivyanstudios.hark.domain.usecase.ToggleStreamingUseCase
import com.thivyanstudios.hark.presentation.common.latestWriter
import com.thivyanstudios.hark.service.AudioServiceManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    serviceManager: AudioServiceManager,
    private val preferences: UserPreferencesRepository,
    private val devices: AudioDeviceRepository,
    private val whisperModels: WhisperModelManager,
    private val audioEngine: AudioEngine,
    private val toggleStreamingUseCase: ToggleStreamingUseCase,
    private val userMessages: UserMessages,
) : ViewModel() {

    private val service = serviceManager.service
    private val isStreaming = service.flatMapLatest { it?.isStreaming ?: flowOf(false) }
    private val output = service.flatMapLatest { it?.currentOutput ?: flowOf(OutputRoute.NONE) }

    /** Live input level and hue. Collected only by the meter composable. */
    val meter: StateFlow<AudioMeter> = service
        .flatMapLatest { it?.meter ?: flowOf(AudioMeter()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AudioMeter())

    val uiState: StateFlow<HomeUiState> = combine(
        preferences.userPreferencesFlow,
        isStreaming,
        output,
        devices.devices,
        devices.volume,
        audioEngine.isRecording,
        whisperModels.modelStoreUpdateTrigger,
    ) { values ->
        val prefs = values[0] as UserPreferences
        val devs = values[3] as AudioDevices
        HomeUiState.Ready(
            isStreaming = values[1] as Boolean,
            currentOutput = values[2] as OutputRoute,
            boostGainDb = prefs.microphoneGain,
            micInputGain = prefs.micInputGain,
            earBalance = prefs.earBalance,
            noiseSuppressionLevel = prefs.noiseSuppressionLevel,
            dynamicsLevel = prefs.dynamicsLevel,
            ownVoiceLevel = prefs.ownVoiceLevel,
            extraLoudness = prefs.extraLoudness,
            deviceVolume = values[4] as Float,
            proximityFocus = prefs.proximityFocus,
            inputDeviceOptions = devs.inputs,
            outputDeviceOptions = devs.outputs,
            selectedInputDeviceId = prefs.inputDeviceId,
            selectedOutputDeviceId = prefs.outputDeviceId,
            hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
            // "Whisper is running" chip only when transcription is actually enabled.
            isWhisperActive = prefs.showTranscription && whisperModels.anyModelDownloaded(),
            isRecording = values[5] as Boolean,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HomeUiState.Loading)

    // Sliders: latest-value writers, see latestWriter.
    val setBoostGain = viewModelScope.latestWriter(preferences::setMicrophoneGain)
    val setMicGain = viewModelScope.latestWriter(preferences::setMicInputGain)
    val setEarBalance = viewModelScope.latestWriter(preferences::setEarBalance)
    val setNoiseSuppression = viewModelScope.latestWriter(preferences::setNoiseSuppressionLevel)
    val setDynamics = viewModelScope.latestWriter(preferences::setDynamicsLevel)
    val setOwnVoice = viewModelScope.latestWriter(preferences::setOwnVoiceLevel)
    val setExtraLoudness = viewModelScope.latestWriter(preferences::setExtraLoudness)
    val setProximityFocus = viewModelScope.latestWriter(preferences::setProximityFocus)

    fun setDeviceVolume(fraction: Float) = devices.setVolume(fraction)
    fun setInputDevice(id: Int) { viewModelScope.launch { preferences.setInputDeviceId(id) } }
    fun setOutputDevice(id: Int) { viewModelScope.launch { preferences.setOutputDeviceId(id) } }
    fun resetAudioControls() { viewModelScope.launch { preferences.resetAudioControls() } }

    /** Caller has checked RECORD_AUDIO. */
    fun toggleStreaming(noOutputMessage: String) {
        viewModelScope.launch {
            val transcriptMode = preferences.userPreferencesFlow.first().transcriptModeEnabled
            when (toggleStreamingUseCase(service.value, transcriptMode)) {
                ToggleStreamingUseCase.Result.NoOutput -> userMessages.post(noOutputMessage)
                ToggleStreamingUseCase.Result.ServiceUnavailable -> HarkLog.e(TAG, "Toggle streaming failed: service not bound")
                else -> Unit
            }
        }
    }

    /** Writes all four scene values; the scene row then reads back as selected. */
    fun applyScene(scene: SoundScene) {
        viewModelScope.launch {
            preferences.setNoiseSuppressionLevel(scene.noise)
            preferences.setDynamicsLevel(scene.dynamics)
            preferences.setOwnVoiceLevel(scene.ownVoice)
            preferences.setProximityFocus(scene.focus)
        }
    }

    /** The screen's callbacks, bound to this ViewModel. [toggle] is the mic-permission gate. */
    fun actions(toggle: () -> Unit): HomeActions = object : HomeActions {
        override fun onToggleListening() = toggle()
        override fun onLoudnessChange(db: Float) = setBoostGain(db)
        override fun onScene(scene: SoundScene) = applyScene(scene)
        override fun onSelectInput(id: Int) = setInputDevice(id)
        override fun onSelectOutput(id: Int) = setOutputDevice(id)
        override fun onMicGainChange(db: Float) = setMicGain(db)
        override fun onEarBalanceChange(v: Float) = setEarBalance(v)
        override fun onNoiseChange(v: Float) = setNoiseSuppression(v)
        override fun onDynamicsChange(v: Float) = setDynamics(v)
        override fun onOwnVoiceChange(v: Float) = setOwnVoice(v)
        override fun onExtraLoudnessChange(v: Float) = setExtraLoudness(v)
        override fun onFocusChange(v: Float) = setProximityFocus(v)
        override fun onDeviceVolumeChange(v: Float) = setDeviceVolume(v)
        override fun onReset() = resetAudioControls()
        override fun onToggleRecording() = toggleRecording()
        override fun onExport() = exportRecordings()
    }

    fun showMessage(message: String) = userMessages.post(message)

    fun toggleRecording() {
        if (audioEngine.isRecording.value) audioEngine.stopRecording() else audioEngine.startRecording()
    }

    fun exportRecordings() = audioEngine.exportRecordings()

    private companion object { const val TAG = "HomeViewModel" }
}
