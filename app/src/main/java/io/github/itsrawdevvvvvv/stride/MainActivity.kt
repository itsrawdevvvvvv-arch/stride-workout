package io.github.itsrawdevvvvvv.stride

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import io.github.itsrawdevvvvvv.stride.databinding.ActivityMainBinding
import io.github.itsrawdevvvvvv.stride.views.SpotView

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
    private val spots = mutableListOf<SpotView>()
    private var tabRow: LinearLayout? = null
    private var tabPill: FrameLayout? = null
    private var tick: View? = null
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
        val pill = FrameLayout(this)
        pill.background = ContextCompat.getDrawable(this, R.drawable.bg_tabbar)
        pill.elevation = dp(12).toFloat()
        binding.tabhost.addView(
            pill,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(68))
        )
        tabPill = pill

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        pill.addView(row, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        tabRow = row

        for (i in tabs.indices) {
            val item = FrameLayout(this)

            val spot = SpotView(this)
            spot.visibility = View.INVISIBLE
            item.addView(spot, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            spots.add(spot)

            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER
            col.setPadding(0, dp(9), 0, dp(7))

            val icon = ImageView(this)
            icon.setImageResource(iconRes[i])
            icon.imageTintList = ColorStateList.valueOf(IDLE)
            col.addView(icon, LinearLayout.LayoutParams(dp(21), dp(21)))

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
            col.addView(label, lp)

            item.addView(col, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            item.setOnClickListener { select(i, false) }
            row.addView(item, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))

            icons.add(icon)
            labels.add(label)
        }

        val t = View(this)
        val tg = GradientDrawable()
        tg.cornerRadius = dp(2).toFloat()
        tg.setColor(0xFFF4F1EC.toInt())
        t.background = tg
        val tlp = FrameLayout.LayoutParams(dp(26), dp(3))
        tlp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        pill.addView(t, tlp)
        tick = t
    }

    private fun moveTick(index: Int) {
        val pill = tabPill ?: return
        val row = tabRow ?: return
        val item = row.getChildAt(index) ?: return
        if (pill.width == 0 || item.width == 0) return
        val cx = item.left + item.width / 2f
        tick?.animate()?.translationX(cx - pill.width / 2f)?.setDuration(320)?.start()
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
            spots[i].visibility = if (on) View.VISIBLE else View.INVISIBLE
        }
        tabPill?.post { moveTick(index) }
        binding.container.post {
            val sv = findScroll(binding.container) ?: return@post
            sv.setOnScrollChangeListener { _, _, _, _, _ -> updateEdges(sv) }
            updateEdges(sv)
        }
    }

    private fun findScroll(v: View): ScrollView? {
        if (v is ScrollView) return v
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                val found = findScroll(v.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    /** Fades the top and bottom edges only while there is content to scroll to. */
    private fun updateEdges(sv: ScrollView) {
        val y = sv.scrollY
        val content = sv.getChildAt(0)?.height ?: sv.height
        val range = (content - sv.height).coerceAtLeast(1)
        binding.edgeTop.alpha = (y / 64f).coerceIn(0f, 1f)
        binding.edgeBot.alpha = ((range - y).toFloat() / 64f).coerceIn(0f, 1f)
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
