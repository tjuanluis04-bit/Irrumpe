package com.irrumpe.app

import android.content.Context
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.Display
import android.view.WindowManager
import com.irrumpe.app.ui.FrameStyle
import com.irrumpe.app.ui.InvasionView

/** Muestra la invasión en una ventana por encima de cualquier app. */
class OverlayPresenter(private val app: Context) {

    private var view: InvasionView? = null
    private var windows: WindowManager? = null

    fun show(alert: Alert, style: FrameStyle, total: Int) {
        view?.let {
            it.bind(alert, style, total, hidden = false)
            return
        }
        if (!Settings.canDrawOverlays(app)) return

        val context = ContextThemeWrapper(windowContext(), R.style.Theme_Irrumpe)
        val manager = context.getSystemService(WindowManager::class.java)
        val fresh = InvasionView(context)
        fresh.actions = object : InvasionView.Actions {
            override fun onClose() = InvasionController.close()
            override fun onOpen() = InvasionController.open(app)
            override fun onCloseAll() = InvasionController.closeAll()
        }
        fresh.bind(alert, style, total, hidden = false)
        try {
            manager.addView(fresh, layoutParams())
        } catch (e: RuntimeException) { // Permiso revocado o restricción del fabricante.
            Log.w("Irrumpe", "No se pudo mostrar el marco", e)
            return
        }
        view = fresh
        windows = manager
        fresh.enter()
    }

    fun hide(animate: Boolean = true) {
        val shown = view ?: return
        val manager = windows ?: return
        view = null
        val remove = {
            try {
                manager.removeViewImmediate(shown)
            } catch (e: IllegalArgumentException) {
                Log.w("Irrumpe", "La ventana ya no estaba", e)
            }
        }
        if (animate) shown.exit { remove() } else remove()
    }

    private fun windowContext(): Context {
        if (Build.VERSION.SDK_INT < 30) return app
        val display = app.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        return app.createDisplayContext(display)
            .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    }

    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.TRANSLUCENT,
    ).also {
        if (Build.VERSION.SDK_INT >= 30) {
            it.fitInsetsTypes = 0
            it.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= 28) {
            it.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }
}
