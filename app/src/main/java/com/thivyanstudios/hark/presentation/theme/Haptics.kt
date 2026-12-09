package com.thivyanstudios.hark.presentation.theme

import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Whether the user's "Haptic feedback" setting is on. Provided once by the app shell
 * (HarkAppRoot) so design-system wrappers can honour it without threading a flag through
 * every screen. Defaults to false (previews, tests).
 */
val LocalHapticsEnabled = staticCompositionLocalOf { false }

/** Returns an onClick that performs a tap haptic (when enabled) and then runs [onClick]. */
@Composable
private fun withHaptic(onClick: () -> Unit): () -> Unit {
    val haptic = LocalHapticFeedback.current
    val enabled = LocalHapticsEnabled.current
    return {
        if (enabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onClick()
    }
}

/** Material 3 [IconButton] that vibrates on tap when haptics are enabled. */
@Composable
fun HarkIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    IconButton(onClick = withHaptic(onClick), modifier = modifier, enabled = enabled, content = content)
}

/** Material 3 [TextButton] (dialog actions) that vibrates on tap when haptics are enabled. */
@Composable
fun HarkTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    androidx.compose.material3.TextButton(onClick = withHaptic(onClick), modifier = modifier, content = content)
}

/** Material 3 [FloatingActionButton] that vibrates on tap when haptics are enabled. */
@Composable
fun HarkFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = FloatingActionButtonDefaults.containerColor,
    contentColor: Color = contentColorFor(containerColor),
    content: @Composable () -> Unit,
) {
    FloatingActionButton(
        onClick = withHaptic(onClick),
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        content = content,
    )
}

/** Material 3 [FilterChip] that vibrates on tap when haptics are enabled. */
@Composable
fun HarkFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    FilterChip(
        selected = selected,
        onClick = withHaptic(onClick),
        label = label,
        modifier = modifier,
        enabled = enabled,
    )
}
