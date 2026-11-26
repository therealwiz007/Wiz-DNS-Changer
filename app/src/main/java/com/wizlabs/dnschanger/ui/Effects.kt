package com.wizlabs.dnschanger.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Soft light sweep across a row while it is busy: 3.2 s period, sweep in the first 45 %, 24 fps, still when idle. */
fun Modifier.shimmer(active: Boolean): Modifier = composed {
    val running = active && rememberMotionAllowed()
    val clock = rememberThrottledClock(running, 24)
    val tint = LocalPal.current.text
    if (!active) this else drawWithContent {
        drawContent()
        val ph = (clock.value % 3.2f) / 3.2f
        if (running && ph < 0.45f) {
            val x = (-0.3f + 1.6f * (ph / 0.45f)) * size.width
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, tint.copy(alpha = 0.08f), Color.Transparent), startX = x - size.width * 0.25f, endX = x + size.width * 0.25f))
        }
    }
}

/** One-shot spring pop (scale 0.88 to 1, fade in) each time [key] changes to a non-null value. */
fun Modifier.popIn(key: Any?): Modifier = composed {
    val system = rememberSystemMotion()
    val v = remember { Animatable(1f) }
    LaunchedEffect(key) {
        if (key != null && system) { v.snapTo(0f); v.animateTo(1f, spring(0.55f, 380f)) } else v.snapTo(1f)
    }
    graphicsLayer {
        val s = 0.88f + 0.12f * v.value
        scaleX = s; scaleY = s; alpha = v.value.coerceIn(0f, 1f)
    }
}

/** Score ring for DNS Health: [passed] of [total] checks, drawn in as a sweep. */
@Composable
fun HealthRing(passed: Int, total: Int, color: Color, modifier: Modifier = Modifier, size: Dp = 112.dp) {
    val p = LocalPal.current
    val frac by animateFloatAsState(if (total == 0) 0f else passed.toFloat() / total, tween(700, easing = WizMotion.Emphasized), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val st = 9.dp.toPx()
            val tl = Offset(st / 2, st / 2)
            val sz = Size(this.size.width - st, this.size.height - st)
            drawArc(p.line, 0f, 360f, false, tl, sz, style = Stroke(st, cap = StrokeCap.Round))
            if (frac > 0f) drawArc(color, -90f, 360f * frac, false, tl, sz, style = Stroke(st, cap = StrokeCap.Round))
        }
        Text("$passed/$total", style = NumberStyle.copy(color = p.text), maxLines = 1)
    }
}

/** Hero shield: hex-rounded shield with a cobalt-to-cyan rim and one travelling signal dot (24 fps, still when idle). */
@Composable
fun ShieldHero(color: Color, modifier: Modifier = Modifier.size(132.dp)) {
    val p = LocalPal.current
    val clock = rememberThrottledClock(rememberMotionAllowed(), 24)
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.5f, h * 0.06f); lineTo(w * 0.86f, h * 0.2f); lineTo(w * 0.86f, h * 0.48f)
            cubicTo(w * 0.86f, h * 0.72f, w * 0.7f, h * 0.88f, w * 0.5f, h * 0.96f)
            cubicTo(w * 0.3f, h * 0.88f, w * 0.14f, h * 0.72f, w * 0.14f, h * 0.48f)
            lineTo(w * 0.14f, h * 0.2f); close()
        }
        val rim = Brush.linearGradient(listOf(p.accent, p.signal), Offset(0f, 0f), Offset(w, h))
        drawPath(path, p.card)
        drawPath(path, rim, style = Stroke(w * 0.05f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        // three signal arcs inside
        for (i in 1..3) {
            val r = w * 0.09f * i
            drawArc(p.signal.copy(alpha = 1f - i * 0.2f), -135f, 90f, false, Offset(w * 0.5f - r, h * 0.62f - r), androidx.compose.ui.geometry.Size(2 * r, 2 * r), style = Stroke(w * 0.035f, cap = StrokeCap.Round))
        }
        drawCircle(p.signal, w * 0.045f, Offset(w * 0.5f, h * 0.62f))
        // one dot travelling along the rim
        val t = (clock.value / 3.2f) % 1f
        val a = t * 2f * Math.PI.toFloat()
        drawCircle(Color.White, w * 0.03f, Offset(w * 0.5f + (w * 0.36f) * kotlin.math.sin(a), h * 0.5f - (h * 0.44f) * kotlin.math.cos(a)))
    }
}
