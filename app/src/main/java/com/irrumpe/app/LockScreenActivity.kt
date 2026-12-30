package com.irrumpe.app

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import com.irrumpe.app.ui.InvasionView

/** La misma invasión, por encima de la pantalla de bloqueo. */
class LockScreenActivity : Activity() {

    private lateinit var invasion: InvasionView
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.also {
                it.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
        } else {
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        }

        invasion = InvasionView(this)
        invasion.actions = object : InvasionView.Actions {
            override fun onClose() = InvasionController.close()
            override fun onOpen() = unlockAndOpen()
            override fun onCloseAll() = InvasionController.closeAll()
        }
        setContentView(invasion)
        InvasionController.attach(this)
        render()
        invasion.enter()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        render()
    }

    override fun onDestroy() {
        InvasionController.detach(this)
        super.onDestroy()
    }

    fun render() {
        val alert = InvasionController.current ?: return finish()
        val prefs = Prefs(this)
        val hidden = keyguard.isKeyguardLocked && (prefs.hideContentOnLock || alert.secret)
        invasion.bind(alert, prefs.style, InvasionController.size, hidden)
    }

    private fun unlockAndOpen() {
        if (!keyguard.isKeyguardLocked) {
            InvasionController.open(this)
            return
        }
        keyguard.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = InvasionController.open(this@LockScreenActivity)
            },
        )
    }
}
