package com.irrumpe.app

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.os.SystemClock
import android.service.notification.StatusBarNotification

/** Lo que el marco necesita saber de una notificación. */
class Alert(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: CharSequence,
    val text: CharSequence,
    val time: Long,
    val icon: Drawable?,
    val picture: Drawable? = null,
    val contentIntent: PendingIntent? = null,
    val autoCancel: Boolean = false,
    val secret: Boolean = false,
    val onlyAlertOnce: Boolean = false,
) {
    /** Cambia solo si cambia lo que se ve: sirve para ignorar repeticiones. */
    val signature: String get() = "$title\u0000$text"

    companion object {

        /** Notificación falsa para "Ver marco": no necesita permiso de lectura. */
        fun preview(context: Context) = Alert(
            key = "irrumpe:preview:${SystemClock.uptimeMillis()}",
            packageName = context.packageName,
            appName = context.getString(R.string.app_name),
            title = context.getString(R.string.preview_title),
            text = context.getString(R.string.test_text),
            time = System.currentTimeMillis(),
            icon = load { context.packageManager.getApplicationIcon(context.packageName) },
        )

        fun from(context: Context, sbn: StatusBarNotification): Alert? {
            val notification = sbn.notification
            val extras = notification.extras

            val title = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)
                ?: extras.getCharSequence(Notification.EXTRA_TITLE)
                ?: ""
            val text = messages(extras)
                ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
                ?: extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n")
                ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)
                ?: ""
            if (title.isBlank() && text.isBlank()) return null

            val packages = context.packageManager
            val app = try {
                packages.getApplicationInfo(sbn.packageName, 0)
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
            val appName = app?.let { packages.getApplicationLabel(it).toString() }
                ?: sbn.packageName.substringAfterLast('.')
            // La foto del contacto si la hay; si no, el icono de la app.
            val icon = load { notification.getLargeIcon()?.loadDrawable(context) }
                ?: load { app?.let { packages.getApplicationIcon(it) } }
                ?: load { notification.smallIcon?.loadDrawable(context) }

            return Alert(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                title = title,
                text = text,
                time = sbn.postTime,
                icon = icon,
                picture = picture(context, extras),
                contentIntent = notification.contentIntent,
                autoCancel = notification.flags and Notification.FLAG_AUTO_CANCEL != 0,
                secret = notification.visibility == Notification.VISIBILITY_SECRET,
                onlyAlertOnce = notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0,
            )
        }

        /** Últimos mensajes de una conversación (WhatsApp, Telegram, etc.). */
        @Suppress("DEPRECATION")
        private fun messages(extras: Bundle): CharSequence? {
            val items = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return null
            val lines = items.filterIsInstance<Bundle>().takeLast(3).mapNotNull { message ->
                val body = message.getCharSequence("text") ?: return@mapNotNull null
                val sender = message.getCharSequence("sender")
                if (sender.isNullOrBlank()) body.toString() else "$sender: $body"
            }
            return lines.joinToString("\n").ifBlank { null }
        }

        @Suppress("DEPRECATION")
        private fun picture(context: Context, extras: Bundle): Drawable? = load {
            val bitmap = extras.getParcelable<Parcelable>(Notification.EXTRA_PICTURE) as? Bitmap
            when {
                bitmap != null -> BitmapDrawable(context.resources, bitmap)
                Build.VERSION.SDK_INT >= 31 ->
                    (extras.getParcelable<Parcelable>(Notification.EXTRA_PICTURE_ICON) as? Icon)?.loadDrawable(context)
                else -> null
            }
        }

        /** Los recursos de otras apps pueden fallar al cargar; sin imagen es mejor que sin marco. */
        private fun load(block: () -> Drawable?): Drawable? =
            try {
                block()
            } catch (_: Exception) {
                null
            }
    }
}
