package com.irrumpe.app.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import com.irrumpe.app.Alert
import com.irrumpe.app.R
import java.util.Date

/**
 * La invasión completa: fondo, marco animado, tarjeta y la ✕ en la esquina.
 * La usan la ventana superpuesta y la pantalla de bloqueo.
 */
@SuppressLint("ViewConstructor")
class InvasionView(context: Context) : FrameLayout(context) {

    interface Actions {
        fun onClose()
        fun onOpen()
        fun onCloseAll()
    }

    var actions: Actions? = null

    private val frame = FrameView(context).also {
        it.scrim = true
        it.cornerButton = true
    }
    private val holder = FrameLayout(context)
    private val card = SwipeLayout(context, context.dp(440))
    private val appIcon = ImageView(context)
    private val appName = context.label(14f, bold = true)
    private val time = context.label(12f)
    private val title = context.label(23f)
    private val message = context.label(16f)
    private val picture = ImageView(context)
    private val openButton = context.label(15f, bold = true)
    private val closeAllButton = context.label(14f, bold = true)
    private val closeButton = ImageButton(context)
    private val counter = context.label(13f, bold = true)

    private var boundContent: String? = null
    private var lastTap = 0L

    init {
        isClickable = true
        addView(frame, LayoutParams(MATCH, MATCH))

        holder.addView(card, LayoutParams(MATCH, WRAP, Gravity.CENTER))
        card.addView(
            ScrollView(context).also {
                it.isVerticalScrollBarEnabled = false
                it.addView(cardContent())
            },
            LayoutParams(MATCH, WRAP),
        )
        card.elevation = dp(12).toFloat()
        card.clipToOutline = true
        card.onSwiped = { actions?.onClose() }
        addView(holder, LayoutParams(MATCH, MATCH))

        closeButton.setImageResource(R.drawable.ic_close)
        closeButton.scaleType = ImageView.ScaleType.CENTER
        closeButton.setPadding(0, 0, 0, 0)
        closeButton.elevation = dp(14).toFloat()
        closeButton.contentDescription = context.getString(R.string.close_notification)
        closeButton.setOnClickListener { tap { actions?.onClose() } }
        addView(closeButton, LayoutParams(dp(56), dp(56), Gravity.TOP or Gravity.END))

        setOnApplyWindowInsetsListener { _, insets ->
            applySafeArea(safeArea(insets))
            insets
        }
        applySafeArea(Rect(0, statusBarHeight(), 0, 0))
    }

    private fun cardContent(): View {
        val column = context.vertical()
        column.setPadding(dp(22), dp(22), dp(22), dp(18))

        val header = LinearLayout(context)
        header.gravity = Gravity.CENTER_VERTICAL
        appIcon.scaleType = ImageView.ScaleType.CENTER_CROP
        appIcon.outlineProvider = context.roundOutline(14)
        appIcon.clipToOutline = true
        appIcon.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        header.addView(appIcon, context.linear(dp(48), dp(48)))
        val names = context.vertical()
        names.addView(appName)
        names.addView(time)
        header.addView(names, context.linear(0, start = 12, weight = 1f))
        counter.gravity = Gravity.CENTER
        counter.setPadding(dp(12), 0, dp(12), 0)
        header.addView(counter, context.linear(WRAP, dp(32), start = 8))
        column.addView(header)

        column.addView(title, context.linear(top = 18))
        message.setLineSpacing(0f, 1.15f)
        column.addView(message, context.linear(top = 8))

        picture.adjustViewBounds = true
        picture.maxHeight = dp(200)
        picture.scaleType = ImageView.ScaleType.CENTER_CROP
        picture.outlineProvider = context.roundOutline(18)
        picture.clipToOutline = true
        column.addView(picture, context.linear(top = 14))

        val buttons = LinearLayout(context)
        buttons.gravity = Gravity.END or Gravity.CENTER_VERTICAL
        closeAllButton.gravity = Gravity.CENTER
        closeAllButton.setPadding(dp(14), 0, dp(14), 0)
        closeAllButton.setOnClickListener { tap { actions?.onCloseAll() } }
        buttons.addView(closeAllButton, context.linear(WRAP, dp(48)))
        openButton.gravity = Gravity.CENTER
        openButton.setPadding(dp(32), 0, dp(32), 0)
        openButton.setText(R.string.open)
        openButton.setOnClickListener { tap { actions?.onOpen() } }
        buttons.addView(openButton, context.linear(WRAP, dp(48), start = 8))
        column.addView(buttons, context.linear(top = 20))
        return column
    }

    fun bind(alert: Alert, style: FrameStyle, total: Int, hidden: Boolean) {
        frame.style = style
        applyStyle(style)

        appIcon.setImageDrawable(alert.icon)
        appName.text = alert.appName
        time.text = DateFormat.getTimeFormat(context).format(Date(alert.time))
        title.text = if (hidden) context.getString(R.string.hidden_title) else alert.title
        title.visibility = if (title.text.isNullOrBlank()) GONE else VISIBLE
        message.text = if (hidden) context.getString(R.string.hidden_text) else alert.text
        message.visibility = if (message.text.isNullOrBlank()) GONE else VISIBLE
        val image = if (hidden) null else alert.picture
        picture.setImageDrawable(image)
        picture.visibility = if (image == null) GONE else VISIBLE

        counter.text = context.getString(R.string.more, total - 1)
        counter.visibility = if (total > 1) VISIBLE else GONE
        closeAllButton.text = context.getString(R.string.close_all, total)
        closeAllButton.visibility = counter.visibility

        val content = "${alert.key}|${alert.signature}|$hidden"
        if (boundContent != null && boundContent != content) swapIn()
        boundContent = content
    }

    private fun applyStyle(style: FrameStyle) {
        card.background = context.rounded(style.card, 28, withAlpha(style.accent, 120))
        appName.setTextColor(style.onCard)
        time.setTextColor(style.onCardMuted)
        title.setTextColor(style.onCard)
        title.typeface = Typeface.create(style.titleFont, Typeface.BOLD)
        message.setTextColor(style.onCardMuted)

        openButton.setTextColor(style.onAccent)
        openButton.background = context.ripple(context.gradient(24, style.accent, style.accentAlt), 24)
        closeAllButton.setTextColor(style.onCardMuted)
        closeAllButton.background = context.ripple(null, 24, withAlpha(style.accent, 60))

        closeButton.imageTintList = ColorStateList.valueOf(style.onCard)
        closeButton.background = context.ripple(
            context.rounded(style.card, 28, style.accent, 2).also { it.shape = GradientDrawable.RECTANGLE },
            28,
            withAlpha(style.accent, 90),
        )
        counter.setTextColor(style.onCard)
        counter.background = context.rounded(style.card, 18, style.accent)
    }

    fun enter() {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        frame.entrance = 0f
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1100
            interpolator = DecelerateInterpolator(1.4f)
            addUpdateListener { frame.entrance = it.animatedValue as Float }
            start()
        }
        card.alpha = 0f
        card.scaleX = 0.7f
        card.scaleY = 0.7f
        card.translationY = dp(40).toFloat()
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setStartDelay(180).setDuration(460).setInterpolator(OvershootInterpolator(1.3f)).start()
        closeButton.scaleX = 0f
        closeButton.scaleY = 0f
        closeButton.animate().scaleX(1f).scaleY(1f)
            .setStartDelay(420).setDuration(320).setInterpolator(OvershootInterpolator(2.2f)).start()
        ringIcon()
    }

    fun exit(onEnd: () -> Unit) {
        card.animate().scaleX(0.85f).scaleY(0.85f).setStartDelay(0).setDuration(180).start()
        animate().alpha(0f).setDuration(180).withEndAction { onEnd() }.start()
    }

    private fun swapIn() {
        card.animate().cancel()
        card.translationX = 0f
        card.translationY = 0f
        card.rotation = 0f
        card.alpha = 0f
        card.scaleX = 0.9f
        card.scaleY = 0.9f
        card.animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setStartDelay(0).setDuration(260).setInterpolator(OvershootInterpolator(1.2f)).start()
        ringIcon()
    }

    /** El icono se sacude como una campana. */
    private fun ringIcon() {
        ObjectAnimator.ofFloat(appIcon, View.ROTATION, 0f, -16f, 13f, -9f, 5f, 0f).apply {
            startDelay = 380
            duration = 600
            start()
        }
    }

    /** Evita que un doble toque cierre dos notificaciones. */
    private fun tap(action: () -> Unit) {
        val now = SystemClock.uptimeMillis()
        if (now - lastTap < 300) return
        lastTap = now
        action()
    }

    @Suppress("DEPRECATION")
    private fun safeArea(insets: WindowInsets): Rect {
        val area = if (Build.VERSION.SDK_INT >= 30) {
            val bars = insets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
            )
            Rect(bars.left, bars.top, bars.right, bars.bottom)
        } else {
            Rect(
                insets.systemWindowInsetLeft,
                insets.systemWindowInsetTop,
                insets.systemWindowInsetRight,
                insets.systemWindowInsetBottom,
            )
        }
        area.top = maxOf(area.top, statusBarHeight())
        return area
    }

    /** La barra de estado se dibuja por encima de la ventana: la ✕ nunca debe quedar debajo. */
    @SuppressLint("DiscouragedApi", "InternalInsetResource")
    private fun statusBarHeight(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else dp(24)
    }

    private fun applySafeArea(area: Rect) {
        frame.setSafeArea(area)
        holder.setPadding(area.left + dp(36), area.top + dp(78), area.right + dp(36), area.bottom + dp(44))
        (closeButton.layoutParams as LayoutParams).setMargins(0, area.top + dp(10), area.right + dp(10), 0)
        closeButton.requestLayout()
    }
}
