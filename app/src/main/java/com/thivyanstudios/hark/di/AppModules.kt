package com.thivyanstudios.hark.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.thivyanstudios.hark.audio.AudioEngine
import com.thivyanstudios.hark.core.AppDispatchers
import com.thivyanstudios.hark.core.UserMessages
import com.thivyanstudios.hark.data.device.AudioDeviceRepository
import com.thivyanstudios.hark.data.preferences.UserPreferencesRepository
import com.thivyanstudios.hark.data.system.SystemSettingsProvider
import com.thivyanstudios.hark.data.transcription.TranscriptionRepository
import com.thivyanstudios.hark.data.transcription.local.HarkDatabase
import com.thivyanstudios.hark.data.whisper.WhisperModelManager
import com.thivyanstudios.hark.domain.usecase.ComputeEngineSettingsUseCase
import com.thivyanstudios.hark.domain.usecase.DetectSoundEventsUseCase
import com.thivyanstudios.hark.domain.usecase.ToggleStreamingUseCase
import com.thivyanstudios.hark.presentation.app.AppViewModel
import com.thivyanstudios.hark.presentation.history.HistoryViewModel
import com.thivyanstudios.hark.presentation.home.HomeViewModel
import com.thivyanstudios.hark.presentation.settings.SettingsViewModel
import com.thivyanstudios.hark.presentation.transcribe.TranscribeViewModel
import com.thivyanstudios.hark.service.AudioServiceManager
import com.thivyanstudios.hark.service.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Process-lifetime scope for app-wide hot flows (device list). */
val APP_SCOPE = named("appScope")

val coreModule = module {
    single { AppDispatchers() }
    single(APP_SCOPE) { CoroutineScope(SupervisorJob() + get<AppDispatchers>().main) }
    singleOf(::UserMessages)
}

val dataModule = module {
    single { get<Context>().dataStore }
    single {
        Room.databaseBuilder(get(), HarkDatabase::class.java, "hark_database").build()
    }
    single { get<HarkDatabase>().transcriptionDao() }
    singleOf(::TranscriptionRepository)
    singleOf(::UserPreferencesRepository)
    singleOf(::WhisperModelManager)
    singleOf(::SystemSettingsProvider)
    single { AudioDeviceRepository(get(), get(APP_SCOPE)) }
    singleOf(::AudioEngine)
    singleOf(::AudioServiceManager)
    singleOf(::NotificationHelper)
}

val domainModule = module {
    factory { ComputeEngineSettingsUseCase() }
    factory { DetectSoundEventsUseCase() }
    factory { ToggleStreamingUseCase() }
}

val presentationModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::TranscribeViewModel)
    viewModelOf(::HistoryViewModel)
    viewModelOf(::SettingsViewModel)
}

val appModules = listOf(coreModule, dataModule, domainModule, presentationModule)
