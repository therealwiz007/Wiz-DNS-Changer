package com.wizlabs.dnschanger

import com.wizlabs.dnschanger.dns.DnsWire
import com.wizlabs.dnschanger.dns.DohClient
import com.wizlabs.dnschanger.dns.DohException
import com.wizlabs.dnschanger.dns.DnsError
import com.wizlabs.dnschanger.dns.Profile
import com.wizlabs.dnschanger.dns.Providers
import com.wizlabs.dnschanger.dns.SpeedTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.net.InetAddress

/** Real network: every built-in provider answers an RFC 8484 query with a valid response. */
class ProvidersLiveTest {
    @Test fun exactlyFiveProvidersAndProfilesUseThem() {
        assertEquals(5, Providers.all.size)
        assertEquals(5, Providers.all.map { it.id }.toSet().size)
        Profile.entries.forEach { assertTrue(Providers.all.contains(it.provider)) }
        Providers.all.forEach { assertTrue(it.dohUrl.startsWith("https://")) }
    }

    @Test fun everyProviderResolvesOverDoh() = runBlocking {
        for (p in Providers.all) {
            val client = DohClient(p)
            try {
                val q = DnsWire.buildQuery(0x4242, "example.com", DnsWire.TYPE_A)
                val r = client.query(q)
                assertEquals("${p.name} id restored", 0x4242, DnsWire.id(r))
                assertTrue("${p.name} valid", DnsWire.isValidResponseFor(q, r))
                assertEquals("${p.name} rcode", DnsWire.RCODE_NOERROR, DnsWire.rcode(r))
                assertTrue("${p.name} has answers", DnsWire.answerCount(r) > 0)
            } finally { client.close() }
        }
    }

    @Test fun bootstrapIpsWorkWhenHostnameLookupFails() = runBlocking {
        // Resolver that always fails: the client must fall back to the provider's bootstrap IPs,
        // and TLS must still verify the certificate for the provider hostname.
        for (p in Providers.all) {
            val client = DohClient(p, resolve = { emptyList() })
            try {
                val r = client.query(DnsWire.buildQuery(7, "wikipedia.org", DnsWire.TYPE_A))
                assertTrue("${p.name} via bootstrap", DnsWire.isResponse(r))
            } finally { client.close() }
        }
    }

    @Test fun wrongIpFailsTlsInsteadOfLeaking() = runBlocking {
        // Point Cloudflare's hostname at Google's IP: certificate check must fail. No plaintext fallback.
        val client = DohClient(Providers.CLOUDFLARE, resolve = { listOf(InetAddress.getByName("8.8.8.8")) })
        try {
            client.query(DnsWire.buildQuery(9, "example.com", DnsWire.TYPE_A))
            fail("expected TLS failure")
        } catch (e: DohException) {
            assertEquals(DnsError.TLS_FAILED, e.kind)
        } finally { client.close() }
    }

    @Test fun speedTestMeasuresRealLatency() = runBlocking {
        val r = SpeedTest.test(Providers.GOOGLE)
        assertTrue("answered ${r.ok}/${r.total}", r.available)
        assertTrue(r.medianMs!! in 1..5000)
        assertEquals(18, r.total)
    }

    @Test fun rankingPutsUnavailableLast() {
        val a = com.wizlabs.dnschanger.dns.SpeedResult(Providers.QUAD9, 40, 18, 18)
        val b = com.wizlabs.dnschanger.dns.SpeedResult(Providers.GOOGLE, null, 0, 18, DnsError.TIMEOUT)
        val c = com.wizlabs.dnschanger.dns.SpeedResult(Providers.CLOUDFLARE, 12, 18, 18)
        assertEquals(listOf(c, a, b), SpeedTest.rank(listOf(a, b, c)))
        assertEquals(15L, SpeedTest.median(listOf(10, 20)))
        assertEquals(20L, SpeedTest.median(listOf(30, 10, 20)))
    }
}
