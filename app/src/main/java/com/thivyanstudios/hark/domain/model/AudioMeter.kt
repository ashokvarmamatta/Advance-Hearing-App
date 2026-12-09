package com.thivyanstudios.hark.domain.model

/** Live input level (0..1) and sound-character hue (0 = tonal .. 1 = noisy). */
data class AudioMeter(val level: Float = 0f, val hue: Float = 0f)
