package com.mascomow.device

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mascomow.R

/**
 * Lanza la notificación al unirse a una quedada. Los ViewModels usan esta clase
 * y no necesitan conocer NotificationManager ni PendingIntent.
 */
class MeetupNotifier(private val context: Context) {

    /**
     * Desde Android 13 (API 33) las notificaciones necesitan el permiso POST_NOTIFICATIONS.
     * En versiones anteriores no existe ese permiso: siempre se pueden mostrar.
     */
    fun hasNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Avisa de que el usuario se ha unido a la quedada. Si no hay permiso, no hace nada. */
    @SuppressLint("MissingPermission") // lo comprobamos justo debajo
    fun notifyJoined(meetupId: Long, meetupTitle: String, dateText: String) {
        if (!hasNotificationPermission()) return

        // Al pulsar la notificación se abre la app (su pantalla de inicio)
        val openAppIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val pendingIntent = PendingIntent.getActivity(
            context,
            meetupId.toInt(),
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notification_joined_title))
            .setContentText(context.getString(R.string.notification_joined_text, meetupTitle, dateText))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true) // se descarta al pulsarla
            .build()

        // Usar el id de la quedada hace que unirse otra vez a la misma sustituya su notificación
        NotificationManagerCompat.from(context).notify(meetupId.toInt(), notification)
    }

    companion object {
        private const val CHANNEL_ID = "meetups"

        /**
         * Crea el canal de notificaciones (obligatorio desde Android 8 / API 26, nuestro minSdk).
         * Se llama una vez desde MascomowApp; crearlo varias veces no tiene efecto.
         */
        fun createNotificationChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notification_channel_description)
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
