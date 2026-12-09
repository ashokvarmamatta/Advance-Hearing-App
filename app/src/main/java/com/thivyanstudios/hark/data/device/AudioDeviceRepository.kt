package com.thivyanstudios.hark.data.device

import android.content.Context
import android.database.ContentObserver
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.thivyanstudios.hark.audio.AudioDeviceOption
import com.thivyanstudios.hark.audio.model.OutputRoute
import com.thivyanstudios.hark.core.log.HarkLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

/** Snapshot of the connected audio devices, rebuilt only when Android reports a change. */
data class AudioDevices(
    val inputs: List<AudioDeviceOption> = emptyList(),
    val outputs: List<AudioDeviceOption> = emptyList(),
    val route: OutputRoute = OutputRoute.NONE,
    internal val builtInMicId: Int = -1,
    internal val builtInOutputIds: Set<Int> = emptySet(),
) {
    fun hasInput(id: Int) = id > 0 && inputs.any { it.id == id }
    fun hasOutput(id: Int) = id > 0 && outputs.any { it.id == id }
    fun isBuiltInOutput(id: Int) = id > 0 && id in builtInOutputIds
    fun builtInMic() = builtInMicId
}

/**
 * Connected audio devices and the media volume, as flows.
 *
 * Before: every UI state emission (20 per second while streaming) called
 * AudioManager.getDevices() twice, which is a binder call into the audio server, on the main
 * thread. Now the device list is rebuilt only from AudioDeviceCallback, and the volume only when
 * the system settings change, so the volume keys still move the slider.
 */
class AudioDeviceRepository(
    private val context: Context,
    appScope: CoroutineScope,
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    val devices: StateFlow<AudioDevices> = callbackFlow {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>?) { trySend(snapshot()) }
            override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>?) { trySend(snapshot()) }
        }
        // registerAudioDeviceCallback also delivers the current devices once on registration.
        audioManager.registerAudioDeviceCallback(callback, mainHandler)
        trySend(snapshot())
        awaitClose { audioManager.unregisterAudioDeviceCallback(callback) }
    }.distinctUntilChanged()
        .stateIn(appScope, SharingStarted.Eagerly, snapshot())

    /** Media (STREAM_MUSIC) volume as 0..1. */
    val volume: StateFlow<Float> = callbackFlow {
        val observer = object : ContentObserver(mainHandler) {
            override fun onChange(selfChange: Boolean) { trySend(readVolume()) }
        }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        trySend(readVolume())
        awaitClose { context.contentResolver.unregisterContentObserver(observer) }
    }.map { (it * 100).roundToInt() / 100f }
        .distinctUntilChanged()
        .stateIn(appScope, SharingStarted.WhileSubscribed(5_000), readVolume())

    fun setVolume(fraction: Float) {
        runCatching {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (fraction.coerceIn(0f, 1f) * max).roundToInt(), 0)
        }.onFailure { HarkLog.w(TAG, "setVolume failed: ${it.message}") }
    }

    private fun readVolume(): Float = runCatching {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) 0f else audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }.getOrDefault(0f)

    private fun snapshot(): AudioDevices = runCatching {
        // System-internal ports (call audio feed, screen-record submix, FM tuner, echo
        // reference, car bus, network) are listed by the platform but nobody can listen with
        // or hear from them; showing them made the list read "Other, Other, Other".
        val ins = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
            .filter { it.type !in SYSTEM_PORT_TYPES }
        val outs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter { it.type !in SYSTEM_PORT_TYPES }
        AudioDevices(
            inputs = labelled(ins),
            outputs = labelled(outs),
            route = OutputRoute.fromConnectedTypes(outs.map { it.type }),
            builtInMicId = ins.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }?.id ?: -1,
            builtInOutputIds = outs.filter {
                it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER || it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE ||
                    it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE   // same body as the mic: feeds back
            }.map { it.id }.toSet(),
        )
    }.getOrElse {
        HarkLog.w(TAG, "Device query failed: ${it.message}")
        AudioDevices()
    }

    /**
     * The kind for the phone's own parts, "<product> (<kind>)" for add-ons, plus where on the phone a built-in mic sits (the platform's address:
     * "bottom", "back", "top"), and a number when two devices would still read the same.
     */
    private fun labelled(devices: List<AudioDeviceInfo>): List<AudioDeviceOption> {
        val base = devices.distinctBy { it.id }.map { d ->
            val where = d.address.takeIf {
                d.type == AudioDeviceInfo.TYPE_BUILTIN_MIC && it.isNotBlank() && it.any(Char::isLetter)
            }?.let { " (${it.lowercase()})" }.orEmpty()
            // The phone's own parts are named by what they are ("Phone mic (bottom)"), not by the
            // phone's model code; add-on devices keep their product name ("Galaxy Buds (Bluetooth)").
            val builtIn = d.type in BUILT_IN_TYPES || d.productName.isNullOrBlank() ||
                d.productName.toString() == Build.MODEL || d.productName.toString() == Build.DEVICE
            d.id to if (builtIn) "${typeLabel(d.type)}$where" else "${d.productName} (${typeLabel(d.type)})"
        }
        val seen = HashMap<String, Int>()
        return base.map { (id, label) ->
            val n = (seen[label] ?: 0) + 1
            seen[label] = n
            AudioDeviceOption(id, if (n == 1) label else "$label $n")
        }
    }

    private fun typeLabel(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Phone mic"
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone speaker"
        AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth (mic/call)"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth"
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired headset"
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired headphones"
        AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_ACCESSORY -> "USB"
        AudioDeviceInfo.TYPE_HEARING_AID -> "Hearing aid"
        else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
        ) "Bluetooth LE" else "Other"
    }

    private companion object {
        const val TAG = "AudioDeviceRepository"

        val BUILT_IN_TYPES = setOf(
            AudioDeviceInfo.TYPE_BUILTIN_MIC,
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE,
        )

        /** Ports that are plumbing, not something a person listens with or hears from.
         *  Literals for the ones newer than minSdk 28: 28 = TYPE_ECHO_REFERENCE (API 31). */
        val SYSTEM_PORT_TYPES = setOf(
            AudioDeviceInfo.TYPE_TELEPHONY,
            AudioDeviceInfo.TYPE_REMOTE_SUBMIX,
            AudioDeviceInfo.TYPE_FM,
            AudioDeviceInfo.TYPE_FM_TUNER,
            AudioDeviceInfo.TYPE_TV_TUNER,
            AudioDeviceInfo.TYPE_BUS,
            AudioDeviceInfo.TYPE_IP,
            28,
        )
    }
}
