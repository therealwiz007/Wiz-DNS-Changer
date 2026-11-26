package com.wizlabs.dnschanger.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wizlabs.dnschanger.data.AppSettings
import com.wizlabs.dnschanger.data.Settings
import com.wizlabs.dnschanger.data.ThemeMode
import com.wizlabs.dnschanger.dns.CustomDns
import com.wizlabs.dnschanger.dns.DnsError
import com.wizlabs.dnschanger.dns.DnsProvider
import com.wizlabs.dnschanger.dns.Health
import com.wizlabs.dnschanger.dns.HealthReport
import com.wizlabs.dnschanger.dns.Profile
import com.wizlabs.dnschanger.dns.Providers
import com.wizlabs.dnschanger.dns.SpeedResult
import com.wizlabs.dnschanger.dns.SpeedTest
import com.wizlabs.dnschanger.vpn.DnsVpnService
import com.wizlabs.dnschanger.vpn.Phase
import com.wizlabs.dnschanger.vpn.VpnState
import com.wizlabs.dnschanger.vpn.VpnStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Speed test progress: per-provider result, or null while waiting / testing. */
data class SpeedState(
    val running: Boolean = false,
    val testing: String? = null,
    val results: Map<String, SpeedResult> = emptyMap(),
    val finished: Boolean = false,
) {
    val ranked get() = SpeedTest.rank(results.values.toList())
    val fastest get() = ranked.firstOrNull { it.available }
}

/** State of the "Custom DNS" editor: a live test runs before anything is saved. */
data class CustomState(val testing: Boolean = false, val invalid: Boolean = false, val error: DnsError? = null, val saved: Boolean = false, val ms: Long = 0)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = Settings.get(app)

    val prefs: StateFlow<AppSettings?> = settings.flow.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val status: StateFlow<VpnStatus> = VpnState.status

    private val _speed = MutableStateFlow(SpeedState())
    val speed = _speed.asStateFlow()
    private var speedJob: Job? = null

    private val _health = MutableStateFlow<HealthReport?>(null)
    val health = _health.asStateFlow()
    private val _healthRunning = MutableStateFlow(false)
    val healthRunning = _healthRunning.asStateFlow()

    private val _custom = MutableStateFlow(CustomState())
    val customState = _custom.asStateFlow()

    /** Validates, live-tests, then saves and selects the custom provider. Nothing is saved on failure. */
    fun saveCustom(input: String) {
        if (_custom.value.testing) return
        val url = CustomDns.normalize(input)
        if (url == null) { _custom.value = CustomState(invalid = true); return }
        viewModelScope.launch {
            _custom.value = CustomState(testing = true)
            val t0 = android.os.SystemClock.elapsedRealtime()
            val err = CustomDns.test(url)
            val ms = android.os.SystemClock.elapsedRealtime() - t0
            if (err != null) { _custom.value = CustomState(error = err); return@launch }
            settings.saveCustom(url)
            _custom.value = CustomState(saved = true, ms = ms)
            if (status.value.tunnelUp) DnsVpnService.connect(getApplication(), CustomDns.provider(url))
        }
    }

    fun clearCustomState() { _custom.value = CustomState() }

    fun removeCustom() = viewModelScope.launch {
        val wasSelected = prefs.value?.provider?.id == Providers.CUSTOM_ID
        settings.clearCustom()
        _custom.value = CustomState()
        if (wasSelected && status.value.tunnelUp) DnsVpnService.connect(getApplication(), Providers.CLOUDFLARE)
    }

    fun provider(): DnsProvider = prefs.value?.provider ?: Providers.CLOUDFLARE

    /** Starts the tunnel. The activity has already obtained VPN consent. */
    fun connect() = DnsVpnService.connect(getApplication(), provider())

    fun disconnect() = DnsVpnService.disconnect(getApplication())

    val isActive get() = status.value.tunnelUp || status.value.phase == Phase.CONNECTING

    /** Saves the choice; when connected, switches the live session to it (one connection at a time). */
    fun selectProvider(p: DnsProvider) = viewModelScope.launch {
        settings.selectProvider(p)
        if (status.value.tunnelUp) DnsVpnService.connect(getApplication(), p)
    }

    fun selectProfile(profile: Profile) = viewModelScope.launch {
        settings.selectProfile(profile)
        if (status.value.tunnelUp) DnsVpnService.connect(getApplication(), profile.provider)
    }

    fun setTheme(t: ThemeMode) = viewModelScope.launch { settings.setTheme(t) }
    fun setAutoConnect(v: Boolean) = viewModelScope.launch { settings.setAutoConnect(v) }
    fun setRememberProfile(v: Boolean) = viewModelScope.launch { settings.setRememberProfile(v) }
    fun finishOnboarding(profile: Profile) = viewModelScope.launch {
        settings.selectProfile(profile)
        settings.setOnboarded()
    }

    /** N3: selects the fastest provider of the finished test; switches the live session when connected. */
    fun useFastest() {
        val best = _speed.value.fastest?.provider ?: return
        selectProvider(best)
    }

    fun runSpeedTest() {
        if (_speed.value.running) return
        speedJob = viewModelScope.launch {
            _speed.value = SpeedState(running = true)
            for (p in Providers.withCustom(prefs.value?.custom)) {
                _speed.value = _speed.value.copy(testing = p.id)
                val r = SpeedTest.test(p)
                _speed.value = _speed.value.copy(results = _speed.value.results + (p.id to r))
            }
            _speed.value = _speed.value.copy(running = false, testing = null, finished = true)
        }
    }

    fun runHealth() {
        if (_healthRunning.value) return
        viewModelScope.launch {
            _healthRunning.value = true
            _health.value = runCatching { Health.run(getApplication(), status.value.provider ?: provider()) }.getOrNull()
            _healthRunning.value = false
        }
    }
}
