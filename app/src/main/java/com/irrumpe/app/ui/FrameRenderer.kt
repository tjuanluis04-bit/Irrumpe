package com.irrumpe.app.ui

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Dibuja un marco animado dentro de un rectángulo. Solo depende de android.graphics:
 * sirve igual para la invasión a pantalla completa y para las miniaturas.
 *
 * El resplandor se hace con trazos apilados (BlurMaskFilter no es fiable con
 * aceleración por hardware).
 *
 * @param unit píxeles por unidad de diseño: la densidad a pantalla completa, menos en miniaturas.
 */
class FrameRenderer(private val unit: Float) {

    var style: FrameStyle = FrameStyle.AURORA
        set(value) {
            if (field != value) {
                field = value
                rebuild()
            }
        }

    /** Hay un botón de cerrar sobre la esquina superior derecha. */
    var cornerButton = false

    private val bounds = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outer = Path()
    private val inner = Path()
    private val vineA = Path()
    private val vineB = Path()
    private val segment = Path()
    private val shape = Path()
    private val measure = PathMeasure()
    private val matrix = Matrix()
    private var shader: Shader? = null
    private val pos = FloatArray(2)
    private val tan = FloatArray(2)

    fun setBounds(left: Float, top: Float, right: Float, bottom: Float) {
        bounds.set(left, top, right, bottom)
        rebuild()
    }

    /** @param progress entrada de 0 a 1. @param seconds reloj para las animaciones en bucle. */
    fun draw(canvas: Canvas, progress: Float, seconds: Float) {
        if (bounds.width() <= 0f || bounds.height() <= 0f) return
        val p = progress.coerceIn(0f, 1f)
        when (style) {
            FrameStyle.AURORA -> drawAurora(canvas, p, seconds)
            FrameStyle.ORO -> drawOro(canvas, p, seconds)
            FrameStyle.NEON -> drawNeon(canvas, p, seconds)
            FrameStyle.JARDIN -> drawJardin(canvas, p, seconds)
        }
    }

    private fun rebuild() {
        if (bounds.width() <= 0f || bounds.height() <= 0f) return
        shader = null
        when (style) {
            FrameStyle.AURORA -> {
                roundedFrame(outer, 12f * unit, 38f * unit)
                roundedFrame(inner, 23f * unit, 28f * unit)
                shader = SweepGradient(
                    bounds.centerX(), bounds.centerY(),
                    intArrayOf(style.accent, style.accentAlt, PINK, style.accent), null,
                )
            }
            FrameStyle.ORO -> {
                roundedFrame(outer, 9f * unit, 4f * unit)
                roundedFrame(inner, 17f * unit, 2f * unit)
                val span = GOLD_SPAN * unit
                shader = LinearGradient(
                    bounds.left, bounds.top, bounds.left + span, bounds.top + span,
                    GOLDS, null, Shader.TileMode.MIRROR,
                )
            }
            FrameStyle.NEON -> {
                roundedFrame(outer, 12f * unit, 32f * unit)
                roundedFrame(inner, 25f * unit, 21f * unit)
            }
            FrameStyle.JARDIN -> {
                roundedFrame(outer, 16f * unit, 30f * unit)
                wavy(outer, vineA, 4.5f * unit, 74f * unit, 0f)
                wavy(outer, vineB, 4.5f * unit, 74f * unit, PI.toFloat())
            }
        }
    }

    // ---------------------------------------------------------------- Aurora

    private fun drawAurora(canvas: Canvas, p: Float, time: Float) {
        val sweep = shader ?: return
        matrix.setRotate((time * 55f) % 360f, bounds.centerX(), bounds.centerY())
        sweep.setLocalMatrix(matrix)
        glow(canvas, outer, p, 5f * unit, WHITE, sweep, halo = 0.85f + 0.15f * sin(time * 2.2f))
        stroke(1f * unit, WHITE, 60)
        reveal(canvas, inner, p)
        sparkles(canvas, outer, 22, p, time, WHITE)
    }

    // ---------------------------------------------------------------- Oro Real (art déco)

    private fun drawOro(canvas: Canvas, p: Float, time: Float) {
        val metal = shader ?: return
        // El degradado es espejado: repite cada 2 tramos, así el brillo no da saltos.
        val drift = (time * 40f * unit) % (2f * GOLD_SPAN * unit)
        matrix.setTranslate(drift, drift)
        metal.setLocalMatrix(matrix)

        stroke(9f * unit, WHITE, 45, metal)
        reveal(canvas, outer, p)
        stroke(3f * unit, WHITE, 255, metal)
        reveal(canvas, outer, p)
        stroke(1.2f * unit, WHITE, 230, metal)
        reveal(canvas, inner, p)

        val grow = pop(p, 0.45f)
        if (grow <= 0f) return
        val inset = 17f * unit
        val left = bounds.left + inset
        val top = bounds.top + inset
        val right = bounds.right - inset
        val bottom = bounds.bottom - inset
        cornerFan(canvas, left, top, 1f, 1f, grow, metal)
        cornerFan(canvas, right, top, -1f, 1f, if (cornerButton) grow * 1.45f else grow, metal)
        cornerFan(canvas, right, bottom, -1f, -1f, grow, metal)
        cornerFan(canvas, left, bottom, 1f, -1f, grow, metal)
        crest(canvas, bounds.centerX(), top, 1f, grow, metal)
        crest(canvas, bounds.centerX(), bottom, -1f, grow, metal)
        sideJewel(canvas, left, bounds.centerY(), grow, metal)
        sideJewel(canvas, right, bounds.centerY(), grow, metal)
        sparkles(canvas, outer, 7, p, time, PALE_GOLD)
    }

    private fun cornerFan(canvas: Canvas, x: Float, y: Float, sx: Float, sy: Float, scale: Float, metal: Shader) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(sx * scale, sy * scale)
        stroke(1.2f * unit, WHITE, 255, metal)
        for (radius in FAN_RADII) {
            val r = radius * unit
            shape.rewind()
            shape.arcTo(-r, -r, r, r, 0f, 90f, true)
            canvas.drawPath(shape, paint)
        }
        for (i in 0..6) {
            val a = i * 15f * DEG
            canvas.drawLine(cos(a) * 29f * unit, sin(a) * 29f * unit, cos(a) * 46f * unit, sin(a) * 46f * unit, paint)
        }
        diamond(canvas, 8f * unit, 8f * unit, 5f * unit, metal)
        canvas.restore()
    }

    private fun crest(canvas: Canvas, x: Float, y: Float, direction: Float, scale: Float, metal: Shader) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(scale, direction * scale)
        stroke(1.2f * unit, WHITE, 255, metal)
        for (radius in floatArrayOf(14f, 24f)) {
            val r = radius * unit
            shape.rewind()
            shape.arcTo(-r, -r, r, r, 0f, 180f, true)
            canvas.drawPath(shape, paint)
        }
        for (i in 1..5) {
            val a = i * 30f * DEG
            canvas.drawLine(cos(a) * 14f * unit, sin(a) * 14f * unit, cos(a) * 24f * unit, sin(a) * 24f * unit, paint)
        }
        canvas.drawLine(-62f * unit, 5f * unit, -30f * unit, 5f * unit, paint)
        canvas.drawLine(30f * unit, 5f * unit, 62f * unit, 5f * unit, paint)
        diamond(canvas, 0f, 6f * unit, 4f * unit, metal)
        diamond(canvas, -68f * unit, 5f * unit, 3f * unit, metal)
        diamond(canvas, 68f * unit, 5f * unit, 3f * unit, metal)
        canvas.restore()
    }

    private fun sideJewel(canvas: Canvas, x: Float, y: Float, scale: Float, metal: Shader) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(scale, scale)
        stroke(1.2f * unit, WHITE, 255, metal)
        canvas.drawLine(0f, -40f * unit, 0f, -13f * unit, paint)
        canvas.drawLine(0f, 13f * unit, 0f, 40f * unit, paint)
        diamond(canvas, 0f, 0f, 7f * unit, metal)
        diamond(canvas, 0f, -46f * unit, 3.5f * unit, metal)
        diamond(canvas, 0f, 46f * unit, 3.5f * unit, metal)
        canvas.restore()
    }

    private fun diamond(canvas: Canvas, x: Float, y: Float, r: Float, metal: Shader) {
        shape.rewind()
        shape.moveTo(x, y - r)
        shape.lineTo(x + r, y)
        shape.lineTo(x, y + r)
        shape.lineTo(x - r, y)
        shape.close()
        fill(WHITE, 255, metal)
        canvas.drawPath(shape, paint)
        stroke(1.2f * unit, WHITE, 255, metal)
    }

    // ---------------------------------------------------------------- Neón

    private fun drawNeon(canvas: Canvas, p: Float, time: Float) {
        // Encendido de tubo: dos parpadeos cortos mientras se dibuja.
        val dim = if (p in 0.34f..0.42f || p in 0.58f..0.63f) 0.35f else 1f
        val hum = 0.9f + 0.1f * sin(time * 9f)

        glow(canvas, outer, p, 3.6f * unit, style.accent, halo = hum, dim = dim)
        stroke(1.2f * unit, WHITE, (210 * dim).toInt())
        reveal(canvas, outer, p)
        glow(canvas, inner, p, 2.8f * unit, style.accentAlt, halo = hum, dim = dim)
        stroke(1f * unit, WHITE, (190 * dim).toInt())
        reveal(canvas, inner, p)

        if (p >= 1f) {
            comet(canvas, outer, (time * 0.22f) % 1f, style.accent)
            comet(canvas, inner, 1f - (time * 0.22f) % 1f, style.accentAlt)
        }
    }

    /** Un destello que recorre el tubo. */
    private fun comet(canvas: Canvas, path: Path, at: Float, color: Int) {
        measure.setPath(path, false)
        val length = measure.length
        val tail = length * 0.09f
        val start = at * length
        segment.rewind()
        measure.getSegment(start, min(start + tail, length), segment, true)
        if (start + tail > length) measure.getSegment(0f, start + tail - length, segment, true)
        stroke(9f * unit, color, 120)
        canvas.drawPath(segment, paint)
        stroke(3.5f * unit, WHITE, 255)
        canvas.drawPath(segment, paint)
    }

    // ---------------------------------------------------------------- Jardín

    private fun drawJardin(canvas: Canvas, p: Float, time: Float) {
        stroke(2.6f * unit, VINE_DARK)
        reveal(canvas, vineA, p)
        stroke(1.6f * unit, VINE_LIGHT)
        reveal(canvas, vineB, p)
        leaves(canvas, p, time)

        val bloom = pop(p, 0.55f)
        if (bloom <= 0f) return
        val inset = 24f * unit
        val left = bounds.left + inset
        val top = bounds.top + inset
        val right = bounds.right - inset
        val bottom = bounds.bottom - inset
        cluster(canvas, left, top, 1f, 1f, bloom, time)
        cluster(canvas, right, bottom, -1f, -1f, bloom, time)
        cluster(canvas, left, bottom, 1f, -1f, bloom * 0.8f, time)
        val wreath = if (cornerButton) 1.4f else 1f
        cluster(canvas, right, top, -wreath, wreath, bloom * 0.8f, time)

        val w = bounds.width()
        val h = bounds.height()
        blossom(canvas, bounds.left + 17f * unit, bounds.top + h * 0.34f, 8f * unit * bloom, PETAL_LIGHT, time * 8f)
        blossom(canvas, bounds.right - 17f * unit, bounds.top + h * 0.68f, 8f * unit * bloom, PETAL_ROSE, -time * 8f)
        blossom(canvas, bounds.left + w * 0.64f, bounds.bottom - 16f * unit, 7f * unit * bloom, PETAL_WHITE, time * 10f)
        blossom(canvas, bounds.left + w * 0.34f, bounds.top + 16f * unit, 7f * unit * bloom, PETAL_PEACH, -time * 10f)
    }

    private fun leaves(canvas: Canvas, progress: Float, time: Float) {
        measure.setPath(outer, false)
        val length = measure.length
        val count = (length / (27f * unit)).toInt()
        // Las hojas brotan al paso de la enredadera, desde arriba al centro.
        val reached = progress * (length / 2f + 40f * unit)
        for (i in 0 until count) {
            val d = (i + 0.5f) * length / count
            val grow = ((reached - min(d, length - d)) / (40f * unit)).coerceIn(0f, 1f)
            if (grow <= 0f) continue
            measure.setPath(outer, false)
            if (!measure.getPosTan(d, pos, tan)) continue
            val heading = atan2(tan[1], tan[0]) / DEG
            val side = if (i % 2 == 0) 1f else -1f
            val sway = sin(time * 1.8f + i) * 6f
            canvas.save()
            canvas.translate(pos[0], pos[1])
            canvas.rotate(heading + side * 48f + sway)
            leaf(canvas, (13f + (i * 7) % 5) * unit * grow, if (i % 3 == 0) LEAF_LIGHT else LEAF)
            canvas.restore()
        }
    }

    private fun leaf(canvas: Canvas, size: Float, color: Int) {
        shape.rewind()
        shape.moveTo(0f, 0f)
        shape.quadTo(size * 0.45f, -size * 0.52f, size, 0f)
        shape.quadTo(size * 0.45f, size * 0.52f, 0f, 0f)
        shape.close()
        fill(color)
        canvas.drawPath(shape, paint)
        stroke(0.8f * unit, VINE_DARK, 170)
        canvas.drawLine(0f, 0f, size * 0.75f, 0f, paint)
    }

    private fun cluster(canvas: Canvas, x: Float, y: Float, sx: Float, sy: Float, scale: Float, time: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.scale(sx, sy)
        for (angle in floatArrayOf(-10f, 45f, 100f)) {
            canvas.save()
            canvas.rotate(angle)
            leaf(canvas, 40f * unit * scale, LEAF)
            canvas.restore()
        }
        blossom(canvas, 4f * unit, 4f * unit, 15f * unit * scale, PETAL_ROSE, time * 6f)
        blossom(canvas, 28f * unit, 0f, 9f * unit * scale, PETAL_LIGHT, -time * 9f)
        blossom(canvas, 0f, 29f * unit, 8f * unit * scale, PETAL_WHITE, time * 9f)
        canvas.restore()
    }

    private fun blossom(canvas: Canvas, x: Float, y: Float, radius: Float, color: Int, rotation: Float) {
        if (radius <= 0f) return
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(rotation)
        fill(color)
        for (petal in 0 until 5) {
            canvas.drawOval(-radius * 0.48f, -radius * 1.15f, radius * 0.48f, -radius * 0.05f, paint)
            canvas.rotate(72f)
        }
        fill(POLLEN)
        canvas.drawCircle(0f, 0f, radius * 0.34f, paint)
        canvas.restore()
    }

    // ---------------------------------------------------------------- Utilidades

    /** Rectángulo redondeado que empieza arriba al centro, en sentido horario. */
    private fun roundedFrame(out: Path, inset: Float, radius: Float) {
        val l = bounds.left + inset
        val t = bounds.top + inset
        val r = bounds.right - inset
        val b = bounds.bottom - inset
        val rad = radius.coerceIn(0f, (min(r - l, b - t) / 2f).coerceAtLeast(0f))
        val d = rad * 2f
        out.rewind()
        out.moveTo((l + r) / 2f, t)
        out.lineTo(r - rad, t)
        out.arcTo(r - d, t, r, t + d, -90f, 90f, false)
        out.lineTo(r, b - rad)
        out.arcTo(r - d, b - d, r, b, 0f, 90f, false)
        out.lineTo(l + rad, b)
        out.arcTo(l, b - d, l + d, b, 90f, 90f, false)
        out.lineTo(l, t + rad)
        out.arcTo(l, t, l + d, t + d, 180f, 90f, false)
        out.close()
    }

    /** Copia de [source] que serpentea a lo largo de su propio recorrido. */
    private fun wavy(source: Path, out: Path, amplitude: Float, wavelength: Float, shift: Float) {
        measure.setPath(source, false)
        val length = measure.length
        // Número entero de ondas para que el final empate con el inicio.
        val waves = (length / wavelength).toInt().coerceAtLeast(1)
        val steps = (length / (5f * unit)).toInt().coerceAtLeast(16)
        out.rewind()
        for (i in 0..steps) {
            val d = length * i / steps
            measure.getPosTan(d, pos, tan)
            val offset = sin(d / length * waves * 2f * PI.toFloat() + shift) * amplitude
            val x = pos[0] - tan[1] * offset
            val y = pos[1] + tan[0] * offset
            if (i == 0) out.moveTo(x, y) else out.lineTo(x, y)
        }
    }

    /** Traza [path] creciendo en ambos sentidos desde su inicio. */
    private fun reveal(canvas: Canvas, path: Path, progress: Float) {
        if (progress >= 1f) {
            canvas.drawPath(path, paint)
            return
        }
        if (progress <= 0f) return
        measure.setPath(path, false)
        val length = measure.length
        val half = length * progress / 2f
        segment.rewind()
        measure.getSegment(0f, half, segment, true)
        measure.getSegment(length - half, length, segment, true)
        canvas.drawPath(segment, paint)
    }

    /** @param halo intensidad del resplandor. @param dim intensidad de todo, línea incluida. */
    private fun glow(
        canvas: Canvas,
        path: Path,
        progress: Float,
        width: Float,
        color: Int,
        gradient: Shader? = null,
        halo: Float = 1f,
        dim: Float = 1f,
    ) {
        for (i in GLOW_WIDTHS.indices) {
            val strength = if (i == GLOW_WIDTHS.lastIndex) dim else dim * halo
            stroke(width * GLOW_WIDTHS[i], color, (GLOW_ALPHAS[i] * strength).toInt(), gradient)
            reveal(canvas, path, progress)
        }
    }

    private fun sparkles(canvas: Canvas, path: Path, count: Int, progress: Float, time: Float, color: Int) {
        if (progress < 0.5f) return
        val fade = (progress - 0.5f) * 2f
        measure.setPath(path, false)
        val length = measure.length
        for (i in 0 until count) {
            val along = ((i * 0.618034f + time * 0.012f) % 1f) * length
            if (!measure.getPosTan(along, pos, tan)) continue
            val side = ((i * 37) % 11 - 5) * 1.7f * unit
            val twinkle = 0.5f + 0.5f * sin(time * 3.1f + i * 1.7f)
            val r = (3f + i % 4) * unit * (0.5f + 0.5f * twinkle)
            val x = pos[0] - tan[1] * side
            val y = pos[1] + tan[0] * side
            fill(color, (255 * twinkle * fade).toInt())
            shape.rewind()
            shape.moveTo(x, y - r)
            shape.quadTo(x, y, x + r, y)
            shape.quadTo(x, y, x, y + r)
            shape.quadTo(x, y, x - r, y)
            shape.quadTo(x, y, x, y - r)
            shape.close()
            canvas.drawPath(shape, paint)
        }
    }

    /** 0 hasta [from]; luego crece hasta 1 con un pequeño rebote. */
    private fun pop(progress: Float, from: Float): Float {
        val x = ((progress - from) / (1f - from)).coerceIn(0f, 1f)
        if (x <= 0f) return 0f
        val k = x - 1f
        return 1f + k * k * (2.70158f * k + 1.70158f)
    }

    private fun stroke(width: Float, color: Int, alpha: Int = 255, gradient: Shader? = null) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeWidth = width
        paint.shader = gradient
        paint.color = color
        paint.alpha = alpha.coerceIn(0, 255)
    }

    private fun fill(color: Int, alpha: Int = 255, gradient: Shader? = null) {
        paint.style = Paint.Style.FILL
        paint.shader = gradient
        paint.color = color
        paint.alpha = alpha.coerceIn(0, 255)
    }

    private companion object {
        const val WHITE = -1
        const val GOLD_SPAN = 150f
        val DEG = (PI / 180.0).toFloat()
        val GLOW_WIDTHS = floatArrayOf(5.2f, 3.3f, 2f, 1f)
        val GLOW_ALPHAS = intArrayOf(22, 40, 80, 255)
        val FAN_RADII = floatArrayOf(20f, 29f, 46f)
        val PINK = 0xFFF472B6.toInt()
        val PALE_GOLD = 0xFFFFF3C9.toInt()
        val GOLDS = intArrayOf(
            0xFF8C6A2F.toInt(), 0xFFF9E3A3.toInt(), 0xFFC4973F.toInt(),
            0xFFFFF3C9.toInt(), 0xFF8C6A2F.toInt(),
        )
        val VINE_DARK = 0xFF4C9A5F.toInt()
        val VINE_LIGHT = 0xFF9BD089.toInt()
        val LEAF = 0xFF58AF6A.toInt()
        val LEAF_LIGHT = 0xFF93D27C.toInt()
        val PETAL_ROSE = 0xFFF2789F.toInt()
        val PETAL_LIGHT = 0xFFFFB3C7.toInt()
        val PETAL_WHITE = 0xFFFFF4F0.toInt()
        val PETAL_PEACH = 0xFFFFC49B.toInt()
        val POLLEN = 0xFFFFD166.toInt()
    }
}
