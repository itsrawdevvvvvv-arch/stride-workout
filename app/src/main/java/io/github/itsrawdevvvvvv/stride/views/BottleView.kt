package io.github.itsrawdevvvvvv.stride.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator

/** A glass bottle that fills with water as the day's intake grows. */
class BottleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var fill = 0f
    private var phase = 0f
    private var wave: ValueAnimator? = null
    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    private val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.4f)
        color = 0x57F4F1EC
    }
    private val bodyFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x0AFFFFFF }
    private val water = Paint(Paint.ANTI_ALIAS_FLAG)
    private val surface = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.2f)
        color = 0xB3FFFFFF.toInt()
    }
    private val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1f)
        color = 0x29FFFFFF
    }

    private val body = RectF()
    private val liquid = Path()
    private val clip = Path()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        body.set(dp(20f), h * 0.30f, w - dp(20f), h - dp(4f))
        clip.reset()
        clip.addRoundRect(body, dp(22f), dp(22f), Path.Direction.CW)
        water.shader = LinearGradient(
            body.left, body.top, body.left, body.bottom,
            intArrayOf(0xFFE4EDF3.toInt(), 0xFFA9BECC.toInt()),
            null, Shader.TileMode.CLAMP
        )
        startWave()
    }

    private fun startWave() {
        if (wave != null) return
        wave = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
            duration = 2600
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    fun setFill(p: Float, animate: Boolean) {
        val target = p.coerceIn(0f, 1f)
        if (!animate) {
            fill = target
            invalidate()
            return
        }
        ValueAnimator.ofFloat(fill, target).apply {
            duration = 850
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                fill = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        wave?.cancel()
        wave = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // cap + neck
        val capRect = RectF(w * 0.40f, dp(2f), w * 0.60f, dp(13f))
        canvas.drawRoundRect(capRect, dp(5f), dp(5f), bodyFill)
        canvas.drawRoundRect(capRect, dp(5f), dp(5f), glass)
        val neck = RectF(w * 0.42f, dp(13f), w * 0.58f, h * 0.31f)
        canvas.drawRect(neck, glass)

        // liquid
        canvas.save()
        canvas.clipPath(clip)
        canvas.drawRect(body, bodyFill)
        val top = body.bottom - (body.height()) * fill
        liquid.reset()
        liquid.moveTo(body.left - dp(6f), top)
        var x = body.left - dp(6f)
        val step = (body.width() + dp(12f)) / 8f
        var i = 0
        while (i < 8) {
            val y = top + Math.sin((phase + i * 0.9).toDouble()).toFloat() * dp(3.4f)
            liquid.lineTo(x + step, y)
            x += step
            i++
        }
        liquid.lineTo(body.right + dp(6f), body.bottom + dp(6f))
        liquid.lineTo(body.left - dp(6f), body.bottom + dp(6f))
        liquid.close()
        canvas.drawPath(liquid, water)
        canvas.drawPath(liquid, surface)
        canvas.restore()

        // bottle outline on top
        canvas.drawRoundRect(body, dp(22f), dp(22f), glass)

        // graduations
        var k = 1
        while (k <= 4) {
            val y = body.bottom - body.height() * (k / 4f)
            canvas.drawLine(body.right + dp(4f), y, body.right + dp(10f), y, mark)
            k++
        }
    }
}
