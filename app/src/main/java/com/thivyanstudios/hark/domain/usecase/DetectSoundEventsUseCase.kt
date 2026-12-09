package com.thivyanstudios.hark.domain.usecase

import com.thivyanstudios.hark.domain.model.SoundEvent

/**
 * Turns Whisper's non-speech tags ("[music]", "[applause]", ...) into short-lived sound-event
 * chips. An event stays visible for [lifetimeMs] after it was last heard.
 */
class DetectSoundEventsUseCase(private val lifetimeMs: Long = 3_000) {

    operator fun invoke(current: List<SoundEvent>, transcription: String, now: Long): List<SoundEvent> {
        val text = transcription.lowercase()
        val heard = TAGS.filter { (_, markers) -> markers.any { it in text } }.map { it.first }
        val alive = current.filter { now - it.timestamp <= lifetimeMs }.toMutableList()
        for (label in heard) {
            val i = alive.indexOfFirst { it.label == label }
            if (i >= 0) alive[i] = alive[i].copy(timestamp = now) else alive += SoundEvent(label, now)
        }
        return alive
    }

    private companion object {
        val TAGS = listOf(
            "Music" to listOf("[music]", "♪"),
            "Laughter" to listOf("[laughing]", "(laughter)"),
            "Applause" to listOf("[clapping]", "[applause]"),
            "Doorbell" to listOf("[doorbell]"),
            "Dog Bark" to listOf("[dog barking]"),
            "Siren" to listOf("[siren]"),
        )
    }
}
