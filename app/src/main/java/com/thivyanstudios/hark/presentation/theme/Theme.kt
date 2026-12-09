package com.thivyanstudios.hark.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Teal, onPrimary = TealInk,
    primaryContainer = Color(0xFF0F3B35), onPrimaryContainer = Color(0xFFB8F5E7),
    secondary = InkSoft, onSecondary = Night,
    background = Night, onBackground = Ink,
    surface = NightRaised, onSurface = Ink,
    surfaceVariant = NightCard, onSurfaceVariant = InkSoft,
    surfaceContainerLowest = Night, surfaceContainerLow = NightRaised,
    surfaceContainer = NightRaised, surfaceContainerHigh = NightCard, surfaceContainerHighest = NightCard,
    outline = NightLine, outlineVariant = Color(0xFF24303D),
    error = Coral, onError = Color(0xFF2B0C06),
    errorContainer = Color(0xFF5A2219), onErrorContainer = Color(0xFFFFDAD3),
)

private val LightColors = lightColorScheme(
    primary = TealDeep, onPrimary = Color.White,
    primaryContainer = Color(0xFFB8F0E3), onPrimaryContainer = Color(0xFF00201A),
    secondary = SlateSoft, onSecondary = Color.White,
    background = Paper, onBackground = Slate,
    surface = PaperRaised, onSurface = Slate,
    surfaceVariant = PaperCard, onSurfaceVariant = SlateSoft,
    surfaceContainerLowest = PaperRaised, surfaceContainerLow = Paper,
    surfaceContainer = PaperRaised, surfaceContainerHigh = PaperCard, surfaceContainerHighest = PaperCard,
    outline = PaperLine, outlineVariant = Color(0xFFDCE3EA),
    error = Color(0xFFB3261E), onError = Color.White,
    errorContainer = Color(0xFFFFDAD3), onErrorContainer = Color(0xFF410E0B),
)

/**
 * The brand theme. [dynamicColor] is kept for callers but ignored: wallpaper colours made the app
 * look different on every phone (and the same as every other app) and broke measured contrast.
 */
@Composable
fun HarkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content,
    )
}
