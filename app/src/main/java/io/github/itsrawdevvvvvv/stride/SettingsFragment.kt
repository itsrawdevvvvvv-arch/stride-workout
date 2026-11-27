package io.github.itsrawdevvvvvv.stride

import android.animation.ObjectAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import io.github.itsrawdevvvvvv.stride.databinding.FragmentSettingsBinding
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private var _b: FragmentSettingsBinding? = null
    private val b get() = _b!!
    private var previewAnim: ObjectAnimator? = null
    private var resetArmed = 0L

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) saveAvatar(uri)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _b = FragmentSettingsBinding.bind(view)

        b.nameInput.setText(Store.profileName)
        b.nameInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                Store.profileName = b.nameInput.text.toString().trim().ifEmpty { "Athlete" }
                Store.save()
            }
        }
        b.btnPhoto.setOnClickListener { pickImage.launch("image/*") }
        b.avatar.setOnClickListener { pickImage.launch("image/*") }

        b.switchWeights.setOnCheckedChangeListener { _, checked ->
            Store.weightsOn = checked
            Store.save()
            paint()
        }
        b.switchHaptics.setOnCheckedChangeListener { _, checked ->
            Store.haptics = checked
            Store.save()
        }

        b.speedBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                Store.speed = 0.5f + progress / 100f
                Store.save()
                b.speedVal.text = speedText()
                startPreview()
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        b.btnStepDown.setOnClickListener { Store.stepGoal = (Store.stepGoal - 500).coerceAtLeast(1000); Store.save(); paint() }
        b.btnStepUp.setOnClickListener { Store.stepGoal = (Store.stepGoal + 500).coerceAtMost(40000); Store.save(); paint() }
        b.btnWaterDown.setOnClickListener { Store.waterGoal = (Store.waterGoal - 250).coerceAtLeast(500); Store.save(); paint() }
        b.btnWaterUp.setOnClickListener { Store.waterGoal = (Store.waterGoal + 250).coerceAtMost(8000); Store.save(); paint() }
        b.btnReset.setOnClickListener { armReset() }
        b.btnReset2.setOnClickListener { armReset() }

        paint()
    }

    override fun onResume() {
        super.onResume()
        if (_b != null) paint()
    }

    override fun onPause() {
        previewAnim?.cancel()
        previewAnim = null
        super.onPause()
    }

    override fun onDestroyView() {
        previewAnim?.cancel()
        previewAnim = null
        _b = null
        super.onDestroyView()
    }

    private fun paint() {
        val bb = _b ?: return
        bb.profileSub.text = if (Store.weightsOn) "Calisthenics · weighted" else "Calisthenics · bodyweight"
        bb.weightHint.text = if (Store.weightsOn) "On · log load per exercise" else "Off · bodyweight only"

        bb.switchWeights.setOnCheckedChangeListener(null)
        bb.switchWeights.isChecked = Store.weightsOn
        bb.switchWeights.setOnCheckedChangeListener { _, checked ->
            Store.weightsOn = checked
            Store.save()
            paint()
        }
        bb.switchHaptics.setOnCheckedChangeListener(null)
        bb.switchHaptics.isChecked = Store.haptics
        bb.switchHaptics.setOnCheckedChangeListener { _, checked ->
            Store.haptics = checked
            Store.save()
        }

        val accent = Accents.color(Store.accent)
        bb.switchWeights.thumbTintList = ColorStateList.valueOf(accent)
        bb.switchHaptics.thumbTintList = ColorStateList.valueOf(accent)
        bb.speedBar.progressTintList = ColorStateList.valueOf(accent)
        bb.speedBar.thumbTintList = ColorStateList.valueOf(accent)
        (bb.previewDot.background as? GradientDrawable)?.setColor(accent)

        bb.speedBar.progress = ((Store.speed - 0.5f) * 100f).toInt().coerceIn(0, 150)
        bb.speedVal.text = speedText()
        bb.speedVal.setTextColor(accent)

        bb.stepGoalVal.text = fmt(Store.stepGoal)
        bb.waterGoalVal.text = fmt(Store.waterGoal)

        buildAccents()
        loadAvatar()
        startPreview()
    }

    private fun speedText(): String {
        val v = Math.round(Store.speed * 100) / 100f
        val s = if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()
        return "$s×"
    }

    private fun buildAccents() {
        val bb = _b ?: return
        bb.accentRow.removeAllViews()
        var i = 0
        while (i < Accents.colors.size) {
            val v = View(requireContext())
            val size = dp(38)
            val lp = LinearLayout.LayoutParams(size, size)
            lp.marginEnd = dp(12)
            v.layoutParams = lp
            val g = GradientDrawable()
            g.shape = GradientDrawable.OVAL
            g.setColor(Accents.color(i))
            if (i == Store.accent) g.setStroke(dp(2), 0xFFF4F1EC.toInt())
            v.background = g
            v.contentDescription = Accents.names[i]
            val index = i
            v.setOnClickListener {
                Store.accent = index
                Store.save()
                paint()
            }
            bb.accentRow.addView(v)
            i++
        }
    }

    private fun startPreview() {
        val bb = _b ?: return
        previewAnim?.cancel()
        val track = bb.previewDot.parent as? View ?: return
        track.post {
            val travel = (track.width - bb.previewDot.width).coerceAtLeast(1).toFloat()
            previewAnim = ObjectAnimator.ofFloat(bb.previewDot, "translationX", 0f, travel).apply {
                duration = (1500 / Store.speed.coerceAtLeast(0.5f)).toLong()
                repeatMode = ObjectAnimator.REVERSE
                repeatCount = ObjectAnimator.INFINITE
                interpolator = LinearInterpolator()
                start()
            }
        }
    }

    private fun loadAvatar() {
        val bb = _b ?: return
        val path = Store.profilePhoto
        if (path.isNotEmpty()) {
            val f = File(path)
            if (f.exists()) {
                val bmp = BitmapFactory.decodeFile(path)
                if (bmp != null) {
                    bb.avatar.setImageBitmap(bmp)
                    bb.avatar.imageTintList = null
                    bb.avatar.setPadding(0, 0, 0, 0)
                    bb.avatar.scaleType = ImageView.ScaleType.CENTER_CROP
                    return
                }
            }
        }
        bb.avatar.setImageResource(R.drawable.ic_camera)
        bb.avatar.imageTintList = ColorStateList.valueOf(0xFF8B8792.toInt())
        bb.avatar.setPadding(dp(18), dp(18), dp(18), dp(18))
        bb.avatar.scaleType = ImageView.ScaleType.FIT_CENTER
    }

    private fun saveAvatar(uri: Uri) {
        try {
            val ctx = requireContext()
            val raw = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            if (raw == null) {
                toast("Could not read that image")
                return
            }
            val side = minOf(raw.width, raw.height)
            val square = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side)
            val small = Bitmap.createScaledBitmap(square, 256, 256, true)
            val file = File(ctx.filesDir, "avatar.jpg")
            FileOutputStream(file).use { small.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            Store.profilePhoto = file.absolutePath
            Store.save()
            paint()
            toast("Photo updated")
        } catch (e: Exception) {
            toast("Could not read that image")
        }
    }

    private fun armReset() {
        val now = System.currentTimeMillis()
        if (now - resetArmed < 4000) {
            try {
                requireContext().getSharedPreferences("stride", Context.MODE_PRIVATE).edit().clear().apply()
            } catch (e: Exception) {
            }
            activity?.recreate()
        } else {
            resetArmed = now
            toast("Tap reset again to erase everything")
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun fmt(n: Int): String = String.format(Locale.US, "%,d", n)
    private fun toast(m: String) = Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show()
}
