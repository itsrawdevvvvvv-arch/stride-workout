package io.github.itsrawdevvvvvv.stride

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class WaterWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        Store.init(applicationContext)
        if (Store.reminderOn) Notify.water(applicationContext)
        return Result.success()
    }
}

object WaterScheduler {
    private const val NAME = "stride-water-reminder"

    fun schedule(ctx: Context) {
        Store.init(ctx)
        val wm = WorkManager.getInstance(ctx)
        if (!Store.reminderOn) {
            wm.cancelUniqueWork(NAME)
            return
        }
        val minutes = Store.reminderEvery.coerceAtLeast(15).toLong()
        val req = PeriodicWorkRequestBuilder<WaterWorker>(minutes, TimeUnit.MINUTES)
            .setInitialDelay(minutes, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }
}
