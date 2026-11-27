package io.github.itsrawdevvvvvv.stride.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator

/** A dotted trail that fills as the day's steps grow, with a rider dot and a goal flag. */
class TrailView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val path = Path()
    private val measure = PathMeasure()
    private val segment = Path()
    private var progress = 0f
    private val density = resources.displayMetrics.density

    private fun dp(v: Float) = v * density

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        color = 0xFF3A3742.toInt()
        strokeCap = Paint.Cap.ROUND
        pathEffect = DashPathEffect(floatArrayOf(dp(1.6f), dp(7f)), 0f)
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(3f)
        strokeCap = Paint.Cap.ROUND
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF4F1EC.toInt() }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33D8B9C4 }
    private val flagLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.6f)
        strokeCap = Paint.Cap.ROUND
        color = 0xFFD8B9C4.toInt()
    }
    private val flagFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD8B9C4.toInt() }
    private val flagPath = Path()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        build(w.toFloat(), h.toFloat())
    }

    private fun build(w: Float, h: Float) {
        if (w <= 0f || h <= 0f) return
        val src = Path().apply {
            moveTo(14f, 150f)
            cubicTo(46f, 150f, 54f, 114f, 86f, 114f)
            cubicTo(120f, 114f, 120f, 137f, 152f, 119f)
            cubicTo(184f, 101f, 178f, 62f, 210f, 64f)
            cubicTo(242f, 66f, 254f, 40f, 286f, 36f)
            cubicTo(304f, 34f, 314f, 26f, 324f, 18f)
        }
        val pad = dp(16f)
        val m = Matrix()
        m.setScale((w - pad * 2) / 336f, (h - pad * 2) / 168f)
        m.postTranslate(pad, pad)
        src.transform(m)
        path.set(src)
        measure.setPath(path, false)
        fillPaint.shader = LinearGradient(
            0f, h, w, 0f,
            intArrayOf(0xFF8E8794.toInt(), 0xFFF4F1EC.toInt(), 0xFFD8B9C4.toInt()),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    fun setProgress(p: Float, animate: Boolean) {
        val target = p.coerceIn(0f, 1f)
        if (!animate) {
            progress = target
            invalidate()
            return
        }
        ValueAnimator.ofFloat(progress, target).apply {
            duration = 900
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (path.isEmpty) return
        val len = measure.length
        if (len <= 0f) return

        canvas.drawPath(path, basePaint)

        val p = progress.coerceIn(0f, 1f)
        segment.reset()
        measure.getSegment(0f, len * p, segment, true)
        canvas.drawPath(segment, fillPaint)

        if (p > 0.015f) {
            val pos = FloatArray(2)
            measure.getPosTan(len * p, pos, null)
            canvas.drawCircle(pos[0], pos[1], dp(9f), haloPaint)
            canvas.drawCircle(pos[0], pos[1], dp(3.6f), dotPaint)
        }

        val end = FloatArray(2)
        measure.getPosTan(len, end, null)
        canvas.drawLine(end[0], end[1], end[0], end[1] - dp(24f), flagLine)
        flagPath.reset()
        flagPath.moveTo(end[0], end[1] - dp(24f))
        flagPath.lineTo(end[0] + dp(14f), end[1] - dp(18.5f))
        flagPath.lineTo(end[0], end[1] - dp(13f))
        flagPath.close()
        canvas.drawPath(flagPath, flagFill)
    }
}
