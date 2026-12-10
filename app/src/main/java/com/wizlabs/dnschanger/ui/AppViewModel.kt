package com.wizlabs.dnschanger.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wizlabs.dnschanger.data.AppSettings
import com.wizlabs.dnschanger.data.Settings
import com.wizlabs.dnschanger.data.ThemeMode
import com.wizlabs.dnschanger.dns.DnsProvider
import com.wizlabs.dnschanger.dns.Health
import com.wizlabs.dnschanger.dns.HealthReport
import com.wizlabs.dnschanger.dns.Profile
import com.wizlabs.dnschanger.dns.Providers
import com.wizlabs.dnschanger.reviewEvent
import com.wizlabs.dnschanger.dns.SpeedResult
import com.wizlabs.dnschanger.dns.SpeedTest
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

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = Settings.get(app)

    val prefs: StateFlow<AppSettings?> = settings.flow.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _speed = MutableStateFlow(SpeedState())
    val speed = _speed.asStateFlow()
    private var speedJob: Job? = null

    private val _health = MutableStateFlow<HealthReport?>(null)
    val health = _health.asStateFlow()
    private val _healthRunning = MutableStateFlow(false)
    val healthRunning = _healthRunning.asStateFlow()

    fun provider(): DnsProvider = prefs.value?.provider ?: Providers.CLOUDFLARE

    /** Saves the choice. It only decides which provider's Private DNS hostname Home shows; Android is never changed. */
    fun selectProvider(p: DnsProvider) = viewModelScope.launch { settings.selectProvider(p) }

    fun selectProfile(profile: Profile) = viewModelScope.launch { settings.selectProfile(profile) }

    fun setTheme(t: ThemeMode) = viewModelScope.launch { settings.setTheme(t) }
    fun setRememberProfile(v: Boolean) = viewModelScope.launch { settings.setRememberProfile(v) }
    fun finishOnboarding(profile: Profile) = viewModelScope.launch {
        settings.selectProfile(profile)
        settings.setOnboarded()
    }

    /** Selects the fastest provider of the finished test (the UI also offers its hostname to copy). */
    fun useFastest() {
        val best = _speed.value.fastest?.provider ?: return
        selectProvider(best)
    }

    fun runSpeedTest() {
        if (_speed.value.running) return
        speedJob = viewModelScope.launch {
            _speed.value = SpeedState(running = true)
            for (p in Providers.all) {
                _speed.value = _speed.value.copy(testing = p.id)
                val r = SpeedTest.test(p)
                _speed.value = _speed.value.copy(results = _speed.value.results + (p.id to r))
            }
            _speed.value = _speed.value.copy(running = false, testing = null, finished = true)
            if (_speed.value.fastest != null) reviewEvent(getApplication(), "speed:" + (System.currentTimeMillis() / 86_400_000L))
        }
    }

    fun runHealth() {
        if (_healthRunning.value) return
        viewModelScope.launch {
            _healthRunning.value = true
            _health.value = runCatching { Health.run(getApplication(), provider()) }.getOrNull()
            _healthRunning.value = false
        }
    }
}
