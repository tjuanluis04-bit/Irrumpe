package com.irrumpe.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import kotlin.math.abs
import kotlin.math.sign

/** Tarjeta que se descarta deslizándola a un lado, sin pelearse con el scroll vertical. */
@SuppressLint("ViewConstructor")
class SwipeLayout(context: Context, private val maxWidth: Int) : FrameLayout(context) {

    var onSwiped: (() -> Unit)? = null

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var dragging = false

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val spec = if (MeasureSpec.getSize(widthMeasureSpec) > maxWidth) {
            MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.getMode(widthMeasureSpec))
        } else {
            widthMeasureSpec
        }
        super.onMeasure(spec, heightMeasureSpec)
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(event.rawX - downX)
                if (dx > slop && dx > abs(event.rawY - downY) * 1.5f) dragging = true
            }
        }
        return dragging
    }

    @SuppressLint("ClickableViewAccessibility") // La ✕ ofrece la misma acción de forma accesible.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val dx = event.rawX - downX
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && abs(dx) > slop) dragging = true
                if (dragging) {
                    translationX = dx
                    rotation = dx / width * 5f
                    alpha = 1f - (abs(dx) / width).coerceAtMost(0.7f)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val dismiss = event.actionMasked == MotionEvent.ACTION_UP && dragging && abs(dx) > width * 0.3f
                dragging = false
                val animation = animate().setStartDelay(0).setDuration(200)
                if (dismiss) {
                    animation.translationX(sign(dx) * width * 1.4f).alpha(0f).withEndAction { onSwiped?.invoke() }
                } else {
                    animation.translationX(0f).rotation(0f).alpha(1f)
                }
                animation.start()
            }
        }
        return true
    }
}
