package com.irrumpe.app.ui

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Rect
import android.os.SystemClock
import android.view.View

/** Vista que anima un [FrameRenderer]. */
@SuppressLint("ViewConstructor")
class FrameView(
    context: Context,
    unit: Float = context.resources.displayMetrics.density,
) : View(context) {

    private val renderer = FrameRenderer(unit)
    private val safe = Rect()
    private val bornAt = SystemClock.uptimeMillis()

    /** Respeta el ajuste de accesibilidad "quitar animaciones". */
    private val motion = ValueAnimator.areAnimatorsEnabled()

    var style: FrameStyle
        get() = renderer.style
        set(value) {
            renderer.style = value
            invalidate()
        }

    /** Hay un botón en la esquina superior derecha: su adorno crece para rodearlo. */
    var cornerButton: Boolean
        get() = renderer.cornerButton
        set(value) {
            renderer.cornerButton = value
            invalidate()
        }

    /** Oscurece lo que hay detrás del marco con el color del estilo. */
    var scrim = false

    /** Progreso de la entrada: 0 nada dibujado, 1 marco completo. */
    var entrance = 1f
        set(value) {
            field = value
            invalidate()
        }

    fun setSafeArea(area: Rect) {
        safe.set(area)
        layoutFrame()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = layoutFrame()

    private fun layoutFrame() {
        renderer.setBounds(
            safe.left.toFloat(),
            safe.top.toFloat(),
            (width - safe.right).toFloat(),
            (height - safe.bottom).toFloat(),
        )
    }

    override fun onDraw(canvas: Canvas) {
        if (scrim) {
            val alpha = ((style.scrim ushr 24) * (entrance * 2f).coerceAtMost(1f)).toInt()
            canvas.drawColor(withAlpha(style.scrim, alpha))
        }
        val seconds = if (motion) (SystemClock.uptimeMillis() - bornAt) / 1000f else 0f
        renderer.draw(canvas, entrance, seconds)
        if (motion) postInvalidateOnAnimation()
    }
}
