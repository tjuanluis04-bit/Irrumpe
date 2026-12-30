package com.irrumpe.app

import android.app.Notification
import android.app.NotificationManager
import android.service.notification.NotificationListenerService.Ranking
import android.service.notification.StatusBarNotification

/** Decide qué notificaciones merecen invadir la pantalla. */
object NotificationFilter {

    private val skippedCategories = setOf(
        Notification.CATEGORY_CALL,
        Notification.CATEGORY_ALARM,
        Notification.CATEGORY_TRANSPORT,
        Notification.CATEGORY_NAVIGATION,
        Notification.CATEGORY_SERVICE,
        Notification.CATEGORY_PROGRESS,
    )

    private val notAMessage = Notification.FLAG_ONGOING_EVENT or
        Notification.FLAG_NO_CLEAR or
        Notification.FLAG_FOREGROUND_SERVICE or
        Notification.FLAG_GROUP_SUMMARY

    fun shouldInvade(sbn: StatusBarNotification, ranking: Ranking?, prefs: Prefs, ownPackage: String): Boolean {
        val notification = sbn.notification
        val fromUs = sbn.packageName == ownPackage
        if (fromUs && sbn.tag != TestNotification.TAG) return false
        if (!fromUs && sbn.packageName in prefs.blockedApps) return false
        if (notification.flags and notAMessage != 0) return false

        // Llamadas y alarmas traen su propia pantalla: taparla impediría contestar.
        if (notification.category in skippedCategories || notification.fullScreenIntent != null) return false

        val extras = notification.extras
        if (extras.getInt(Notification.EXTRA_PROGRESS_MAX) > 0) return false
        if (extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)) return false
        if (extras.getString(Notification.EXTRA_TEMPLATE)?.contains("MediaStyle") == true) return false

        if (ranking != null) {
            if (prefs.importantOnly && ranking.importance < NotificationManager.IMPORTANCE_DEFAULT) return false
            if (!ranking.matchesInterruptionFilter()) return false // Respeta "No molestar".
        }
        return true
    }
}
