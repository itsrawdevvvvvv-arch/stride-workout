package io.github.itsrawdevvvvvv.stride

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder

/**
 * Counts steps with TYPE_STEP_COUNTER in a foreground service so counting keeps
 * running while the app is closed, without draining the battery.
 */
class StepService : Service(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var lastShown = -1

    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Notify.ensure(this)
        startInForeground()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensor != null) {
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    private fun startInForeground() {
        val n = Notify.stepsNotification(this, Store.steps, Store.stepGoal)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(Notify.ID_STEPS, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
        } else {
            startForeground(Notify.ID_STEPS, n)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Store.serviceOn = true
        Store.save()
        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_STEP_COUNTER) return
        if (event.values.isEmpty()) return
        Store.onStepCounter(event.values[0])
        if (Store.steps - lastShown >= 25 || lastShown < 0) {
            lastShown = Store.steps
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            try {
                nm?.notify(Notify.ID_STEPS, Notify.stepsNotification(this, Store.steps, Store.stepGoal))
            } catch (e: Exception) {
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        try {
            sensorManager?.unregisterListener(this)
        } catch (e: Exception) {
        }
        Store.serviceOn = false
        Store.save()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
