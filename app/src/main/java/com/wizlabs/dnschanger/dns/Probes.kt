package com.wizlabs.dnschanger.dns

import android.content.Context
import android.net.ConnectivityManager
import android.net.DnsResolver
import android.net.NetworkCapabilities
import android.os.Build
import android.os.CancellationSignal
import com.wizlabs.dnschanger.vpn.NetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetAddress
import java.util.concurrent.Executors
import kotlin.coroutines.resume

/** One provider's measured result. [medianMs] is null when the provider was unavailable. */
data class SpeedResult(
    val provider: DnsProvider,
    val medianMs: Long?,
    val ok: Int,
    val total: Int,
    val error: DnsError? = null,
) {
    val available get() = medianMs != null
}

/**
 * Find Fastest DNS. Every number is a real DoH round trip:
 * one warm-up query per provider (TLS handshake, not counted), then 3 rounds over 5 popular
 * domains plus 1 random never-cached name per round. Ranking uses the median, so one slow
 * outlier doesn't decide the winner. A provider needs at least half its queries answered.
 */
object SpeedTest {
    private val DOMAINS = listOf("google.com", "youtube.com", "facebook.com", "wikipedia.org", "instagram.com")
    private const val ROUNDS = 3
    private const val PER_QUERY_TIMEOUT_MS = 3000L

    suspend fun test(provider: DnsProvider): SpeedResult = withContext(Dispatchers.IO) {
        val client = DohClient(provider)
        try {
            // Warm-up: opens the HTTPS connection. Its error, if any, is kept for the message.
            val warm = runCatching { withTimeoutOrNull(5000) { client.query(DnsWire.buildQuery(rid(), "example.com", DnsWire.TYPE_A)) } }
            var lastError: DnsError? = (warm.exceptionOrNull() as? DohException)?.kind ?: if (warm.getOrNull() == null) DnsError.TIMEOUT else null
            val times = ArrayList<Long>()
            var total = 0
            repeat(ROUNDS) { round ->
                val type = if (round == 1) DnsWire.TYPE_AAAA else DnsWire.TYPE_A
                val names = DOMAINS + "${randomLabel()}.wikipedia.org"
                for (name in names) {
                    total++
                    val start = now()
                    val ok = try {
                        withTimeoutOrNull(PER_QUERY_TIMEOUT_MS) { client.query(DnsWire.buildQuery(rid(), name, type)) } != null
                    } catch (e: DohException) {
                        lastError = e.kind; false
                    }
                    if (ok) times += now() - start else if (lastError == null) lastError = DnsError.TIMEOUT
                }
            }
            val usable = times.size * 2 >= total
            SpeedResult(provider, if (usable) median(times) else null, times.size, total, if (usable) null else lastError ?: DnsError.PROVIDER_UNAVAILABLE)
        } finally {
            client.close()
        }
    }

    /** Fastest first; unavailable providers last. */
    fun rank(results: List<SpeedResult>) = results.sortedWith(compareBy({ it.medianMs == null }, { it.medianMs ?: Long.MAX_VALUE }))

    fun median(values: List<Long>): Long? {
        if (values.isEmpty()) return null
        val s = values.sorted()
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }

    private fun rid() = (1..0xFFFF).random()
    private fun randomLabel() = "wiz" + (1..10).map { "abcdefghijklmnopqrstuvwxyz0123456789".random() }.joinToString("")
}

/** DNS Health: all values measured now, nothing estimated. */
data class HealthReport(
    val net: NetType,
    val internet: Boolean,
    /** Resolution through the phone's own DNS path (through Wiz DNS when connected). */
    val resolutionOk: Boolean,
    val resolutionMs: Long?,
    /** Direct encrypted query to the selected provider. */
    val resolverReachable: Boolean,
    val resolverMs: Long?,
    val resolverError: DnsError?,
    /** Hostname of Android Private DNS when it is in "hostname" mode (it overrides VPN DNS). */
    val privateDnsHost: String?,
)

object Health {
    suspend fun run(context: Context, provider: DnsProvider): HealthReport = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        var net = NetType.NONE
        var internet = false
        var privateHost: String? = null
        var bestScore = -1
        @Suppress("DEPRECATION")
        for (n in cm.allNetworks) {
            val c = cm.getNetworkCapabilities(n) ?: continue
            if (c.hasTransport(NetworkCapabilities.TRANSPORT_VPN) || !c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
            val validated = c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val t = when {
                c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetType.WIFI
                c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetType.MOBILE
                c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetType.ETHERNET
                else -> NetType.OTHER
            }
            // Same order Android prefers: validated first, then Ethernet > Wi-Fi > mobile.
            val score = (if (validated) 10 else 0) + when (t) { NetType.ETHERNET -> 3; NetType.WIFI -> 2; NetType.MOBILE -> 1; else -> 0 }
            if (score > bestScore) { bestScore = score; net = t }
            if (validated) internet = true
            if (Build.VERSION.SDK_INT >= 28) cm.getLinkProperties(n)?.let { lp ->
                if (lp.isPrivateDnsActive && lp.privateDnsServerName != null) privateHost = lp.privateDnsServerName
            }
        }

        val sys = systemLookup(cm)

        val client = DohClient(provider)
        // Warm-up opens the TLS connection; the timed query that follows is the resolver's answer time.
        runCatching { withTimeoutOrNull(6000) { client.query(DnsWire.buildQuery((1..0xFFFF).random(), "example.org", DnsWire.TYPE_A)) } }
        val start = now()
        val direct = try {
            withTimeoutOrNull(6000) { client.query(DnsWire.buildQuery((1..0xFFFF).random(), "example.com", DnsWire.TYPE_A)) }
                ?.let { Result.success(now() - start) } ?: Result.failure(DohException(DnsError.TIMEOUT))
        } catch (e: DohException) {
            Result.failure(e)
        } finally {
            client.close()
        }

        HealthReport(
            net = net, internet = internet,
            resolutionOk = sys != null, resolutionMs = sys,
            resolverReachable = direct.isSuccess, resolverMs = direct.getOrNull(),
            resolverError = (direct.exceptionOrNull() as? DohException)?.kind,
            privateDnsHost = privateHost,
        )
    }

    /** Time (ms) for a lookup through the system resolver, bypassing its cache on Android 10+. Null on failure. */
    private suspend fun systemLookup(cm: ConnectivityManager): Long? {
        val name = "www.wikipedia.org"
        val start = now()
        if (Build.VERSION.SDK_INT >= 29) {
            val network = cm.activeNetwork ?: return null
            val ok = withTimeoutOrNull(6000) {
                suspendCancellableCoroutine { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    val exec = Executors.newSingleThreadExecutor()
                    DnsResolver.getInstance().rawQuery(
                        network, name, DnsResolver.CLASS_IN, DnsResolver.TYPE_A, DnsResolver.FLAG_NO_CACHE_LOOKUP, exec, signal,
                        object : DnsResolver.Callback<ByteArray> {
                            override fun onAnswer(answer: ByteArray, rcode: Int) {
                                exec.shutdown()
                                if (cont.isActive) cont.resume(rcode == DnsWire.RCODE_NOERROR && answer.size >= 12 && DnsWire.answerCount(answer) > 0)
                            }

                            override fun onError(error: DnsResolver.DnsException) {
                                exec.shutdown()
                                if (cont.isActive) cont.resume(false)
                            }
                        },
                    )
                }
            } ?: false
            return if (ok) now() - start else null
        }
        return withTimeoutOrNull(6000) { runCatching { InetAddress.getAllByName(name) }.getOrNull() }
            ?.takeIf { it.isNotEmpty() }?.let { now() - start }
    }
}

/** Monotonic milliseconds (System.nanoTime), safe for measuring intervals and usable in JVM tests. */
private fun now(): Long = System.nanoTime() / 1_000_000
