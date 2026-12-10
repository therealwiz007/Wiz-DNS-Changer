package com.wizlabs.dnschanger.dns

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.annotation.StringRes
import com.wizlabs.dnschanger.R
import java.net.Inet6Address
import java.net.InetAddress

enum class NetType(@StringRes val label: Int) {
    WIFI(R.string.net_wifi), MOBILE(R.string.net_mobile), ETHERNET(R.string.net_ethernet),
    OTHER(R.string.net_other), NONE(R.string.net_none),
}

/** UNAVAILABLE: Android 8 and older have no Private DNS setting to read (it arrived in Android 9, API 28). */
enum class PrivateDnsMode { OFF, AUTO, HOSTNAME, UNAVAILABLE }

/** What the Network card shows. Read only from ConnectivityManager on this device; nothing is sent anywhere. No SSID. */
data class NetworkSnapshot(
    val transport: NetType = NetType.NONE,
    val ipv6: Boolean = false,
    val privateDns: PrivateDnsMode = PrivateDnsMode.OFF,
    val privateDnsHost: String? = null,
)

/** Pure mapping rules (unit-tested) plus the one place that reads the system. */
object NetworkInfo {
    fun transportOf(wifi: Boolean, cellular: Boolean, ethernet: Boolean): NetType = when {
        ethernet -> NetType.ETHERNET
        wifi -> NetType.WIFI
        cellular -> NetType.MOBILE
        else -> NetType.OTHER
    }

    /** Private DNS mode from LinkProperties values (API 28+). */
    fun privateDnsMode(active: Boolean, serverName: String?): PrivateDnsMode = when {
        !active -> PrivateDnsMode.OFF
        serverName.isNullOrBlank() -> PrivateDnsMode.AUTO
        else -> PrivateDnsMode.HOSTNAME
    }

    /** True for any IPv6 address that is not link-local, loopback or wildcard. */
    fun isUsableIpv6(a: InetAddress): Boolean =
        a is Inet6Address && !a.isLinkLocalAddress && !a.isLoopbackAddress && !a.isAnyLocalAddress && !a.isMulticastAddress

    @Suppress("DEPRECATION")
    fun read(context: Context): NetworkSnapshot {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return NetworkSnapshot()
        var best = -1
        var out = NetworkSnapshot(privateDns = if (Build.VERSION.SDK_INT >= 28) PrivateDnsMode.OFF else PrivateDnsMode.UNAVAILABLE)
        for (n in cm.allNetworks) {
            val c = cm.getNetworkCapabilities(n) ?: continue
            if (c.hasTransport(NetworkCapabilities.TRANSPORT_VPN) || !c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
            val t = transportOf(
                c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI), c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR),
                c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
            )
            val score = (if (c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) 10 else 0) +
                when (t) { NetType.ETHERNET -> 3; NetType.WIFI -> 2; NetType.MOBILE -> 1; else -> 0 }
            if (score <= best) continue
            best = score
            val lp = cm.getLinkProperties(n)
            val v6 = lp?.linkAddresses?.any { isUsableIpv6(it.address) } == true
            val mode = if (Build.VERSION.SDK_INT >= 28 && lp != null) privateDnsMode(lp.isPrivateDnsActive, lp.privateDnsServerName) else PrivateDnsMode.UNAVAILABLE
            out = NetworkSnapshot(t, v6, mode, if (Build.VERSION.SDK_INT >= 28) lp?.privateDnsServerName else null)
        }
        return out
    }
}
