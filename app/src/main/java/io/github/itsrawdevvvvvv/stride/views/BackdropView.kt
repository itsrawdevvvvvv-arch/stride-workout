package io.github.itsrawdevvvvvv.stride.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import java.util.Random

/** Slow drifting colour behind every screen, plus a fine film grain. */
class BackdropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var t = 0f
    private var running: ValueAnimator? = null
    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    private val aPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grainPaint = Paint()
    private var grainShader: BitmapShader? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val r = w * 0.75f
        aPaint.shader = RadialGradient(0f, 0f, r, intArrayOf(0x4DD8B9C4, 0x00D8B9C4), null, Shader.TileMode.CLAMP)
        bPaint.shader = RadialGradient(0f, 0f, r * 0.9f, intArrayOf(0x338CA5C8, 0x008CA5C8), null, Shader.TileMode.CLAMP)
        cPaint.shader = RadialGradient(0f, 0f, r * 0.8f, intArrayOf(0x2AE8BE9E, 0x00E8BE9E), null, Shader.TileMode.CLAMP)
        buildGrain()
        start()
    }

    private fun buildGrain() {
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rnd = Random(7)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val v = rnd.nextInt(256)
                bmp.setPixel(x, y, (0x0F shl 24) or (v shl 16) or (v shl 8) or v)
            }
        }
        grainShader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        grainPaint.shader = grainShader
    }

    private fun start() {
        if (running != null) return
        running = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 26000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                t = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        running?.cancel()
        running = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val a = t.toDouble() * Math.PI * 2.0
        draw(canvas, aPaint,
            (w * (0.26 + 0.06 * Math.sin(a))).toFloat(),
            (h * (0.16 + 0.05 * Math.cos(a))).toFloat())
        draw(canvas, bPaint,
            (w * (0.86 + 0.05 * Math.cos(a * 0.8))).toFloat(),
            (h * (0.48 + 0.06 * Math.sin(a * 0.7))).toFloat())
        draw(canvas, cPaint,
            (w * (0.30 + 0.07 * Math.sin(a * 0.6 + 2.0))).toFloat(),
            (h * (0.88 + 0.04 * Math.cos(a * 0.9))).toFloat())

        grainPaint.alpha = 26
        canvas.drawRect(0f, 0f, w, h, grainPaint)
    }

    private fun draw(canvas: Canvas, paint: Paint, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.drawCircle(0f, 0f, width * 0.75f, paint)
        canvas.restore()
    }
}
