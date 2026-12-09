package com.thivyanstudios.hark

import android.app.Application
import com.thivyanstudios.hark.core.log.HarkLog
import com.thivyanstudios.hark.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

/** Composition root: logging, then the Koin graph (di/AppModules.kt). */
class HarkApp : Application() {
    override fun onCreate() {
        super.onCreate()
        HarkLog.init(this)
        startKoin {
            androidContext(this@HarkApp)
            modules(appModules)
        }
    }
}
