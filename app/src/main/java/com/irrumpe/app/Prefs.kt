package com.irrumpe.app

import android.content.Context
import android.content.SharedPreferences
import com.irrumpe.app.ui.FrameStyle

class Prefs(context: Context) {

    private val store: SharedPreferences =
        context.applicationContext.getSharedPreferences("irrumpe", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = store.getBoolean("enabled", true)
        set(value) = put { putBoolean("enabled", value) }

    var style: FrameStyle
        get() = FrameStyle.fromId(store.getString("style", null))
        set(value) = put { putString("style", value.id) }

    /** Si la ✕ además borra la notificación de la barra de estado. */
    var cancelOnClose: Boolean
        get() = store.getBoolean("cancel_on_close", false)
        set(value) = put { putBoolean("cancel_on_close", value) }

    var showOnLockScreen: Boolean
        get() = store.getBoolean("lock_screen", true)
        set(value) = put { putBoolean("lock_screen", value) }

    var hideContentOnLock: Boolean
        get() = store.getBoolean("lock_hide", true)
        set(value) = put { putBoolean("lock_hide", value) }

    var importantOnly: Boolean
        get() = store.getBoolean("important_only", true)
        set(value) = put { putBoolean("important_only", value) }

    var vibrate: Boolean
        get() = store.getBoolean("vibrate", false)
        set(value) = put { putBoolean("vibrate", value) }

    /** 0 = no se cierra solo. */
    var autoCloseSeconds: Int
        get() = store.getInt("auto_close", 0)
        set(value) = put { putInt("auto_close", value) }

    /** Paquetes silenciados. Se guarda la lista negra para que las apps nuevas entren por defecto. */
    var blockedApps: Set<String>
        get() = store.getStringSet("blocked", null)?.toHashSet() ?: emptySet()
        set(value) = put { putStringSet("blocked", HashSet(value)) }

    private fun put(change: SharedPreferences.Editor.() -> Unit) {
        val editor = store.edit()
        editor.change()
        editor.apply()
    }
}
