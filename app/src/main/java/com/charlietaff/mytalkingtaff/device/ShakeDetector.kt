package com.charlietaff.mytalkingtaff.device

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Accelerometer shake detection. Register while a screen that cares is visible
 * (the Oracle screen does this in a DisposableEffect) and unregister when it leaves.
 */
class ShakeDetector(context: Context) : SensorEventListener {
    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accel: Sensor? = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var onShake: (() -> Unit)? = null
    private var lastShake = 0L
    private var hits = 0
    private var firstHit = 0L

    val available: Boolean get() = accel != null

    fun start(callback: () -> Unit) {
        onShake = callback
        accel?.let { manager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    fun stop() {
        manager?.unregisterListener(this)
        onShake = null
    }

    override fun onSensorChanged(event: SensorEvent) {
        val (x, y, z) = Triple(event.values[0], event.values[1], event.values[2])
        val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
        val now = System.currentTimeMillis()
        if (gForce > THRESHOLD_G) {
            if (now - firstHit > WINDOW_MS) { hits = 0; firstHit = now }
            hits++
            // Two strong jolts within the window = a deliberate shake, not a bump.
            if (hits >= 2 && now - lastShake > COOLDOWN_MS) {
                lastShake = now
                hits = 0
                onShake?.invoke()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private companion object {
        const val THRESHOLD_G = 2.2f
        const val WINDOW_MS = 600L
        const val COOLDOWN_MS = 1500L
    }
}
