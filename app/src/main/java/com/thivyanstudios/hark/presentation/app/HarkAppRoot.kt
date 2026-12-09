package com.thivyanstudios.hark.presentation.app

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.thivyanstudios.hark.presentation.history.HistoryRoute
import com.thivyanstudios.hark.presentation.home.HomeRoute
import com.thivyanstudios.hark.presentation.navigation.BottomNavBar
import com.thivyanstudios.hark.presentation.navigation.HarkRoute
import com.thivyanstudios.hark.presentation.settings.SettingsRoute
import com.thivyanstudios.hark.presentation.theme.HarkToast
import com.thivyanstudios.hark.presentation.theme.LocalHapticsEnabled
import com.thivyanstudios.hark.presentation.transcribe.TranscribeRoute
import kotlinx.coroutines.flow.Flow

/**
 * App shell: Navigation 3 back stack + edge-attached bottom bar + snackbar.
 *
 * Tabs: the stack is always [Home] or [Home, tab]. Picking a tab replaces whatever is above Home,
 * so a tab can never be trapped under another one, and Back from any tab returns to Home.
 */
@Composable
fun HarkAppRoot(state: AppUiState.Ready, messages: Flow<String>) {
    val backStack = rememberNavBackStack(HarkRoute.Home)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(messages) {
        messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
        }
    }
    // Transcribe/History disappear when no model is left or the user hides them.
    LaunchedEffect(state.showTranscriptionTabs) {
        if (!state.showTranscriptionTabs) backStack.removeAll { it == HarkRoute.Transcribe || it == HarkRoute.History }
    }

    CompositionLocalProvider(LocalHapticsEnabled provides state.hapticFeedbackEnabled) {
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        HarkToast(snackbarData = data, icon = Icons.Default.Info)
                    }
                },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    BottomNavBar(
                        currentRoute = (backStack.lastOrNull() as? HarkRoute) ?: HarkRoute.Home,
                        onNavigate = { backStack.selectTab(it) },
                        hapticFeedbackEnabled = state.hapticFeedbackEnabled,
                        isModelAvailable = state.showTranscriptionTabs,
                    )
                },
            ) { innerPadding ->
                NavDisplay(
                    backStack = backStack,
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                    popTransitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                    entryProvider = { key ->
                        NavEntry(key) {
                            // Every destination draws its own opaque background, so the screen
                            // underneath never shows through during a transition.
                            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                when (key) {
                                    HarkRoute.Transcribe -> TranscribeRoute()
                                    HarkRoute.History -> HistoryRoute()
                                    HarkRoute.Settings -> SettingsRoute()
                                    else -> HomeRoute()
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}

private fun NavBackStack<NavKey>.selectTab(tab: HarkRoute) {
    if (lastOrNull() == tab) return
    removeAll { it != HarkRoute.Home }
    if (tab != HarkRoute.Home) add(tab)
}
