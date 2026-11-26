package com.wizlabs.dnschanger.ui.mascot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wizlabs.dnschanger.R
import com.wizlabs.dnschanger.engine.PingAction
import com.wizlabs.dnschanger.engine.PingExpression
import com.wizlabs.dnschanger.engine.PingLine
import com.wizlabs.dnschanger.engine.PingLineKind
import com.wizlabs.dnschanger.engine.PingState
import com.wizlabs.dnschanger.ui.LocalPal
import com.wizlabs.dnschanger.ui.rememberMotionAllowed
import com.wizlabs.dnschanger.ui.rememberThrottledClock
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ping, the network bot. Code-drawn, no bitmaps. Decorative: the same information is always shown as text.
 * Motion reads the shared throttled clock only in the draw phase; it is a still frame under reduce-motion,
 * Battery Saver, when the window is unfocused, or 9 s after the last touch (shared clock rule).
 */
@Composable
fun Ping(state: PingState, size: Dp, modifier: Modifier = Modifier, onTap: (() -> Unit)? = null) {
    val p = LocalPal.current
    val colors = remember(p) { PingArt.colors(p) }
    val antenna = PingArt.antennaColor(state.antenna, p)
    val pose = remember { PingPose() }
    val allowed = rememberMotionAllowed()
    val fps = if (state.action == PingAction.PUMP) 30 else 24
    val moving = allowed && state.action != PingAction.STILL
    val clock = rememberThrottledClock(moving, fps)
    var start by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(state.action, state.expression) { start = clock.value }
    Canvas(
        modifier.size(size).clearAndSetSemantics { }.let { if (onTap != null) it.clickable(onClick = onTap) else it },
    ) {
        pose.update(state.expression, state.action, if (moving) (clock.value - start).coerceAtLeast(0f) else 0f)
        val s = this.size.minDimension / 100f
        scale(s, s, pivot = Offset.Zero) { drawPing(pose, colors, antenna, p.good) }
    }
}

private fun DrawScope.drawPing(pose: PingPose, c: PingArt.Colors, antenna: Color, spark: Color) {
    translate(pose.shakeX, pose.bodyY) {
        // legs
        val leg = CornerRadius(3f)
        drawRoundRect(c.rim, Offset(30f, PingArt.LEG_Y), Size(PingArt.LEG_W, PingArt.LEG_H), leg)
        drawRoundRect(c.rim, Offset(60f, PingArt.LEG_Y), Size(PingArt.LEG_W, PingArt.LEG_H), leg)
        // arms (behind the body edge)
        drawArm(c, 18f, pose.armL)
        drawArm(c, 82f, -pose.armR)
        scale(1f, pose.squash, pivot = Offset(50f, PingArt.LEG_Y)) {
            rotate(pose.headTilt, Offset(50f, 76f)) {
                // antenna
                drawLine(c.rim, Offset(PingArt.ANT_X, PingArt.BODY_T), Offset(PingArt.ANT_X, PingArt.ANT_TOP + PingArt.ANT_TIP_R), 2.4f, StrokeCap.Round)
                drawCircle(antenna.copy(alpha = pose.antennaAlpha), PingArt.ANT_TIP_R, Offset(PingArt.ANT_X, PingArt.ANT_TOP))
                // body + rim
                val tl = Offset(PingArt.BODY_L, PingArt.BODY_T); val sz = Size(PingArt.BODY_W, PingArt.BODY_H)
                drawRoundRect(c.body, tl, sz, CornerRadius(PingArt.BODY_R))
                drawRoundRect(c.rim, tl, sz, CornerRadius(PingArt.BODY_R), style = Stroke(2f))
                // visor
                drawRoundRect(c.visor, Offset(PingArt.VISOR_L, PingArt.VISOR_T), Size(PingArt.VISOR_W, PingArt.VISOR_H), CornerRadius(11f))
                drawEyes(pose, c.eyes)
                // chest shield
                val sh = androidx.compose.ui.graphics.Path().apply {
                    moveTo(50f, 56f); lineTo(56f, 58.5f); lineTo(56f, 63f)
                    cubicTo(56f, 66.5f, 53f, 69f, 50f, 70f); cubicTo(47f, 69f, 44f, 66.5f, 44f, 63f)
                    lineTo(44f, 58.5f); close()
                }
                drawPath(sh, c.shield)
            }
        }
        if (pose.clock) {
            drawCircle(c.dim, 5f, Offset(78f, 10f), style = Stroke(1.6f))
            drawLine(c.dim, Offset(78f, 10f), Offset(78f, 6.6f), 1.4f, StrokeCap.Round)
            drawLine(c.dim, Offset(78f, 10f), Offset(80.4f, 11.2f), 1.4f, StrokeCap.Round)
        }
        if (pose.sweat) drawCircle(Color(0xFF22D3EE), 2.4f, Offset(76f, 26f))
    }
    if (pose.sparks > 0f) {
        val k = pose.sparks
        for (i in 0 until 3) {
            val a = Math.toRadians(-90.0 + (i - 1) * 42.0)
            val r = 6f + 22f * k
            drawCircle(spark.copy(alpha = 1f - k), 2.2f, Offset(50f + (r * cos(a)).toFloat(), 10f + (r * sin(a)).toFloat()))
        }
    }
}

private fun DrawScope.drawArm(c: PingArt.Colors, x: Float, angle: Float) {
    rotate(angle, Offset(x, PingArt.SHOULDER_Y)) {
        drawRoundRect(c.body, Offset(x - PingArt.ARM_W / 2 + (if (x < 50f) -3f else 3f), PingArt.SHOULDER_Y), Size(PingArt.ARM_W, PingArt.ARM_H), CornerRadius(4f))
        drawRoundRect(c.rim, Offset(x - PingArt.ARM_W / 2 + (if (x < 50f) -3f else 3f), PingArt.SHOULDER_Y), Size(PingArt.ARM_W, PingArt.ARM_H), CornerRadius(4f), style = Stroke(1.4f))
    }
}

private fun DrawScope.drawEyes(pose: PingPose, eye: Color) {
    for (side in 0..1) {
        val cx = (if (side == 0) PingArt.EYE_LX else PingArt.EYE_RX) + pose.eyeShift
        val cy = PingArt.EYE_Y
        val tilt = if (side == 0) pose.eyeTilt else -pose.eyeTilt
        rotate(tilt, Offset(cx, cy)) {
            val kind = if (pose.winkRight && side == 1) EyeKind.LINE else pose.eyes
            when (kind) {
                EyeKind.CAPSULE -> drawRoundRect(eye, Offset(cx - 3f, cy - 6f), Size(PingArt.EYE_W, PingArt.EYE_H), CornerRadius(3f))
                EyeKind.NARROW -> drawRoundRect(eye, Offset(cx - 3f, cy - 3f), Size(PingArt.EYE_W, 6f), CornerRadius(3f))
                EyeKind.LINE -> drawLine(eye, Offset(cx - 3.5f, cy), Offset(cx + 3.5f, cy), 2.4f, StrokeCap.Round)
                EyeKind.ARC -> drawArc(eye, 200f, 140f, false, Offset(cx - 4.5f, cy - 3f), Size(9f, 9f), style = Stroke(2.4f, cap = StrokeCap.Round))
            }
        }
    }
}

/** Translated speech line for a [PingLine]; empty for NONE. */
@Composable
fun PingLine.localized(): String = when (kind) {
    PingLineKind.NONE -> ""
    PingLineKind.OFF_TAP -> stringResource(R.string.ping_off_tap)
    PingLineKind.CONNECTING -> stringResource(R.string.ping_connecting, text.orEmpty())
    PingLineKind.PRIVATE_VIA -> stringResource(R.string.ping_private_via, text.orEmpty())
    PingLineKind.PAUSED -> stringResource(R.string.ping_paused, text.orEmpty())
    PingLineKind.ERROR -> stringResource(R.string.ping_error)
    PingLineKind.FASTEST -> stringResource(R.string.ping_fastest, text.orEmpty())
    PingLineKind.ALL_PASSED -> stringResource(R.string.ping_all_passed)
    PingLineKind.FIX_COUNT -> stringResource(R.string.ping_fix_count, number.toInt())
    PingLineKind.WORKS_MS -> stringResource(R.string.ping_works_ms, number.toInt())
    PingLineKind.ONB1 -> stringResource(R.string.ping_onb1)
    PingLineKind.ONB2 -> stringResource(R.string.ping_onb2)
    PingLineKind.ONB3 -> stringResource(R.string.ping_onb3)
    PingLineKind.SPEED_EMPTY -> stringResource(R.string.ping_speed_empty)
    PingLineKind.PRIVATE_DNS_HELP -> stringResource(R.string.ping_private_dns)
    PingLineKind.HEALTH_RUNNING -> stringResource(R.string.ping_health_running)
}
