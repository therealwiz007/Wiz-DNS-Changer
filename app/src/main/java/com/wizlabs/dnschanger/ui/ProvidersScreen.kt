package com.wizlabs.dnschanger.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.wizlabs.dnschanger.data.AppSettings
import com.wizlabs.dnschanger.dns.DnsProvider
import com.wizlabs.dnschanger.dns.Profile
import com.wizlabs.dnschanger.dns.Providers
import androidx.compose.ui.res.stringResource
import com.wizlabs.dnschanger.R
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.wizlabs.dnschanger.SpeedAdSlot
import com.wizlabs.dnschanger.engine.PingBrain
import com.wizlabs.dnschanger.engine.PingInput
import com.wizlabs.dnschanger.engine.PingScreen
import com.wizlabs.dnschanger.ui.mascot.Ping

@Composable
fun ProvidersScreen(
    prefs: AppSettings,
    onSelect: (DnsProvider) -> Unit, onProfile: (Profile) -> Unit,
    latencies: Map<String, Long> = emptyMap(),
) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    var seg by rememberSaveable { mutableIntStateOf(1) }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { PageTitle(stringResource(R.string.providers_title), stringResource(R.string.providers_sub)) }
            Ping(PingBrain.decide(PingInput(screen = PingScreen.PRIVATE_DNS)), 48.dp)
        }
        Gap(12.dp)
        WizCard(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.pd_how).uppercase(), style = MaterialTheme.typography.labelSmall, color = p.accentText)
            Gap(6.dp)
            PrivateDnsSteps()
            Gap(8.dp)
            PrimaryButton(stringResource(R.string.pd_open_settings), Modifier.fillMaxWidth()) { openPrivateDnsSettings(ctx) }
        }
        Gap(16.dp)
        Segmented(listOf(stringResource(R.string.profiles), stringResource(R.string.providers)), seg, { seg = it })
        Gap(16.dp)
        if (seg == 0) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Profile.entries.forEachIndexed { i, pr -> ProfileCard(pr, prefs.profile == pr, { onProfile(pr) }, Modifier.enterRise(i)) }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Providers.all.forEachIndexed { i, pr ->
                    ProviderCard(pr, prefs.provider.id == pr.id, latencies[pr.id], Modifier.enterRise(i)) { onSelect(pr) }
                }
            }
        }
        Gap(12.dp)
        Text(
            stringResource(R.string.pd_undo),
            style = MaterialTheme.typography.bodySmall, color = p.muted, modifier = Modifier.padding(horizontal = 4.dp),
        )
        Gap(6.dp)
        Text(
            stringResource(R.string.providers_privacy),
            style = MaterialTheme.typography.bodySmall, color = p.muted, modifier = Modifier.padding(horizontal = 4.dp),
        )
        Gap(24.dp)
    }
}

@Composable
private fun ProviderCard(pr: DnsProvider, selected: Boolean, ms: Long?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val border by animateColorAsState(if (selected) p.accent else p.line, tween(250), label = "b")
    WizCard(modifier.fillMaxWidth().heightIn(min = 64.dp), onClick = onClick, border = border, padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProviderBadge(pr.name, selected)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(pr.name, style = MaterialTheme.typography.titleMedium, color = p.text)
                Gap(2.dp)
                Pill(stringResource(pr.purpose.label), if (selected) p.accentText else p.muted)
                Gap(6.dp)
                Text(stringResource(pr.description), style = MaterialTheme.typography.bodySmall, color = p.muted)
            }
            Spacer(Modifier.width(8.dp))
            if (ms != null) {
                Text(stringResource(R.string.ms, ms.toInt()), style = com.wizlabs.dnschanger.ui.theme.DnsMono.row, color = p.signal, modifier = Modifier.clip(CircleShape).background(p.signal.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 3.dp))
                Spacer(Modifier.width(8.dp))
            }
            SelectMark(selected)
        }
        Gap(10.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(pr.dotHost, style = com.wizlabs.dnschanger.ui.theme.DnsMono.row, color = p.text, modifier = Modifier.weight(1f))
            GhostButton(stringResource(R.string.copy), color = p.accentText) { copyToClipboard(ctx, pr.dotHost) }
        }
    }
}

/** Radio mark with a check that draws in on select (single short tween, then still). */
@Composable
private fun SelectMark(selected: Boolean) {
    val p = LocalPal.current
    val t by animateFloatAsState(if (selected) 1f else 0f, tween(260), label = "check")
    Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(24.dp)) {
            val s = size.minDimension
            drawCircle(if (selected) p.accent else p.line, style = Stroke(2.dp.toPx()))
            if (t > 0f) {
                drawCircle(p.accent, radius = s / 2 * t)
                val a = Offset(s * 0.28f, s * 0.52f); val b = Offset(s * 0.44f, s * 0.68f); val c = Offset(s * 0.74f, s * 0.36f)
                val w = 2.4.dp.toPx()
                drawLine(p.onAccent, a, Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t), w, StrokeCap.Round)
                if (t > 0.5f) {
                    val k = (t - 0.5f) * 2
                    drawLine(p.onAccent, b, Offset(b.x + (c.x - b.x) * k, b.y + (c.y - b.y) * k), w, StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
fun SpeedScreen(state: SpeedState, selectedId: String, onRun: () -> Unit, onUseFastest: () -> Unit, onUse: (DnsProvider) -> Unit) {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { PageTitle(stringResource(R.string.speed_title), stringResource(R.string.speed_sub)) }
            Ping(PingBrain.decide(PingInput(screen = PingScreen.SPEED, speedRunning = state.running, speedWinner = state.fastest?.provider?.name?.takeIf { state.finished })), 48.dp)
        }
        val pingLine = PingBrain.decide(PingInput(screen = PingScreen.SPEED, speedRunning = state.running, speedWinner = state.fastest?.provider?.name?.takeIf { state.finished })).line
        if (!state.running) PingBubbleText(pingLine, Modifier.padding(top = 4.dp))
        Gap(12.dp)
        WizCard(Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.speed_disclaimer),
                style = MaterialTheme.typography.bodySmall, color = p.muted,
            )
            Gap(14.dp)
            PrimaryButton(
                stringResource(when { state.running -> R.string.speed_testing; state.finished -> R.string.speed_again; else -> R.string.speed_start }),
                Modifier.fillMaxWidth(), enabled = !state.running, onClick = onRun,
            )
        }

        state.fastest?.takeIf { state.finished }?.let { best ->
            Gap(12.dp)
            WizCard(Modifier.fillMaxWidth().popIn(best.provider.id), border = p.good.copy(alpha = 0.6f)) {
                Text(stringResource(R.string.speed_fastest).uppercase(), style = MaterialTheme.typography.labelSmall, color = p.good)
                Gap(4.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(best.provider.name, style = MaterialTheme.typography.titleLarge, color = p.text, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.ms, best.medianMs!!.toInt()), style = NumberStyle, color = p.good)
                }
                Gap(8.dp)
                HostnameActions(best.provider)
                Gap(6.dp)
                if (best.provider.id != selectedId) {
                    GhostButton(stringResource(R.string.speed_use_fastest), onClick = onUseFastest)
                } else {
                    Text(stringResource(R.string.speed_already), style = MaterialTheme.typography.bodySmall, color = p.muted)
                }
            }
        }

        SectionLabel(stringResource(if (state.finished) R.string.speed_ranked else R.string.providers))
        val list = if (state.finished) state.ranked.map { it.provider } else Providers.all
        val maxMs = state.results.values.mapNotNull { it.medianMs }.maxOrNull()?.coerceAtLeast(1) ?: 1
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            list.forEachIndexed { i, pr ->
                val r = state.results[pr.id]
                WizCard(Modifier.fillMaxWidth().shimmer(state.testing == pr.id), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.finished) Text("${i + 1}", style = NumberStyle, color = p.muted, modifier = Modifier.width(26.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pr.name, style = MaterialTheme.typography.titleMedium, color = p.text)
                            val sub = when {
                                state.testing == pr.id -> stringResource(R.string.speed_testing)
                                r == null -> stringResource(if (state.running) R.string.speed_waiting else R.string.speed_not_tested)
                                r.available -> stringResource(R.string.speed_answered, r.ok, r.total)
                                else -> stringResource(R.string.speed_unavailable_reason, stringResource(errorTitle(r.error)))
                            }
                            Text(sub, style = MaterialTheme.typography.bodySmall, color = if (r != null && !r.available) p.bad else p.muted)
                        }
                        when {
                            state.testing == pr.id -> CircularProgressIndicator(Modifier.size(20.dp), color = p.accent, strokeWidth = 2.dp)
                            r?.medianMs != null -> Text(stringResource(R.string.ms, r.medianMs.toInt()), style = NumberStyle, color = if (r == state.fastest) p.good else p.text)
                            r != null -> Text(stringResource(R.string.speed_unavailable), style = MaterialTheme.typography.labelLarge, color = p.bad)
                        }
                        if (state.finished && r?.available == true) {
                            Spacer(Modifier.width(10.dp))
                            if (pr.id == selectedId) Pill(stringResource(R.string.in_use), p.accentText)
                            else GhostButton(stringResource(R.string.use), color = p.accentText) { onUse(pr) }
                        }
                    }
                    r?.medianMs?.let { ms ->
                        val frac by animateFloatAsState((ms.toFloat() / maxMs).coerceIn(0.04f, 1f), tween(500), label = "bar")
                        Gap(8.dp)
                        Box(Modifier.fillMaxWidth().padding(start = if (state.finished) 26.dp else 0.dp)) {
                            Canvas(Modifier.fillMaxWidth().size(height = 4.dp, width = 0.dp).graphicsLayer { }) {
                                drawLine(p.cardHi, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), size.height, StrokeCap.Round)
                                drawLine(if (r == state.fastest) p.good else p.signal, Offset(0f, size.height / 2), Offset(size.width * frac, size.height / 2), size.height, StrokeCap.Round)
                            }
                        }
                    }
                }
            }
        }
        Gap(24.dp)
        if (state.finished && !state.running) SpeedAdSlot()
    }
}
