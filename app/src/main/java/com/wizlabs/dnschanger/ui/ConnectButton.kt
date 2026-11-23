package com.wizlabs.dnschanger.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wizlabs.dnschanger.vpn.Phase
import kotlin.math.cos
import kotlin.math.sin

/**
 * The big connect button. Built to stay light ("like Valorant": rich look, low cost):
 * static art (tick ring, HUD brackets, disc gradient) is drawn once and cached; motion is
 * transform-only (rotation, scale, alpha on graphics layers). The only looping animation is the
 * spinner while connecting. Connected and disconnected states settle to a still frame.
 */
@Composable
fun ConnectButton(phase: Phase, tunnelUp: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, diameter: Dp = 224.dp) {
    val p = LocalPal.current
    val haptics = LocalHapticFeedback.current
    val busy = phase == Phase.CONNECTING || phase == Phase.RECONNECTING
    val target = when {
        phase == Phase.CONNECTED -> p.good
        phase == Phase.FAILED -> p.bad
        phase == Phase.PAUSED -> p.accent
        busy -> p.accent
        else -> p.muted
    }
    val ring by animateColorAsState(target, tween(450), label = "ring")
    val glow by animateFloatAsState(if (phase == Phase.CONNECTED) 1f else if (busy) 0.5f else 0f, tween(700), label = "glow")

    val cd = androidx.compose.ui.res.stringResource(if (phase == Phase.PAUSED) com.wizlabs.dnschanger.R.string.resume else if (tunnelUp || busy) com.wizlabs.dnschanger.R.string.cd_disconnect else com.wizlabs.dnschanger.R.string.cd_connect)
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "press")

    // One-shot effects keyed to state changes.
    val ripple = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    val idlePulse = remember { Animatable(0f) }
    LaunchedEffect(phase) {
        if (phase != Phase.DISCONNECTED) idlePulse.snapTo(0f) // a pulse cut short must not freeze on screen
        when (phase) {
            Phase.CONNECTED -> { ripple.snapTo(0f); ripple.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
            Phase.FAILED -> shake.animateTo(0f, keyframes { durationMillis = 420; -10f at 60; 10f at 140; -6f at 220; 6f at 300; 0f at 420 })
            Phase.DISCONNECTED -> repeat(3) { idlePulse.snapTo(0f); idlePulse.animateTo(1f, tween(1600, easing = LinearEasing)) }
            else -> Unit
        }
    }

    Box(
        modifier.size(diameter + 56.dp).graphicsLayer { translationX = shake.value * density },
        contentAlignment = Alignment.Center,
    ) {
        // HUD corner brackets + tick ring: static, redrawn only when the colour animates.
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension
            val arm = s * 0.11f
            val w = 2.dp.toPx()
            val c = ring.copy(alpha = 0.55f)
            val inset = w
            for ((x, y, dx, dy) in listOf(
                floatArrayOf(inset, inset, 1f, 1f), floatArrayOf(s - inset, inset, -1f, 1f),
                floatArrayOf(inset, s - inset, 1f, -1f), floatArrayOf(s - inset, s - inset, -1f, -1f),
            ).map { listOf(it[0], it[1], it[2], it[3]) }) {
                drawLine(c, Offset(x, y), Offset(x + arm * dx, y), w, StrokeCap.Square)
                drawLine(c, Offset(x, y), Offset(x, y + arm * dy), w, StrokeCap.Square)
            }
            val r = s / 2 - 14.dp.toPx()
            val center = Offset(s / 2, s / 2)
            for (i in 0 until 60) {
                val a = Math.toRadians(i * 6.0)
                val long = i % 5 == 0
                val r0 = r - if (long) 9.dp.toPx() else 5.dp.toPx()
                drawLine(
                    if (long) ring.copy(alpha = 0.7f) else p.line,
                    Offset(center.x + (r0 * cos(a)).toFloat(), center.y + (r0 * sin(a)).toFloat()),
                    Offset(center.x + (r * cos(a)).toFloat(), center.y + (r * sin(a)).toFloat()),
                    if (long) 2.dp.toPx() else 1.dp.toPx(),
                )
            }
        }

        // Connected shockwave (one shot) and idle invitation pulse (3 times, then still).
        Canvas(Modifier.size(diameter).graphicsLayer {
            val v = ripple.value
            scaleX = 1f + v * 0.45f; scaleY = scaleX; alpha = (1f - v) * if (v > 0f) 0.8f else 0f
        }) { drawCircle(p.good, style = Stroke(3.dp.toPx())) }
        Canvas(Modifier.size(diameter).graphicsLayer {
            val v = idlePulse.value
            scaleX = 1f + v * 0.18f; scaleY = scaleX; alpha = if (v in 0.001f..0.999f) (1f - v) * 0.5f else 0f
        }) { drawCircle(p.accent, style = Stroke(2.dp.toPx())) }

        if (busy) Spinner(ring, diameter)

        // The disc: gradient + rim, cached per size and colour.
        Box(
            Modifier.size(diameter - 28.dp)
                .graphicsLayer { scaleX = press; scaleY = press }
                .clip(CircleShape)
                .semantics { contentDescription = cd }
                .clickable(interactionSource = source, indication = null, role = Role.Button) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
                .drawWithCache {
                    val disc = Brush.radialGradient(
                        listOf(lerp(p.cardHi, ring, 0.18f * glow + 0.04f), p.card),
                        center = Offset(size.width * 0.5f, size.height * 0.35f), radius = size.width * 0.75f,
                    )
                    val rim = Brush.sweepGradient(listOf(ring, ring.copy(alpha = 0.25f), ring, ring.copy(alpha = 0.25f), ring))
                    onDrawBehind {
                        drawCircle(disc)
                        drawCircle(rim, radius = size.minDimension / 2 - 2.dp.toPx(), style = Stroke(3.dp.toPx()))
                        if (glow > 0f) drawCircle(ring.copy(alpha = 0.10f * glow), radius = size.minDimension * 0.36f)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            PowerGlyph(ring, Modifier.size(64.dp))
        }
    }
}

@Composable
private fun Spinner(color: Color, diameter: Dp) {
    val t = rememberInfiniteTransition(label = "spin")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "angle")
    // The arc is drawn once into the layer; only the layer's rotation changes per frame.
    Canvas(Modifier.size(diameter - 6.dp).graphicsLayer { rotationZ = angle }) {
        val st = 4.dp.toPx()
        drawArc(
            Brush.sweepGradient(listOf(Color.Transparent, color)), 0f, 300f, false,
            topLeft = Offset(st, st), size = Size(size.width - 2 * st, size.height - 2 * st), style = Stroke(st, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun PowerGlyph(color: Color, modifier: Modifier) {
    Canvas(modifier.padding(4.dp)) {
        val s = size.minDimension
        val st = s * 0.11f
        rotate(0f) {
            drawArc(color, -60f, 300f, false, topLeft = Offset(st, st), size = Size(s - 2 * st, s - 2 * st), style = Stroke(st, cap = StrokeCap.Round))
        }
        drawLine(color, Offset(s / 2, st * 0.4f), Offset(s / 2, s * 0.46f), st, StrokeCap.Round)
    }
}

private fun lerp(a: Color, b: Color, t: Float) = Color(
    red = a.red + (b.red - a.red) * t, green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t, alpha = 1f,
)
