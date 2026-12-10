package com.wizlabs.dnschanger.ui

import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.sp
import com.wizlabs.dnschanger.SettingsAdSlot
import com.wizlabs.dnschanger.dns.NetworkInfo
import com.wizlabs.dnschanger.dns.PrivateDnsMode
import com.wizlabs.dnschanger.engine.PingBrain
import com.wizlabs.dnschanger.engine.PingInput
import com.wizlabs.dnschanger.engine.PingScreen
import com.wizlabs.dnschanger.ui.mascot.Ping
import android.content.Context
import android.content.Intent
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
import androidx.compose.ui.res.stringResource

const val PLAY_LINK = "https://play.google.com/store/apps/details?id=com.wizlabs.dnschanger"

// ------------------------------------------------------------------ Settings

@Composable
fun SettingsScreen(
    prefs: AppSettings,
    privacyOptionsRequired: Boolean,
    onTheme: (ThemeMode) -> Unit,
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

        if (Build.VERSION.SDK_INT >= 33) {
            Gap(10.dp)
            WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
                NavRow(stringResource(R.string.language), stringResource(R.string.language_sub)) {
                    ctx.safeStart(Intent(SystemSettings.ACTION_APP_LOCALE_SETTINGS, Uri.parse("package:" + ctx.packageName)))
                }
            }
        }
        SectionLabel(stringResource(R.string.profiles))
        WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            ToggleRow(stringResource(R.string.remember_profile), stringResource(R.string.remember_profile_sub), prefs.rememberProfile, onRememberProfile)
        }

        SectionLabel(stringResource(R.string.tools))
        WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            NavRow(stringResource(R.string.dns_health)) { onOpen("health") }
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
        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), style = com.wizlabs.dnschanger.ui.theme.DnsMono.row.copy(fontSize = 12.sp), color = p.muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Gap(24.dp)
        SettingsAdSlot()
    }
}

fun Context.safeStart(i: Intent) {
    try { startActivity(i) } catch (_: Exception) {
        runCatching { startActivity(Intent(SystemSettings.ACTION_SETTINGS)) }
    }
}

// ------------------------------------------------------------------ DNS Health

@Composable
fun HealthScreen(provider: DnsProvider, report: HealthReport?, running: Boolean, onRun: () -> Unit, onBack: () -> Unit, onProviders: () -> Unit) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val snap = remember(report) { NetworkInfo.read(ctx) }
    LaunchedEffect(Unit) { onRun() }
    Column(Modifier.fillMaxWidth()) {
        SubPageHeader(stringResource(R.string.dns_health), onBack)
        val checks = report?.let { listOf(it.resolutionOk, it.resolverReachable, it.internet) }.orEmpty()
        val problems = checks.count { !it }
        val ping = PingBrain.decide(PingInput(screen = PingScreen.HEALTH, healthRunning = running, healthProblems = if (report == null) null else problems))
        // Hero: score ring with Ping beside it.
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (report != null) {
                val passed = checks.size - problems
                HealthRing(passed, checks.size, if (passed == checks.size) p.good else if (passed >= 2) p.warn else p.bad)
            }
            Spacer(Modifier.width(16.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Ping(ping, 72.dp)
                PingBubbleText(ping.line, Modifier.widthIn(max = 160.dp).padding(top = 4.dp))
            }
        }
        WizCard(Modifier.fillMaxWidth(), padding = PaddingValues(0.dp)) {
            val pdMode = snap.privateDns
            val matched = if (pdMode == PrivateDnsMode.HOSTNAME) Providers.matchHost(snap.privateDnsHost) else null
            HealthRow(
                stringResource(R.string.h_private_row),
                if (report == null) "…" else when (pdMode) {
                    PrivateDnsMode.HOSTNAME -> snap.privateDnsHost ?: stringResource(R.string.nc_on)
                    PrivateDnsMode.AUTO -> stringResource(R.string.nc_auto)
                    PrivateDnsMode.OFF -> stringResource(R.string.nc_off)
                    PrivateDnsMode.UNAVAILABLE -> stringResource(R.string.state_pd_na)
                },
                if (report == null) null else if (matched != null) true else null,
            )
            RowDivider()
            HealthRow(stringResource(R.string.h_resolution), report?.let { stringResource(if (it.resolutionOk) R.string.h_working else R.string.h_not_working) } ?: "…", report?.resolutionOk, if (report?.resolutionOk == false) stringResource(R.string.fix_resolution) else null)
            RowDivider()
            HealthRow(stringResource(R.string.h_response), report?.resolutionMs?.let { stringResource(R.string.ms, it.toInt()) } ?: if (report != null) "—" else "…", null)
            RowDivider()
            HealthRow(
                stringResource(R.string.h_reach),
                report?.let { if (it.resolverReachable) stringResource(R.string.h_reachable, provider.name, (it.resolverMs ?: 0L).toInt()) else stringResource(R.string.h_unreachable, provider.name, stringResource(errorTitle(it.resolverError))) } ?: "…",
                report?.resolverReachable, if (report?.resolverReachable == false) stringResource(R.string.fix_reach) else null,
            )
            RowDivider()
            HealthRow(stringResource(R.string.h_internet), report?.let { stringResource(if (it.internet) R.string.h_available else R.string.h_not_available) } ?: "…", report?.internet, if (report?.internet == false) stringResource(R.string.fix_internet) else null)
            RowDivider()
            HealthRow(stringResource(R.string.h_ipv6), if (report == null) "…" else stringResource(if (snap.ipv6) R.string.nc_yes else R.string.nc_no), null)
            RowDivider()
            HealthRow(stringResource(R.string.h_network), report?.net?.let { stringResource(it.label) } ?: "…", null)
        }
        val problem = report != null && (!report.resolutionOk || !report.internet || !report.resolverReachable)
        if (problem) {
            SectionLabel(stringResource(R.string.h_try))
            WizCard(Modifier.fillMaxWidth()) {
                listOf(R.string.h_tip1, R.string.h_tip2, R.string.h_tip3).map { stringResource(it) }.forEachIndexed { i, t ->
                    Text("${i + 1}.  $t", style = MaterialTheme.typography.bodyMedium, color = p.text, modifier = Modifier.padding(vertical = 3.dp))
                }
                Gap(10.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostButton(stringResource(R.string.providers), color = p.accentText, onClick = onProviders)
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
private fun HealthRow(label: String, value: String, ok: Boolean?, fix: String? = null) {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = p.muted, modifier = Modifier.weight(0.45f))
            Text(value, style = if (value.length <= 14) com.wizlabs.dnschanger.ui.theme.DnsMono.row.copy(fontSize = 13.sp) else MaterialTheme.typography.bodyMedium, color = p.text, textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
            Spacer(Modifier.width(10.dp))
            when {
                value == "…" -> CircularProgressIndicator(Modifier.size(14.dp), color = p.accent, strokeWidth = 2.dp)
                else -> StateDot(when (ok) { true -> p.good; false -> p.bad; null -> p.line })
            }
        }
        if (fix != null) Text(fix, style = MaterialTheme.typography.bodySmall, color = p.bad, modifier = Modifier.padding(top = 4.dp))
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
            ShieldHero(p.accent, Modifier.size(96.dp))
            Gap(12.dp)
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)) { append(stringResource(R.string.brand_wiz)) }
                    withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, color = p.accentText)) { append(stringResource(R.string.brand_rest)) }
                },
                style = MaterialTheme.typography.headlineSmall, color = p.text,
            )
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
        SectionLabel(stringResource(R.string.licences))
        WizCard(Modifier.fillMaxWidth()) { Text(stringResource(R.string.licences_body), style = MaterialTheme.typography.bodySmall, color = p.muted) }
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
    WizBackHandler(route = "onboarding$page", enabled = page > 0) { page-- }
    val ping = PingBrain.decide(PingInput(screen = PingScreen.ONBOARDING, onboardingPage = page))
    Column(Modifier.fillMaxSize().widthIn(max = 560.dp).padding(horizontal = 24.dp, vertical = 16.dp)) {
        AnimatedContent(
            page, label = "onb",
            transitionSpec = { (slideInHorizontally(tween(320, easing = WizMotion.Emphasized)) { it / 8 } + fadeIn(tween(320))) togetherWith (slideOutHorizontally(tween(200)) { -it / 8 } + fadeOut(tween(200))) },
            modifier = Modifier.weight(1f),
        ) { pg ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.Start) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Ping(PingBrain.decide(PingInput(screen = PingScreen.ONBOARDING, onboardingPage = pg)), if (pg == 2) 96.dp else 140.dp)
                }
                Gap(16.dp)
                when (pg) {
                    0 -> {
                        Text(stringResource(R.string.onb1_title), style = MaterialTheme.typography.displaySmall, color = p.text)
                        Gap(12.dp)
                        Text(stringResource(R.string.onb1_body), style = MaterialTheme.typography.bodyLarge, color = p.muted)
                    }
                    1 -> {
                        Text(stringResource(R.string.onb2_title), style = MaterialTheme.typography.headlineSmall, color = p.text)
                        Gap(12.dp)
                        listOf(R.string.onb2_p1, R.string.onb2_p2, R.string.onb2_p3, R.string.onb2_p4).map { stringResource(it) }.forEach { t ->
                            Row(Modifier.padding(vertical = 6.dp)) {
                                StateDot(p.good, Modifier.padding(top = 7.dp))
                                Spacer(Modifier.width(12.dp))
                                Text(t, style = MaterialTheme.typography.bodyLarge, color = p.text)
                            }
                        }
                    }
                    else -> {
                        Text(stringResource(R.string.onb3_title), style = MaterialTheme.typography.headlineSmall, color = p.text)
                        Text(stringResource(R.string.onb3_sub), style = MaterialTheme.typography.bodyMedium, color = p.muted)
                        Gap(12.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Profile.entries.forEach { pr -> ProfileCard(pr, profile == pr, { profile = pr }) }
                        }
                    }
                }
                if (pg < 2) { Gap(12.dp); PingBubbleText(PingBrain.decide(PingInput(screen = PingScreen.ONBOARDING, onboardingPage = pg)).line) }
            }
        }
        Gap(8.dp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { i ->
                Box(Modifier.padding(end = 6.dp).height(6.dp).width(if (i == page) 22.dp else 6.dp).clip(CircleShape).background(if (i == page) p.accent else p.line))
            }
            Spacer(Modifier.weight(1f))
            if (page < 2) {
                Text(
                    stringResource(R.string.skip), style = MaterialTheme.typography.labelLarge, color = p.muted,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { page = 2 }.heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 16.dp),
                )
            }
        }
        Gap(8.dp)
        PrimaryButton(stringResource(if (page < 2) R.string.next else R.string.start), Modifier.fillMaxWidth()) { if (page < 2) page++ else onDone(profile) }
    }
}
