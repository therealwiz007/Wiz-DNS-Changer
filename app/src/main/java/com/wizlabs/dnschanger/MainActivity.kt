package com.wizlabs.dnschanger

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.wizlabs.ads.WizAds
import com.wizlabs.ads.compose.WizBannerAd
import com.wizlabs.dnschanger.data.AppSettings
import com.wizlabs.dnschanger.data.ThemeMode
import com.wizlabs.dnschanger.ui.AboutScreen
import com.wizlabs.dnschanger.ui.AppViewModel
import com.wizlabs.dnschanger.ui.GaugeGlyph
import com.wizlabs.dnschanger.ui.HealthScreen
import com.wizlabs.dnschanger.ui.HomeScreen
import com.wizlabs.dnschanger.ui.LocalPal
import com.wizlabs.dnschanger.ui.Onboarding
import com.wizlabs.dnschanger.ui.PrivacyScreen
import com.wizlabs.dnschanger.ui.PrivateDnsScreen
import com.wizlabs.dnschanger.ui.ProvidersScreen
import com.wizlabs.dnschanger.ui.SettingsScreen
import com.wizlabs.dnschanger.ui.SpeedScreen
import com.wizlabs.dnschanger.ui.WizTheme
import com.wizlabs.dnschanger.ui.errorHint
import com.wizlabs.dnschanger.dns.DnsError
import com.wizlabs.dnschanger.vpn.Phase
import com.wizlabs.update.WizUpdate
import androidx.compose.ui.res.stringResource

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_CONNECT = "wiz_connect"
        /** Auto-connect runs once per process, not on every rotation or return to the app. */
        private var autoConnectTried = false
    }

    private val vm: AppViewModel by viewModels()
    private var update: WizUpdate? = null
    private val connectRequest = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        installAds(this)
        if (intent?.getBooleanExtra(EXTRA_CONNECT, false) == true && savedInstanceState == null) connectRequest.value++
        setContent { App(vm, connectRequest.value, autoConnectAllowed = !autoConnectTried.also { autoConnectTried = true }) }
        update = createWizUpdate(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_CONNECT, false)) connectRequest.value++
    }

    override fun onStart() { super.onStart(); WizAds.onActivityStart(this) }
    override fun onResume() { super.onResume(); update?.onResume() }
    override fun onPause() { update?.onPause(); super.onPause() }
    override fun onStop() { WizAds.onActivityStop(); super.onStop() }
    override fun onDestroy() { update?.onDestroy(); update = null; super.onDestroy() }
}

private enum class Tab(val label: Int, val ad: String) { HOME(R.string.tab_home, "home"), PROVIDERS(R.string.tab_providers, "providers"), SPEED(R.string.tab_speed, "speed"), SETTINGS(R.string.tab_settings, "settings") }

@Composable
private fun App(vm: AppViewModel, connectRequest: Int, autoConnectAllowed: Boolean) {
    val prefs = vm.prefs.collectAsState().value
    val dark = prefs?.theme?.let { it == ThemeMode.DARK || (it == ThemeMode.SYSTEM && androidx.compose.foundation.isSystemInDarkTheme()) } ?: true
    DnsUi.dark = dark
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        (view.context as? Activity)?.window?.let { w ->
            androidx.core.view.WindowCompat.getInsetsController(w, view).apply { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
        }
    }
    WizTheme(prefs?.theme ?: ThemeMode.SYSTEM) {
        val p = LocalPal.current
        Box(Modifier.fillMaxSize().background(p.bg)) {
            when {
                prefs == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { com.wizlabs.dnschanger.ui.ShieldGlyph(p.accent, Modifier.size(72.dp)) }
                !prefs.onboarded -> {
                    DnsUi.busy = true
                    Box(Modifier.statusBarsPadding().navigationBarsPadding()) { Onboarding { vm.finishOnboarding(it); DnsUi.busy = false } }
                }
                else -> MainUi(vm, prefs, connectRequest, autoConnectAllowed)
            }
        }
    }
}

@Composable
private fun MainUi(vm: AppViewModel, prefs: AppSettings, connectRequest: Int, autoConnectAllowed: Boolean) {
    val p = LocalPal.current
    val ctx = LocalContext.current
    val status by vm.status.collectAsState()
    val speed by vm.speed.collectAsState()
    val health by vm.health.collectAsState()
    val healthRunning by vm.healthRunning.collectAsState()
    val privacyRequired by WizAds.privacyOptionsRequired.collectAsState()

    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    var explain by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }
    var askedNotifications by rememberSaveable { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val vpnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) { denied = false; vm.connect() } else denied = true
    }

    fun startConnect() {
        if (Build.VERSION.SDK_INT >= 33 && !askedNotifications &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askedNotifications = true
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (VpnService.prepare(ctx) != null) explain = true else { denied = false; vm.connect() }
    }

    fun toggle() = if (vm.isActive) vm.disconnect() else startConnect()

    LaunchedEffect(connectRequest) { if (connectRequest > 0 && !vm.isActive) startConnect() }
    LaunchedEffect(Unit) {
        if (autoConnectAllowed && prefs.autoConnect && !vm.isActive && VpnService.prepare(ctx) == null) vm.connect()
    }
    LaunchedEffect(status.phase) {
        if (status.phase == Phase.CONNECTED) {
            reviewEvent(ctx, "connect:" + (System.currentTimeMillis() / 86_400_000L))
            (ctx as? Activity)?.let(::askForReview)
        }
    }
    val screen = sub ?: tab.ad
    LaunchedEffect(screen) { WizAds.onScreen(screen) }
    DnsUi.busy = explain || (tab == Tab.SPEED && speed.running)

    BackHandler(enabled = sub != null || tab != Tab.HOME) { if (sub != null) sub = null else tab = Tab.HOME }

    if (explain) {
        AlertDialog(
            onDismissRequest = { explain = false },
            containerColor = p.card,
            title = { Text(stringResource(R.string.consent_title), color = p.text) },
            text = {
                Text(stringResource(R.string.consent_body, prefs.provider.name), color = p.muted)
            },
            confirmButton = {
                TextButton(onClick = {
                    explain = false
                    VpnService.prepare(ctx)?.let { runCatching { vpnLauncher.launch(it) }.onFailure { denied = true } } ?: vm.connect()
                }) { Text(stringResource(R.string.consent_continue), color = p.accentText) }
            },
            dismissButton = { TextButton(onClick = { explain = false }) { Text(stringResource(R.string.not_now), color = p.muted) } },
        )
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val key = sub ?: tab.name
            AnimatedContent(
                key, label = "page",
                transitionSpec = { (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 12 }) togetherWith fadeOut(tween(150)) },
            ) { k ->
                if (k == "privacy") {
                    Box(Modifier.statusBarsPadding().padding(horizontal = 12.dp)) { PrivacyScreen { sub = null } }
                    return@AnimatedContent
                }
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                        if (denied && k == Tab.HOME.name) {
                            com.wizlabs.dnschanger.ui.Notice(stringResource(R.string.err_permission), stringResource(errorHint(DnsError.PERMISSION_DENIED)), p.warn)
                        }
                        when (k) {
                            "health" -> HealthScreen(status, health, healthRunning, vm::runHealth, { sub = null }, { sub = null; tab = Tab.PROVIDERS }, ::toggle)
                            "privatedns" -> PrivateDnsScreen(prefs.provider, status) { sub = null }
                            "about" -> AboutScreen { sub = null }
                            Tab.PROVIDERS.name -> ProvidersScreen(status, prefs, { vm.selectProvider(it) }, { vm.selectProfile(it) })
                            Tab.SPEED.name -> SpeedScreen(speed, status, prefs.provider.id, vm::runSpeedTest) { vm.selectProvider(it) }
                            Tab.SETTINGS.name -> SettingsScreen(
                                prefs, privacyRequired, vm::setTheme, vm::setAutoConnect, vm::setRememberProfile,
                                onOpen = { sub = it },
                                onPrivacyOptions = { (ctx as? Activity)?.let(WizAds::showPrivacyOptions) },
                            )
                            else -> HomeScreen(
                                status, prefs, ::toggle, { vm.selectProfile(it) },
                                onOpenProviders = { tab = Tab.PROVIDERS }, onOpenSettings = { tab = Tab.SETTINGS },
                                onOpenHealth = { sub = "health" }, onOpenPrivateDns = { sub = "privatedns" },
                            )
                        }
                    }
                }
            }
        }
        if (sub == null) WizBannerAd(tab.ad)
        BottomBar(tab) { sub = null; tab = it }
    }
}

@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth().background(p.card)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 6.dp)) {
            Tab.entries.forEach { t ->
                val sel = t == current
                val c = if (sel) p.accentText else p.muted
                Column(
                    Modifier.weight(1f).clickable(remember { MutableInteractionSource() }, null) { onSelect(t) }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.height(30.dp).widthIn(min = 56.dp)
                            .background(if (sel) p.accent.copy(alpha = 0.16f) else Color.Transparent, androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (t) {
                            Tab.HOME -> Icon(Icons.Filled.Home, null, tint = c)
                            Tab.PROVIDERS -> Icon(Icons.AutoMirrored.Filled.List, null, tint = c)
                            Tab.SPEED -> GaugeGlyph(c, Modifier.size(22.dp))
                            Tab.SETTINGS -> Icon(Icons.Filled.Settings, null, tint = c)
                        }
                    }
                    Text(stringResource(t.label), style = MaterialTheme.typography.labelMedium, color = c, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}
