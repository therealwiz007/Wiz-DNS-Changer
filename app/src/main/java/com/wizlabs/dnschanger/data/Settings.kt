package com.wizlabs.dnschanger.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wizlabs.dnschanger.dns.DnsProvider
import com.wizlabs.dnschanger.dns.Profile
import com.wizlabs.dnschanger.dns.Providers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** User settings. Never holds DNS queries, domains or history. */
data class AppSettings(
    val provider: DnsProvider = Providers.CLOUDFLARE,
    val profile: Profile? = Profile.STANDARD,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val autoConnect: Boolean = false,
    val rememberProfile: Boolean = true,
    val onboarded: Boolean = false,
    /** The user's last explicit choice (connect or disconnect); lets a system restart resume the session. */
    val wantConnected: Boolean = false,
)

private val Context.store by preferencesDataStore(name = "wiz_dns_settings")

class Settings(context: Context) {
    private val ds = context.applicationContext.store

    private object K {
        val provider = stringPreferencesKey("provider")
        val profile = stringPreferencesKey("profile")
        val theme = stringPreferencesKey("theme")
        val autoConnect = booleanPreferencesKey("auto_connect")
        val rememberProfile = booleanPreferencesKey("remember_profile")
        val onboarded = booleanPreferencesKey("onboarded")
        val wantConnected = booleanPreferencesKey("want_connected")
    }

    val flow: Flow<AppSettings> = ds.data.map(::read)

    suspend fun current(): AppSettings = flow.first()

    private fun read(p: Preferences): AppSettings {
        val remember = p[K.rememberProfile] ?: true
        val provider = Providers.byId(p[K.provider])
        return AppSettings(
            provider = provider,
            profile = if (remember) Profile.byName(p[K.profile]) ?: Profile.forProvider(provider).takeIf { p[K.profile] == null } else null,
            theme = runCatching { ThemeMode.valueOf(p[K.theme] ?: "") }.getOrDefault(ThemeMode.SYSTEM),
            autoConnect = p[K.autoConnect] ?: false,
            rememberProfile = remember,
            onboarded = p[K.onboarded] ?: false,
            wantConnected = p[K.wantConnected] ?: false,
        )
    }

    /** Picking a provider directly clears the profile unless that provider is the profile's own. */
    suspend fun selectProvider(p: DnsProvider) = ds.edit {
        it[K.provider] = p.id
        val current = Profile.byName(it[K.profile])
        if (current?.provider?.id != p.id) it[K.profile] = ""
    }

    suspend fun selectProfile(profile: Profile) = ds.edit {
        it[K.provider] = profile.provider.id
        it[K.profile] = profile.name
    }

    suspend fun setTheme(t: ThemeMode) = ds.edit { it[K.theme] = t.name }
    suspend fun setAutoConnect(v: Boolean) = ds.edit { it[K.autoConnect] = v }
    suspend fun setRememberProfile(v: Boolean) = ds.edit { it[K.rememberProfile] = v; if (!v) it[K.profile] = "" }
    suspend fun setOnboarded() = ds.edit { it[K.onboarded] = true }
    suspend fun setWantConnected(v: Boolean) = ds.edit { it[K.wantConnected] = v }

    companion object {
        @Volatile private var instance: Settings? = null
        fun get(context: Context): Settings = instance ?: synchronized(this) {
            instance ?: Settings(context).also { instance = it }
        }
    }
}
