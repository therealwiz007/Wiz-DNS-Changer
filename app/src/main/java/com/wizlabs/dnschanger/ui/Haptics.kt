package com.wizlabs.dnschanger.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Short, firm feedback for key moments. Never throws: vibration is a nicety. */
object Haptics {
    @Suppress("DEPRECATION")
    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun buzz(context: Context, effect: () -> VibrationEffect) {
        try {
            val v = vibrator(context.applicationContext) ?: return
            if (v.hasVibrator()) v.vibrate(effect())
        } catch (_: Exception) {
        }
    }

    /** Protection came on: a firm double tap. */
    fun confirm(context: Context) = buzz(context) { VibrationEffect.createWaveform(longArrayOf(0, 28, 40, 48), -1) }

    /** Connect failed: one long low buzz. */
    fun reject(context: Context) = buzz(context) { VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE) }

    /** Light tick for a selection. */
    fun tick(context: Context) = buzz(context) { VibrationEffect.createOneShot(14L, 80) }
}
