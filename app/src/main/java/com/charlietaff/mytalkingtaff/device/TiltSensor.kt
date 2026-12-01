package com.charlietaff.mytalkingtaff.device

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Device tilt for parallax, as x/y in -1..1. Uses the gravity sensor when present
 * (falls back to the accelerometer) and low-pass filters it so the set drifts, not jitters.
 * The resting pose (how the phone is held when it starts) is treated as neutral.
 */
class TiltSensor(context: Context) : SensorEventListener {
    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val sensor: Sensor? = manager?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _tilt = MutableStateFlow(0f to 0f)
    val tilt: StateFlow<Pair<Float, Float>> = _tilt

    private var fx = 0f
    private var fy = 0f
    private var baseX = Float.NaN
    private var baseY = Float.NaN
    private var running = false

    fun start() {
        if (running) return
        val s = sensor ?: return
        running = true
        baseX = Float.NaN
        manager?.registerListener(this, s, SensorManager.SENSOR_DELAY_UI)
    }

    fun stop() {
        if (!running) return
        running = false
        manager?.unregisterListener(this)
        _tilt.value = 0f to 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0] / SensorManager.GRAVITY_EARTH
        val y = event.values[1] / SensorManager.GRAVITY_EARTH
        if (baseX.isNaN()) { baseX = x; baseY = y; fx = x; fy = y }
        fx += (x - fx) * 0.12f
        fy += (y - fy) * 0.12f
        // Slowly re-centre so the neutral pose follows how the player is holding the phone.
        baseX += (fx - baseX) * 0.004f
        baseY += (fy - baseY) * 0.004f
        _tilt.value = (-(fx - baseX) * 2.2f).coerceIn(-1f, 1f) to ((fy - baseY) * 2.2f).coerceIn(-1f, 1f)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
