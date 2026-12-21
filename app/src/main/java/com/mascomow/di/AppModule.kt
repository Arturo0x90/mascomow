package com.mascomow.di

import com.mascomow.data.local.MascomowDatabase
import com.mascomow.data.preferences.SessionDataStore
import com.mascomow.data.repository.AuthRepository
import com.mascomow.data.repository.DogRepository
import com.mascomow.data.repository.MeetupRepository
import com.mascomow.data.repository.SettingsRepository
import com.mascomow.device.LocationProvider
import com.mascomow.device.MeetupNotifier
import com.mascomow.ui.RootViewModel
import com.mascomow.ui.screens.dogdetail.DogDetailViewModel
import com.mascomow.ui.screens.home.HomeViewModel
import com.mascomow.ui.screens.login.LoginViewModel
import com.mascomow.ui.screens.meetupdetail.MeetupDetailViewModel
import com.mascomow.ui.screens.meetups.MeetupsViewModel
import com.mascomow.ui.screens.profile.ProfileViewModel
import com.mascomow.ui.screens.register.RegisterViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * Módulo de Koin: la "receta" para construir cada objeto de la app.
 * - `single { ... }`: se crea una sola instancia que se comparte (base de datos, repositorios...).
 * - `get()`: Koin busca por tipo la dependencia que necesita el constructor.
 * Se lee de arriba abajo, de las capas más bajas (datos) a las más altas (ViewModels).
 */
val appModule = module {

    // --- Datos locales ---
    single { MascomowDatabase.create(androidContext()) }
    single { get<MascomowDatabase>().userDao() }
    single { get<MascomowDatabase>().dogDao() }
    single { get<MascomowDatabase>().reviewDao() }
    single { get<MascomowDatabase>().meetupDao() }
    single { SessionDataStore(androidContext()) }

    // --- Repositorios ---
    single { AuthRepository(userDao = get(), dogDao = get(), sessionDataStore = get()) }
    single { DogRepository(dogDao = get(), reviewDao = get(), sessionDataStore = get()) }
    single { MeetupRepository(meetupDao = get(), sessionDataStore = get(), dogRepository = get()) }
    single { SettingsRepository(sessionDataStore = get()) }

    // --- Dispositivo (sensores y servicios del sistema) ---
    single { LocationProvider(androidContext()) }
    single { MeetupNotifier(androidContext()) }

    // --- ViewModels (viewModel { } los liga al ciclo de vida de su pantalla) ---
    viewModel { RootViewModel(authRepository = get()) }
    viewModel { LoginViewModel(authRepository = get()) }
    viewModel { RegisterViewModel(authRepository = get()) }
    viewModel { HomeViewModel(dogRepository = get(), settingsRepository = get(), locationProvider = get()) }
    viewModel { MeetupsViewModel(meetupRepository = get(), settingsRepository = get(), locationProvider = get()) }
    viewModel { ProfileViewModel(authRepository = get(), dogRepository = get(), settingsRepository = get(), locationProvider = get()) }
    // Este ViewModel recibe un parámetro de la pantalla (el id del perro) además de lo que inyecta Koin
    viewModel { (dogId: Long) -> DogDetailViewModel(dogId = dogId, dogRepository = get()) }

    viewModel { (meetupId: Long) ->
        MeetupDetailViewModel(
            meetupId = meetupId,
            meetupRepository = get(),
            settingsRepository = get(),
            locationProvider = get(),
            meetupNotifier = get(),
        )
    }
}
