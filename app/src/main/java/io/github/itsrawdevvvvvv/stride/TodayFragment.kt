package io.github.itsrawdevvvvvv.stride

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import io.github.itsrawdevvvvvv.stride.databinding.FragmentTodayBinding
import io.github.itsrawdevvvvvv.stride.views.TrailView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TodayFragment : Fragment(R.layout.fragment_today) {

    private var _b: FragmentTodayBinding? = null
    private val b get() = _b!!

    private val askMotion = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCounting() else toast(getString(R.string.permission_needed))
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentTodayBinding.bind(view)

        b.dateLabel.text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
        b.btn500.setOnClickListener { Store.addSteps(500); refresh(true) }
        b.btn2k.setOnClickListener { Store.addSteps(2000); refresh(true) }
        b.btnDemo.setOnClickListener { toggleCounting() }
        b.btnDrink.setOnClickListener { Store.drink(); Store.buzz(12); refreshWater() }
        b.btnOpenWater.setOnClickListener { (activity as? MainActivity)?.goTo("water") }
        b.btnStart.setOnClickListener {
            Store.startSession()
            startActivity(Intent(requireContext(), SessionActivity::class.java))
        }
        refresh(false)
    }

    override fun onResume() {
        super.onResume()
        if (_b != null) refresh(false)
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }

    private fun toggleCounting() {
        val ctx = requireContext()
        if (Store.serviceOn) {
            ctx.stopService(Intent(ctx, StepService::class.java))
            Store.serviceOn = false
            Store.save()
            refresh(false)
            toast("Step counting paused")
            return
        }
        if (Build.VERSION.SDK_INT >= 29 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED
        ) {
            askMotion.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            startCounting()
        }
    }

    private fun startCounting() {
        val ctx = requireContext()
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (sm?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) == null) {
            toast(getString(R.string.no_sensor))
            return
        }
        ContextCompat.startForegroundService(ctx, Intent(ctx, StepService::class.java))
        Store.serviceOn = true
        Store.save()
        refresh(false)
        toast("Counting steps in the background")
    }

    private fun refresh(animate: Boolean) {
        val bb = _b ?: return
        val pct = (Store.steps.toFloat() / Store.stepGoal).coerceIn(0f, 1f)
        bb.stepsNum.text = fmt(Store.steps)
        bb.stepsCap.text = "STEPS · ${(pct * 100).toInt()}% OF ${fmt(Store.stepGoal)}"
        bb.trail.setProgress(pct, animate)
        bb.kcalVal.text = "${(Store.steps * 0.041f).toInt()} kcal"
        bb.kmVal.text = String.format(Locale.US, "%.1f km", Store.steps / 1300f)
        bb.todaySub.text = if (Store.serviceOn) "Counting from your sensor" else "Tap Live to count · or add by hand"
        bb.btnDemo.text = if (Store.serviceOn) "● LIVE" else "○ OFF"
        refreshWater()
    }

    private fun refreshWater() {
        val bb = _b ?: return
        val pct = (Store.waterMl.toFloat() / Store.waterGoal).coerceIn(0f, 1f)
        bb.hydMl.text = "${fmt(Store.waterMl)} ml of ${fmt(Store.waterGoal)}"
        bb.hydGlasses.text = "${Store.waterMl / Store.glassMl} of ${Store.waterGoal / Store.glassMl} glasses"
        bb.hydState.text = if (Store.reminderOn) "Reminders on" else "Paused"
        bb.btnDrink.text = "+ ${Store.glassMl} ml"
        val parent = bb.hydBar.parent as? View
        parent?.post {
            val lp = bb.hydBar.layoutParams
            lp.width = (parent.width * pct).toInt()
            bb.hydBar.layoutParams = lp
        }
    }

    private fun fmt(n: Int): String = String.format(Locale.US, "%,d", n)

    private fun toast(msg: String) {
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
    }
}
