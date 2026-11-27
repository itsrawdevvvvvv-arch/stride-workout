package io.github.itsrawdevvvvvv.stride

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import io.github.itsrawdevvvvvv.stride.databinding.FragmentWaterBinding
import io.github.itsrawdevvvvvv.stride.views.BottleView
import java.util.Locale

class WaterFragment : Fragment(R.layout.fragment_water) {

    private var _b: FragmentWaterBinding? = null
    private val b get() = _b!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentWaterBinding.bind(view)

        b.btnPlus.setOnClickListener { Store.drink(); Store.buzz(12); paint(true) }
        b.btnMinus.setOnClickListener { Store.undrink(); paint(true) }
        b.btnTest.setOnClickListener { Notify.water(requireContext()); toast("Reminder sent") }
        b.btnReminder.setOnClickListener {
            (activity as? MainActivity)?.goTo("settings")
        }
        b.switchReminder.setOnCheckedChangeListener { _, checked ->
            Store.reminderOn = checked
            Store.save()
            WaterScheduler.schedule(requireContext())
            paint(false)
        }
        paint(false)
    }

    override fun onResume() {
        super.onResume()
        if (_b != null) paint(false)
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }

    private fun paint(animate: Boolean) {
        val bb = _b ?: return
        val pct = (Store.waterMl.toFloat() / Store.waterGoal).coerceIn(0f, 1f)
        bb.bottle.setFill(pct, animate)
        bb.waterNum.text = "${fmt(Store.waterMl)} ml"
        bb.waterCap.text = "OF ${fmt(Store.waterGoal)} ML · ${(pct * 100).toInt()}%"
        bb.waterGlasses.text = "${Store.waterMl / Store.glassMl} of ${Store.waterGoal / Store.glassMl} glasses · ${Store.glassMl} ml each"
        bb.waterToday.text = "${fmt(Store.waterMl)} ml"
        bb.waterLeft.text = "${fmt((Store.waterGoal - Store.waterMl).coerceAtLeast(0))} ml"
        bb.btnMinus.text = "− ${Store.glassMl} ml"
        bb.btnPlus.text = "+ ${Store.glassMl} ml"
        bb.logCount.text = "${Store.waterMl / Store.glassMl} glasses"

        bb.remTitle.text = "Every ${Store.reminderEvery} minutes"
        bb.remSub.text = "Every ${Store.reminderEvery} min"
        bb.remNote.text = if (Store.reminderOn) "Nudges while the app is open" else "Paused"
        bb.btnReminder.text = if (Store.reminderOn) "Reminder ${Store.reminderEvery}m" else "Reminder off"
        bb.switchReminder.setOnCheckedChangeListener(null)
        bb.switchReminder.isChecked = Store.reminderOn
        bb.switchReminder.setOnCheckedChangeListener { _, checked ->
            Store.reminderOn = checked
            Store.save()
            WaterScheduler.schedule(requireContext())
            paint(false)
        }

        buildGrid()
    }

    private fun buildGrid() {
        val bb = _b ?: return
        bb.glassGrid.removeAllViews()
        val total = (Store.waterGoal / Store.glassMl).coerceAtLeast(1)
        val filled = Store.waterMl / Store.glassMl
        var i = 0
        while (i < total) {
            val row = LinearLayout(requireContext())
            row.orientation = LinearLayout.HORIZONTAL
            var k = 0
            while (k < 6 && i + k < total) {
                val idx = i + k
                val v = View(requireContext())
                val lp = LinearLayout.LayoutParams(dp(28), dp(34))
                lp.marginEnd = dp(6)
                lp.bottomMargin = dp(6)
                v.layoutParams = lp
                v.setBackgroundResource(if (idx < filled) R.drawable.bg_glass_on else R.drawable.bg_glass_off)
                row.addView(v)
                k++
            }
            bb.glassGrid.addView(row)
            i += 6
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun fmt(n: Int): String = String.format(Locale.US, "%,d", n)
    private fun toast(m: String) = Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show()
}
