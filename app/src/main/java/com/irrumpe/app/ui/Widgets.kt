package com.irrumpe.app.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowInsets
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.irrumpe.app.R

const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

fun View.dp(value: Int): Int = context.dp(value)

fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha shl 24)

fun Context.label(sizeSp: Float, color: Int? = null, bold: Boolean = false, text: CharSequence? = null): TextView =
    TextView(this).also { view ->
        view.textSize = sizeSp
        if (color != null) view.setTextColor(color)
        if (bold) view.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        if (text != null) view.text = text
    }

fun Context.vertical(): LinearLayout = LinearLayout(this).also { it.orientation = LinearLayout.VERTICAL }

/** `width` y `height` en píxeles (o MATCH/WRAP); los márgenes en dp. */
fun Context.linear(
    width: Int = MATCH,
    height: Int = WRAP,
    top: Int = 0,
    start: Int = 0,
    weight: Float = 0f,
): LinearLayout.LayoutParams = LinearLayout.LayoutParams(width, height, weight).also {
    it.topMargin = dp(top)
    it.marginStart = dp(start)
}

fun Context.rounded(color: Int, radius: Int, stroke: Int? = null, strokeWidth: Int = 1): GradientDrawable =
    GradientDrawable().also {
        it.setColor(color)
        it.cornerRadius = dp(radius).toFloat()
        if (stroke != null) it.setStroke(dp(strokeWidth), stroke)
    }

fun Context.gradient(radius: Int, from: Int, to: Int): GradientDrawable =
    GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(from, to)).also {
        it.cornerRadius = dp(radius).toFloat()
    }

fun Context.ripple(content: Drawable?, radius: Int, color: Int = 0x33FFFFFF): RippleDrawable =
    RippleDrawable(ColorStateList.valueOf(color), content, rounded(Color.WHITE, radius))

fun Context.roundOutline(radius: Int): ViewOutlineProvider {
    val px = dp(radius).toFloat()
    return object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setRoundRect(0, 0, view.width, view.height, px)
        }
    }
}

fun Context.themedSwitch(checked: Boolean, onChange: (Boolean) -> Unit): Switch = Switch(this).also {
    it.thumbTintList = null
    it.trackTintList = null
    it.setThumbResource(R.drawable.switch_thumb)
    it.setTrackResource(R.drawable.switch_track)
    it.background = null
    it.isChecked = checked
    it.setOnCheckedChangeListener { _, value -> onChange(value) }
}

/** Android 15+ dibuja de borde a borde: hay que apartar el contenido de las barras. */
@Suppress("DEPRECATION")
fun View.padToBars(insets: WindowInsets) {
    if (Build.VERSION.SDK_INT >= 30) {
        val bars = insets.getInsets(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime(),
        )
        setPadding(bars.left, bars.top, bars.right, bars.bottom)
    } else {
        setPadding(
            insets.systemWindowInsetLeft,
            insets.systemWindowInsetTop,
            insets.systemWindowInsetRight,
            insets.systemWindowInsetBottom,
        )
    }
}
