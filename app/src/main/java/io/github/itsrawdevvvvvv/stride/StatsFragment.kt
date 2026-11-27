package io.github.itsrawdevvvvvv.stride

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.fragment.app.Fragment
import io.github.itsrawdevvvvvv.stride.databinding.FragmentStatsBinding
import io.github.itsrawdevvvvvv.stride.views.BarsView
import io.github.itsrawdevvvvvv.stride.databinding.RowExerciseBinding
import java.util.Locale

class StatsFragment : Fragment(R.layout.fragment_stats) {

    private var _b: FragmentStatsBinding? = null
    private val b get() = _b!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentStatsBinding.bind(view)
        paint()
    }

    override fun onResume() {
        super.onResume()
        if (_b != null) paint()
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }

    private fun paint() {
        val bb = _b ?: return
        val steps = IntArray(7)
        val labels = Array(7) { "" }
        var total = 0
        var water = 0
        var workouts = 0
        for (i in 0 until 7) {
            val d = Store.week.getOrNull(i) ?: continue
            steps[i] = d.steps
            labels[i] = d.label
            total += d.steps
            water += d.water
            if (d.done) workouts++
        }
        // today always reflects live data
        if (Store.week.isNotEmpty()) {
            Store.week[6].steps = Store.steps
            Store.week[6].water = Store.waterMl
            steps[6] = Store.steps
            total = 0
            for (v in steps) total += v
        }

        bb.bars.values = steps
        bb.bars.labels = labels
        bb.avgSteps.text = "${fmt(total / 7)} steps"
        bb.weekTotal.text = "${fmt(total)} steps"
        bb.weekWorkouts.text = "$workouts/7"
        bb.weekWater.text = "${fmt(water / 7)} ml"
        bb.sessionCount.text = "${Store.history.size} recent"

        bb.historyList.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())
        val recent = Store.history.takeLast(4).reversed()
        for (h in recent) {
            val row = RowExerciseBinding.inflate(inflater, bb.historyList, false)
            row.rowIdx.text = "✓"
            row.rowName.text = h.name
            row.rowMeta.text = "${h.sets} sets · ${h.mins} min · ${h.day}"
            bb.historyList.addView(row.root)
        }
    }

    private fun fmt(n: Int): String = String.format(Locale.US, "%,d", n)
}
