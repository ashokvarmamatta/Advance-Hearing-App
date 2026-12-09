package com.thivyanstudios.hark.audio

/**
 * Snapshot of the native engine's health, read with [AudioEngine.getDiagnostics].
 * Indices mirror `HarkAudioEngine::Diag` in cpp/hark_audio_engine.h; append-only on both sides.
 * Latencies are MEASURED from stream timestamps (calculateLatencyMillis); null = not yet known.
 */
data class EngineDiagnostics(
    val state: EngineState,
    val restarts: Int,
    val outputLatencyMs: Float?,
    val inputLatencyMs: Float?,
    val processingLatencyMs: Float?,
    val totalLatencyMs: Float?,
    val outputExclusive: Boolean,
    val inputExclusive: Boolean,
    val outputLowLatency: Boolean,
    val inputLowLatency: Boolean,
    val outputMmap: Boolean,
    val inputMmap: Boolean,
    val outputXRuns: Int,
    val inputXRuns: Int,
    val outputBufferFrames: Int,
    val outputBurstFrames: Int,
    val sampleRate: Int,
    val transcriptionDrops: Long,
    val cpuPercent: Float?,
    val lateCallbacks: Long,
) {
    /** True when the engine got the fast path it asked for on both streams. */
    val fastPath: Boolean get() = outputLowLatency && inputLowLatency && outputExclusive

    companion object {
        const val SIZE = 20

        fun fromArray(d: FloatArray): EngineDiagnostics {
            fun known(i: Int) = d.getOrElse(i) { -1f }.takeIf { it >= 0f }
            fun flag(i: Int) = d.getOrElse(i) { 0f } >= 0.5f
            fun count(i: Int) = d.getOrElse(i) { 0f }.coerceAtLeast(0f)
            return EngineDiagnostics(
                state = EngineState.fromCode(d.getOrElse(0) { 0f }.toInt()),
                restarts = count(1).toInt(),
                outputLatencyMs = known(2), inputLatencyMs = known(3),
                processingLatencyMs = known(4), totalLatencyMs = known(5),
                outputExclusive = flag(6), inputExclusive = flag(7),
                outputLowLatency = flag(8), inputLowLatency = flag(9),
                outputMmap = flag(10), inputMmap = flag(11),
                outputXRuns = count(12).toInt(), inputXRuns = count(13).toInt(),
                outputBufferFrames = count(14).toInt(), outputBurstFrames = count(15).toInt(),
                sampleRate = count(16).toInt(), transcriptionDrops = count(17).toLong(),
                cpuPercent = known(18), lateCallbacks = count(19).toLong(),
            )
        }
    }
}

enum class EngineState(val code: Int) {
    Stopped(0), Running(1), Restarting(2), Failed(3);

    companion object {
        fun fromCode(code: Int) = entries.firstOrNull { it.code == code } ?: Stopped
    }
}
