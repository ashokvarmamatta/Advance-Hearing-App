package com.thivyanstudios.hark

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thivyanstudios.hark.core.log.HarkLog
import com.thivyanstudios.hark.presentation.app.AppUiState
import com.thivyanstudios.hark.presentation.app.AppViewModel
import com.thivyanstudios.hark.presentation.app.HarkAppRoot
import com.thivyanstudios.hark.presentation.theme.HarkTheme
import com.thivyanstudios.hark.service.AudioServiceManager
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    private val audioServiceManager: AudioServiceManager by inject()
    private val appViewModel: AppViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        HarkLog.i(TAG, "onCreate")
        // Hold the splash until the saved settings are read, so the first frame is the real UI.
        splashScreen.setKeepOnScreenCondition { appViewModel.uiState.value is AppUiState.Loading }
        enableEdgeToEdge()

        // The microphone is asked for when the user presses start (presentation/common/
        // PermissionRequest.kt), not here at launch.
        setContent {
            val state by appViewModel.uiState.collectAsStateWithLifecycle()
            val ready = state as? AppUiState.Ready ?: return@setContent

            LaunchedEffect(ready.keepScreenOn) {
                if (ready.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            HarkTheme {
                HarkAppRoot(state = ready, messages = appViewModel.messages)
            }
        }
        audioServiceManager.startService()
    }

    override fun onStart() {
        super.onStart()
        audioServiceManager.bindService()
    }

    override fun onStop() {
        super.onStop()
        audioServiceManager.unbindService()
    }

    private companion object { const val TAG = "MainActivity" }
}
