package io.github.itsrawdevvvvvv.stride

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

object Notify {

    const val CH_STEPS = "steps"
    const val CH_WATER = "water"
    const val ID_STEPS = 1001
    const val ID_WATER = 1002

    fun ensure(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CH_STEPS) == null) {
                val c = NotificationChannel(CH_STEPS, ctx.getString(R.string.step_channel), NotificationManager.IMPORTANCE_LOW)
                c.setShowBadge(false)
                nm.createNotificationChannel(c)
            }
            if (nm.getNotificationChannel(CH_WATER) == null) {
                val c = NotificationChannel(CH_WATER, ctx.getString(R.string.water_channel), NotificationManager.IMPORTANCE_DEFAULT)
                nm.createNotificationChannel(c)
            }
        }
    }

    fun stepsNotification(ctx: Context, steps: Int, goal: Int): Notification {
        ensure(ctx)
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(ctx, CH_STEPS)
            .setSmallIcon(R.drawable.ic_stat_stride)
            .setContentTitle("$steps steps")
            .setContentText("Goal $goal · counting in the background")
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    fun water(ctx: Context) {
        ensure(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        val open = PendingIntent.getActivity(
            ctx, 1, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CH_WATER)
            .setSmallIcon(R.drawable.ic_stat_stride)
            .setContentTitle(ctx.getString(R.string.notif_water_title))
            .setContentText(ctx.getString(R.string.notif_water_body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(ID_WATER, n)
        } catch (e: Exception) {
        }
    }
}
