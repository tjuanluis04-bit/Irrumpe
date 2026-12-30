package com.irrumpe.app

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * La cola de notificaciones pendientes y dónde se muestran: ventana superpuesta si el
 * teléfono está en uso, pantalla propia si está bloqueado. Todo ocurre en el hilo principal.
 */
@SuppressLint("StaticFieldLeak") // Las referencias se sueltan al vaciar la cola o destruir la pantalla.
object InvasionController {

    private const val MAX_QUEUE = 20

    private val queue = ArrayList<Alert>()

    /** key -> contenido ya recibido, para no reinvadir con repeticiones. */
    private val seen = HashMap<String, String>()

    private val handler = Handler(Looper.getMainLooper())
    private val expire = Runnable { dropCurrent() }
    private var timedFor: String? = null

    private lateinit var app: Context
    private var overlay: OverlayPresenter? = null
    private var lockScreen: LockScreenActivity? = null

    val current: Alert? get() = queue.firstOrNull()
    val size: Int get() = queue.size

    fun post(context: Context, alert: Alert) {
        app = context.applicationContext
        val before = seen.put(alert.key, alert.signature)
        val index = queue.indexOfFirst { it.key == alert.key }
        if (index >= 0) {
            queue[index] = alert
            present(announce = index == 0 && before != alert.signature)
            return
        }
        if (before == alert.signature) return
        if (before != null && alert.onlyAlertOnce) return
        if (queue.size >= MAX_QUEUE) queue.removeAt(1)
        queue.add(alert)
        present(announce = true)
    }

    fun onRemoved(key: String) {
        seen.remove(key)
        if (queue.removeAll { it.key == key }) present(announce = false)
    }

    fun onUnlocked() {
        if (queue.isNotEmpty()) present(announce = false)
    }

    /** La ✕: quita el marco actual y, si así se configuró, también la notificación. */
    fun close() {
        if (queue.isEmpty()) return
        val alert = queue.removeAt(0)
        if (Prefs(app).cancelOnClose) NotifListener.cancel(alert.key)
        present(announce = false)
    }

    fun closeAll() {
        if (queue.isEmpty()) return
        if (Prefs(app).cancelOnClose) queue.forEach { NotifListener.cancel(it.key) }
        queue.clear()
        present(announce = false)
    }

    fun open(context: Context) {
        val alert = current ?: return
        if (send(context, alert) && alert.autoCancel) NotifListener.cancel(alert.key)
        // Se va a otra app: seguir tapándola no tiene sentido. El resto queda en la barra.
        queue.clear()
        present(announce = false)
    }

    fun attach(screen: LockScreenActivity) {
        lockScreen = screen
    }

    fun detach(screen: LockScreenActivity) {
        if (lockScreen === screen) lockScreen = null
    }

    private fun present(announce: Boolean) {
        val alert = current
        if (alert == null) {
            handler.removeCallbacks(expire)
            timedFor = null
            overlay?.hide()
            lockScreen?.finish()
            return
        }
        val prefs = Prefs(app)
        if (isLocked()) {
            overlay?.hide(animate = false)
            if (!prefs.showOnLockScreen) return // Aparecerá al desbloquear.
            lockScreen?.render()
            if (announce) {
                // Permitido desde segundo plano gracias a "Mostrar sobre otras apps".
                app.startActivity(
                    Intent(app, LockScreenActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        } else {
            lockScreen?.finish()
            val presenter = overlay ?: OverlayPresenter(app).also { overlay = it }
            presenter.show(alert, prefs.style, queue.size)
        }
        if (announce && prefs.vibrate) vibrate()
        restartTimer(alert, prefs.autoCloseSeconds)
    }

    private fun isLocked(): Boolean =
        app.getSystemService(KeyguardManager::class.java).isKeyguardLocked ||
            !app.getSystemService(PowerManager::class.java).isInteractive

    private fun restartTimer(alert: Alert, seconds: Int) {
        val id = alert.key + alert.signature
        if (id == timedFor) return
        handler.removeCallbacks(expire)
        timedFor = id
        if (seconds > 0) handler.postDelayed(expire, seconds * 1000L)
    }

    /** Cierre automático: solo quita el marco; la notificación se queda en la barra. */
    private fun dropCurrent() {
        if (queue.isNotEmpty()) queue.removeAt(0)
        timedFor = null
        present(announce = false)
    }

    /** @return true si se disparó la acción original de la notificación. */
    private fun send(context: Context, alert: Alert): Boolean {
        val action = alert.contentIntent
        if (action != null) {
            try {
                if (Build.VERSION.SDK_INT >= 34) {
                    val options = ActivityOptions.makeBasic()
                    @Suppress("DEPRECATION")
                    options.setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                    )
                    action.send(context, 0, null, null, null, null, options.toBundle())
                } else {
                    action.send()
                }
                return true
            } catch (_: PendingIntent.CanceledException) {
                // Caducada: se abre la app sin más.
            }
        }
        context.packageManager.getLaunchIntentForPackage(alert.packageName)?.let {
            context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        return false
    }

    @Suppress("DEPRECATION")
    private fun vibrate() {
        val vibrator = app.getSystemService(Vibrator::class.java) ?: return
        vibrator.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 60, 80, 140), -1),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build(),
        )
    }
}
