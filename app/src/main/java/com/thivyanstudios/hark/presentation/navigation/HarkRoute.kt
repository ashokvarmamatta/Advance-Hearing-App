package com.thivyanstudios.hark.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Top-level destinations. Serializable so the back stack survives process death. */
@Serializable
sealed interface HarkRoute : NavKey {
    @Serializable data object Home : HarkRoute
    @Serializable data object Transcribe : HarkRoute
    @Serializable data object History : HarkRoute
    @Serializable data object Settings : HarkRoute
}
