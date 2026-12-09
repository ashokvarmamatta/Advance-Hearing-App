package com.thivyanstudios.hark.domain.model

data class SoundEvent(
    val label: String,
    val timestamp: Long = System.currentTimeMillis()
)
