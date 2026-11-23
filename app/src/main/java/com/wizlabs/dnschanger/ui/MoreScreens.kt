package com.wizlabs.dnschanger.ui

import android.annotation.SuppressLint
import android.app.StatusBarManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.provider.Settings as SystemSettings
import android.webkit.WebView
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.wizlabs.dnschanger.BuildConfig
import com.wizlabs.dnschanger.R
import com.wizlabs.dnschanger.data.AppSettings
import com.wizlabs.dnschanger.data.ThemeMode
import com.wizlabs.dnschanger.dns.DnsProvider
import com.wizlabs.dnschanger.dns.HealthReport
import com.wizlabs.dnschanger.dns.Profile
import com.wizlabs.dnschanger.dns.Providers
import com.wizlabs.dnschanger.vpn.DnsTileService
import com.wizlabs.dnschanger.vpn.Phase
import com.wizlabs.dnschanger.vpn.VpnStatus
import androidx.compose.ui.res.stringResource

const val PLAY_LINK = "https://play.google.com/store/apps/details?id=com.wizlabs.dnschanger"

// ------------------------------------------------------------------ Settings

@Composable
fun SettingsScreen(
    prefs: AppSettings,
    privacyOptionsRequired: Boolean,
    onTheme: (ThemeMode) -> Unit,
    onAutoConnect: (Boolean) -> Unit,
    onRememberProfile: (Boolean) -> Unit,
    onOpen: (String) -> Unit,
    onPrivacyOptions: () -> Unit,
) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        PageTitle(stringResource(R.string.settings))
        SectionLabel(stringResource(R.string.appearance))
        WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeMode.entries.forEach { m ->
                    val sel = prefs.theme == m
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (sel) p.accent else p.card)
                            .clickable { onTheme(m) }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(when (m) { ThemeMode.SYSTEM -> R.string.theme_system; ThemeMode.LIGHT -> R.string.theme_light; ThemeMode.DARK -> R.string.theme_dark }), style = MaterialTheme.typography.labelLarge, color = if (sel) p.onAccent else p.text)
                    }
                }
            }
        }

        SectionLabel(stringResource(R.string.connection))
        WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            ToggleRow(stringResource(R.string.auto_connect), stringResource(R.string.auto_connect_sub), prefs.autoConnect, onAutoConnect)
            RowDivider()
            NavRow(stringResource(R.string.start_after_restart), stringResource(R.string.start_after_restart_sub)) {
                ctx.safeStart(Intent(SystemSettings.ACTION_VPN_SETTINGS))
            }
            RowDivider()
            ToggleRow(stringResource(R.string.remember_profile), stringResource(R.string.remember_profile_sub), prefs.rememberProfile, onRememberProfile)
            RowDivider()
            NavRow(stringResource(R.string.conn_notification), stringResource(R.string.conn_notification_sub), icon = Icons.Filled.Notifications) {
                ctx.safeStart(Intent(SystemSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(SystemSettings.EXTRA_APP_PACKAGE, ctx.packageName))
            }
            RowDivider()
            NavRow(stringResource(R.string.qs_tile), stringResource(if (Build.VERSION.SDK_INT >= 33) R.string.qs_tile_sub_add else R.string.qs_tile_sub_manual)) {
                requestTile(ctx)
            }
        }

        SectionLabel(stringResource(R.string.tools))
        WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            NavRow(stringResource(R.string.dns_health)) { onOpen("health") }
            RowDivider()
            NavRow(stringResource(R.string.private_assistant)) { onOpen("privatedns") }
        }

        SectionLabel(stringResource(R.string.about))
        WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            NavRow(stringResource(R.string.privacy_policy), icon = Icons.Filled.Lock) { onOpen("privacy") }
            if (privacyOptionsRequired) { RowDivider(); NavRow(stringResource(R.string.privacy_options), icon = Icons.Filled.Lock, onClick = onPrivacyOptions) }
            RowDivider()
            NavRow(stringResource(R.string.rate), icon = Icons.Filled.Star) { ctx.safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_LINK))) }
            RowDivider()
            val shareText = stringResource(R.string.share_text, "$PLAY_LINK&referrer=utm_source%3Dshare%26utm_medium%3Dinapp")
            val shareTitle = stringResource(R.string.share_app)
            NavRow(shareTitle, icon = Icons.Filled.Share) {
                ctx.safeStart(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText), shareTitle))
            }
            RowDivider()
            NavRow(stringResource(R.string.about_wiz), icon = Icons.Filled.Info) { onOpen("about") }
        }
        Gap(12.dp)
        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), style = MaterialTheme.typography.bodySmall, color = p.muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Gap(24.dp)
    }
}

@SuppressLint("WrongConstant")
private fun requestTile(ctx: Context) {
    if (Build.VERSION.SDK_INT >= 33) {
        val sbm = ctx.getSystemService(StatusBarManager::class.java)
        sbm.requestAddTileService(
            ComponentName(ctx, DnsTileService::class.java), ctx.getString(R.string.tile_label),
            Icon.createWithResource(ctx, R.drawable.ic_stat_dns), ctx.mainExecutor,
        ) { result ->
            val msg = when (result) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> ctx.getString(R.string.tile_added)
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> ctx.getString(R.string.tile_already)
                else -> null
            }
            msg?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
        }
    } else {
        Toast.makeText(ctx, R.string.tile_manual, Toast.LENGTH_LONG).show()
    }
}

fun Context.safeStart(i: Intent) {
    try { startActivity(i) } catch (_: Exception) {
        runCatching { startActivity(Intent(SystemSettings.ACTION_SETTINGS)) }
    }
}

// ------------------------------------------------------------------ DNS Health

@Composable
fun HealthScreen(status: VpnStatus, report: HealthReport?, running: Boolean, onRun: () -> Unit, onBack: () -> Unit, onProviders: () -> Unit, onToggle: () -> Unit) {
    val p = LocalPal.current
    LaunchedEffect(Unit) { onRun() }
    Column(Modifier.fillMaxWidth()) {
        SubPageHeader(stringResource(R.string.dns_health), onBack)
        val provider = status.provider ?: Providers.CLOUDFLARE
        if (report != null) {
            val checks = listOfNotNull(if (status.tunnelUp) status.phase == Phase.CONNECTED else null, report.resolutionOk, report.resolverReachable, report.internet)
            val passed = checks.count { it }
            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                HealthRing(passed, checks.size, if (passed == checks.size) p.good else if (passed >= 2) p.warn else p.bad)
            }
        }
        WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            val conn = when (status.phase) {
                Phase.CONNECTED -> stringResource(R.string.connected) to true
                Phase.CONNECTING -> stringResource(R.string.state_connecting) to null
                Phase.RECONNECTING -> stringResource(R.string.state_reconnecting) to null
                Phase.FAILED -> stringResource(if (status.tunnelUp) R.string.tile_not_responding else R.string.h_failed) to false
                Phase.DISCONNECTED -> stringResource(R.string.h_off) to null
                Phase.PAUSED -> stringResource(R.string.state_paused) to null
            }
            HealthRow(stringResource(R.string.h_connection), conn.first, conn.second)
            RowDivider()
            HealthRow(stringResource(R.string.h_resolver), if (status.tunnelUp) provider.name else stringResource(R.string.h_resolver_off), null)
            RowDivider()
            HealthRow(stringResource(R.string.h_resolution), report?.let { stringResource(if (it.resolutionOk) R.string.h_working else R.string.h_not_working) } ?: "…", report?.resolutionOk)
            RowDivider()
            HealthRow(stringResource(R.string.h_response), report?.resolutionMs?.let { stringResource(R.string.ms, it.toInt()) } ?: if (report != null) "—" else "…", null)
            RowDivider()
            HealthRow(
                stringResource(R.string.h_reach),
                report?.let { if (it.resolverReachable) stringResource(R.string.h_reachable, provider.name, (it.resolverMs ?: 0L).toInt()) else stringResource(R.string.h_unreachable, provider.name, stringResource(errorTitle(it.resolverError))) } ?: "…",
                report?.resolverReachable,
            )
            RowDivider()
            HealthRow(stringResource(R.string.h_internet), report?.let { stringResource(if (it.internet) R.string.h_available else R.string.h_not_available) } ?: "…", report?.internet)
            RowDivider()
            HealthRow(stringResource(R.string.h_network), report?.net?.let { stringResource(it.label) } ?: "…", null)
        }
        report?.privateDnsHost?.let { host ->
            Notice(stringResource(R.string.h_private_title, host), stringResource(R.string.h_private_body), p.warn)
        }
        val problem = report != null && (!report.resolutionOk || !report.internet || !report.resolverReachable || status.phase == Phase.FAILED)
        if (problem) {
            SectionLabel(stringResource(R.string.h_try))
            WizCard(Modifier.fillMaxWidth()) {
                listOf(R.string.h_tip1, R.string.h_tip2, R.string.h_tip3, R.string.h_tip4).map { stringResource(it) }.forEachIndexed { i, t ->
                    Text("${i + 1}.  $t", style = MaterialTheme.typography.bodyMedium, color = p.text, modifier = Modifier.padding(vertical = 3.dp))
                }
                Gap(10.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostButton(stringResource(R.string.providers), color = p.accentText, onClick = onProviders)
                    GhostButton(stringResource(if (status.tunnelUp) R.string.disconnect else R.string.connect), onClick = onToggle)
                }
            }
        }
        Gap(16.dp)
        PrimaryButton(stringResource(if (running) R.string.h_checking else R.string.h_run_again), Modifier.fillMaxWidth(), enabled = !running, onClick = onRun)
        Gap(8.dp)
        Text(stringResource(R.string.h_footer), style = MaterialTheme.typography.bodySmall, color = p.muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Gap(24.dp)
    }
}

@Composable
private fun HealthRow(label: String, value: String, ok: Boolean?) {
    val p = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = p.muted, modifier = Modifier.weight(0.45f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = p.text, textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
        Spacer(Modifier.width(8.dp))
        when (ok) {
            true -> Icon(Icons.Filled.CheckCircle, null, tint = p.good, modifier = Modifier.size(18.dp))
            false -> Icon(Icons.Filled.Warning, null, tint = p.bad, modifier = Modifier.size(18.dp))
            null -> if (value == "…") CircularProgressIndicator(Modifier.size(16.dp), color = p.accent, strokeWidth = 2.dp) else Spacer(Modifier.size(18.dp))
        }
    }
}

// ------------------------------------------------------------------ Private DNS Assistant

@Composable
fun PrivateDnsScreen(selected: DnsProvider, status: VpnStatus, onBack: () -> Unit) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        SubPageHeader(stringResource(R.string.private_assistant), onBack)
        Text(
            stringResource(R.string.pd_intro),
            style = MaterialTheme.typography.bodyMedium, color = p.muted,
        )
        Gap(14.dp)
        WizCard(Modifier.fillMaxWidth(), border = p.accent.copy(alpha = 0.6f)) {
            Text(stringResource(R.string.pd_hostname_for, selected.name).uppercase(), style = MaterialTheme.typography.labelSmall, color = p.accentText)
            Gap(6.dp)
            Text(selected.dotHost, style = MaterialTheme.typography.titleLarge, color = p.text)
            Gap(12.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(stringResource(R.string.copy)) { copy(ctx, selected.dotHost) }
                GhostButton(stringResource(R.string.pd_open_settings)) { openPrivateDnsSettings(ctx) }
            }
        }
        SectionLabel(stringResource(R.string.pd_how))
        WizCard(Modifier.fillMaxWidth()) {
            listOf(R.string.pd_step1, R.string.pd_step2, R.string.pd_step3, R.string.pd_step4).map { stringResource(it) }.forEachIndexed { i, t ->
                Row(Modifier.padding(vertical = 5.dp)) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(p.cardHi), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = p.accentText)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(t, style = MaterialTheme.typography.bodyMedium, color = p.text)
                }
            }
        }
        if (status.tunnelUp) {
            Notice(stringResource(R.string.pd_one_or_other), stringResource(R.string.pd_one_or_other_body), p.warn)
        }
        SectionLabel(stringResource(R.string.pd_others))
        WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            Providers.all.filter { it.id != selected.id }.forEachIndexed { i, pr ->
                if (i > 0) RowDivider()
                NavRow(pr.name, pr.dotHost, value = stringResource(R.string.copy)) { copy(ctx, pr.dotHost) }
            }
        }
        Gap(8.dp)
        Text(stringResource(R.string.pd_undo), style = MaterialTheme.typography.bodySmall, color = p.muted)
        Gap(24.dp)
    }
}

private fun copy(ctx: Context, text: String) {
    ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(ctx.getString(R.string.pd_clip_label), text))
    if (Build.VERSION.SDK_INT < 33) Toast.makeText(ctx, ctx.getString(R.string.pd_copied, text), Toast.LENGTH_SHORT).show()
}

private fun openPrivateDnsSettings(ctx: Context) {
    // There is no public intent for the Private DNS dialog; try the common network screens in order.
    val tries = listOf(
        Intent("android.settings.NETWORK_AND_INTERNET_SETTINGS"),
        Intent(SystemSettings.ACTION_WIRELESS_SETTINGS),
        Intent(SystemSettings.ACTION_SETTINGS),
    )
    for (i in tries) {
        try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (_: Exception) {}
    }
}

// ------------------------------------------------------------------ Privacy + About

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val p = LocalPal.current
    Column(Modifier.fillMaxSize()) {
        SubPageHeader(stringResource(R.string.privacy_policy), onBack)
        AndroidView(
            factory = { c ->
                WebView(c).apply {
                    setBackgroundColor(p.bg.toArgb())
                    settings.javaScriptEnabled = false
                    settings.allowFileAccess = false
                    loadUrl("file:///android_asset/privacy-policy.html")
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth()) {
        SubPageHeader(stringResource(R.string.about_wiz), onBack)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Gap(12.dp)
            ShieldGlyph(p.accent, Modifier.size(64.dp))
            Gap(12.dp)
            Text("Wiz DNS Changer", style = MaterialTheme.typography.headlineSmall, color = p.text)
            Text(stringResource(R.string.about_by, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall, color = p.muted)
        }
        Gap(20.dp)
        WizCard(Modifier.fillMaxWidth()) {
            listOf(
                R.string.about_how_t to R.string.about_how_b,
                R.string.about_not_t to R.string.about_not_b,
                R.string.about_data_t to R.string.about_data_b,
            ).map { stringResource(it.first) to stringResource(it.second) }.forEach { (t, b) ->
                Text(t, style = MaterialTheme.typography.titleMedium, color = p.text)
                Gap(4.dp)
                Text(b, style = MaterialTheme.typography.bodyMedium, color = p.muted)
                Gap(14.dp)
            }
        }
        SectionLabel(stringResource(R.string.about_provider_policies))
        val ctx = LocalContext.current
        WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            Providers.all.forEachIndexed { i, pr ->
                if (i > 0) RowDivider()
                NavRow(pr.name) { ctx.safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(pr.privacyUrl))) }
            }
        }
        Gap(24.dp)
    }
}

// ------------------------------------------------------------------ Onboarding

@Composable
fun Onboarding(onDone: (Profile) -> Unit) {
    val p = LocalPal.current
    var page by remember { mutableIntStateOf(0) }
    var profile by remember { mutableStateOf(Profile.STANDARD) }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp)) {
        Spacer(Modifier.weight(0.4f))
        AnimatedContent(
            page, label = "onb",
            transitionSpec = { (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut()) },
            modifier = Modifier.weight(3f),
        ) { pg ->
            Column {
                when (pg) {
                    0 -> {
                        ShieldHero(p.accent)
                        Gap(24.dp)
                        Text(stringResource(R.string.onb1_title), style = MaterialTheme.typography.displaySmall, color = p.text)
                        Gap(12.dp)
                        Text(stringResource(R.string.onb1_body), style = MaterialTheme.typography.bodyLarge, color = p.muted)
                    }
                    1 -> {
                        Text(stringResource(R.string.onb2_title), style = MaterialTheme.typography.headlineSmall, color = p.text)
                        Gap(16.dp)
                        listOf(R.string.onb2_p1, R.string.onb2_p2, R.string.onb2_p3, R.string.onb2_p4).map { stringResource(it) }.forEach { t ->
                            Row(Modifier.padding(vertical = 6.dp)) {
                                Icon(Icons.Filled.CheckCircle, null, tint = p.good, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(t, style = MaterialTheme.typography.bodyLarge, color = p.text)
                            }
                        }
                    }
                    else -> {
                        Text(stringResource(R.string.onb3_title), style = MaterialTheme.typography.headlineSmall, color = p.text)
                        Text(stringResource(R.string.onb3_sub), style = MaterialTheme.typography.bodyMedium, color = p.muted)
                        Gap(16.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Profile.entries.forEach { pr ->
                                WizCard(Modifier.fillMaxWidth(), onClick = { profile = pr }, border = if (profile == pr) p.accent else null) {
                                    Text(stringResource(pr.title), style = MaterialTheme.typography.titleMedium, color = if (profile == pr) p.accentText else p.text)
                                    Text("${pr.provider.name} · ${stringResource(pr.blurb)}", style = MaterialTheme.typography.bodySmall, color = p.muted)
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { i ->
                Box(Modifier.padding(end = 6.dp).height(6.dp).width(if (i == page) 22.dp else 6.dp).clip(CircleShape).background(if (i == page) p.accent else p.line))
            }
            Spacer(Modifier.weight(1f))
            PrimaryButton(stringResource(if (page < 2) R.string.next else R.string.get_started)) { if (page < 2) page++ else onDone(profile) }
        }
    }
}
