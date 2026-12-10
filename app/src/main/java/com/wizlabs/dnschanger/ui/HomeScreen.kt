package com.wizlabs.dnschanger.ui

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
import androidx.compose.runtime.getValue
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
import com.wizlabs.dnschanger.dns.DnsProvider
import com.wizlabs.dnschanger.dns.NetworkSnapshot
import com.wizlabs.dnschanger.dns.PrivateDnsMode
import com.wizlabs.dnschanger.dns.Profile
import com.wizlabs.dnschanger.dns.Providers
import androidx.compose.ui.res.stringResource
import com.wizlabs.dnschanger.R
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.wizlabs.dnschanger.HomeAdSlot
import com.wizlabs.dnschanger.engine.PingBrain
import com.wizlabs.dnschanger.engine.PingInput
import com.wizlabs.dnschanger.engine.PingPhase
import com.wizlabs.dnschanger.engine.PingScreen
import com.wizlabs.dnschanger.engine.PingState
import com.wizlabs.dnschanger.ui.mascot.localized

@Composable
fun HomeScreen(
    prefs: AppSettings,
    onProfile: (Profile) -> Unit,
    onOpenProviders: () -> Unit,
    onOpenHealth: () -> Unit,
) {
    val p = LocalPal.current
    val provider = prefs.provider
    val snap = rememberNetworkSnapshot(Unit)
    val matched = if (snap.privateDns == PrivateDnsMode.HOSTNAME) Providers.matchHost(snap.privateDnsHost) else null
    val (headline, color) = when (snap.privateDns) {
        PrivateDnsMode.HOSTNAME -> R.string.state_pd_on to p.good
        PrivateDnsMode.AUTO -> R.string.state_pd_auto to p.muted
        PrivateDnsMode.OFF -> R.string.state_pd_off to p.muted
        PrivateDnsMode.UNAVAILABLE -> R.string.state_pd_na to p.warn
    }
    val ping = PingBrain.decide(
        PingInput(
            screen = PingScreen.HOME,
            phase = if (snap.privateDns == PrivateDnsMode.HOSTNAME) PingPhase.ACTIVE else PingPhase.OFF,
            provider = matched?.name ?: snap.privateDnsHost.orEmpty(),
        ),
    )
    Column(Modifier.fillMaxWidth()) {
        // Top app row: wordmark left, Health shortcut right.
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = p.text, fontWeight = FontWeight.Bold)) { append(stringResource(R.string.brand_wiz)) }
                    withStyle(SpanStyle(color = p.accentText, fontWeight = FontWeight.Medium)) { append(stringResource(R.string.brand_rest)) }
                },
                style = MaterialTheme.typography.titleLarge,
            )
            Fill()
            Box(Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onOpenHealth), contentAlignment = Alignment.Center) {
                PulseGlyph(p.muted, Modifier.size(24.dp).semantics { contentDescription = "" })
            }
        }

        Gap(8.dp)
        StatusCard(ping, headline, color, { SubStatus(snap, matched, ping) }, provider.name, Modifier.enterRise(0), onOpenProviders)

        Gap(12.dp)
        WizCard(Modifier.fillMaxWidth().enterRise(1), border = p.accent.copy(alpha = 0.6f)) {
            Text(stringResource(R.string.pd_hostname_for, provider.name).uppercase(), style = MaterialTheme.typography.labelSmall, color = p.accentText)
            Gap(6.dp)
            HostnameActions(provider)
            Gap(6.dp)
            GhostButton(stringResource(R.string.pd_how), onClick = onOpenProviders)
        }

        // Profile chips: each one just picks a provider.
        SectionLabel(stringResource(R.string.quick_profile))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Profile.entries.forEach { pr ->
                Chip(stringResource(pr.title), prefs.profile == pr) { onProfile(pr) }
            }
        }

        Gap(16.dp)
        NetworkCard(snap, Modifier.enterRise(2))
        Gap(24.dp)
        HomeAdSlot()
    }
}

@Composable
private fun SubStatus(snap: NetworkSnapshot, matched: DnsProvider?, ping: PingState) {
    val p = LocalPal.current
    val text = when (snap.privateDns) {
        PrivateDnsMode.HOSTNAME ->
            if (matched != null) stringResource(R.string.sub_pd_match, matched.name, snap.privateDnsHost.orEmpty())
            else stringResource(R.string.sub_pd_other, snap.privateDnsHost.orEmpty())
        PrivateDnsMode.AUTO -> stringResource(R.string.sub_pd_auto)
        PrivateDnsMode.OFF -> stringResource(R.string.sub_pd_off)
        PrivateDnsMode.UNAVAILABLE -> stringResource(R.string.sub_pd_na)
    }
    Column(Modifier.fillMaxWidth()) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = p.muted)
    }
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Text(
        text, style = MaterialTheme.typography.labelLarge,
        color = if (selected) p.onAccent else p.text,
        modifier = Modifier.pressScale(src, 0.90f).clip(CircleShape).background(if (selected) p.accent else p.cardHi)
            .clickable(interactionSource = src, indication = null, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 16.dp),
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
