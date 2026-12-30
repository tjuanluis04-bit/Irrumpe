package com.irrumpe.app

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.irrumpe.app.ui.FrameStyle
import com.irrumpe.app.ui.FrameView
import com.irrumpe.app.ui.WRAP
import com.irrumpe.app.ui.dp
import com.irrumpe.app.ui.gradient
import com.irrumpe.app.ui.label
import com.irrumpe.app.ui.linear
import com.irrumpe.app.ui.padToBars
import com.irrumpe.app.ui.ripple
import com.irrumpe.app.ui.rounded
import com.irrumpe.app.ui.themedSwitch
import com.irrumpe.app.ui.vertical

/** Permisos, elección de marco y ajustes. */
class MainActivity : Activity() {

    private val prefs by lazy { Prefs(this) }
    private val content by lazy { vertical().also { it.setPadding(dp(20), dp(16), dp(20), dp(24)) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(content)

        val bar = LinearLayout(this)
        bar.setPadding(dp(16), dp(10), dp(16), dp(14))
        bar.addView(button(R.string.preview, primary = true) { showPreview() }, linear(0, dp(54), weight = 1f))
        bar.addView(
            button(R.string.real_test, primary = false) { realTest() },
            linear(0, dp(54), start = 12, weight = 1f),
        )

        val root = vertical()
        root.setBackgroundColor(getColor(R.color.bg))
        root.addView(scroll, linear(height = 0, weight = 1f))
        root.addView(bar)
        root.setOnApplyWindowInsetsListener { view, insets ->
            view.padToBars(insets)
            insets
        }
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        populate() // Los permisos pudieron cambiar en Ajustes.
        if (hasListenerAccess() && !NotifListener.isConnected) {
            NotificationListenerService.requestRebind(ComponentName(this, NotifListener::class.java))
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val denied = grantResults.isNotEmpty() && grantResults[0] != PackageManager.PERMISSION_GRANTED
        if (requestCode == REQUEST_POST && denied && Build.VERSION.SDK_INT >= 33 &&
            !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            // Android ya no muestra el diálogo: hay que ir a Ajustes.
            launch(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
        }
    }

    // ---------------------------------------------------------------- Pantalla

    private fun populate() {
        content.removeAllViews()
        content.addView(header())
        content.addView(statusCard(), linear(top = 20))
        section(R.string.section_permissions, permissionsCard())
        section(R.string.section_frame, framePicker())
        section(R.string.section_behavior, behaviorCard())
        section(R.string.section_apps, appsCard())
    }

    private fun section(titleRes: Int, body: View) {
        val title = label(12f, getColor(R.color.text_muted), bold = true, text = getString(titleRes))
        title.isAllCaps = true
        title.letterSpacing = 0.12f
        content.addView(title, linear(top = 26))
        content.addView(body, linear(top = 10))
    }

    private fun header(): View {
        val header = LinearLayout(this)
        header.gravity = Gravity.CENTER_VERTICAL
        val logo = ImageView(this)
        logo.setImageResource(R.mipmap.ic_launcher)
        logo.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        header.addView(logo, linear(dp(56), dp(56)))
        val titles = vertical()
        titles.addView(label(28f, getColor(R.color.text), bold = true, text = getString(R.string.app_name)))
        titles.addView(label(13f, getColor(R.color.text_muted), text = getString(R.string.tagline)))
        header.addView(titles, linear(0, start = 14, weight = 1f))
        return header
    }

    private fun statusCard(): View {
        val missing = !hasListenerAccess() || !Settings.canDrawOverlays(this)
        val active = prefs.enabled && !missing
        val (titleRes, detailRes) = when {
            missing -> R.string.status_missing to R.string.status_missing_detail
            prefs.enabled -> R.string.status_on to R.string.status_on_detail
            else -> R.string.status_off to R.string.status_off_detail
        }

        val card = LinearLayout(this)
        card.gravity = Gravity.CENTER_VERTICAL
        card.setPadding(dp(20), dp(20), dp(16), dp(20))
        card.background = if (active) {
            gradient(24, getColor(R.color.hero_start), getColor(R.color.hero_end))
        } else {
            rounded(getColor(R.color.surface), 24, getColor(if (missing) R.color.warning else R.color.outline))
        }
        val texts = vertical()
        texts.addView(label(20f, getColor(R.color.text), bold = true, text = getString(titleRes)))
        texts.addView(label(14f, getColor(R.color.text_soft), text = getString(detailRes)), linear(top = 4))
        card.addView(texts, linear(0, weight = 1f))
        val master = themedSwitch(prefs.enabled) { value ->
            prefs.enabled = value
            content.postDelayed({ populate() }, 220) // Deja terminar la animación del interruptor.
        }
        master.contentDescription = getString(R.string.status_on)
        card.addView(master, linear(WRAP, start = 12))
        return card
    }

    private fun permissionsCard(): View {
        val card = card()
        val listener = hasListenerAccess()
        val overlay = Settings.canDrawOverlays(this)
        card.addView(
            permissionRow(R.drawable.ic_listen, R.string.perm_listener, R.string.perm_listener_detail, listener) {
                openListenerSettings()
            },
        )
        card.addView(
            permissionRow(R.drawable.ic_layers, R.string.perm_overlay, R.string.perm_overlay_detail, overlay) {
                openOverlaySettings()
            },
        )
        if (Build.VERSION.SDK_INT >= 33) {
            card.addView(
                permissionRow(R.drawable.ic_send, R.string.perm_post, R.string.perm_post_detail, canPost()) {
                    requestPost()
                },
            )
            if (!listener || !overlay) {
                val params = linear()
                params.setMargins(dp(10), dp(6), dp(10), dp(8))
                card.addView(restrictedHelp(), params)
            }
        }
        return card
    }

    /** Android bloquea estos permisos a los APK instalados a mano hasta que se autoriza. */
    private fun restrictedHelp(): View {
        val box = vertical()
        box.background = rounded(getColor(R.color.surface_high), 16, getColor(R.color.warning))
        box.setPadding(dp(14), dp(12), dp(14), dp(4))
        box.addView(label(14f, getColor(R.color.warning), bold = true, text = getString(R.string.restricted_title)))
        box.addView(
            label(13f, getColor(R.color.text_soft), text = getString(R.string.restricted_text)),
            linear(top = 4),
        )
        val info = label(14f, getColor(R.color.accent_alt), bold = true, text = getString(R.string.open_app_info))
        info.gravity = Gravity.CENTER_VERTICAL
        info.setOnClickListener { openAppInfo() }
        box.addView(info, linear(WRAP, dp(48)))
        return box
    }

    private fun framePicker(): View {
        val strip = LinearLayout(this)
        val tiles = ArrayList<Pair<FrameStyle, View>>()
        fun highlight() {
            for ((style, tile) in tiles) {
                val selected = style == prefs.style
                tile.isSelected = selected
                tile.background = rounded(
                    getColor(if (selected) R.color.surface_high else R.color.surface),
                    22,
                    getColor(if (selected) R.color.accent_alt else R.color.outline),
                    if (selected) 2 else 1,
                )
            }
        }
        for (style in FrameStyle.entries) {
            val tile = vertical()
            tile.setPadding(dp(6), dp(6), dp(6), dp(10))

            val preview = FrameLayout(this)
            preview.background = rounded(style.scrim or 0xFF000000.toInt(), 16)
            preview.clipToOutline = true
            val frame = FrameView(this, resources.displayMetrics.density * 0.42f)
            frame.style = style
            preview.addView(frame)
            preview.addView(miniCard(style), FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER))
            tile.addView(preview, linear(dp(104), dp(180)))

            val name = label(13f, getColor(R.color.text), bold = true, text = style.label)
            name.gravity = Gravity.CENTER
            tile.addView(name, linear(dp(104), top = 8))
            tile.setOnClickListener {
                prefs.style = style
                highlight()
            }
            tiles.add(style to tile)
            val params = linear(WRAP)
            params.marginEnd = dp(10)
            strip.addView(tile, params)
        }
        highlight()
        val scroll = HorizontalScrollView(this)
        scroll.isHorizontalScrollBarEnabled = false
        scroll.addView(strip)
        return scroll
    }

    private fun miniCard(style: FrameStyle): View {
        val card = vertical()
        card.background = rounded(style.card, 10)
        card.setPadding(dp(8), dp(8), dp(8), dp(8))
        fun bar(color: Int, width: Int, height: Int, top: Int) {
            val view = View(this)
            view.background = rounded(color, 4)
            card.addView(view, linear(dp(width), dp(height), top = top))
        }
        bar(style.accent, 14, 14, 0)
        bar(style.onCard, 42, 5, 6)
        bar(style.onCardMuted, 32, 4, 4)
        return card
    }

    private fun behaviorCard(): View {
        val card = card()
        card.addView(
            switchRow(R.drawable.ic_trash, R.string.opt_cancel, R.string.opt_cancel_detail, prefs.cancelOnClose) {
                prefs.cancelOnClose = it
            },
        )
        card.addView(
            switchRow(R.drawable.ic_lock, R.string.opt_lock, R.string.opt_lock_detail, prefs.showOnLockScreen) {
                prefs.showOnLockScreen = it
            },
        )
        card.addView(
            switchRow(R.drawable.ic_eye_off, R.string.opt_hide, R.string.opt_hide_detail, prefs.hideContentOnLock) {
                prefs.hideContentOnLock = it
            },
        )
        card.addView(
            switchRow(R.drawable.ic_star, R.string.opt_important, R.string.opt_important_detail, prefs.importantOnly) {
                prefs.importantOnly = it
            },
        )
        card.addView(
            switchRow(R.drawable.ic_vibrate, R.string.opt_vibrate, R.string.opt_vibrate_detail, prefs.vibrate) {
                prefs.vibrate = it
            },
        )
        card.addView(autoCloseRow())
        return card
    }

    private fun autoCloseRow(): View {
        val box = vertical()
        box.addView(
            row(R.drawable.ic_timer, getString(R.string.auto_close), getString(R.string.auto_close_detail), null),
        )
        val chips = LinearLayout(this)
        chips.setPadding(dp(6), 0, dp(14), dp(10))
        val options = listOf(0, 10, 30, 60).map { seconds ->
            val text = if (seconds == 0) {
                getString(R.string.auto_close_never)
            } else {
                getString(R.string.auto_close_seconds, seconds)
            }
            val chip = label(13f, bold = true, text = text)
            chip.gravity = Gravity.CENTER
            seconds to chip
        }
        fun highlight() {
            for ((seconds, chip) in options) {
                val selected = prefs.autoCloseSeconds == seconds
                chip.isSelected = selected
                chip.setTextColor(getColor(if (selected) R.color.bg else R.color.text))
                chip.background = rounded(getColor(if (selected) R.color.accent_alt else R.color.surface_high), 20)
            }
        }
        for ((seconds, chip) in options) {
            chip.setOnClickListener {
                prefs.autoCloseSeconds = seconds
                highlight()
            }
            chips.addView(chip, linear(0, dp(40), start = 8, weight = 1f))
        }
        highlight()
        box.addView(chips)
        return box
    }

    private fun appsCard(): View {
        val card = card()
        val blocked = prefs.blockedApps.size
        val detail = if (blocked == 0) getString(R.string.apps_all) else getString(R.string.apps_blocked, blocked)
        val chevron = ImageView(this)
        chevron.setImageResource(R.drawable.ic_chevron)
        chevron.imageTintList = ColorStateList.valueOf(getColor(R.color.text_muted))
        val row = row(R.drawable.ic_apps, getString(R.string.apps_row), detail, chevron)
        row.background = ripple(null, 18)
        row.setOnClickListener { startActivity(Intent(this, AppsActivity::class.java)) }
        card.addView(row)
        return card
    }

    // ---------------------------------------------------------------- Piezas

    private fun card(): LinearLayout {
        val card = vertical()
        card.background = rounded(getColor(R.color.surface), 22, getColor(R.color.outline))
        card.setPadding(dp(4), dp(6), dp(4), dp(6))
        return card
    }

    private fun row(iconRes: Int, title: String, subtitle: String, trailing: View?): LinearLayout {
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(12), dp(12), dp(12), dp(12))
        row.minimumHeight = dp(68)

        val icon = ImageView(this)
        icon.setImageResource(iconRes)
        icon.imageTintList = ColorStateList.valueOf(getColor(R.color.accent_alt))
        icon.background = rounded(getColor(R.color.surface_high), 12)
        icon.scaleType = ImageView.ScaleType.CENTER
        icon.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        row.addView(icon, linear(dp(40), dp(40)))

        val texts = vertical()
        texts.addView(label(15f, getColor(R.color.text), bold = true, text = title))
        texts.addView(label(13f, getColor(R.color.text_muted), text = subtitle))
        row.addView(texts, linear(0, start = 14, weight = 1f))

        if (trailing != null) row.addView(trailing, linear(WRAP, start = 10))
        return row
    }

    private fun switchRow(
        iconRes: Int,
        titleRes: Int,
        subtitleRes: Int,
        checked: Boolean,
        onChange: (Boolean) -> Unit,
    ): View {
        val toggle = themedSwitch(checked, onChange)
        toggle.contentDescription = getString(titleRes)
        val row = row(iconRes, getString(titleRes), getString(subtitleRes), toggle)
        row.background = ripple(null, 18)
        row.setOnClickListener { toggle.toggle() }
        return row
    }

    private fun permissionRow(
        iconRes: Int,
        titleRes: Int,
        subtitleRes: Int,
        granted: Boolean,
        onGrant: () -> Unit,
    ): View {
        val trailing: View = if (granted) {
            ImageView(this).also {
                it.setImageResource(R.drawable.ic_check)
                it.imageTintList = ColorStateList.valueOf(getColor(R.color.success))
                it.contentDescription = getString(R.string.granted)
            }
        } else {
            label(13f, getColor(R.color.bg), bold = true, text = getString(R.string.grant)).also {
                it.background = rounded(getColor(R.color.warning), 16)
                it.setPadding(dp(14), dp(7), dp(14), dp(7))
            }
        }
        val row = row(iconRes, getString(titleRes), getString(subtitleRes), trailing)
        if (!granted) {
            row.background = ripple(null, 18)
            row.setOnClickListener { onGrant() }
        }
        return row
    }

    private fun button(textRes: Int, primary: Boolean, onClick: () -> Unit): TextView {
        val color = getColor(if (primary) R.color.bg else R.color.text)
        val button = label(15f, color, bold = true, text = getString(textRes))
        button.gravity = Gravity.CENTER
        val shape = if (primary) {
            gradient(27, getColor(R.color.accent), getColor(R.color.accent_alt))
        } else {
            rounded(getColor(R.color.surface), 27, getColor(R.color.outline))
        }
        button.background = ripple(shape, 27)
        button.setOnClickListener { onClick() }
        return button
    }

    // ---------------------------------------------------------------- Acciones

    private fun showPreview() {
        if (!Settings.canDrawOverlays(this)) {
            toast(R.string.need_overlay)
            openOverlaySettings()
            return
        }
        InvasionController.post(this, Alert.preview(this))
    }

    private fun realTest() {
        when {
            !hasListenerAccess() || !Settings.canDrawOverlays(this) -> toast(R.string.need_permissions)
            !prefs.enabled -> toast(R.string.need_enabled)
            !canPost() -> requestPost()
            else -> {
                toast(R.string.test_scheduled)
                val app = applicationContext
                Handler(Looper.getMainLooper()).postDelayed({ TestNotification.post(app) }, 5000)
            }
        }
    }

    private fun hasListenerAccess(): Boolean {
        val service = ComponentName(this, NotifListener::class.java)
        return if (Build.VERSION.SDK_INT >= 27) {
            getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(service)
        } else {
            Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
                ?.contains(service.flattenToString()) == true
        }
    }

    private fun canPost(): Boolean = Build.VERSION.SDK_INT < 33 ||
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun requestPost() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_POST)
        }
    }

    private fun openListenerSettings() {
        val general = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        if (Build.VERSION.SDK_INT >= 30) {
            val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                ComponentName(this, NotifListener::class.java).flattenToString(),
            )
            launch(detail, general)
        } else {
            launch(general)
        }
    }

    private fun openOverlaySettings() = launch(
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
    )

    private fun openAppInfo() = launch(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
    )

    /** Abre la primera pantalla que exista: cada fabricante recorta Ajustes a su gusto. */
    private fun launch(vararg intents: Intent) {
        for (intent in intents) {
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // Probar la siguiente.
            }
        }
    }

    private fun toast(textRes: Int) = Toast.makeText(this, textRes, Toast.LENGTH_LONG).show()

    private companion object {
        const val REQUEST_POST = 1
    }
}
