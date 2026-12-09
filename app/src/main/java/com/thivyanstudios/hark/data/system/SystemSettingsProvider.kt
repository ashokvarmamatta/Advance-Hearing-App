package com.thivyanstudios.hark.data.system

import android.app.Application
import android.provider.Settings

class SystemSettingsProvider(private val application: Application) {
    fun isDeveloperOptionsEnabled(): Boolean {
        return Settings.Global.getInt(
            application.contentResolver,
            Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0
        ) != 0
    }
    
    val developmentSettingsUri = Settings.Global.getUriFor(Settings.Global.DEVELOPMENT_SETTINGS_ENABLED)
}
