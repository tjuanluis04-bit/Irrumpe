package com.irrumpe.app

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** El sistema nos avisa aquí de cada notificación (requiere "Acceso a notificaciones"). */
class NotifListener : NotificationListenerService() {

    private val unlocked = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = InvasionController.onUnlocked()
    }
    private var receiving = false

    override fun onListenerConnected() {
        connected = this
        if (!receiving) {
            registerReceiver(unlocked, IntentFilter(Intent.ACTION_USER_PRESENT))
            receiving = true
        }
    }

    override fun onListenerDisconnected() {
        release()
        requestRebind(ComponentName(this, NotifListener::class.java))
    }

    override fun onDestroy() {
        release()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap) {
        val prefs = Prefs(this)
        if (!prefs.enabled || !Settings.canDrawOverlays(this)) return
        val ranking = Ranking().takeIf { rankingMap.getRanking(sbn.key, it) }
        if (!NotificationFilter.shouldInvade(sbn, ranking, prefs, packageName)) return
        Alert.from(this, sbn)?.let { InvasionController.post(this, it) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) = InvasionController.onRemoved(sbn.key)

    private fun release() {
        if (receiving) {
            unregisterReceiver(unlocked)
            receiving = false
        }
        if (connected === this) connected = null
    }

    companion object {
        private var connected: NotifListener? = null

        val isConnected: Boolean get() = connected != null

        fun cancel(key: String) {
            connected?.cancelNotification(key)
        }
    }
}
