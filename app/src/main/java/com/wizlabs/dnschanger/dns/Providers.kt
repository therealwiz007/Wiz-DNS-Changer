package com.wizlabs.dnschanger.dns

import androidx.annotation.StringRes
import com.wizlabs.dnschanger.R

/** What a provider is for. Shown as a small pill on each card. */
enum class Purpose(@StringRes val label: Int) {
    GENERAL(R.string.purpose_general),
    SECURITY(R.string.purpose_security),
    FILTERING(R.string.purpose_filtering),
    FAMILY(R.string.purpose_family),
}

/**
 * One built-in encrypted DNS provider. Endpoints were checked live on 2026-11-16 (RFC 8484 POST,
 * HTTP 200, HTTP/2). Bootstrap IPs are used only when the hostname can't be resolved on the
 * underlying network; TLS still verifies the certificate against [dohHost], so a wrong IP fails
 * safely instead of leaking queries.
 */
data class DnsProvider(
    val id: String,
    val name: String,
    val purpose: Purpose,
    @StringRes val description: Int,
    val dohUrl: String,
    /** Hostname for Android Private DNS (DNS-over-TLS, port 853). */
    val dotHost: String,
    val bootstrap: List<String>,
    val privacyUrl: String,
    /** Other hostnames of the same provider that Android Private DNS may show. */
    val dotAliases: List<String> = emptyList(),
) {
    val dohHost: String get() = dohUrl.substringAfter("://").substringBefore('/')
}

/** The five built-in providers. */
object Providers {
    val CLOUDFLARE = DnsProvider(
        id = "cloudflare", name = "Cloudflare", purpose = Purpose.GENERAL,
        description = R.string.desc_cloudflare,
        dohUrl = "https://cloudflare-dns.com/dns-query", dotHost = "one.one.one.one",
        dotAliases = listOf("1dot1dot1dot1.cloudflare-dns.com", "cloudflare-dns.com"),
        bootstrap = listOf("1.1.1.1", "1.0.0.1", "2606:4700:4700::1111", "2606:4700:4700::1001"),
        privacyUrl = "https://developers.cloudflare.com/1.1.1.1/privacy/public-dns-resolver/",
    )
    val GOOGLE = DnsProvider(
        id = "google", name = "Google DNS", purpose = Purpose.GENERAL,
        description = R.string.desc_google,
        dohUrl = "https://dns.google/dns-query", dotHost = "dns.google",
        bootstrap = listOf("8.8.8.8", "8.8.4.4", "2001:4860:4860::8888", "2001:4860:4860::8844"),
        privacyUrl = "https://developers.google.com/speed/public-dns/privacy",
    )
    val QUAD9 = DnsProvider(
        id = "quad9", name = "Quad9", purpose = Purpose.SECURITY,
        description = R.string.desc_quad9,
        dohUrl = "https://dns.quad9.net/dns-query", dotHost = "dns.quad9.net",
        bootstrap = listOf("9.9.9.9", "149.112.112.112", "2620:fe::fe", "2620:fe::9"),
        privacyUrl = "https://quad9.net/privacy/policy/",
    )
    val ADGUARD = DnsProvider(
        id = "adguard", name = "AdGuard DNS", purpose = Purpose.FILTERING,
        description = R.string.desc_adguard,
        dohUrl = "https://dns.adguard-dns.com/dns-query", dotHost = "dns.adguard-dns.com",
        bootstrap = listOf("94.140.14.14", "94.140.15.15", "2a10:50c0::ad1:ff", "2a10:50c0::ad2:ff"),
        privacyUrl = "https://adguard-dns.io/en/privacy.html",
    )
    val CLEANBROWSING = DnsProvider(
        id = "cleanbrowsing", name = "CleanBrowsing", purpose = Purpose.FAMILY,
        description = R.string.desc_cleanbrowsing,
        dohUrl = "https://doh.cleanbrowsing.org/doh/family-filter/", dotHost = "family-filter-dns.cleanbrowsing.org",
        bootstrap = listOf("185.228.168.168", "185.228.168.10", "2a0d:2a00:1::", "2a0d:2a00:2::"),
        privacyUrl = "https://cleanbrowsing.org/privacy",
    )

    val all: List<DnsProvider> = listOf(CLOUDFLARE, GOOGLE, QUAD9, ADGUARD, CLEANBROWSING)

    fun byId(id: String?): DnsProvider = all.firstOrNull { it.id == id } ?: CLOUDFLARE

    /** The built-in provider whose Private DNS hostname is [host] (case-insensitive, trailing dot ignored), or null. */
    fun matchHost(host: String?): DnsProvider? {
        val h = host?.trim()?.trimEnd('.')?.lowercase().orEmpty()
        if (h.isEmpty()) return null
        return all.firstOrNull { it.dotHost.equals(h, ignoreCase = true) || it.dotAliases.any { a -> a.equals(h, ignoreCase = true) } }
    }
}

/** Usage profiles: shortcuts that pick one of the five providers. They only pick a built-in provider. */
enum class Profile(@StringRes val title: Int, @StringRes val blurb: Int, val provider: DnsProvider) {
    STANDARD(R.string.profile_standard, R.string.profile_standard_blurb, Providers.CLOUDFLARE),
    SECURITY(R.string.profile_security, R.string.profile_security_blurb, Providers.QUAD9),
    FILTERING(R.string.profile_filtering, R.string.profile_filtering_blurb, Providers.ADGUARD),
    FAMILY(R.string.profile_family, R.string.profile_family_blurb, Providers.CLEANBROWSING);

    companion object {
        fun byName(name: String?) = entries.firstOrNull { it.name == name }
        fun forProvider(p: DnsProvider) = entries.firstOrNull { it.provider.id == p.id }
    }
}
