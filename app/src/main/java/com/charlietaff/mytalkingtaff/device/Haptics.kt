package com.charlietaff.mytalkingtaff.device

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class Buzz { TAP, THUD, RUMBLE, SUCCESS, ERROR, GOAL }

/** Thin wrapper around the platform vibrator with named patterns and a global on/off. */
class Haptics(context: Context) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile var enabled = true

    fun buzz(kind: Buzz) {
        val v = vibrator ?: return
        if (!enabled || !v.hasVibrator()) return
        val effect = when (kind) {
            Buzz.TAP -> VibrationEffect.createOneShot(18, 120)
            Buzz.THUD -> VibrationEffect.createOneShot(45, 255)
            Buzz.RUMBLE -> VibrationEffect.createWaveform(longArrayOf(0, 60, 40, 80, 40, 120, 30, 200), intArrayOf(0, 140, 0, 200, 0, 255, 0, 255), -1)
            Buzz.SUCCESS -> VibrationEffect.createWaveform(longArrayOf(0, 30, 60, 30, 60, 90), intArrayOf(0, 180, 0, 200, 0, 255), -1)
            Buzz.ERROR -> VibrationEffect.createWaveform(longArrayOf(0, 120, 80, 120), intArrayOf(0, 255, 0, 255), -1)
            Buzz.GOAL -> VibrationEffect.createWaveform(longArrayOf(0, 40, 30, 40, 30, 40, 30, 300), intArrayOf(0, 255, 0, 255, 0, 255, 0, 200), -1)
        }
        try { v.vibrate(effect) } catch (_: SecurityException) { /* permission stripped by OEM: ignore */ }
    }
}
