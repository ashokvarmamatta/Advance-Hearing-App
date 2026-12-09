package com.thivyanstudios.hark.core

object Constants {
    object Preferences {
        const val TIMEOUT_MILLIS = 5_000L
        const val DEFAULT_MODEL_ID = "ggml-base-q8_0"
        // +12 dB: a phone mic captures conversational speech near -50 dBFS, so 0 dB plays
        // it back quieter than it is in the room.
        const val DEFAULT_GAIN = 12.0f

        // Home-screen boost slider (0 dB = no boost .. MAX). Capped at +24 dB (~1600%, far
        // beyond a media player's 200%): higher slams the limiter into a painful noise wall.
        const val MIN_BOOST_GAIN = 0f
        const val MAX_BOOST_GAIN = 24f
    }
}
