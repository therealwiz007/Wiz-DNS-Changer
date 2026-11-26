package com.wizlabs.dnschanger.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wizlabs.dnschanger.R
import com.wizlabs.dnschanger.vpn.Phase
import kotlin.math.cos
import kotlin.math.sin

/**
 * ConnectOrb (handoff section 11): a 184 dp disc with a power glyph. Off = thin line ring; Connecting = a ring
 * arc sweeping (900 ms loop, shared throttled clock); On = full cobalt-to-cyan ring with one signal dot orbiting;
 * Paused = dashed warn ring; Error = bad ring and one 280 ms shake. All loops stop after 9 s idle, under
 * Battery Saver or reduce-motion, leaving a still frame.
 */
@Composable
fun ConnectOrb(phase: Phase, tunnelUp: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, diameter: Dp = 184.dp) {
    val p = LocalPal.current
    val haptics = LocalHapticFeedback.current
    val busy = phase == Phase.CONNECTING || phase == Phase.RECONNECTING
    val on = phase == Phase.CONNECTED
    val target = when {
        on -> p.good
        phase == Phase.FAILED -> p.bad
        phase == Phase.PAUSED || busy -> p.warn
        else -> p.muted
    }
    val glyph by animateColorAsState(target, tween(300), label = "glyph")
    val cd = stringResource(if (phase == Phase.PAUSED) R.string.resume else if (tunnelUp || busy) R.string.cd_disconnect else R.string.cd_connect)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.96f else 1f, if (pressed) tween(90) else spring(0.5f, 500f), label = "press")

    val shake = remember { Animatable(0f) }
    LaunchedEffect(phase) {
        if (phase == Phase.FAILED) shake.animateTo(0f, keyframes { durationMillis = 280; -9f at 50; 9f at 110; -5f at 170; 5f at 220; 0f at 280 })
    }
    val motion = rememberMotionAllowed()
    val clock = rememberThrottledClock(motion && (busy || on), 24)

    Box(modifier.size(diameter + 24.dp).graphicsLayer { translationX = shake.value * density }, contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(diameter)
                .graphicsLayer { scaleX = press; scaleY = press }
                .clip(CircleShape)
                .semantics { contentDescription = cd }
                .clickable(interactionSource = source, indication = null, role = Role.Button) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(diameter)) {
                val ringW = 6.dp.toPx()
                val r = size.minDimension / 2
                drawCircle(Brush.radialGradient(listOf(p.cardHi, p.card), center = Offset(r, r * 0.8f), radius = r * 1.1f))
                val arcTl = Offset(ringW / 2, ringW / 2)
                val arcSz = Size(size.width - ringW, size.height - ringW)
                when {
                    on -> {
                        val grad = Brush.sweepGradient(listOf(p.accent, p.signal, p.accent))
                        drawArc(grad, 0f, 360f, false, arcTl, arcSz, style = Stroke(ringW, cap = StrokeCap.Round))
                        val a = Math.toRadians((clock.value * 112.0) % 360.0 - 90.0)
                        val rr = r - ringW / 2
                        drawCircle(Color.White, 4.dp.toPx(), Offset(r + (rr * cos(a)).toFloat(), r + (rr * sin(a)).toFloat()))
                    }
                    busy -> {
                        drawArc(p.line, 0f, 360f, false, arcTl, arcSz, style = Stroke(3.dp.toPx()))
                        rotate((clock.value * 400f) % 360f) {
                            drawArc(Brush.sweepGradient(listOf(Color.Transparent, p.warn)), 0f, 100f, false, arcTl, arcSz, style = Stroke(ringW, cap = StrokeCap.Round))
                        }
                    }
                    phase == Phase.PAUSED -> drawArc(
                        p.warn, 0f, 360f, false, arcTl, arcSz,
                        style = Stroke(ringW / 1.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14.dp.toPx(), 12.dp.toPx()))),
                    )
                    phase == Phase.FAILED -> drawArc(p.bad, 0f, 360f, false, arcTl, arcSz, style = Stroke(ringW, cap = StrokeCap.Round))
                    else -> drawArc(p.line, 0f, 360f, false, arcTl, arcSz, style = Stroke(3.dp.toPx()))
                }
                drawPower(glyph, size.minDimension * 0.22f)
            }
        }
    }
}

private fun DrawScope.drawPower(color: Color, s: Float) {
    val c = Offset(size.width / 2, size.height / 2)
    val st = s * 0.12f * 1.6f
    val tl = Offset(c.x - s / 2 + st / 2, c.y - s / 2 + st / 2 + s * 0.04f)
    drawArc(color, -55f, 290f, false, tl, Size(s - st, s - st), style = Stroke(st, cap = StrokeCap.Round))
    drawLine(color, Offset(c.x, c.y - s / 2 - s * 0.02f), Offset(c.x, c.y - s * 0.08f), st, StrokeCap.Round)
}
