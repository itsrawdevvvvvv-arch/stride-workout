package io.github.itsrawdevvvvvv.stride.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator

/** A living drop of liquid that shrinks as the rest timer runs out. */
class BlobView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var scale = 1f
    private var phase = 0f
    private var hot = false
    private var anim: ValueAnimator? = null
    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    private val path = Path()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gloss = Paint(Paint.ANTI_ALIAS_FLAG)
    private val points = FloatArray(POINTS * 2)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val r = minOf(w, h) / 2f
        fill.shader = RadialGradient(
            w * 0.34f, h * 0.26f, r * 1.25f,
            intArrayOf(0xFFFDF9F1.toInt(), 0xFFF2E4E5.toInt(), 0xFFD6B6C2.toInt(), 0xFFAE8798.toInt()),
            floatArrayOf(0f, 0.36f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        gloss.shader = RadialGradient(
            w * 0.33f, h * 0.22f, r * 0.42f,
            intArrayOf(0xCCFFFFFF.toInt(), 0x00FFFFFF),
            null, Shader.TileMode.CLAMP
        )
        start()
    }

    private fun start() {
        if (anim != null) return
        anim = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
            duration = 6000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun setProgress(p: Float) {
        scale = 0.62f + 0.38f * p.coerceIn(0f, 1f)
        invalidate()
    }

    fun setHot(v: Boolean) {
        hot = v
        if (v) {
            fill.shader = RadialGradient(
                width * 0.34f, height * 0.26f, minOf(width, height) / 2f * 1.25f,
                intArrayOf(0xFFFFF6F0.toInt(), 0xFFF7DDE0.toInt(), 0xFFE4A9BC.toInt(), 0xFFC07C92.toInt()),
                floatArrayOf(0f, 0.34f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            fill.shader = RadialGradient(
                width * 0.34f, height * 0.26f, minOf(width, height) / 2f * 1.25f,
                intArrayOf(0xFFFDF9F1.toInt(), 0xFFF2E4E5.toInt(), 0xFFD6B6C2.toInt(), 0xFFAE8798.toInt()),
                floatArrayOf(0f, 0.36f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        invalidate()
    }

    override fun onDetachedFromWindow() {
        anim?.cancel()
        anim = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val base = minOf(cx, cy) * 0.94f * scale
        if (base <= 0f) return

        for (i in 0 until POINTS) {
            val a = i * (Math.PI * 2 / POINTS) + phase * 0.35
            val wobble = 1f + 0.055f * Math.sin((phase * 1.7 + i * 1.9).toDouble()).toFloat()
            val r = base * wobble
            points[i * 2] = cx + (Math.cos(a) * r).toFloat()
            points[i * 2 + 1] = cy + (Math.sin(a) * r).toFloat()
        }

        path.reset()
        var mx = (points[POINTS * 2 - 2] + points[0]) / 2f
        var my = (points[POINTS * 2 - 1] + points[1]) / 2f
        path.moveTo(mx, my)
        for (i in 0 until POINTS) {
            val nx = points[i * 2]
            val ny = points[i * 2 + 1]
            val j = (i + 1) % POINTS
            mx = (nx + points[j * 2]) / 2f
            my = (ny + points[j * 2 + 1]) / 2f
            path.quadTo(nx, ny, mx, my)
        }
        path.close()

        canvas.drawPath(path, fill)
        canvas.drawCircle(cx - base * 0.34f, cy - base * 0.42f, base * 0.30f, gloss)
    }

    companion object {
        private const val POINTS = 9
    }
}
