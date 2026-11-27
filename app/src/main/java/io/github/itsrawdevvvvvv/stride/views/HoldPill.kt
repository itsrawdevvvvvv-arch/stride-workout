package io.github.itsrawdevvvvvv.stride.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator

/** Press and hold to commit — the fill sweeps across and fires when it is full. */
class HoldPill @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var label: String = "Hold to log"
        set(value) {
            field = value
            invalidate()
        }

    var accent: Int = 0xFFD8B9C4.toInt()
        set(value) {
            field = value
            fillPaint.color = value
            invalidate()
        }

    var onComplete: (() -> Unit)? = null

    private var progress = 0f
    private var anim: ValueAnimator? = null
    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B191E.toInt() }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFF2EDE3.toInt()
        textAlign = Paint.Align.CENTER
        textSize = dp(13f)
        isAntiAlias = true
    }
    private val rect = RectF()
    private val clip = Path()

    init {
        isClickable = true
    }

    override fun onDraw(canvas: Canvas) {
        val h = height.toFloat()
        val w = width.toFloat()
        val r = h / 2f
        rect.set(0f, 0f, w, h)
        clip.reset()
        clip.addRoundRect(rect, r, r, Path.Direction.CW)

        canvas.drawRoundRect(rect, r, r, bgPaint)

        if (progress > 0f) {
            canvas.save()
            canvas.clipPath(clip)
            canvas.drawRect(0f, 0f, w * progress, h, fillPaint)
            canvas.restore()
        }

        val baseline = h / 2f - (labelPaint.descent() + labelPaint.ascent()) / 2f
        canvas.drawText(label, w / 2f, baseline, labelPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startHold()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                releaseHold(event.actionMasked == MotionEvent.ACTION_UP)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun startHold() {
        anim?.cancel()
        anim = ValueAnimator.ofFloat(progress, 1f).apply {
            duration = ((1f - progress) * 620f).toLong().coerceAtLeast(60L)
            interpolator = DecelerateInterpolator(0.6f)
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun releaseHold(complete: Boolean) {
        anim?.cancel()
        if (complete && progress >= 0.995f) {
            progress = 0f
            invalidate()
            onComplete?.invoke()
            return
        }
        ValueAnimator.ofFloat(progress, 0f).apply {
            duration = 220
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }
}
