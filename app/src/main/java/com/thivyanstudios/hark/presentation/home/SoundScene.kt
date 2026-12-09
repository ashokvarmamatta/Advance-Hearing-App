package com.thivyanstudios.hark.presentation.home

import androidx.annotation.StringRes
import com.thivyanstudios.hark.R
import kotlin.math.abs

/**
 * Four everyday settings in place of four sliders. A scene writes the same preferences the
 * Fine-tune sliders do, so the two never disagree: moving a slider away from every scene simply
 * shows no scene selected ("Custom").
 *
 * [TALK] equals the app's reset defaults, so a fresh install or "Reset" lands on Talk.
 */
enum class SoundScene(
    @param:StringRes val label: Int,
    val noise: Float,
    val dynamics: Float,
    val ownVoice: Float,
    val focus: Float,
) {
    TALK(R.string.scene_talk, noise = 0.75f, dynamics = 0.6f, ownVoice = 0.5f, focus = 0.5f),
    TV(R.string.scene_tv, noise = 0.5f, dynamics = 0.7f, ownVoice = 0.8f, focus = 0.85f),
    OUTDOORS(R.string.scene_outdoors, noise = 0.95f, dynamics = 0.75f, ownVoice = 0.6f, focus = 0.35f),
    QUIET(R.string.scene_quiet, noise = 0.3f, dynamics = 0.4f, ownVoice = 0.4f, focus = 0.5f);

    fun matches(noise: Float, dynamics: Float, ownVoice: Float, focus: Float): Boolean =
        near(noise, this.noise) && near(dynamics, this.dynamics) &&
            near(ownVoice, this.ownVoice) && near(focus, this.focus)

    companion object {
        fun of(noise: Float, dynamics: Float, ownVoice: Float, focus: Float): SoundScene? =
            entries.firstOrNull { it.matches(noise, dynamics, ownVoice, focus) }

        private fun near(a: Float, b: Float) = abs(a - b) < 0.02f
    }
}
