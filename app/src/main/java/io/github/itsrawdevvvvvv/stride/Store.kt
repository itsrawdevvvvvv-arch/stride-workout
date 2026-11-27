package io.github.itsrawdevvvvvv.stride

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class Exercise(
    var id: String = UUID.randomUUID().toString().take(8),
    var name: String = "",
    var cat: String = "Chest",
    var sets: Int = 3,
    var reps: Int = 10,
    var weight: Float = 0f,
    var rest: Int = 60,
    var superset: String? = null
)

data class HistoryEntry(var name: String, var sets: Int, var mins: Int, var day: String)
data class DayStat(var label: String, var steps: Int, var water: Int, var done: Boolean)

/**
 * Single source of truth. Everything is a plain field so any screen can read it,
 * and every mutation ends with [save] writing the whole state as JSON.
 */
object Store {

    lateinit var app: Context
        private set

    private var prefs: android.content.SharedPreferences? = null

    var steps = 0
    var stepGoal = 8000
    var serviceOn = false
    var stepsDay = ""
    var stepBase = -1f

    var waterMl = 0
    var waterGoal = 3000
    var glassMl = 250
    var reminderOn = true
    var reminderEvery = 45
    var lastDrink = 0L

    var weightsOn = false
    var haptics = true
    var profileName = "Athlete"
    var profilePhoto = ""
    var accent = 0
    var tone = 0
    var speed = 1f

    val exercises = mutableListOf<Exercise>()
    val history = mutableListOf<HistoryEntry>()
    val week = mutableListOf<DayStat>()

    // live session (kept in memory only)
    var sessionActive = false
    var sessionStart = 0L
    var sessionIndex = 0
    val sessionDone = HashMap<String, BooleanArray>()

    fun init(c: Context) {
        if (prefs != null) return
        app = c.applicationContext
        val p = app.getSharedPreferences("stride", Context.MODE_PRIVATE)
        prefs = p
        val raw = p.getString("state", null)
        if (raw == null) {
            seed()
        } else {
            try {
                load(JSONObject(raw))
            } catch (e: Exception) {
                seed()
            }
        }
        save()
    }

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun seed() {
        steps = 0
        stepGoal = 8000
        waterMl = 0
        waterGoal = 3000
        glassMl = 250
        reminderOn = true
        reminderEvery = 45
        lastDrink = System.currentTimeMillis()
        weightsOn = false
        haptics = true
        profileName = "Athlete"
        accent = 0
        tone = 0
        speed = 1f
        stepsDay = todayKey()
        stepBase = -1f
        serviceOn = false

        exercises.clear()
        exercises.add(Exercise(name = "Pull Ups", cat = "Back", sets = 4, reps = 8, weight = 0f, rest = 90))
        exercises.add(Exercise(name = "Push Ups", cat = "Chest", sets = 3, reps = 15, weight = 0f, rest = 60, superset = "A"))
        exercises.add(Exercise(name = "Dips", cat = "Arms", sets = 3, reps = 10, weight = 0f, rest = 60, superset = "A"))
        exercises.add(Exercise(name = "Pistol Squat", cat = "Legs", sets = 3, reps = 8, weight = 0f, rest = 90))
        exercises.add(Exercise(name = "Hollow Hold", cat = "Core", sets = 3, reps = 30, weight = 0f, rest = 45))
        exercises.add(Exercise(name = "Handstand Hold", cat = "Shoulders", sets = 3, reps = 30, weight = 0f, rest = 60))

        history.clear()
        week.clear()
        val labels = arrayOf("S", "M", "T", "W", "T", "F", "S")
        for (i in 0 until 7) week.add(DayStat(labels[i], 0, 0, false))
    }

    private fun load(o: JSONObject) {
        steps = o.optInt("steps", 0)
        stepGoal = o.optInt("stepGoal", 8000)
        serviceOn = o.optBoolean("serviceOn", false)
        stepsDay = o.optString("stepsDay", todayKey())
        stepBase = o.optDouble("stepBase", -1.0).toFloat()
        waterMl = o.optInt("waterMl", 0)
        waterGoal = o.optInt("waterGoal", 3000)
        glassMl = o.optInt("glassMl", 250)
        reminderOn = o.optBoolean("reminderOn", true)
        reminderEvery = o.optInt("reminderEvery", 45)
        lastDrink = o.optLong("lastDrink", 0L)
        weightsOn = o.optBoolean("weightsOn", false)
        haptics = o.optBoolean("haptics", true)
        profileName = o.optString("profileName", "Athlete")
        profilePhoto = o.optString("profilePhoto", "")
        accent = o.optInt("accent", 0)
        tone = o.optInt("tone", 0)
        speed = o.optDouble("speed", 1.0).toFloat()

        exercises.clear()
        val ex = o.optJSONArray("exercises")
        if (ex != null) {
            for (i in 0 until ex.length()) {
                val e = ex.getJSONObject(i)
                val ss = if (e.has("ss") && !e.isNull("ss")) e.getString("ss") else null
                exercises.add(
                    Exercise(
                        id = e.optString("id", UUID.randomUUID().toString().take(8)),
                        name = e.optString("name", "Exercise"),
                        cat = e.optString("cat", "Chest"),
                        sets = e.optInt("sets", 3),
                        reps = e.optInt("reps", 10),
                        weight = e.optDouble("weight", 0.0).toFloat(),
                        rest = e.optInt("rest", 60),
                        superset = ss
                    )
                )
            }
        }
        if (exercises.isEmpty()) seed()

        history.clear()
        val h = o.optJSONArray("history")
        if (h != null) {
            for (i in 0 until h.length()) {
                val j = h.getJSONObject(i)
                history.add(HistoryEntry(j.optString("name", "Session"), j.optInt("sets", 0), j.optInt("mins", 0), j.optString("day", "")))
            }
        }

        week.clear()
        val w = o.optJSONArray("week")
        if (w != null && w.length() == 7) {
            for (i in 0 until 7) {
                val j = w.getJSONObject(i)
                week.add(DayStat(j.optString("d", ""), j.optInt("steps", 0), j.optInt("water", 0), j.optBoolean("done", false)))
            }
        } else {
            val labels = arrayOf("S", "M", "T", "W", "T", "F", "S")
            for (i in 0 until 7) week.add(DayStat(labels[i], 0, 0, false))
        }
    }

    fun save() {
        val p = prefs ?: return
        val o = JSONObject()
        o.put("steps", steps)
        o.put("stepGoal", stepGoal)
        o.put("serviceOn", serviceOn)
        o.put("stepsDay", stepsDay)
        o.put("stepBase", stepBase.toDouble())
        o.put("waterMl", waterMl)
        o.put("waterGoal", waterGoal)
        o.put("glassMl", glassMl)
        o.put("reminderOn", reminderOn)
        o.put("reminderEvery", reminderEvery)
        o.put("lastDrink", lastDrink)
        o.put("weightsOn", weightsOn)
        o.put("haptics", haptics)
        o.put("profileName", profileName)
        o.put("profilePhoto", profilePhoto)
        o.put("accent", accent)
        o.put("tone", tone)
        o.put("speed", speed.toDouble())

        val arr = JSONArray()
        for (e in exercises) {
            val j = JSONObject()
            j.put("id", e.id)
            j.put("name", e.name)
            j.put("cat", e.cat)
            j.put("sets", e.sets)
            j.put("reps", e.reps)
            j.put("weight", e.weight.toDouble())
            j.put("rest", e.rest)
            if (e.superset == null) j.put("ss", JSONObject.NULL) else j.put("ss", e.superset)
            arr.put(j)
        }
        o.put("exercises", arr)

        val h = JSONArray()
        for (e in history) {
            val j = JSONObject()
            j.put("name", e.name)
            j.put("sets", e.sets)
            j.put("mins", e.mins)
            j.put("day", e.day)
            h.put(j)
        }
        o.put("history", h)

        val w = JSONArray()
        for (d in week) {
            val j = JSONObject()
            j.put("d", d.label)
            j.put("steps", d.steps)
            j.put("water", d.water)
            j.put("done", d.done)
            w.put(j)
        }
        o.put("week", w)

        p.edit().putString("state", o.toString()).apply()
    }

    // ---------- steps ----------
    fun onStepCounter(raw: Float) {
        val today = todayKey()
        if (stepsDay != today) {
            stepsDay = today
            stepBase = raw
            steps = 0
        }
        if (stepBase < 0f || raw < stepBase) stepBase = raw
        steps = (raw - stepBase).toInt().coerceAtLeast(0)
        save()
    }

    fun addSteps(n: Int) {
        steps = (steps + n).coerceAtLeast(0)
        save()
    }

    // ---------- water ----------
    fun drink() {
        waterMl = (waterMl + glassMl).coerceAtMost(waterGoal * 3 / 2)
        lastDrink = System.currentTimeMillis()
        save()
    }

    fun undrink() {
        waterMl = (waterMl - glassMl).coerceAtLeast(0)
        save()
    }

    // ---------- session ----------
    fun startSession() {
        sessionActive = true
        sessionStart = System.currentTimeMillis()
        sessionIndex = 0
        sessionDone.clear()
        for (e in exercises) sessionDone[e.id] = BooleanArray(e.sets)
    }

    fun doneCount(id: String): Int {
        val a = sessionDone[id] ?: return 0
        var n = 0
        for (b in a) if (b) n++
        return n
    }

    fun allDone(id: String): Boolean {
        val a = sessionDone[id] ?: return false
        if (a.isEmpty()) return false
        for (b in a) if (!b) return false
        return true
    }

    fun planSets(): Int {
        var n = 0
        for (e in exercises) n += e.sets
        return n
    }

    fun totalDone(): Int {
        var n = 0
        for (e in exercises) n += doneCount(e.id)
        return n
    }

    fun nextUnfinished(from: Int): Int {
        var n = from + 1
        while (n < exercises.size && allDone(exercises[n].id)) n++
        if (n >= exercises.size) {
            n = -1
            for (i in exercises.indices) if (!allDone(exercises[i].id)) { n = i; break }
        }
        return n
    }

    fun finishSession(): Int {
        val mins = ((System.currentTimeMillis() - sessionStart) / 60000L).toInt().coerceAtLeast(1)
        val done = totalDone()
        if (done > 0) {
            val df = SimpleDateFormat("d MMM", Locale.US)
            history.add(HistoryEntry("Workout", done, mins, df.format(Date())))
            if (week.isNotEmpty()) week[week.size - 1].done = true
        }
        sessionActive = false
        save()
        return mins
    }

    fun buzz(ms: Long) {
        if (!haptics) return
        try {
            val v = app.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            v?.vibrate(ms)
        } catch (e: Exception) {
        }
    }
}
