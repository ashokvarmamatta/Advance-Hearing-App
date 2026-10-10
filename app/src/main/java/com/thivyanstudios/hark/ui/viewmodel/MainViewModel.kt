package com.thivyanstudios.hark.ui.viewmodel

import android.Manifest
import androidx.annotation.RequiresPermission
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thivyanstudios.hark.audio.AudioEngine
import com.thivyanstudios.hark.audio.model.OutputRoute
import com.thivyanstudios.hark.data.UserPreferencesRepository
import com.thivyanstudios.hark.service.AudioServiceManager
import com.thivyanstudios.hark.ui.MainUiState
import com.thivyanstudios.hark.ui.SoundEvent
import com.thivyanstudios.hark.data.model.UserPreferences
import com.thivyanstudios.hark.util.Constants
import com.thivyanstudios.hark.util.HarkLog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val audioServiceManager: AudioServiceManager,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val transcriptionRepository: com.thivyanstudios.hark.data.TranscriptionRepository,
    private val whisperModelManager: com.thivyanstudios.hark.data.WhisperModelManager,
    private val audioEngine: AudioEngine
) : ViewModel() {

    private val _snackbarChannel = Channel<String>()
    val snackbarEvents = _snackbarChannel.receiveAsFlow()

    init {
        // QC: Listen for errors from the audio engine and bridge them to snackbars
        audioEngine.errorEvents
            .onEach { message ->
                HarkLog.e("MainViewModel", "AudioEngine error: $message")
                _snackbarChannel.send(message)
            }
            .launchIn(viewModelScope)
    }

    val uiState: StateFlow<MainUiState> = audioServiceManager.service
        .flatMapLatest { service ->
            val baseFlows = if (service != null) {
                combine(
                    service.isStreaming,
                    service.hearingAidConnected,
                    service.transcription,
                    service.activeSoundEvents,
                    service.audioLevel,
                    userPreferencesRepository.userPreferencesFlow,
                    transcriptionRepository.allTranscriptions,
                    whisperModelManager.modelStoreUpdateTrigger,
                    service.currentOutput,
                    service.soundHue
                ) { args ->
                    val isStreaming = args[0] as Boolean
                    val hearingAidConnected = args[1] as Boolean
                    val transcription = args[2] as String
                    @Suppress("UNCHECKED_CAST")
                    val activeSoundEvents = args[3] as List<SoundEvent>
                    val audioLevel = args[4] as Float
                    val prefs = args[5] as UserPreferences
                    @Suppress("UNCHECKED_CAST")
                    val history = args[6] as List<com.thivyanstudios.hark.data.local.TranscriptionEntity>
                    // args[7] is modelStoreUpdateTrigger
                    val currentOutput = args[8] as OutputRoute
                    val soundHue = args[9] as Float

                    val isModelAvailable = whisperModelManager.availableModels.any {
                        whisperModelManager.isModelDownloaded(it)
                    }

                    MainUiState(
                        isStreaming = isStreaming,
                        hearingAidConnected = hearingAidConnected,
                        currentOutput = currentOutput,
                        boostGainDb = prefs.microphoneGain,
                        micInputGain = prefs.micInputGain,
                        earBalance = prefs.earBalance,
                        noiseSuppressionLevel = prefs.noiseSuppressionLevel,
                        dynamicsLevel = prefs.dynamicsLevel,
                        ownVoiceLevel = prefs.ownVoiceLevel,
                        extraLoudness = prefs.extraLoudness,
                        deviceVolume = audioEngine.getDeviceVolume(),
                        proximityFocus = prefs.proximityFocus,
                        inputDeviceOptions = audioEngine.connectedInputDeviceOptions(),
                        outputDeviceOptions = audioEngine.connectedOutputDeviceOptions(),
                        selectedInputDeviceId = prefs.inputDeviceId,
                        selectedOutputDeviceId = prefs.outputDeviceId,
                        showTranscription = prefs.showTranscription,
                        hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
                        keepScreenOn = prefs.keepScreenOn,
                        bypassBluetoothChecks = prefs.bypassBluetoothChecks,
                        transcriptModeEnabled = prefs.transcriptModeEnabled,
                        transcription = transcription,
                        activeSoundEvents = activeSoundEvents,
                        audioLevel = audioLevel,
                        soundHue = soundHue,
                        isLoading = false,
                        isModelAvailable = isModelAvailable,
                        history = history
                    )
                }
            } else {
                combine(
                    userPreferencesRepository.userPreferencesFlow,
                    transcriptionRepository.allTranscriptions,
                    whisperModelManager.modelStoreUpdateTrigger
                ) { prefs, history, _ ->
                    val isModelAvailable = whisperModelManager.availableModels.any { 
                        whisperModelManager.isModelDownloaded(it) 
                    }
                    
                    MainUiState(
                        boostGainDb = prefs.microphoneGain,
                        micInputGain = prefs.micInputGain,
                        earBalance = prefs.earBalance,
                        noiseSuppressionLevel = prefs.noiseSuppressionLevel,
                        dynamicsLevel = prefs.dynamicsLevel,
                        ownVoiceLevel = prefs.ownVoiceLevel,
                        extraLoudness = prefs.extraLoudness,
                        deviceVolume = audioEngine.getDeviceVolume(),
                        proximityFocus = prefs.proximityFocus,
                        inputDeviceOptions = audioEngine.connectedInputDeviceOptions(),
                        outputDeviceOptions = audioEngine.connectedOutputDeviceOptions(),
                        selectedInputDeviceId = prefs.inputDeviceId,
                        selectedOutputDeviceId = prefs.outputDeviceId,
                        showTranscription = prefs.showTranscription,
                        hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
                        keepScreenOn = prefs.keepScreenOn,
                        bypassBluetoothChecks = prefs.bypassBluetoothChecks,
                        transcriptModeEnabled = prefs.transcriptModeEnabled,
                        isLoading = false,
                        isModelAvailable = isModelAvailable,
                        history = history
                    )
                }
            }
            baseFlows
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(Constants.Preferences.TIMEOUT_MILLIS),
            initialValue = MainUiState(isLoading = true)
        )

    @RequiresPermission(allOf = [Manifest.permission.RECORD_AUDIO, Manifest.permission.BLUETOOTH_CONNECT])
    fun toggleStreaming(noOutputMessage: String) {
        val service = audioServiceManager.service.value
        if (service != null) {
            if (service.isStreaming.value) {
                HarkLog.i("MainViewModel", "Requesting to stop streaming")
                service.stopStreaming()
            } else {
                // Output-agnostic: stream to whatever output is connected (speaker, wired,
                // USB, BT, hearing aid). In transcript mode there is no audio output at all,
                // so it is always allowed. Only block if there is genuinely no output device.
                val hasOutput = service.currentOutput.value.isConnected
                if (uiState.value.transcriptModeEnabled || hasOutput) {
                    HarkLog.i(
                        "MainViewModel",
                        "Requesting to start streaming (output=${service.currentOutput.value.label})"
                    )
                    service.startStreaming()
                } else {
                    HarkLog.w("MainViewModel", "Streaming requested but no output device available")
                    viewModelScope.launch {
                        _snackbarChannel.send(noOutputMessage)
                    }
                }
            }
        } else {
            HarkLog.e("MainViewModel", "Toggle streaming failed: Service is null")
        }
    }

    /** Live "Boost" control (microphone gain in dB). Persisted; the service applies it to the engine. */
    fun setBoostGain(db: Float) {
        viewModelScope.launch { userPreferencesRepository.setMicrophoneGain(db) }
    }

    /** Live per-ear balance: -1 = full left, 0 = centre, +1 = full right. */
    fun setEarBalance(balance: Float) {
        viewModelScope.launch { userPreferencesRepository.setEarBalance(balance) }
    }

    /** Live noise-suppression amount (0..1). */
    fun setNoiseSuppression(level: Float) {
        viewModelScope.launch { userPreferencesRepository.setNoiseSuppressionLevel(level) }
    }

    /** Live dynamic-compression depth (0..1). */
    fun setDynamics(level: Float) {
        viewModelScope.launch { userPreferencesRepository.setDynamicsLevel(level) }
    }

    /** Live own-voice reduction depth (0..1). */
    fun setOwnVoice(level: Float) {
        viewModelScope.launch { userPreferencesRepository.setOwnVoiceLevel(level) }
    }

    /** Live extra loudness (0..1) via the platform LoudnessEnhancer (boost beyond 100%). */
    fun setExtraLoudness(level: Float) {
        viewModelScope.launch { userPreferencesRepository.setExtraLoudness(level) }
    }

    /** Live mic focus: 0 = near (your own voice), 0.5 = neutral, 1 = far (e.g. a TV). */
    fun setProximityFocus(focus: Float) {
        viewModelScope.launch { userPreferencesRepository.setProximityFocus(focus) }
    }

    /** Raise/lower the phone's media volume (0..1). */
    fun setDeviceVolume(fraction: Float) {
        audioEngine.setDeviceVolume(fraction)
    }

    /** Mic input sensitivity in dB (the "Microphone" slider). */
    fun setMicGain(db: Float) {
        viewModelScope.launch { userPreferencesRepository.setMicInputGain(db) }
    }

    /** Pick the mic input device (-1 = automatic). Persisted; the service re-routes on change. */
    fun setInputDevice(id: Int) {
        viewModelScope.launch { userPreferencesRepository.setInputDeviceId(id) }
    }

    /** Pick the sound output device (-1 = automatic). Persisted; the service re-routes on change. */
    fun setOutputDevice(id: Int) {
        viewModelScope.launch { userPreferencesRepository.setOutputDeviceId(id) }
    }

    /** Reset all Home audio sliders to their defaults. */
    fun resetAudioControls() {
        viewModelScope.launch { userPreferencesRepository.resetAudioControls() }
    }

    /** Diagnostic recording (raw mic + processed output to WAV) — active only while streaming. */
    val isRecording: StateFlow<Boolean> = audioEngine.isRecording

    fun toggleRecording() {
        if (audioEngine.isRecording.value) audioEngine.stopRecording() else audioEngine.startRecording()
    }

    fun exportRecordings() = audioEngine.exportRecordings()

    fun showPermissionsRequiredMessage(message: String) {
        HarkLog.w("MainViewModel", "Showing permissions required message")
        viewModelScope.launch {
            _snackbarChannel.send(message)
        }
    }

    fun clearTranscription() {
        val currentText = uiState.value.transcription
        if (currentText.isNotBlank()) {
            viewModelScope.launch {
                transcriptionRepository.insert(currentText)
            }
        }
        audioServiceManager.service.value?.clearTranscription()
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            transcriptionRepository.delete(id)
        }
    }

    fun deleteAllHistory() {
        viewModelScope.launch {
            transcriptionRepository.deleteAll()
        }
    }

    private fun <T> kotlinx.coroutines.flow.Flow<T>.launchIn(scope: kotlinx.coroutines.CoroutineScope) {
        scope.launch {
            this@launchIn.collect {}
        }
    }
}
