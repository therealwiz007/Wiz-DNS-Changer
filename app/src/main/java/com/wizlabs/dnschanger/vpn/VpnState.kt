package com.wizlabs.dnschanger.vpn

import com.wizlabs.dnschanger.dns.DnsError
import com.wizlabs.dnschanger.dns.DnsProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Phase { DISCONNECTED, CONNECTING, CONNECTED, RECONNECTING, FAILED, PAUSED }

enum class NetType(@androidx.annotation.StringRes val label: Int) {
    WIFI(com.wizlabs.dnschanger.R.string.net_wifi), MOBILE(com.wizlabs.dnschanger.R.string.net_mobile),
    ETHERNET(com.wizlabs.dnschanger.R.string.net_ethernet), OTHER(com.wizlabs.dnschanger.R.string.net_other),
    NONE(com.wizlabs.dnschanger.R.string.net_none),
}

/**
 * The single source of truth for the tunnel, written only by [DnsVpnService]. Everything here is
 * in memory: no domain names are ever kept, only counts and timings.
 *
 * [tunnelUp] can be true while [phase] is FAILED: protection is on but the provider is not
 * answering, and the UI offers Disconnect or another provider.
 */
data class VpnStatus(
    val phase: Phase = Phase.DISCONNECTED,
    val provider: DnsProvider? = null,
    val tunnelUp: Boolean = false,
    /** SystemClock.elapsedRealtime() when the session connected (monotonic). 0 when not connected. */
    val connectedSince: Long = 0,
    val error: DnsError? = null,
    val net: NetType = NetType.NONE,
    /** Real resolver test after connecting (ms), null until measured. */
    val testLatencyMs: Long? = null,
    /** Median of the last answered upstream queries (ms). */
    val medianLatencyMs: Long? = null,
    val answered: Long = 0,
    val failed: Long = 0,
    /** True while Android Private DNS with a hostname is on: it bypasses any VPN's DNS. */
    val privateDnsOverride: Boolean = false,
    /** Latency (ms) of the most recent answered queries, oldest first. Numbers only: never a domain. */
    val recentMs: List<Int> = emptyList(),
    /** SystemClock.elapsedRealtime() when a pause ends. Only meaningful in [Phase.PAUSED]. */
    val pausedUntil: Long = 0,
    /** False under Always-on VPN with "Block connections without VPN": pausing would cut the phone off. */
    val pauseAllowed: Boolean = false,
)

object VpnState {
    private val _status = MutableStateFlow(VpnStatus())
    val status: StateFlow<VpnStatus> = _status.asStateFlow()

    internal fun set(transform: (VpnStatus) -> VpnStatus) = _status.update(transform)
}

/** Rolling latency window: no allocation per query, median on demand. */
internal class LatencyWindow(private val size: Int = 31) {
    private val ring = LongArray(size)
    private var count = 0
    private var next = 0

    @Synchronized fun add(ms: Long) {
        ring[next] = ms; next = (next + 1) % size; if (count < size) count++
    }

    @Synchronized fun median(): Long? {
        if (count == 0) return null
        val copy = ring.copyOf(count).also { it.sort() }
        return copy[count / 2]
    }

    /** Newest [n] values, oldest first. */
    @Synchronized fun recent(n: Int): List<Int> {
        val take = minOf(n, count)
        return List(take) { i -> ring[((next - take + i) % size + size) % size].toInt() }
    }

    @Synchronized fun clear() { count = 0; next = 0 }
}
