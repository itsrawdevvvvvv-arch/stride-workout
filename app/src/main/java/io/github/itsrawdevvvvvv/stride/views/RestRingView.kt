package io.github.itsrawdevvvvvv.stride.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/** Traces the border of the rest card as the countdown runs. */
class RestRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var progress = 1f
    private var stroke = 0xFFD8B9C4.toInt()
    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(3.5f)
        color = 0x24FFFFFF
        strokeCap = Paint.Cap.ROUND
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(3.5f)
        strokeCap = Paint.Cap.ROUND
        color = stroke
    }
    private val path = Path()
    private val measure = PathMeasure()
    private val segment = Path()
    private val rect = RectF()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val pad = dp(4f)
        rect.set(pad, pad, w - pad, h - pad)
        path.reset()
        path.addRoundRect(rect, dp(30f), dp(30f), Path.Direction.CW)
        measure.setPath(path, false)
    }

    fun setProgress(p: Float) {
        progress = p.coerceIn(0f, 1f)
        invalidate()
    }

    fun setRingColor(c: Int) {
        stroke = c
        barPaint.color = c
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val len = measure.length
        if (len <= 0f) return
        canvas.drawPath(path, trackPaint)
        segment.reset()
        measure.getSegment(0f, len * progress, segment, true)
        canvas.drawPath(segment, barPaint)
    }
}
