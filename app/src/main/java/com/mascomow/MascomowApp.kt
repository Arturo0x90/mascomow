package com.mascomow

import android.app.Application
import com.mascomow.device.MeetupNotifier
import com.mascomow.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

/**
 * Clase Application: se crea antes que ninguna Activity y vive tanto como el proceso.
 * Aquí se hace la inicialización global: arrancar Koin y crear el canal de notificaciones.
 */
class MascomowApp : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MascomowApp)
            modules(appModule)
        }
        // El canal debe existir antes de lanzar cualquier notificación
        MeetupNotifier.createNotificationChannel(this)
    }
}
