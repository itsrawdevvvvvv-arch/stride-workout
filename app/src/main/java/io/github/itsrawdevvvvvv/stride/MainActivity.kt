package io.github.itsrawdevvvvvv.stride

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import io.github.itsrawdevvvvvv.stride.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val tabs = arrayOf("today", "train", "water", "stats", "settings")
    private val iconRes = intArrayOf(
        R.drawable.ic_home, R.drawable.ic_train, R.drawable.ic_water,
        R.drawable.ic_stats, R.drawable.ic_settings
    )
    private val labelRes = intArrayOf(
        R.string.today, R.string.train, R.string.water, R.string.stats, R.string.settings
    )

    private val icons = mutableListOf<ImageView>()
    private val labels = mutableListOf<TextView>()
    private var current = -1

    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        buildTabs()
        select(0, true)
        CrashReport.showIfAny(this)
        WaterScheduler.schedule(this)
        maybeAskNotifications()
    }

    private fun maybeAskNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun buildTabs() {
        val pill = LinearLayout(this)
        pill.orientation = LinearLayout.HORIZONTAL
        pill.gravity = Gravity.CENTER_VERTICAL
        pill.background = ContextCompat.getDrawable(this, R.drawable.bg_tabbar)
        pill.elevation = dp(12).toFloat()
        binding.tabhost.addView(
            pill,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(68))
        )

        for (i in tabs.indices) {
            val item = LinearLayout(this)
            item.orientation = LinearLayout.VERTICAL
            item.gravity = Gravity.CENTER
            item.setPadding(0, dp(8), 0, dp(6))

            val icon = ImageView(this)
            icon.setImageResource(iconRes[i])
            icon.imageTintList = ColorStateList.valueOf(IDLE)
            item.addView(icon, LinearLayout.LayoutParams(dp(21), dp(21)))

            val label = TextView(this)
            label.text = getString(labelRes[i])
            label.textSize = 7.5f
            label.letterSpacing = 0.13f
            label.isAllCaps = true
            label.setTextColor(IDLE)
            label.gravity = Gravity.CENTER
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(5)
            item.addView(label, lp)

            item.setOnClickListener { select(i, false) }
            pill.addView(item, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
            icons.add(icon)
            labels.add(label)
        }
    }

    fun select(index: Int, force: Boolean) {
        if (!force && index == current) return
        current = index
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.container, newFragment(index))
            .commit()
        for (i in icons.indices) {
            val on = i == index
            icons[i].imageTintList = ColorStateList.valueOf(if (on) ACTIVE else IDLE)
            icons[i].animate().scaleX(if (on) 1.08f else 1f).scaleY(if (on) 1.08f else 1f)
                .setDuration(220).start()
            labels[i].setTextColor(if (on) ACTIVE else IDLE)
            labels[i].alpha = if (on) 1f else 0.7f
        }
    }

    fun goTo(name: String) {
        val i = tabs.indexOf(name)
        if (i >= 0) select(i, false)
    }

    private fun newFragment(i: Int): Fragment = when (i) {
        0 -> TodayFragment()
        1 -> TrainFragment()
        2 -> WaterFragment()
        3 -> StatsFragment()
        else -> SettingsFragment()
    }

    companion object {
        private const val ACTIVE = 0xFFF8F5EF.toInt()
        private const val IDLE = 0xFF736E7C.toInt()
    }
}
