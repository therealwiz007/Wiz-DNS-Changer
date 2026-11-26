package com.wizlabs.dnschanger.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.wizlabs.dnschanger.R
import com.wizlabs.dnschanger.vpn.DnsVpnService
import com.wizlabs.dnschanger.vpn.Phase
import com.wizlabs.dnschanger.vpn.VpnStatus

/** Text whose characters roll upward when they change (numbers only change the digits that differ). */
@Composable
fun RollingNumber(text: String, color: Color, style: TextStyle = NumberStyle, system: Boolean = rememberSystemMotion()) {
    if (!system) { Text(text, style = style, color = color, maxLines = 1); return }
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
    Row {
        text.forEachIndexed { i, ch ->
            AnimatedContent(
                targetState = ch, label = "digit$i",
                transitionSpec = {
                    (slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(160))) togetherWith
                        (slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(120)))
                },
            ) { c -> Text(c.toString(), style = style, color = color, maxLines = 1) }
        }
    }
    }
}

/** Session numbers: counts and timings only, never a domain. Lives in memory until the tunnel stops. */
@Composable
fun SessionStatsCard(s: VpnStatus, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    val total = s.answered + s.failed
    val pct = if (total == 0L) null else (s.answered * 100 / total).toInt()
    WizCard(modifier.fillMaxWidth()) {
        Text(stringResource(R.string.session_title).uppercase(), style = MaterialTheme.typography.labelSmall, color = p.muted)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCell(stringResource(R.string.stat_answered), s.answered.toString(), p.text, Modifier.weight(1f))
            StatCell(stringResource(R.string.stat_failed), s.failed.toString(), if (s.failed > 0) p.warn else p.text, Modifier.weight(1f))
            StatCell(stringResource(R.string.stat_success), if (pct == null) "—" else "$pct%", if (pct != null && pct >= 95) p.good else p.text, Modifier.weight(1f))
        }
        if (s.recentMs.size >= 2) {
            Sparkline(s.recentMs, p.signal, Modifier.fillMaxWidth().padding(top = 14.dp).height(44.dp))
            Text(stringResource(R.string.session_spark), style = MaterialTheme.typography.labelSmall, color = p.muted, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, color: Color, modifier: Modifier) {
    val p = LocalPal.current
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.muted, maxLines = 1)
        RollingNumber(value, color)
    }
}

/** Latency line. Drawn once per new data set; no per-frame work. */
@Composable
fun Sparkline(values: List<Int>, color: Color, modifier: Modifier = Modifier) {
    val line = LocalPal.current.line
    Canvas(modifier) {
        val lo = values.min().toFloat()
        val hi = maxOf(values.max().toFloat(), lo + 1f)
        val stepX = size.width / (values.size - 1)
        fun y(v: Int) = size.height - 4.dp.toPx() - (v - lo) / (hi - lo) * (size.height - 8.dp.toPx())
        drawLine(line, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 1.dp.toPx())
        val path = Path()
        values.forEachIndexed { i, v -> if (i == 0) path.moveTo(0f, y(v)) else path.lineTo(stepX * i, y(v)) }
        drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, 3.dp.toPx(), Offset(size.width, y(values.last())))
    }
}

/** Pause for 5 / 15 / 60 minutes while connected; "Resume now" while paused. */
@Composable
fun PauseRow(s: VpnStatus, onResume: () -> Unit, onPause: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    if (s.phase == Phase.PAUSED) {
        PrimaryButton(stringResource(R.string.resume_now), modifier.fillMaxWidth(), onClick = onResume)
        return
    }
    Row(modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(stringResource(R.string.pause_for), style = MaterialTheme.typography.labelLarge, color = p.muted, modifier = Modifier.padding(end = 4.dp))
        DnsVpnService.PAUSE_MINUTES.forEach { m ->
            Chip(if (m >= 60) stringResource(R.string.pause_hour) else stringResource(R.string.pause_min, m), selected = false) { onPause(m) }
        }
    }
}

