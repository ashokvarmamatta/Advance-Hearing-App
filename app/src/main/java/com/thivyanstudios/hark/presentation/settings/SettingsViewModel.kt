package com.thivyanstudios.hark.presentation.settings

import android.app.Application
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thivyanstudios.hark.BuildConfig
import com.thivyanstudios.hark.R
import com.thivyanstudios.hark.core.AppDispatchers
import com.thivyanstudios.hark.core.Constants
import com.thivyanstudios.hark.core.UserMessages
import com.thivyanstudios.hark.core.log.HarkLog
import com.thivyanstudios.hark.data.device.AudioDeviceRepository
import com.thivyanstudios.hark.data.preferences.UserPreferencesRepository
import com.thivyanstudios.hark.data.system.SystemSettingsProvider
import com.thivyanstudios.hark.data.whisper.WhisperModelManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferences: UserPreferencesRepository,
    private val whisperModels: WhisperModelManager,
    private val devices: AudioDeviceRepository,
    private val application: Application,
    private val systemSettings: SystemSettingsProvider,
    private val dispatchers: AppDispatchers,
    private val userMessages: UserMessages,
) : ViewModel(), SettingsActions {

    private val versionName: String = runCatching {
        application.getString(
            R.string.version_text,
            BuildConfig.BUILD_STATUS,
            application.packageManager.getPackageInfo(application.packageName, 0).versionName
        )
    }.getOrElse { application.getString(R.string.version_not_found) }

    private val developerOptions = MutableStateFlow(systemSettings.isDeveloperOptionsEnabled())

    private val devSettingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = refreshDeveloperOptions()
    }

    init {
        runCatching {
            application.contentResolver.registerContentObserver(systemSettings.developmentSettingsUri, false, devSettingsObserver)
        }.onFailure { HarkLog.w(TAG, "Failed to register developer-options observer") }
        refreshDeveloperOptions()
    }

    private fun refreshDeveloperOptions() {
        val enabled = systemSettings.isDeveloperOptionsEnabled()
        developerOptions.value = enabled
        // The Bluetooth-check bypass is a developer setting: it switches off with developer options.
        if (!enabled) viewModelScope.launch(dispatchers.io) { preferences.setBypassBluetoothChecks(false) }
    }

    // Eagerly started and activity-scoped: Settings shows its real content on the first frame
    // (roles/4-architect/10, "Preference / Settings warmth").
    val uiState: StateFlow<SettingsUiState> = combine(
        preferences.userPreferencesFlow,
        developerOptions,
        whisperModels.downloadProgress,
        whisperModels.modelStoreUpdateTrigger,
        devices.devices,
    ) { prefs, devEnabled, progress, _, devs ->
        SettingsUiState.Ready(
            versionName = versionName,
            hapticFeedbackEnabled = prefs.hapticFeedbackEnabled,
            keepScreenOn = prefs.keepScreenOn,
            disableHearingAidPriority = prefs.disableHearingAidPriority,
            bypassBluetoothChecks = prefs.bypassBluetoothChecks,
            transcriptModeEnabled = prefs.transcriptModeEnabled,
            showTranscription = prefs.showTranscription,
            allowBackground = prefs.allowBackground,
            useBuiltInMicOnly = prefs.useBuiltInMicOnly,
            inputDeviceOptions = devs.inputs,
            outputDeviceOptions = devs.outputs,
            selectedInputDeviceId = prefs.inputDeviceId,
            selectedOutputDeviceId = prefs.outputDeviceId,
            whisperThreads = prefs.whisperThreads,
            whisperLanguage = prefs.whisperLanguage,
            whisperTranslate = prefs.whisperTranslate,
            silenceThreshold = prefs.silenceThreshold,
            transcriptionFontSize = prefs.transcriptionFontSize,
            selectedModelId = prefs.selectedModelId,
            availableModels = whisperModels.availableModels,
            downloadedModelIds = whisperModels.availableModels.filter { whisperModels.isModelDownloaded(it) }.map { it.id }.toSet(),
            downloadProgress = progress,
            isDeveloperOptionsEnabled = devEnabled,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsUiState.Loading)

    private fun save(block: suspend UserPreferencesRepository.() -> Unit) {
        viewModelScope.launch(dispatchers.io) { preferences.block() }
    }

    override fun setHapticFeedbackEnabled(isEnabled: Boolean) = save { setHapticFeedbackEnabled(isEnabled) }
    override fun setKeepScreenOn(isEnabled: Boolean) = save { setKeepScreenOn(isEnabled) }
    override fun setDisableHearingAidPriority(isEnabled: Boolean) = save { setDisableHearingAidPriority(isEnabled) }
    override fun setBypassBluetoothChecks(isEnabled: Boolean) = save { setBypassBluetoothChecks(isEnabled) }
    override fun setTranscriptModeEnabled(isEnabled: Boolean) = save { setTranscriptModeEnabled(isEnabled) }
    override fun setShowTranscription(isEnabled: Boolean) = save { setShowTranscription(isEnabled) }
    override fun setAllowBackground(isEnabled: Boolean) = save { setAllowBackground(isEnabled) }
    override fun setInputDeviceId(id: Int) = save { setInputDeviceId(id) }
    override fun setOutputDeviceId(id: Int) = save { setOutputDeviceId(id) }
    override fun setWhisperThreads(threads: Int) = save { setWhisperThreads(threads) }
    override fun setWhisperLanguage(language: String) = save { setWhisperLanguage(language) }
    override fun setWhisperTranslate(isEnabled: Boolean) = save { setWhisperTranslate(isEnabled) }
    override fun setSilenceThreshold(threshold: Float) = save { setSilenceThreshold(threshold) }
    override fun setTranscriptionFontSize(size: Float) = save { setTranscriptionFontSize(size) }
    override fun setSelectedModel(modelId: String) = save { setSelectedModelId(modelId) }

    override fun downloadModel(modelId: String) {
        val model = whisperModels.availableModels.find { it.id == modelId } ?: return
        viewModelScope.launch {
            if (!whisperModels.downloadModel(model)) {
                userMessages.post(application.getString(R.string.error_model_download_failed, model.name))
                return@launch
            }
            // The first model you download becomes the one in use, if the selected one is not
            // on the phone (captions would otherwise stay off with a model sitting there).
            val selected = whisperModels.availableModels.find { it.id == preferences.userPreferencesFlow.first().selectedModelId }
            if (selected == null || !whisperModels.isModelDownloaded(selected)) {
                preferences.setSelectedModelId(model.id)
            }
        }
    }

    override fun deleteModel(modelId: String) = save {
        whisperModels.deleteModel(modelId)
        // The deleted model was the selected one: fall back to the default.
        if (userPreferencesFlow.first().selectedModelId == modelId) {
            setSelectedModelId(Constants.Preferences.DEFAULT_MODEL_ID)
        }
    }

    override fun generateAndShareLog() {
        viewModelScope.launch(dispatchers.io) {
            val logFile = HarkLog.getLogFile() ?: return@launch
            val uri = FileProvider.getUriForFile(application, "${application.packageName}.fileprovider", logFile)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            application.startActivity(Intent.createChooser(send, application.getString(R.string.share_log_chooser_title)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    override fun onCleared() {
        runCatching { application.contentResolver.unregisterContentObserver(devSettingsObserver) }
    }

    private companion object { const val TAG = "SettingsViewModel" }
}
