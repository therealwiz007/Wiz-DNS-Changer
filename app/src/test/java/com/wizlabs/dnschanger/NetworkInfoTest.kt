package com.wizlabs.dnschanger

import com.wizlabs.dnschanger.dns.NetworkInfo
import com.wizlabs.dnschanger.dns.PrivateDnsMode
import com.wizlabs.dnschanger.vpn.NetType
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
}
