package com.irrumpe.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** Publica una notificación de verdad para probar el recorrido completo. */
object TestNotification {

    /** Las notificaciones propias solo invaden si llevan esta etiqueta. */
    const val TAG = "irrumpe-test"
    private const val CHANNEL = "pruebas"
    private var nextId = 1

    fun post(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.test_channel), NotificationManager.IMPORTANCE_HIGH),
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val text = context.getString(R.string.test_text)
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_irrumpe)
            .setContentTitle(context.getString(R.string.test_title))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(TAG, nextId++, notification)
    }
}
