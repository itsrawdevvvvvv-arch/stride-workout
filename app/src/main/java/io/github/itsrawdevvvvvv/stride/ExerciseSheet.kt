package io.github.itsrawdevvvvvv.stride

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import io.github.itsrawdevvvvvv.stride.databinding.SheetExerciseBinding

class ExerciseSheet : BottomSheetDialogFragment() {

    private var _b: SheetExerciseBinding? = null
    private val b get() = _b!!

    private var editId: String? = null
    private var draft = Exercise()

    companion object {
        fun newInstance(id: String?): ExerciseSheet {
            val f = ExerciseSheet()
            f.arguments = Bundle().apply { putString("id", id) }
            return f
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = SheetExerciseBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        editId = arguments?.getString("id")
        val existing = Store.exercises.firstOrNull { it.id == editId }
        draft = existing?.copy() ?: Exercise(name = "", cat = "Chest", sets = 3, reps = 10, weight = 0f, rest = 60)

        b.sheetTitle.text = if (existing == null) "New exercise" else "Edit exercise"
        b.nameInput.setText(draft.name)

        b.btnCancel.setOnClickListener { dismiss() }
        b.btnSave.setOnClickListener { save() }
        b.btnDelete.setOnClickListener { delete() }
        b.btnSetsDown.setOnClickListener { draft.sets = (draft.sets - 1).coerceAtLeast(1); paint() }
        b.btnSetsUp.setOnClickListener { draft.sets = (draft.sets + 1).coerceAtMost(12); paint() }
        b.btnRepsDown.setOnClickListener { draft.reps = (draft.reps - 1).coerceAtLeast(1); paint() }
        b.btnRepsUp.setOnClickListener { draft.reps = (draft.reps + 1).coerceAtMost(100); paint() }
        b.btnWeightDown.setOnClickListener { draft.weight = (draft.weight - 2.5f).coerceAtLeast(0f); paint() }
        b.btnWeightUp.setOnClickListener { draft.weight = (draft.weight + 2.5f).coerceAtMost(400f); paint() }

        paint()
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }

    private fun paint() {
        val bb = _b ?: return
        bb.setsVal.text = draft.sets.toString()
        bb.repsVal.text = draft.reps.toString()
        bb.weightVal.text = trim(draft.weight)
        val showWeight = Store.weightsOn
        bb.rowWeight.visibility = if (showWeight) View.VISIBLE else View.GONE
        bb.divWeight.visibility = if (showWeight) View.VISIBLE else View.GONE
        bb.btnDelete.visibility = if (editId == null) View.GONE else View.VISIBLE
        buildChips()
    }

    private fun buildChips() {
        val bb = _b ?: return

        bb.catRow.removeAllViews()
        val cats = arrayOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core", "Cardio", "Other")
        for (c in cats) {
            bb.catRow.addView(chip(c, draft.cat == c) {
                draft.cat = c
                paint()
            })
        }

        bb.restRow.removeAllViews()
        val rests = intArrayOf(30, 45, 60, 90, 120, 180)
        for (r in rests) {
            bb.restRow.addView(chip("${r}s", draft.rest == r) {
                draft.rest = r
                paint()
            })
        }

        bb.ssRow.removeAllViews()
        bb.ssRow.addView(chip("None", draft.superset == null) {
            draft.superset = null
            paint()
        })
        for (g in arrayOf("A", "B", "C")) {
            bb.ssRow.addView(chip(g, draft.superset == g) {
                draft.superset = g
                paint()
            })
        }
    }

    private fun chip(text: String, on: Boolean, tap: () -> Unit): View {
        val t = TextView(requireContext())
        t.text = text
        t.textSize = 12.5f
        t.gravity = Gravity.CENTER
        t.setPadding(dp(14), dp(9), dp(14), dp(9))
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.marginEnd = dp(7)
        t.layoutParams = lp
        if (on) {
            val g = GradientDrawable()
            g.cornerRadius = dp(100).toFloat()
            g.setColor(0xFF1B191E.toInt())
            t.background = g
            t.setTextColor(0xFFF2EDE3.toInt())
        } else {
            t.setBackgroundResource(R.drawable.bg_sheet_chip)
            t.setTextColor(0xFF4B4740.toInt())
        }
        t.isClickable = true
        t.setOnClickListener { tap() }
        return t
    }

    private fun save() {
        val name = b.nameInput.text.toString().trim()
        if (name.isEmpty()) {
            toast("Give the exercise a name")
            return
        }
        draft.name = name
        if (editId == null) {
            Store.exercises.add(draft)
            toast("Exercise added")
        } else {
            val i = Store.exercises.indexOfFirst { it.id == editId }
            if (i >= 0) Store.exercises[i] = draft
            toast("Saved")
        }
        Store.save()
        dismiss()
    }

    private fun delete() {
        Store.exercises.removeAll { it.id == editId }
        Store.save()
        dismiss()
    }

    private fun trim(v: Float): String =
        if (v == v.toInt().toFloat()) v.toInt().toString() else v.toString()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun toast(m: String) = Toast.makeText(requireContext(), m, Toast.LENGTH_SHORT).show()
}
