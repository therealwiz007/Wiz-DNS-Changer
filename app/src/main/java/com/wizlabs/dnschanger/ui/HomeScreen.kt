package com.wizlabs.dnschanger.ui

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wizlabs.dnschanger.data.AppSettings
import com.wizlabs.dnschanger.dns.DnsError
import com.wizlabs.dnschanger.dns.Profile
import com.wizlabs.dnschanger.vpn.Phase
import com.wizlabs.dnschanger.vpn.VpnStatus
import kotlinx.coroutines.delay
import androidx.compose.ui.res.stringResource
import com.wizlabs.dnschanger.R

@Composable
fun HomeScreen(
    status: VpnStatus,
    prefs: AppSettings,
    onToggle: () -> Unit,
    onProfile: (Profile) -> Unit,
    onOpenProviders: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenPrivateDns: () -> Unit,
    onPause: (Int) -> Unit,
    onResume: () -> Unit,
) {
    val p = LocalPal.current
    val provider = status.provider?.takeIf { status.tunnelUp || status.phase != Phase.DISCONNECTED } ?: prefs.provider
    Column(Modifier.fillMaxWidth()) {
        // Top bar
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            ShieldGlyph(p.accent, Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = p.accentText, fontWeight = FontWeight.Black)) { append(stringResource(R.string.brand_wiz)) }
                    withStyle(SpanStyle(color = p.text, fontWeight = FontWeight.Bold)) { append(stringResource(R.string.brand_rest)) }
                },
                style = MaterialTheme.typography.titleLarge,
            )
            Fill()
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onOpenSettings), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Settings, stringResource(R.string.settings), tint = p.muted)
            }
        }

        // Status headline
        val (headline, color) = headline(status, p)
        Column(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(
                headline to color, label = "headline",
                transitionSpec = { (slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(260))) togetherWith (slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(200))) },
            ) { (h, c) ->
                Text(stringResource(h).uppercase(), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 3.sp()), color = c)
            }
        }

        ConnectButton(status.phase, status.tunnelUp, onToggle, Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp))

        SubStatus(status, provider.name)

        AnimatedVisibility(status.phase == Phase.PAUSED || (status.phase == Phase.CONNECTED && status.pauseAllowed), enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            PauseRow(status, onResume, onPause, Modifier.padding(top = 14.dp))
        }

        AnimatedVisibility(status.privateDnsOverride && status.tunnelUp, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Notice(
                stringResource(R.string.private_dns_on),
                stringResource(R.string.private_dns_on_body),
                p.warn,
                action = stringResource(R.string.private_dns_how) to onOpenPrivateDns,
            )
        }
        AnimatedVisibility(status.phase == Phase.FAILED, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Notice(
                stringResource(if (status.tunnelUp) R.string.state_not_responding else errorTitle(status.error)),
                stringResource(errorHint(status.error)),
                p.bad,
                action = stringResource(R.string.try_another) to onOpenProviders,
                second = stringResource(R.string.dns_health) to onOpenHealth,
            )
        }

        Gap(16.dp)
        WizCard(Modifier.enterRise(1), onClick = onOpenProviders) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProviderBadge(provider.name, selected = true)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(provider.name, style = MaterialTheme.typography.titleMedium, color = p.text)
                        Spacer(Modifier.width(8.dp))
                        Pill(stringResource(provider.purpose.label), p.accentText)
                    }
                    Text(stringResource(provider.description), style = MaterialTheme.typography.bodySmall, color = p.muted)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.change_provider), tint = p.muted)
            }
        }

        Gap(12.dp)
        Row(Modifier.enterRise(2), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val ms = status.medianLatencyMs ?: status.testLatencyMs
            StatTile(
                stringResource(R.string.stat_response), if (status.phase == Phase.CONNECTED && ms != null) stringResource(R.string.ms, ms.toInt()) else "—", Modifier.weight(1f),
                valueColor = if (status.phase == Phase.CONNECTED && ms != null) p.good else p.text, rolling = true,
            )
            StatTile(stringResource(R.string.stat_network), if (status.tunnelUp) stringResource(status.net.label) else "—", Modifier.weight(1f))
            StatTile(stringResource(R.string.stat_protocol), if (status.tunnelUp) "DoH" else "—", Modifier.weight(1f))
        }

        AnimatedVisibility(status.tunnelUp && status.answered + status.failed > 0, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column { Gap(12.dp); SessionStatsCard(status) }
        }

        SectionLabel(stringResource(R.string.quick_profile))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Profile.entries.forEach { pr ->
                val selected = prefs.profile == pr
                Chip(stringResource(pr.title), selected) { onProfile(pr) }
            }
        }

        Gap(16.dp)
        WizCard(Modifier.enterRise(3), padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            NavRow(stringResource(R.string.dns_health), stringResource(R.string.row_health_sub), onClick = onOpenHealth)
            RowDivider()
            NavRow(stringResource(R.string.row_private), stringResource(R.string.row_private_sub), onClick = onOpenPrivateDns)
        }
        Gap(24.dp)
    }
}

private fun Int.sp() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

private fun headline(s: VpnStatus, p: Pal) = when (s.phase) {
    Phase.CONNECTED -> R.string.state_protected to p.good
    Phase.CONNECTING -> R.string.state_connecting to p.accentText
    Phase.RECONNECTING -> (if (s.error == DnsError.NO_INTERNET) R.string.state_waiting else R.string.state_reconnecting) to p.accentText
    Phase.FAILED -> (if (s.tunnelUp) R.string.state_not_responding else R.string.state_failed) to p.bad
    Phase.DISCONNECTED -> R.string.state_not_protected to p.muted
    Phase.PAUSED -> R.string.state_paused to p.accentText
}

@Composable
private fun SubStatus(s: VpnStatus, providerName: String) {
    val p = LocalPal.current
    val text = when (s.phase) {
        Phase.CONNECTED -> null
        Phase.CONNECTING -> stringResource(R.string.sub_connecting, providerName)
        Phase.RECONNECTING -> if (s.error == DnsError.NO_INTERNET) stringResource(R.string.sub_waiting) else stringResource(R.string.sub_reconnecting, providerName)
        Phase.FAILED -> if (s.tunnelUp) stringResource(R.string.sub_not_responding, providerName) else stringResource(R.string.sub_failed)
        Phase.DISCONNECTED -> stringResource(if (s.error == DnsError.REVOKED) errorHint(DnsError.REVOKED) else R.string.sub_off)
        Phase.PAUSED -> null
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (text != null) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = p.muted, textAlign = TextAlign.Center)
        } else {
            var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
            LaunchedEffect(s.connectedSince, s.pausedUntil, s.phase) { while (true) { now = SystemClock.elapsedRealtime(); delay(1000) } }
            val paused = s.phase == Phase.PAUSED
            val secs = (if (paused) (s.pausedUntil - now + 999) / 1000 else (now - s.connectedSince) / 1000).coerceAtLeast(0)
            val clock = "%d:%02d:%02d".format(java.util.Locale.ROOT, secs / 3600, (secs / 60) % 60, secs % 60)
            Text(
                if (paused) stringResource(R.string.sub_paused, clock) else stringResource(R.string.sub_connected, providerName, clock),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = p.muted, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Text(
        text, style = MaterialTheme.typography.labelLarge,
        color = if (selected) p.onAccent else p.text,
        modifier = Modifier.pressScale(src, 0.94f).clip(RoundedCornerShape(12.dp)).background(if (selected) p.accent else p.card)
            .clickable(interactionSource = src, indication = null, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

@Composable
fun Notice(
    title: String,
    body: String,
    color: androidx.compose.ui.graphics.Color,
    action: Pair<String, () -> Unit>? = null,
    second: Pair<String, () -> Unit>? = null,
) {
    val p = LocalPal.current
    WizCard(Modifier.fillMaxWidth().padding(top = 12.dp), border = color.copy(alpha = 0.5f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = p.text)
        }
        Gap(6.dp)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = p.muted)
        if (action != null || second != null) {
            Gap(12.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                action?.let { GhostButton(it.first, color = p.accentText, onClick = it.second) }
                second?.let { GhostButton(it.first, onClick = it.second) }
            }
        }
    }
}
