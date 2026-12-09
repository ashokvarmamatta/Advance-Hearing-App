package com.thivyanstudios.hark.service

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.thivyanstudios.hark.R
import com.thivyanstudios.hark.audio.AudioEngine
import com.thivyanstudios.hark.audio.model.OutputRoute
import com.thivyanstudios.hark.core.AppDispatchers
import com.thivyanstudios.hark.core.log.HarkLog
import com.thivyanstudios.hark.data.device.AudioDeviceRepository
import com.thivyanstudios.hark.data.device.AudioDevices
import com.thivyanstudios.hark.data.preferences.UserPreferences
import com.thivyanstudios.hark.data.preferences.UserPreferencesRepository
import com.thivyanstudios.hark.data.transcription.TranscriptionRepository
import com.thivyanstudios.hark.data.whisper.WhisperModelManager
import com.thivyanstudios.hark.domain.StreamingController
import com.thivyanstudios.hark.domain.model.AudioMeter
import com.thivyanstudios.hark.domain.model.CaptionStatus
import com.thivyanstudios.hark.domain.model.SoundEvent
import com.thivyanstudios.hark.domain.usecase.ComputeEngineSettingsUseCase
import com.thivyanstudios.hark.domain.usecase.DetectSoundEventsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

/**
 * Foreground service that owns the audio session: engine start/stop, routing, the meter loop and
 * the Whisper transcription loop.
 *
 * Ordering: every engine start and stop runs on [engineLane], a one-thread lane, so a quick
 * stop-then-start (a device change, a routing change) always closes the old streams before the
 * new ones open. Before, both went to the shared IO pool and could run in either order.
 */
class AudioStreamingService : Service(), StreamingController {

    private val audioEngine: AudioEngine by inject()
    private val preferences: UserPreferencesRepository by inject()
    private val devicesRepo: AudioDeviceRepository by inject()
    private val whisperModels: WhisperModelManager by inject()
    private val history: TranscriptionRepository by inject()
    private val notificationHelper: NotificationHelper by inject()
    private val dispatchers: AppDispatchers by inject()
    private val computeEngineSettings: ComputeEngineSettingsUseCase by inject()
    private val detectSoundEvents: DetectSoundEventsUseCase by inject()

    private val binder = LocalBinder()
    inner class LocalBinder : Binder() {
        fun getService(): StreamingController = this@AudioStreamingService
    }

    private val _isStreaming = MutableStateFlow(false)
    override val isStreaming = _isStreaming.asStateFlow()

    private val _transcription = MutableStateFlow("")
    override val transcription = _transcription.asStateFlow()

    private val _activeSoundEvents = MutableStateFlow<List<SoundEvent>>(emptyList())
    override val activeSoundEvents = _activeSoundEvents.asStateFlow()

    private val _captionStatus = MutableStateFlow(CaptionStatus.Off)
    override val captionStatus = _captionStatus.asStateFlow()

    private val _meter = MutableStateFlow(AudioMeter())
    override val meter = _meter.asStateFlow()

    private val _currentOutput = MutableStateFlow(OutputRoute.NONE)
    override val currentOutput = _currentOutput.asStateFlow()

    private lateinit var serviceScope: CoroutineScope
    @OptIn(ExperimentalCoroutinesApi::class)
    private val engineLane by lazy { dispatchers.io.limitedParallelism(1) }
    private var sessionJob: Job? = null // parent of the running session's loops

    private val fullTranscript = StringBuilder() // main thread only
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    // Last applied state, to tell what changed. Read by the loops on IO threads.
    @Volatile private var prefs = UserPreferences()
    @Volatile private var devices = AudioDevices()   // read by the meter loop on IO
    private var resolvedInput: Int? = null
    private var resolvedOutput: Int? = null
    private var outputMuted: Boolean? = null

    private val audioManager by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                HarkLog.i(TAG, "Audio focus lost, stopping streaming")
                stopStreaming()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK ->
                HarkLog.i(TAG, "Audio focus lost (duckable), continuing streaming")
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    // Not sticky: a re-created service has no stream to resume, and Android 14+ does not let a
    // microphone foreground service start from the background anyway.
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    override fun onTaskRemoved(rootIntent: Intent?) {
        HarkLog.i(TAG, "onTaskRemoved (allowBackground=${prefs.allowBackground}, streaming=${_isStreaming.value})")
        if (!prefs.allowBackground || !_isStreaming.value) {
            stopStreaming()
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onCreate() {
        super.onCreate()
        HarkLog.i(TAG, "onCreate")
        serviceScope = CoroutineScope(dispatchers.main + SupervisorJob())
        wakeLock = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Hark::AudioStreamingWakeLock")

        combine(preferences.userPreferencesFlow, devicesRepo.devices) { p, d -> p to d }
            .onEach { (p, d) -> onSettingsOrDevicesChanged(p, d) }
            .launchIn(serviceScope)

        // A model downloaded or deleted mid-session: the loaded model may be gone, so stop.
        whisperModels.modelStoreUpdateTrigger.drop(1)
            .onEach {
                if (_isStreaming.value) {
                    HarkLog.i(TAG, "Model library changed, stopping stream")
                    stopStreaming()
                }
            }
            .launchIn(serviceScope)
    }

    private fun onSettingsOrDevicesChanged(p: UserPreferences, d: AudioDevices) {
        val old = prefs
        val first = resolvedInput == null
        val devicesChanged = d.inputs != devices.inputs || d.outputs != devices.outputs
        prefs = p
        devices = d

        // Live DSP parameters: cheap atomics on the native side, so always re-apply.
        val s = computeEngineSettings(p)
        audioEngine.setMicrophoneGain(s.outputGain)
        audioEngine.setInputGain(s.inputGain)
        audioEngine.setEarBalance(s.earBalance)
        audioEngine.setNoiseSuppressionLevel(s.noiseSuppression)
        audioEngine.setDynamicsLevel(s.dynamics)
        audioEngine.setOwnVoiceReduction(s.ownVoice)
        audioEngine.setProximityFocus(s.proximityFocus)
        audioEngine.setTranscriptModeEnabled(s.transcriptMode)

        // Mic + output routing. A picked device wins while it is connected; otherwise the phone mic
        // (default) or full auto. Mic and speaker on different devices is what prevents howl.
        val input = when {
            p.inputDeviceId > 0 && d.hasInput(p.inputDeviceId) -> p.inputDeviceId
            p.useBuiltInMicOnly -> d.builtInMic()
            else -> -1
        }
        val output = if (p.outputDeviceId > 0 && d.hasOutput(p.outputDeviceId)) p.outputDeviceId else -1
        audioEngine.setInputDeviceId(input)
        audioEngine.setOutputDeviceId(output)
        val routingChanged = !first && (input != resolvedInput || output != resolvedOutput)
        resolvedInput = input
        resolvedOutput = output

        if (d.route != _currentOutput.value) {
            HarkLog.i(TAG, "Active output route: ${d.route.label} (${d.route.latencyClass}, ${d.route.approxLatencyMs})")
            _currentOutput.value = d.route
        }
        applyOutputSafety()

        if (first || !_isStreaming.value) return
        when {
            !d.route.isConnected && !p.transcriptModeEnabled -> {
                HarkLog.i(TAG, "No usable output remaining, stopping streaming")
                stopStreaming()
            }
            p.transcriptModeEnabled != old.transcriptModeEnabled ||
                p.selectedModelId != old.selectedModelId ||
                p.disableHearingAidPriority != old.disableHearingAidPriority -> {
                HarkLog.i(TAG, "Session setting changed, stopping stream")
                stopStreaming()
            }
            routingChanged || devicesChanged -> {
                // Before: a routing change stopped the stream and the user had to press start again.
                HarkLog.i(TAG, "Routing changed (in=$input out=$output), restarting stream")
                restartStreaming()
            }
        }
    }

    /**
     * The phone's own loudspeaker and earpiece sit in the same body as the microphone, so playing
     * the amplified mic through them feeds back. On those routes the monitor is muted: capture,
     * meters, captions and recording keep working, nothing is played.
     */
    private fun applyOutputSafety() {
        val route = _currentOutput.value
        val unsafe = !route.isConnected || devices.isBuiltInOutput(resolvedOutput ?: -1) ||
            route.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER ||
            route.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
        if (unsafe == outputMuted) return
        outputMuted = unsafe
        audioEngine.setOutputMuted(unsafe)
        // Said once when it happens. It used to repeat on every slider move while muted.
        if (unsafe && _isStreaming.value && !prefs.transcriptModeEnabled) warnMuted()
    }

    private fun warnMuted() =
        audioEngine.sendError("No earphones connected: sound output is muted to prevent feedback.")

    private fun hasRecordPermission() =
        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun restartStreaming() {
        if (!_isStreaming.value) return
        stopStreaming(keepTranscript = true)
        startStreaming()
    }

    override fun startStreaming() {
        if (_isStreaming.value) return
        if (!hasRecordPermission()) {
            HarkLog.w(TAG, "RECORD_AUDIO not granted, not starting")
            return
        }
        if (!requestAudioFocus()) {
            HarkLog.w(TAG, "Could not acquire audio focus, aborting start")
            return
        }
        HarkLog.i(TAG, "Starting streaming")
        try {
            val notification = notificationHelper.createNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) { // e.g. ForegroundServiceStartNotAllowedException
            HarkLog.e(TAG, "startForeground refused", e)
            abandonAudioFocus()
            return
        }
        _isStreaming.value = true
        runCatching {
            // The system mic must not be muted, and NORMAL mode (a call mode gates the mic).
            // The media volume is the user's and is never changed here.
            if (audioManager.isMicrophoneMute) audioManager.isMicrophoneMute = false
            audioManager.mode = AudioManager.MODE_NORMAL
        }
        wakeLock?.acquire(WAKE_LOCK_MAX_MS) // bounded; released on stop
        if (outputMuted == true && !prefs.transcriptModeEnabled) warnMuted()

        val session = SupervisorJob(serviceScope.coroutineContext[Job])
        sessionJob = session
        serviceScope.launch(engineLane + session) {
            if (!audioEngine.start()) {
                withContext(dispatchers.main) { stopStreaming() }
                return@launch
            }
            launch(dispatchers.io) { meterLoop() }
            if (prefs.showTranscription && prepareWhisper()) {
                launch(dispatchers.io) { transcriptionLoop() }
            }
        }
    }

    override fun stopStreaming() = stopStreaming(keepTranscript = false)

    private fun stopStreaming(keepTranscript: Boolean) {
        if (!_isStreaming.value) return
        HarkLog.i(TAG, "Stopping streaming")
        _isStreaming.value = false
        sessionJob?.cancel()
        sessionJob = null
        abandonAudioFocus()
        if (!keepTranscript) saveAndClearTranscript()
        _captionStatus.value = CaptionStatus.Off
        _meter.value = AudioMeter()
        if (wakeLock?.isHeld == true) wakeLock?.release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        // Queued behind any start on the same lane, so stop/start keep their order.
        serviceScope.launch(engineLane) {
            audioEngine.stop()
            audioEngine.releaseWhisper() // waits for a transcription in progress (native mutex)
        }
    }

    /** A session's transcript goes to History when the session ends, instead of being dropped. */
    private fun saveAndClearTranscript() {
        val text = fullTranscript.toString().trim()
        clearTranscription()
        if (text.isNotEmpty()) serviceScope.launch(dispatchers.io) { history.insert(text) }
    }

    override fun clearTranscription() {
        fullTranscript.setLength(0)
        _transcription.value = ""
        _activeSoundEvents.value = emptyList()
    }

    private fun prepareWhisper(): Boolean {
        val model = whisperModels.availableModels.find { it.id == prefs.selectedModelId }
            ?: whisperModels.availableModels.first()
        if (!whisperModels.isModelDownloaded(model)) {
            HarkLog.i(TAG, "No model downloaded, skipping Whisper initialization.")
            _captionStatus.value = CaptionStatus.Missing
            return false
        }
        _captionStatus.value = CaptionStatus.Loading
        val file = whisperModels.modelFile(model)
        if (!file.exists()) {
            HarkLog.e(TAG, "Whisper model file not found: ${file.absolutePath}")
            audioEngine.sendError(getString(R.string.error_model_file_corrupt))
            _captionStatus.value = CaptionStatus.Failed
            return false
        }
        HarkLog.i(TAG, "Initializing Whisper with model: ${file.name}")
        val ok = audioEngine.initWhisper(file.absolutePath)
        _captionStatus.value = if (ok) CaptionStatus.Ready else CaptionStatus.Failed
        if (!ok) {
            HarkLog.e(TAG, "Failed to initialize Whisper")
            audioEngine.sendError(getString(R.string.error_whisper_init_failed))
        }
        return ok
    }

    private suspend fun meterLoop() {
        var approvedRoute: Int? = null
        while (currentCoroutineContext().isActive) {
            approvedRoute = checkRealRoute(approvedRoute)
            _meter.value = AudioMeter(audioEngine.getTranscriptionLevel(), audioEngine.getSoundHue())
            delay(50) // 20 fps
        }
    }

    /**
     * Second lock on the speaker, at the audio callback. The native engine plays only to the one
     * device approved here. When Android moves the stream on its own (a headset drops and sound
     * goes to the loudspeaker), the callback is already silent; this check, within 50 ms, then
     * approves the new device only if it is not the phone's own speaker or earpiece.
     * Returns the route id this decision was made for (null = decide again next tick).
     */
    private fun checkRealRoute(last: Int?): Int? {
        val routed = audioEngine.routedOutput()
        if (routed == last) return last
        if (routed == AudioEngine.ROUTE_UNKNOWN) return routed   // OpenSL ES: the Kotlin mute rule alone applies
        val d = devices
        if (routed > 0 && !d.hasOutput(routed)) {
            audioEngine.approveOutput(0)   // a device the list has not caught up with yet: silent, retry
            return null
        }
        val safe = routed > 0 && !d.isBuiltInOutput(routed)
        audioEngine.approveOutput(if (safe) routed else 0)
        HarkLog.i(TAG, "Real output route: device $routed -> ${if (safe) "approved" else "silent (phone speaker/earpiece or mirrored)"}")
        return routed
    }

    private suspend fun transcriptionLoop() {
        val maxBufferSize = SAMPLE_RATE * 15 // 15 s, room for slow transcriptions
        val audioBuffer = FloatArray(maxBufferSize)
        var accumulated = 0

        while (currentCoroutineContext().isActive) {
            val space = maxBufferSize - accumulated
            if (space > 0) {
                val read = audioEngine.readTranscriptionData(audioBuffer, accumulated, space)
                if (read > 0) accumulated += read
            }
            if (accumulated < SAMPLE_RATE) { delay(200); continue }

            // Too quiet: don't transcribe (Whisper invents text in silence); keep only recent audio.
            if (_meter.value.level < prefs.silenceThreshold) {
                if (accumulated > SAMPLE_RATE * 3) {
                    System.arraycopy(audioBuffer, accumulated - SAMPLE_RATE, audioBuffer, 0, SAMPLE_RATE)
                    accumulated = SAMPLE_RATE
                }
                delay(500)
                continue
            }

            val p = prefs
            val started = System.currentTimeMillis()
            val result = audioEngine.transcribe(
                audioData = audioBuffer.copyOfRange(0, accumulated),
                threads = p.whisperThreads,
                language = p.whisperLanguage,
                translate = p.whisperTranslate,
            )
            val took = System.currentTimeMillis() - started
            if (!currentCoroutineContext().isActive) break

            val isSilence = "[SILENCE]" in result || "[EMPTY]" in result || "[NO_RESULT]" in result
            val isError = result.startsWith("ERROR")
            withContext(dispatchers.main) {
                _activeSoundEvents.value =
                    detectSoundEvents(_activeSoundEvents.value, result, System.currentTimeMillis())
                if (!isError && !isSilence && result.isNotBlank()) {
                    if (fullTranscript.isNotEmpty()) fullTranscript.append(' ')
                    fullTranscript.append(result.trim())
                    _transcription.value = fullTranscript.toString()
                }
            }
            when {
                !isError && !isSilence && result.isNotBlank() -> accumulated = 0
                isSilence -> if (accumulated >= 40_000) {
                    val keep = SAMPLE_RATE / 2
                    System.arraycopy(audioBuffer, accumulated - keep, audioBuffer, 0, keep)
                    accumulated = keep
                }
                accumulated >= maxBufferSize - SAMPLE_RATE -> {
                    val discard = maxBufferSize / 2
                    System.arraycopy(audioBuffer, discard, audioBuffer, 0, maxBufferSize - discard)
                    accumulated = maxBufferSize - discard
                    HarkLog.w(TAG, "Transcription buffer overflow, discarding old data.")
                }
            }
            delay(if (took > 1000) 100L else 300L)
        }
    }

    private fun requestAudioFocus(): Boolean {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener(audioFocusChangeListener)
            .build()
        audioFocusRequest = request
        return audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    private fun abandonAudioFocus() {
        audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        audioFocusRequest = null
    }

    override fun onDestroy() {
        HarkLog.i(TAG, "onDestroy")
        stopStreaming()
        // The queued engine stop runs first on the lane, then the scope goes.
        serviceScope.launch(engineLane) { serviceScope.cancel() }
        super.onDestroy()
    }

    private companion object {
        const val TAG = "AudioStreamingService"
        const val NOTIFICATION_ID = 1
        const val SAMPLE_RATE = 16_000 // Whisper's input rate
        const val WAKE_LOCK_MAX_MS = 12 * 60 * 60 * 1000L
    }
}
