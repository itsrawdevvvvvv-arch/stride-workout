package io.github.itsrawdevvvvvv.stride

import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import io.github.itsrawdevvvvvv.stride.databinding.ActivitySessionBinding
import io.github.itsrawdevvvvvv.stride.views.HoldPill
import io.github.itsrawdevvvvvv.stride.views.RestRingView
import java.util.Locale

class SessionActivity : AppCompatActivity() {

    private lateinit var b: ActivitySessionBinding
    private val handler = Handler(Looper.getMainLooper())
    private var restLeft = 0
    private var restTotal = 1
    private var resting = false
    private var paused = false
    private var tone: ToneGenerator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        b = ActivitySessionBinding.inflate(layoutInflater)
        setContentView(b.root)

        if (!Store.sessionActive) Store.startSession()

        b.btnClose.setOnClickListener { endWorkout() }
        b.btnEnd.setOnClickListener { endWorkout() }
        b.btnSkip.setOnClickListener { skipExercise() }
        b.btnSkipRest.setOnClickListener { stopRest() }
        b.btnCancelRest.setOnClickListener { stopRest() }
        b.btnPause.setOnClickListener { togglePause() }
        b.restRing.setRingColor(Accents.color(Store.accent))
        b.btnAddRest.setOnClickListener {
            restLeft += 15
            restTotal += 15
            paintRest()
        }
        b.btnDone.setOnClickListener { finish() }

        render()
        handler.post(ticker)
    }

    private val ticker = object : Runnable {
        override fun run() {
            if (resting && !paused) {
                restLeft--
                if (restLeft <= 0) {
                    stopRest()
                    chime()
                    Store.buzz(60)
                } else {
                    paintRest()
                }
            }
            val secs = ((System.currentTimeMillis() - Store.sessionStart) / 1000L).toInt().coerceAtLeast(0)
            b.elapsed.text = String.format(Locale.US, "%02d:%02d", secs / 60, secs % 60)
            handler.postDelayed(this, 1000)
        }
    }

    // ---------------- render ----------------
    private fun render() {
        if (Store.exercises.isEmpty()) {
            endWorkout()
            return
        }
        if (Store.sessionIndex >= Store.exercises.size) Store.sessionIndex = 0
        val ex = Store.exercises[Store.sessionIndex]

        b.exKicker.text = "EXERCISE ${Store.sessionIndex + 1} OF ${Store.exercises.size}" +
            if (ex.superset != null) " · SUPERSET ${ex.superset}" else ""
        b.exTitle.text = ex.name

        b.chipRow.removeAllViews()
        b.chipRow.addView(chip(ex.cat))
        b.chipRow.addView(chip("${ex.sets} sets"))
        b.chipRow.addView(chip("${ex.rest}s rest"))
        if (Store.weightsOn) {
            b.chipRow.addView(chip(if (ex.weight > 0f) "${trim(ex.weight)} kg" else "bodyweight"))
        }

        val done = Store.doneCount(ex.id)

        b.segBar.removeAllViews()
        var i = 0
        while (i < ex.sets) {
            val v = View(this)
            val lp = LinearLayout.LayoutParams(0, dp(3), 1f)
            lp.marginEnd = dp(5)
            v.layoutParams = lp
            v.setBackgroundColor(if (i < done) 0xFFF4F1EC.toInt() else 0x1AFFFFFF)
            b.segBar.addView(v)
            i++
        }

        b.setList.removeAllViews()
        i = 0
        while (i < ex.sets) {
            b.setList.addView(setCard(ex, i, done))
            i++
        }

        b.nextList.removeAllViews()
        var n = Store.sessionIndex + 1
        while (n < Store.exercises.size) {
            val e = Store.exercises[n]
            b.nextList.addView(nextRow(e))
            n++
        }
        if (b.nextList.childCount == 0) {
            val t = TextView(this)
            t.text = "Last exercise — finish strong."
            t.setTextColor(0xFF77737D.toInt())
            t.textSize = 12.5f
            t.gravity = Gravity.CENTER
            t.setPadding(0, dp(16), 0, dp(16))
            b.nextList.addView(t)
        }
    }

    private fun chip(text: String): View {
        val t = TextView(this)
        t.text = text
        t.textSize = 8.5f
        t.letterSpacing = 0.16f
        t.isAllCaps = true
        t.setTextColor(0xFF918C99.toInt())
        t.setBackgroundResource(R.drawable.bg_chip_static)
        t.setPadding(dp(11), dp(6), dp(11), dp(6))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.marginEnd = dp(6)
        t.layoutParams = lp
        return t
    }

    private fun setCard(ex: Exercise, index: Int, doneCount: Int): View {
        val isDone = index < doneCount
        val isCur = index == doneCount

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(16), dp(13), dp(16), dp(13))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.bottomMargin = dp(9)
        card.layoutParams = lp

        if (isCur) {
            val g = GradientDrawable()
            g.cornerRadius = dp(22).toFloat()
            g.setColor(Accents.soft(Store.accent))
            g.setStroke(dp(1), Accents.color(Store.accent))
            card.background = g
        } else {
            card.setBackgroundResource(if (isDone) R.drawable.bg_setcard_done else R.drawable.bg_setcard)
        }

        val head = LinearLayout(this)
        head.orientation = LinearLayout.HORIZONTAL
        head.gravity = Gravity.CENTER_VERTICAL

        val n = TextView(this)
        n.text = String.format(Locale.US, "SET %02d", index + 1)
        n.textSize = 8.5f
        n.letterSpacing = 0.2f
        n.setTextColor(if (isCur) Accents.color(Store.accent) else 0xFF8B8792.toInt())
        n.layoutParams = LinearLayout.LayoutParams(dp(50), LinearLayout.LayoutParams.WRAP_CONTENT)
        head.addView(n)

        val load = TextView(this)
        load.text = loadText(ex)
        load.textSize = 14.5f
        load.setTextColor(if (isDone) 0xFFA39EA8.toInt() else 0xFFE8E4DC.toInt())
        if (isDone) load.paintFlags = load.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        load.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        head.addView(load)

        val mark = TextView(this)
        mark.text = if (isDone) "✓" else ""
        mark.textSize = 12f
        mark.setTextColor(0xFFF4F1EC.toInt())
        mark.layoutParams = LinearLayout.LayoutParams(dp(18), LinearLayout.LayoutParams.WRAP_CONTENT)
        head.addView(mark)

        card.addView(head)

        if (isCur) {
            val hold = HoldPill(this)
            hold.label = "Hold to log"
            hold.accent = Accents.color(Store.accent)
            hold.onComplete = { logSet() }
            val blp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(50))
            blp.topMargin = dp(13)
            hold.layoutParams = blp
            card.addView(hold)
        }
        return card
    }

    private fun nextRow(e: Exercise): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setBackgroundResource(R.drawable.bg_row_dark)
        row.setPadding(dp(16), dp(14), dp(16), dp(14))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.bottomMargin = dp(9)
        row.layoutParams = lp

        val name = TextView(this)
        name.text = e.name
        name.textSize = 13.5f
        name.setTextColor(0xFFE8E4DC.toInt())
        name.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        row.addView(name)

        val meta = TextView(this)
        meta.text = "${e.sets} × ${e.reps}"
        meta.textSize = 11f
        meta.setTextColor(0xFF77737D.toInt())
        row.addView(meta)
        return row
    }

    private fun loadText(ex: Exercise): String {
        var s = "${ex.reps} reps"
        if (Store.weightsOn && ex.weight > 0f) s += " · ${trim(ex.weight)} kg"
        return s
    }

    private fun trim(v: Float): String =
        if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()

    // ---------------- actions ----------------
    private fun logSet() {
        val ex = Store.exercises.getOrNull(Store.sessionIndex) ?: return
        val arr = Store.sessionDone[ex.id] ?: return

        var idx = -1
        for (i in arr.indices) if (!arr[i]) {
            idx = i
            break
        }
        if (idx < 0) {
            advance()
            return
        }
        arr[idx] = true
        Store.buzz(18)

        var allDone = true
        for (v in arr) if (!v) allDone = false

        var partnerNext = false
        if (ex.superset != null) {
            var i = Store.sessionIndex + 1
            while (i < Store.exercises.size) {
                val o = Store.exercises[i]
                if (o.superset == ex.superset && !Store.allDone(o.id)) partnerNext = true
                i++
            }
        }
        val restTime = if (allDone) {
            if (partnerNext) 15 else ex.rest
        } else {
            if (ex.superset != null) 15 else ex.rest
        }

        if (allDone) {
            val n = Store.nextUnfinished(Store.sessionIndex)
            if (n < 0) {
                endWorkout()
                return
            }
            Store.sessionIndex = n
        }
        Store.save()
        render()
        startRest(restTime)
    }

    private fun advance() {
        val n = Store.nextUnfinished(Store.sessionIndex)
        if (n < 0) endWorkout() else {
            Store.sessionIndex = n
            render()
        }
    }

    private fun skipExercise() = advance()

    private fun startRest(sec: Int) {
        restTotal = sec.coerceAtLeast(1)
        restLeft = sec
        resting = true
        paused = false
        b.restOverlay.visibility = View.VISIBLE
        b.btnPause.setImageResource(R.drawable.ic_pause)
        b.restState.text = "Rest"
        b.restRing.setRingColor(Accents.color(Store.accent))
        val name = Store.exercises.getOrNull(Store.sessionIndex)?.name ?: ""
        b.restLabel.text = "REST · ${name.uppercase(Locale.US)}"
        paintRest()
    }

    private fun togglePause() {
        paused = !paused
        b.btnPause.setImageResource(if (paused) R.drawable.ic_play else R.drawable.ic_pause)
        b.restState.text = if (paused) "Paused" else "Rest"
    }

    private fun paintRest() {
        b.restNum.text = String.format(Locale.US, "%02d:%02d", restLeft / 60, restLeft % 60)
        b.restRing.setProgress(restLeft.toFloat() / restTotal.toFloat())
        if (restLeft <= 5) b.restState.setTextColor(Accents.color(Store.accent)) else b.restState.setTextColor(0xFF77737D.toInt())
    }

    private fun stopRest() {
        resting = false
        b.restOverlay.visibility = View.GONE
    }

    private fun endWorkout() {
        stopRest()
        val mins = Store.finishSession()
        b.finishSets.text = "${Store.totalDone()} / ${Store.planSets()}"
        b.finishSub.text = "Workout · $mins min"
        b.finishOverlay.visibility = View.VISIBLE
    }

    private fun chime() {
        try {
            if (tone == null) tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 220)
        } catch (e: Exception) {
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        try {
            tone?.release()
        } catch (e: Exception) {
        }
        super.onDestroy()
    }
}
