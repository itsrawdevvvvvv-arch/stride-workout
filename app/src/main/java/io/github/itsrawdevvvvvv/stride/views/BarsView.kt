package io.github.itsrawdevvvvvv.stride.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/** Seven-day bar chart drawn on canvas: cheap and smooth on low-end phones. */
class BarsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var values: IntArray = IntArray(0)
        set(v) {
            field = v
            invalidate()
        }
    var labels: Array<String> = arrayOf()
        set(v) {
            field = v
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val todayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B191E.toInt() }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF9A948A.toInt()
        textSize = dp(8.5f)
        isAntiAlias = true
    }
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val n = values.size
        if (n == 0) return
        val maxV = (values.maxOrNull() ?: 0).coerceAtLeast(1)
        val labelH = dp(16f)
        val chartH = height - labelH
        val gap = dp(7f)
        val barW = (width - gap * (n - 1)) / n

        for (i in 0 until n) {
            val v = values[i]
            val h = (chartH - dp(6f)) * (v.toFloat() / maxV) + dp(6f)
            val left = i * (barW + gap)
            rect.set(left, chartH - h, left + barW, chartH)
            val p = if (i == n - 1) todayPaint else barPaint.apply { color = 0x381B191E }
            canvas.drawRoundRect(rect, dp(8f), dp(8f), p)

            if (i < labels.size) {
                val tw = labelPaint.measureText(labels[i])
                canvas.drawText(labels[i], left + barW / 2f - tw / 2f, height - dp(3f), labelPaint)
            }
        }
    }
}
