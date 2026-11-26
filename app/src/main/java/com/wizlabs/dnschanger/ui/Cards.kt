package com.wizlabs.dnschanger.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkRequest
import com.wizlabs.dnschanger.R
import com.wizlabs.dnschanger.dns.NetworkInfo
import com.wizlabs.dnschanger.dns.NetworkSnapshot
import com.wizlabs.dnschanger.dns.PrivateDnsMode
import com.wizlabs.dnschanger.dns.Profile
import com.wizlabs.dnschanger.engine.PingLine
import com.wizlabs.dnschanger.engine.PingState
import com.wizlabs.dnschanger.ui.mascot.Ping
import com.wizlabs.dnschanger.ui.mascot.localized
import com.wizlabs.dnschanger.ui.theme.DnsMono
import com.wizlabs.dnschanger.vpn.VpnStatus

/** Filled status dot (8 dp): ok / warn / bad / neutral. */
@Composable
fun StateDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).clip(CircleShape).background(color))
}

/** Ping + headline + sub-status + provider chip (handoff section 11, "StatusCard"). The headline is a polite live region. */
@Composable
fun StatusCard(
    ping: PingState, headline: Int, headlineColor: Color, sub: @Composable () -> Unit, providerName: String,
    modifier: Modifier = Modifier, onProvider: () -> Unit,
) {
    val p = LocalPal.current
    WizCard(modifier.fillMaxWidth(), padding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Ping(ping, 56.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                AnimatedContent(
                    headline to headlineColor, label = "headline",
                    transitionSpec = { (slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(260))) togetherWith (slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(200))) },
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                ) { (h, c) -> Text(stringResource(h), style = MaterialTheme.typography.titleLarge, color = c) }
                sub()
            }
            Spacer(Modifier.width(8.dp))
            Text(
                providerName, style = MaterialTheme.typography.labelMedium, color = p.accentText, maxLines = 1,
                modifier = Modifier.clip(CircleShape).background(p.accent.copy(alpha = 0.14f)).clickable(onClick = onProvider)
                    .heightIn(min = 32.dp).padding(horizontal = 10.dp, vertical = 7.dp),
            )
        }
    }
}

/** Reads transport, IPv6 and Private DNS state on this device while the screen is resumed (one callback, always unregistered). */
@Composable
fun rememberNetworkSnapshot(refreshKey: Any?): NetworkSnapshot {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var snap by remember { mutableStateOf(NetworkSnapshot()) }
    androidx.compose.runtime.LaunchedEffect(refreshKey) { snap = NetworkInfo.read(ctx) }
    DisposableEffect(owner) {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { snap = NetworkInfo.read(ctx) }
            override fun onLost(network: Network) { snap = NetworkInfo.read(ctx) }
            override fun onLinkPropertiesChanged(network: Network, lp: android.net.LinkProperties) { snap = NetworkInfo.read(ctx) }
        }
        var registered = false
        fun register() {
            if (registered) return
            snap = NetworkInfo.read(ctx)
            registered = runCatching { cm.registerNetworkCallback(NetworkRequest.Builder().addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), cb) }.isSuccess
        }
        fun unregister() { if (registered) { runCatching { cm.unregisterNetworkCallback(cb) }; registered = false } }
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) register() else if (e == Lifecycle.Event.ON_PAUSE) unregister()
        }
        owner.lifecycle.addObserver(obs)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) register()
        onDispose { owner.lifecycle.removeObserver(obs); unregister() }
    }
    return snap
}

/** 2x3 grid of label/value pairs, values in mono (N4). Only connection type, IPv6 and Private DNS state; no SSID. */
@Composable
fun NetworkCard(snap: NetworkSnapshot, status: VpnStatus, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    val yes = stringResource(R.string.nc_yes); val no = stringResource(R.string.nc_no)
    val pd = when (snap.privateDns) {
        PrivateDnsMode.OFF -> stringResource(R.string.nc_off)
        PrivateDnsMode.AUTO -> stringResource(R.string.nc_auto)
        PrivateDnsMode.HOSTNAME -> snap.privateDnsHost ?: stringResource(R.string.nc_on)
    }
    val cells = listOf(
        stringResource(R.string.nc_connection) to (if (snap.transport == com.wizlabs.dnschanger.vpn.NetType.NONE) "—" else stringResource(snap.transport.label)),
        stringResource(R.string.nc_ipv6) to (if (snap.transport == com.wizlabs.dnschanger.vpn.NetType.NONE) "—" else if (snap.ipv6) yes else no),
        stringResource(R.string.nc_private_dns) to pd,
        stringResource(R.string.nc_vpn) to stringResource(if (status.tunnelUp) R.string.nc_active else R.string.nc_off),
        stringResource(R.string.nc_resolver) to (if (status.tunnelUp) status.provider?.name ?: "—" else stringResource(R.string.nc_network_dns)),
        stringResource(R.string.stat_protocol) to (if (status.tunnelUp) "DoH" else "—"),
    )
    WizCard(modifier.fillMaxWidth()) {
        Text(stringResource(R.string.nc_title).uppercase(), style = MaterialTheme.typography.labelSmall, color = p.muted)
        Gap(10.dp)
        cells.chunked(2).forEachIndexed { i, row ->
            if (i > 0) Gap(12.dp)
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (l, v) ->
                    Column(Modifier.weight(1f)) {
                        Text(l, style = MaterialTheme.typography.bodySmall, color = p.muted, maxLines = 1)
                        Text(v, style = DnsMono.row, color = p.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Explained profile (N5): title, blurb, "Blocks:" row and a Recommended badge on Standard. */
@Composable
fun ProfileCard(pr: Profile, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    val blocks = stringResource(when (pr) {
        Profile.STANDARD -> R.string.pf_blocks_standard
        Profile.SECURITY -> R.string.pf_blocks_security
        Profile.FILTERING -> R.string.pf_blocks_filtering
        Profile.FAMILY -> R.string.pf_blocks_family
    })
    WizCard(modifier.fillMaxWidth(), onClick = onClick, border = if (selected) p.accent else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(pr.title), style = MaterialTheme.typography.titleMedium, color = if (selected) p.accentText else p.text, modifier = Modifier.weight(1f, fill = false))
            if (pr == Profile.STANDARD) {
                Spacer(Modifier.width(8.dp))
                Pill(stringResource(R.string.recommended), p.good)
            }
            Spacer(Modifier.weight(1f))
            Text(pr.provider.name, style = MaterialTheme.typography.labelMedium, color = p.muted, maxLines = 1)
        }
        Gap(4.dp)
        Text(stringResource(pr.blurb), style = MaterialTheme.typography.bodyMedium, color = p.muted, maxLines = 2)
        Gap(6.dp)
        Text(stringResource(R.string.pf_blocks, blocks), style = MaterialTheme.typography.bodySmall, color = p.text)
    }
}

/** Two-segment switch used on Providers: Profiles | Providers. */
@Composable
fun Segmented(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.cardHi).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEachIndexed { i, l ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(11.dp)).background(if (sel) p.accent else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(l, style = MaterialTheme.typography.labelLarge, color = if (sel) p.onAccent else p.text, textAlign = TextAlign.Center) }
        }
    }
}

/** Heart-rate glyph for the Health shortcut (core icons have none). */
@Composable
fun PulseGlyph(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        val w = size.width; val h = size.height; val st = w * 0.09f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.06f, h * 0.55f); lineTo(w * 0.3f, h * 0.55f); lineTo(w * 0.4f, h * 0.25f)
            lineTo(w * 0.58f, h * 0.8f); lineTo(w * 0.68f, h * 0.55f); lineTo(w * 0.94f, h * 0.55f)
        }
        drawPath(path, color, style = Stroke(st, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** Speech line under or beside Ping: real text, so TalkBack reads it. */
@Composable
fun PingBubbleText(line: PingLine, modifier: Modifier = Modifier) {
    val t = line.localized()
    if (t.isNotEmpty()) Text(t, style = MaterialTheme.typography.bodyMedium, color = LocalPal.current.text, modifier = modifier)
}

