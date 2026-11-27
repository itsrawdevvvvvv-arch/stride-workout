package io.github.itsrawdevvvvvv.stride

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ScrollView
import androidx.fragment.app.Fragment
import io.github.itsrawdevvvvvv.stride.databinding.FragmentTrainBinding
import io.github.itsrawdevvvvvv.stride.databinding.RowExerciseBinding

class TrainFragment : Fragment(R.layout.fragment_train) {

    private var _b: FragmentTrainBinding? = null
    private val b get() = _b!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentTrainBinding.bind(view)
        b.btnNew.setOnClickListener { openSheet(null) }
        b.btnAdd2.setOnClickListener { openSheet(null) }
        b.btnStartWorkout.setOnClickListener {
            if (Store.exercises.isEmpty()) return@setOnClickListener
            Store.startSession()
            startActivity(Intent(requireContext(), SessionActivity::class.java))
        }
        (view as? ScrollView)?.setOnScrollChangeListener { _, _, _, _, _ -> applyDepth() }
        build()
    }

    override fun onResume() {
        super.onResume()
        if (_b != null) build()
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }

    private fun openSheet(id: String?) {
        ExerciseSheet.newInstance(id).show(childFragmentManager, "exercise")
    }

    private fun build() {
        val bb = _b ?: return
        bb.planTitle.text = "My workout"
        bb.planSub.text = "${Store.exercises.size} exercises · ${Store.planSets()} sets"
        bb.planSets.text = "${Store.planSets()} sets"
        var secs = 0
        for (e in Store.exercises) secs += e.sets * (e.rest + 35)
        bb.planMins.text = "${secs / 60} min"

        bb.exList.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())
        val labels = labelMap()
        var i = 0
        while (i < Store.exercises.size) {
            val e = Store.exercises[i]
            val row = RowExerciseBinding.inflate(inflater, bb.exList, false)
            row.rowIdx.text = labels[e.id] ?: (i + 1).toString()
            row.rowName.text = e.name
            row.rowMeta.text = meta(e)
            row.root.setOnClickListener { openSheet(e.id) }
            row.root.alpha = 0f
            row.root.translationY = 18f * resources.displayMetrics.density
            bb.exList.addView(row.root)
            row.root.animate().alpha(1f).translationY(0f)
                .setStartDelay((i * 55).toLong()).setDuration(320).start()
            i++
        }
        bb.root.post { applyDepth() }
    }

    /** Cards recede with distance from the middle of the screen. Safe before layout. */
    private fun applyDepth() {
        val bb = _b ?: return
        val sv = bb.root
        val h = sv.height
        if (h <= 0 || bb.exList.childCount == 0) return
        val mid = sv.scrollY + h / 2f
        var i = 0
        while (i < bb.exList.childCount) {
            val c = bb.exList.getChildAt(i)
            if (c.height > 0) {
                val d = Math.abs((c.top + c.height / 2f) - mid) / (h * 0.85f)
                val k = if (d.isNaN()) 0f else d.coerceIn(0f, 1f)
                val scale = 1f - k * 0.05f
                if (!scale.isNaN()) {
                    c.scaleX = scale
                    c.scaleY = scale
                }
            }
            i++
        }
    }

    private fun meta(e: Exercise): String {
        var s = "${e.sets} × ${e.reps}"
        if (Store.weightsOn && e.weight > 0f) s += " · ${trim(e.weight)} kg"
        s += " · ${e.rest}s rest"
        if (e.superset != null) s += " · ss ${e.superset}"
        return s
    }

    private fun trim(v: Float): String =
        if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()

    private fun labelMap(): Map<String, String> {
        val map = HashMap<String, String>()
        val counts = HashMap<String, Int>()
        var n = 0
        for (e in Store.exercises) {
            if (e.superset != null) {
                val c = (counts[e.superset] ?: 0) + 1
                counts[e.superset!!] = c
                map[e.id] = "${e.superset}$c"
            } else {
                n++
                map[e.id] = if (n < 10) "0$n" else "$n"
            }
        }
        return map
    }
}
