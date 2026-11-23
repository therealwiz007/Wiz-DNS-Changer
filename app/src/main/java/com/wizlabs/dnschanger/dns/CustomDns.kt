package com.wizlabs.dnschanger.dns

import com.wizlabs.dnschanger.R
import java.net.URI

/**
 * The user's own DNS-over-HTTPS provider (one slot, id "custom"). Only `https://` endpoints are
 * accepted and a live query must succeed before it is saved, so there is never a plaintext
 * fallback and a typo can never cut the phone off.
 */
object CustomDns {
    const val MAX_URL = 200

    /** Returns the normalized URL (`https://host[:port]/path`, default path `/dns-query`) or null if unusable. */
    fun normalize(input: String): String? {
        val raw = input.trim()
        if (raw.isEmpty() || raw.length > MAX_URL || raw.any { it.isWhitespace() || it.isISOControl() }) return null
        val withScheme = if (raw.contains("://")) raw else "https://$raw"
        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        if (!"https".equals(uri.scheme, ignoreCase = true)) return null
        if (uri.userInfo != null || uri.rawQuery != null || uri.rawFragment != null) return null
        val host = uri.host?.lowercase() ?: return null
        if (!validHost(host)) return null
        val path = uri.rawPath.takeUnless { it.isNullOrEmpty() || it == "/" } ?: "/dns-query"
        val port = if (uri.port == -1 || uri.port == 443) "" else ":${uri.port}"
        val hostText = if (host.contains(':')) "[$host]" else host
        return "https://$hostText$port$path"
    }

    private fun validHost(host: String): Boolean {
        if (host.contains(':')) return true // IPv6 literal, already parsed by URI
        if (host.length > 253 || host == "localhost") return false
        val labels = host.split('.')
        if (labels.size < 2) return false
        return labels.all { it.isNotEmpty() && it.length <= 63 && !it.startsWith('-') && !it.endsWith('-') && it.all { c -> c.isLetterOrDigit() || c == '-' } }
    }

    /** Builds the provider for an already-normalized [url]. Its hostname is also the Private DNS hostname. */
    fun provider(url: String): DnsProvider {
        val host = url.substringAfter("://").substringBefore('/').substringBefore(':').removePrefix("[").removeSuffix("]")
        return DnsProvider(
            id = Providers.CUSTOM_ID, name = host, purpose = Purpose.GENERAL,
            description = R.string.desc_custom, dohUrl = url, dotHost = host,
            bootstrap = emptyList(), privacyUrl = "",
        )
    }

    /** Live test: a real DoH round trip to the endpoint. Null on success, else the reason. */
    suspend fun test(url: String): DnsError? {
        val client = DohClient(provider(url))
        return try {
            kotlinx.coroutines.withTimeoutOrNull(6000) {
                client.query(DnsWire.buildQuery((1..0xFFFF).random(), "example.com", DnsWire.TYPE_A))
            } ?: return DnsError.TIMEOUT
            null
        } catch (e: DohException) {
            e.kind
        } finally {
            client.close()
        }
    }
}
