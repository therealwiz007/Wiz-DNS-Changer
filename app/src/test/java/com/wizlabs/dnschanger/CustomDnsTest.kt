package com.wizlabs.dnschanger

import com.wizlabs.dnschanger.dns.CustomDns
import com.wizlabs.dnschanger.dns.Providers
import com.wizlabs.dnschanger.vpn.LatencyWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class CustomDnsTest {
    @Test fun acceptsHttpsAndAddsDefaultPath() {
        assertEquals("https://dns.example.com/dns-query", CustomDns.normalize("https://dns.example.com"))
        assertEquals("https://dns.example.com/dns-query", CustomDns.normalize("  dns.example.com/ "))
        assertEquals("https://dns.example.com/custom", CustomDns.normalize("https://DNS.Example.com:443/custom"))
        assertEquals("https://dns.example.com:8443/q", CustomDns.normalize("https://dns.example.com:8443/q"))
    }

    @Test fun rejectsPlaintextAndJunk() {
        assertNull(CustomDns.normalize("http://dns.example.com/dns-query"))
        assertNull(CustomDns.normalize("tls://dns.example.com"))
        assertNull(CustomDns.normalize(""))
        assertNull(CustomDns.normalize("https://"))
        assertNull(CustomDns.normalize("https://localhost/dns-query"))
        assertNull(CustomDns.normalize("https://user:pw@dns.example.com/"))
        assertNull(CustomDns.normalize("https://dns.example.com/dns-query?x=1"))
        assertNull(CustomDns.normalize("https://dns example.com"))
        assertNull(CustomDns.normalize("https://-bad-.example.com"))
        assertNull(CustomDns.normalize("https://" + "a".repeat(250) + ".com"))
    }

    @Test fun buildsProvider() {
        val p = CustomDns.provider("https://dns.example.com:8443/q")
        assertEquals(Providers.CUSTOM_ID, p.id)
        assertEquals("dns.example.com", p.dotHost)
        assertEquals("dns.example.com:8443", p.dohHost)
    }

    @Test fun byIdResolvesCustomOnlyWhenSaved() {
        val c = CustomDns.provider("https://dns.example.com/dns-query")
        assertSame(c, Providers.byId("custom", c))
        assertSame(Providers.CLOUDFLARE, Providers.byId("custom", null))
        assertSame(Providers.GOOGLE, Providers.byId("google", c))
        assertEquals(6, Providers.withCustom(c).size)
        assertEquals(5, Providers.withCustom(null).size)
    }

    @Test fun latencyWindowRecentIsOldestFirst() {
        val w = LatencyWindow(size = 4)
        assertEquals(emptyList<Int>(), w.recent(3))
        listOf(10L, 20L, 30L).forEach(w::add)
        assertEquals(listOf(10, 20, 30), w.recent(5))
        listOf(40L, 50L).forEach(w::add) // wraps: window now 20,30,40,50
        assertEquals(listOf(30, 40, 50), w.recent(3))
        assertEquals(listOf(20, 30, 40, 50), w.recent(10))
    }
}
