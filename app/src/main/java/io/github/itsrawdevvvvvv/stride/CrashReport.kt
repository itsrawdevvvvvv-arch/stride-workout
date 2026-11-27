package io.github.itsrawdevvvvvv.stride

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import java.io.File

object CrashReport {

    fun showIfAny(activity: Activity) {
        val file = File(activity.filesDir, "last_crash.txt")
        if (!file.exists()) return
        val text = try {
            file.readText()
        } catch (e: Exception) {
            ""
        }
        if (text.isEmpty()) {
            file.delete()
            return
        }
        val short = text.lineSequence().take(14).joinToString("\n")
        AlertDialog.Builder(activity)
            .setTitle("Stride crashed last time")
            .setMessage(short)
            .setPositiveButton("Copy") { _, _ ->
                val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Stride crash", text))
                file.delete()
            }
            .setNegativeButton("Dismiss") { _, _ -> file.delete() }
            .setCancelable(false)
            .show()
    }
}
