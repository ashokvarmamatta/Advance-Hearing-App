package com.thivyanstudios.hark.audio

import java.util.Locale
import java.util.Date
import java.text.SimpleDateFormat
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import androidx.core.content.FileProvider
import com.thivyanstudios.hark.R
import com.thivyanstudios.hark.core.log.HarkLog
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** A selectable audio device. id matches AudioDeviceInfo.id; id == AUTO means system default. */
data class AudioDeviceOption(val id: Int, val label: String) {
    companion object { const val AUTO = -1 }
}

/**
 * Kotlin face of the native engine (Oboe full-duplex stream + DSP chain + Whisper).
 *
 * Stays in package `com.thivyanstudios.hark.audio`: the JNI symbols in jni_bridge.cpp and
 * whisper_bridge.cpp are named after this class (Java_com_thivyanstudios_hark_audio_AudioEngine_*),
 * so moving it would break every native call.
 *
 * There is no Kotlin fallback engine. The old one (AudioStreamManager / DefaultAudioProcessor,
 * deleted) was a raw mic-to-output loop without limiter or noise handling, and nothing started it
 * any more. If the native engine cannot start, nothing is played and the user is told.
 *
 * Threading: start/stop/recording are called from the service's single engine lane (see
 * AudioStreamingService), the setters from any thread (the native side uses atomics).
 */
class AudioEngine(private val context: Context) {

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _errorEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val errorEvents: SharedFlow<String> = _errorEvents.asSharedFlow()

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @Volatile private var nativeHandle: Long = 0
    private val diagBuffer = FloatArray(EngineDiagnostics.SIZE)

    init {
        loadNativeLibrary()
    }

    private fun loadNativeLibrary() {
        if (nativeHandle != 0L) return
        try {
            System.loadLibrary("hark")
            nativeHandle = nativeCreate()
            if (nativeHandle != 0L) HarkLog.i(TAG, "Native engine created")
        } catch (e: UnsatisfiedLinkError) { // an Error, not an Exception
            HarkLog.e(TAG, "Failed to load native library", e)
        } catch (e: SecurityException) {
            HarkLog.e(TAG, "Failed to load native library", e)
        }
    }

    val isAvailable: Boolean get() = nativeHandle != 0L

    /** Opens and starts the streams. Returns false (and reports why) if the engine cannot run. */
    fun start(): Boolean {
        if (_isStreaming.value) return true
        loadNativeLibrary()
        val ok = callNative(false) { nativeStart(it, optimalSampleRate(), optimalFramesPerBurst()) }
        if (!ok) {
            HarkLog.e(TAG, "Native audio engine failed to start; not streaming")
            sendError("Audio engine could not start. Nothing is being played.")
        }
        _isStreaming.value = ok
        return ok
    }

    fun stop() {
        if (!_isStreaming.value) return
        if (_isRecording.value) stopRecording()
        // Measured over the whole session, so read it before the streams close.
        getDiagnostics()?.let { d ->
            HarkLog.i(
                TAG, "Session latency (measured): out=${d.outputLatencyMs} ms in=${d.inputLatencyMs} ms " +
                    "dsp=${d.processingLatencyMs} ms total=${d.totalLatencyMs} ms; fastPath=${d.fastPath} " +
                    "(outExclusive=${d.outputExclusive} outMmap=${d.outputMmap} inMmap=${d.inputMmap}); " +
                    "xruns out=${d.outputXRuns} in=${d.inputXRuns}; restarts=${d.restarts}; " +
                    "transcriptionDrops=${d.transcriptionDrops}; cpu=${d.cpuPercent}%"
            )
        }
        callNative(Unit) { nativeStop(it) }
        _isStreaming.value = false
    }

    fun sendError(message: String) {
        _errorEvents.tryEmit(message)
    }

    private fun optimalSampleRate(): Int =
        audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull() ?: 48000

    private fun optimalFramesPerBurst(): Int =
        audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull() ?: 192

    // --- Parameters (all cheap atomics on the native side) ---

    /** Output makeup gain, linear. */
    fun setMicrophoneGain(gain: Float) = callNative(Unit) { nativeSetMicrophoneGain(it, gain) }

    /** Mic input sensitivity, linear, applied before processing. */
    fun setInputGain(gain: Float) = callNative(Unit) { nativeSetInputGain(it, gain) }

    /** Pin the mic input device (<=0 = automatic). Applies on the next stream start. */
    fun setInputDeviceId(deviceId: Int) = callNative(Unit) { nativeSetInputDeviceId(it, deviceId) }

    /** Pin the output device (<=0 = automatic). Applies on the next stream start. */
    fun setOutputDeviceId(deviceId: Int) = callNative(Unit) { nativeSetOutputDeviceId(it, deviceId) }

    /** 0..1 amount of noise suppression (HPF blend + gate strength + denoiser). */
    fun setNoiseSuppressionLevel(amount: Float) =
        callNative(Unit) { nativeSetNoiseSuppressionLevel(it, amount.coerceIn(0f, 1f)) }

    /** 0..1 depth of WDRC dynamic compression (lifts quiet sounds, caps loud). */
    fun setDynamicsLevel(amount: Float) = callNative(Unit) { nativeSetDynamicsLevel(it, amount.coerceIn(0f, 1f)) }

    fun setTranscriptModeEnabled(enabled: Boolean) = callNative(Unit) { nativeSetTranscriptModeEnabled(it, enabled) }

    /** -1.0 = full left ear, 0 = centred, +1.0 = full right ear. */
    fun setEarBalance(balance: Float) = callNative(Unit) { nativeSetEarBalance(it, balance.coerceIn(-1f, 1f)) }

    /** Mic focus: -1 = far (e.g. a TV), 0 = neutral, +1 = near (own voice). */
    fun setProximityFocus(focus: Float) = callNative(Unit) { nativeSetProximityFocus(it, focus.coerceIn(-1f, 1f)) }

    /** Silence the monitor output (capture, processing, meters and recording keep running). */
    fun setOutputMuted(muted: Boolean) = callNative(Unit) { nativeSetOutputMuted(it, muted) }

    /**
     * The output device the stream REALLY plays to, as AAudio reports it: a device id, 0 for
     * several/none (never safe), or [ROUTE_UNKNOWN] when the platform cannot say (OpenSL ES).
     */
    fun routedOutput(): Int = callNative(ROUTE_UNKNOWN) { nativeRoutedOutput(it) }

    /** Allow playback to this one device id (0 = none). The audio callback stays silent on any other route. */
    fun approveOutput(deviceId: Int) = callNative(Unit) { nativeApproveOutput(it, deviceId) }

    /** 0..1 depth of own-voice reduction (turns down sound much louder than a talker). */
    fun setOwnVoiceReduction(amount: Float) =
        callNative(Unit) { nativeSetOwnVoiceReduction(it, amount.coerceIn(0f, 1f)) }

    // --- Meters and transcription feed ---

    fun readTranscriptionData(target: FloatArray, offset: Int = 0, numFrames: Int = target.size): Int =
        callNative(0) { nativeReadTranscriptionData(it, target, offset, numFrames) }

    fun getTranscriptionLevel(): Float = callNative(0f) { nativeGetTranscriptionLevel(it) }

    /** 0..1 "sound character" hue (zero-crossing proxy): low = tonal (music/voice), high = noise. */
    fun getSoundHue(): Float = callNative(0f) { nativeGetSoundHue(it) }

    /** Measured latency, granted stream modes, xruns and restart count; null when the engine is absent. */
    fun getDiagnostics(): EngineDiagnostics? = synchronized(diagBuffer) {
        val n = callNative(0) { nativeGetDiagnostics(it, diagBuffer) }
        if (n > 0) EngineDiagnostics.fromArray(diagBuffer.copyOf()) else null
    }

    // --- Whisper ---

    fun initWhisper(modelPath: String): Boolean =
        isAvailable && try { nativeInitWhisper(modelPath) } catch (_: UnsatisfiedLinkError) { false }

    fun transcribe(audioData: FloatArray, threads: Int, language: String, translate: Boolean): String {
        if (!isAvailable) return "ERROR: Lib not loaded"
        return try {
            nativeTranscribe(audioData, audioData.size, threads, language, translate)
        } catch (_: UnsatisfiedLinkError) { "ERROR: JNI fail" }
    }

    fun releaseWhisper() {
        if (isAvailable) try { nativeReleaseWhisper() } catch (_: UnsatisfiedLinkError) {}
    }

    // --- Diagnostic WAV recording (raw mic + processed output) ---

    /**
     * Each take gets its own folder (recordings/take-<time>/), so a new take never overwrites the
     * last one and export still finds it after the app restarts. Only the newest [KEEP_TAKES]
     * takes are kept, so recordings cannot fill the phone.
     */
    fun startRecording() {
        if (_isRecording.value) return
        val dir = File(recordingsDir(), "take-" + TAKE_FORMAT.format(Date())).apply { mkdirs() }
        val mic = File(dir, "mic_input.wav")
        val out = File(dir, "processed_output.wav")
        val ok = callNative(false) { nativeStartRecording(it, mic.absolutePath, out.absolutePath, optimalSampleRate()) }
        if (ok) {
            _isRecording.value = true
            HarkLog.i(TAG, "Recording to ${dir.absolutePath}")
            pruneOldTakes()
        } else {
            dir.deleteRecursively()
            sendError("Could not start recording")
        }
    }

    private fun recordingsDir() = File(context.filesDir, "recordings")

    private fun takes(): List<File> =
        recordingsDir().listFiles { f -> f.isDirectory && f.name.startsWith("take-") }
            ?.sortedByDescending { it.name }.orEmpty()

    private fun pruneOldTakes() = takes().drop(KEEP_TAKES).forEach { it.deleteRecursively() }

    /** The newest finished take, or the single take older versions wrote to debug/. */
    private fun latestTakeFiles(): List<File> {
        val dirs = takes() + File(context.filesDir, "debug")
        return dirs.asSequence()
            .map { d -> listOf("mic_input.wav", "processed_output.wav").map { File(d, it) }.filter { it.exists() && it.length() > 44L } }
            .firstOrNull { it.isNotEmpty() }.orEmpty()
    }

    fun stopRecording() {
        if (!_isRecording.value) return
        callNative(Unit) { nativeStopRecording(it) }
        _isRecording.value = false
    }

    /** Share the recorded WAV files (mic + processed output) via a chooser. */
    fun exportRecordings() {
        if (_isRecording.value) stopRecording()
        val files = latestTakeFiles()
        if (files.isEmpty()) { sendError("No recording to export yet — record first."); return }
        try {
            val uris = ArrayList<Uri>(files.map {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
            })
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "audio/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, context.getString(R.string.export_recordings_chooser_title)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            HarkLog.e(TAG, "Export failed", e)
            sendError("Export failed: ${e.message}")
        }
    }

    private inline fun <T> callNative(fallback: T, action: (Long) -> T): T {
        val h = nativeHandle
        if (h == 0L) return fallback
        return try { action(h) } catch (_: UnsatisfiedLinkError) { fallback }
    }

    // --- Native definitions ---

    private external fun nativeCreate(): Long
    private external fun nativeStart(handle: Long, sampleRate: Int, framesPerBurst: Int): Boolean
    private external fun nativeStop(handle: Long)
    private external fun nativeSetMicrophoneGain(handle: Long, gain: Float)
    private external fun nativeSetInputGain(handle: Long, gain: Float)
    private external fun nativeSetInputDeviceId(handle: Long, deviceId: Int)
    private external fun nativeSetOutputDeviceId(handle: Long, deviceId: Int)
    private external fun nativeSetTranscriptModeEnabled(handle: Long, enabled: Boolean)
    private external fun nativeSetEarBalance(handle: Long, balance: Float)
    private external fun nativeSetNoiseSuppressionLevel(handle: Long, amount: Float)
    private external fun nativeSetDynamicsLevel(handle: Long, amount: Float)
    private external fun nativeStartRecording(handle: Long, micPath: String, outPath: String, rate: Int): Boolean
    private external fun nativeStopRecording(handle: Long)
    private external fun nativeSetProximityFocus(handle: Long, focus: Float)
    private external fun nativeSetOwnVoiceReduction(handle: Long, amount: Float)
    private external fun nativeSetOutputMuted(handle: Long, muted: Boolean)
    private external fun nativeRoutedOutput(handle: Long): Int
    private external fun nativeApproveOutput(handle: Long, deviceId: Int)
    private external fun nativeReadTranscriptionData(handle: Long, target: FloatArray, offset: Int, numFrames: Int): Int
    private external fun nativeGetTranscriptionLevel(handle: Long): Float
    private external fun nativeGetSoundHue(handle: Long): Float
    private external fun nativeGetDiagnostics(handle: Long, out: FloatArray): Int

    private external fun nativeInitWhisper(modelPath: String): Boolean
    private external fun nativeTranscribe(audioData: FloatArray, len: Int, threads: Int, language: String, translate: Boolean): String
    private external fun nativeReleaseWhisper()

    companion object {
        private const val TAG = "AudioEngine"
        /** [routedOutput]: the platform cannot report the real route (RouteWatch::kRouteUnknown). */
        const val ROUTE_UNKNOWN = -1
        private const val KEEP_TAKES = 5
        private val TAKE_FORMAT = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
    }
}
