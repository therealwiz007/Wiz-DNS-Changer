package com.wizlabs.dnschanger

import com.wizlabs.dnschanger.dns.NetworkInfo
import com.wizlabs.dnschanger.dns.PrivateDnsMode
import com.wizlabs.dnschanger.dns.NetType
import com.wizlabs.dnschanger.dns.Providers
import java.net.InetAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkInfoTest {
    @Test fun transport() {
        assertEquals(NetType.WIFI, NetworkInfo.transportOf(true, false, false))
        assertEquals(NetType.MOBILE, NetworkInfo.transportOf(false, true, false))
        assertEquals(NetType.ETHERNET, NetworkInfo.transportOf(true, false, true))
        assertEquals(NetType.OTHER, NetworkInfo.transportOf(false, false, false))
    }

    @Test fun privateDns() {
        assertEquals(PrivateDnsMode.OFF, NetworkInfo.privateDnsMode(false, null))
        assertEquals(PrivateDnsMode.OFF, NetworkInfo.privateDnsMode(false, "dns.google"))
        assertEquals(PrivateDnsMode.AUTO, NetworkInfo.privateDnsMode(true, null))
        assertEquals(PrivateDnsMode.AUTO, NetworkInfo.privateDnsMode(true, " "))
        assertEquals(PrivateDnsMode.HOSTNAME, NetworkInfo.privateDnsMode(true, "dns.google"))
    }

    @Test fun ipv6() {
        assertTrue(NetworkInfo.isUsableIpv6(InetAddress.getByName("2606:4700:4700::1111")))
        assertFalse(NetworkInfo.isUsableIpv6(InetAddress.getByName("fe80::1")))
        assertFalse(NetworkInfo.isUsableIpv6(InetAddress.getByName("::1")))
        assertFalse(NetworkInfo.isUsableIpv6(InetAddress.getByName("192.168.1.2")))
    }

    @Test fun matchesKnownProviderHostnames() {
        assertEquals(Providers.CLOUDFLARE, Providers.matchHost("one.one.one.one"))
        assertEquals(Providers.CLOUDFLARE, Providers.matchHost("1dot1dot1dot1.cloudflare-dns.com"))
        assertEquals(Providers.GOOGLE, Providers.matchHost("DNS.Google."))
        assertEquals(Providers.QUAD9, Providers.matchHost(" dns.quad9.net "))
        assertEquals(Providers.ADGUARD, Providers.matchHost("dns.adguard-dns.com"))
        assertEquals(Providers.CLEANBROWSING, Providers.matchHost("family-filter-dns.cleanbrowsing.org"))
        assertEquals(null, Providers.matchHost("dns.example.com"))
        assertEquals(null, Providers.matchHost(null))
        assertEquals(null, Providers.matchHost(""))
    }

    @Test fun everyProviderHasAHostnameThatMatchesItself() {
        Providers.all.forEach { assertEquals(it, Providers.matchHost(it.dotHost)) }
    }
}
