package com.wizlabs.dnschanger.ui.mascot

import com.wizlabs.dnschanger.engine.PingAction
import com.wizlabs.dnschanger.engine.PingExpression
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class EyeKind { CAPSULE, ARC, LINE, NARROW }

/** Mutable pose, updated in place every frame: no allocation in the draw loop. Units are the 100x100 art box. */
class PingPose {
    var eyes = EyeKind.CAPSULE
    var winkRight = false
    var eyeTilt = 0f
    var eyeShift = 0f
    var bodyY = 0f
    var squash = 1f
    var shakeX = 0f
    var headTilt = 0f
    var armL = 0f
    var armR = 0f
    var antennaAlpha = 1f
    var sweat = false
    var clock = false
    var sparks = 0f

    private fun reset() {
        eyes = EyeKind.CAPSULE; winkRight = false; eyeTilt = 0f; eyeShift = 0f; bodyY = 0f; squash = 1f
        shakeX = 0f; headTilt = 0f; armL = 0f; armR = 0f; antennaAlpha = 1f; sweat = false; clock = false; sparks = 0f
    }

    /** [t] = seconds since the current action began. One-shot actions fall back to a still frame afterwards. */
    fun update(expression: PingExpression, action: PingAction, t: Float) {
        reset()
        when (expression) {
            PingExpression.NEUTRAL -> Unit
            PingExpression.HAPPY -> eyes = EyeKind.ARC
            PingExpression.FOCUSED -> eyes = EyeKind.NARROW
            PingExpression.SLEEPY -> { eyes = EyeKind.LINE; antennaAlpha = 0.55f; clock = true }
            PingExpression.WORRIED -> { eyeTilt = 14f; sweat = true }
            PingExpression.CHEER -> { eyes = EyeKind.ARC; armL = 150f; armR = 150f }
            PingExpression.EXPLAIN -> armR = 100f
            PingExpression.WINK -> { eyes = EyeKind.CAPSULE; winkRight = true }
        }
        val tau = (2 * PI).toFloat()
        when (action) {
            PingAction.IDLE_BREATHE -> bodyY = 0.8f * sin(t * tau / 3.4f)
            PingAction.SLOW_BREATHE -> bodyY = 1.2f * sin(t * tau / 5f)
            PingAction.SCAN_BLINK -> { eyeShift = 3f * sin(t * 3.2f); antennaAlpha = if (((t * 4f).toInt() and 1) == 0) 1f else 0.25f }
            PingAction.HOP -> if (t < 0.32f) {
                val k = sin(PI.toFloat() * t / 0.32f)
                bodyY = -7f * k; squash = 1f - 0.08f * k
            }
            PingAction.SHAKE -> if (t < 0.28f) shakeX = 3f * sin(t / 0.28f * 4f * PI.toFloat()) * (1f - t / 0.28f)
            PingAction.PUMP -> { val k = 0.5f + 0.5f * sin(t * tau / 0.36f); armL = 40f + 50f * k; armR = 40f + 50f * (1f - k) }
            PingAction.BURST -> if (t < 0.42f) sparks = t / 0.42f
            PingAction.WINK_ONCE -> if (t in 0.2f..0.6f) { eyes = EyeKind.CAPSULE; winkRight = true }
            PingAction.WAVE -> armR = 125f + 22f * sin(t * 9f)
            PingAction.POINT -> armR = 100f + 3f * sin(t * 2f)
            PingAction.NOD -> if (t < 0.24f) headTilt = 8f * sin(PI.toFloat() * t / 0.24f)
            PingAction.STILL -> Unit
        }
        if (abs(bodyY) < 0.0001f) bodyY = 0f
    }
}
