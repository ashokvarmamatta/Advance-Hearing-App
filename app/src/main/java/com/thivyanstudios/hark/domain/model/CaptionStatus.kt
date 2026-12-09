package com.thivyanstudios.hark.domain.model

/** Where live captions stand, so the screen can say it instead of showing an empty page. */
enum class CaptionStatus {
    /** Not streaming, or captions are turned off. */
    Off,
    /** Captions are on but no speech model is downloaded. */
    Missing,
    /** The speech model is being loaded into memory. */
    Loading,
    /** Captions are running. */
    Ready,
    /** The model file could not be loaded. */
    Failed,
}
