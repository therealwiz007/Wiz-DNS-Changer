package com.wizlabs.dnschanger

import com.wizlabs.dnschanger.dns.DnsWire
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsWireTest {
    private val q = DnsWire.buildQuery(0x1234, "example.com", DnsWire.TYPE_A)

    /** Response to [q] with one A record (compressed name pointer to offset 12) plus an authority record. */
    private fun response(extra: Int = 0): ByteArray {
        val qEnd = DnsWire.questionEnd(q)
        val out = java.io.ByteArrayOutputStream()
        out.write(q, 0, qEnd)
        out.write(byteArrayOf(0xC0.toByte(), 12, 0, 1, 0, 1, 0, 0, 0, 60, 0, 4, 93, 184.toByte(), 215.toByte(), 14))
        // authority: NS-ish record with [extra] bytes of rdata
        out.write(byteArrayOf(0xC0.toByte(), 12, 0, 2, 0, 1, 0, 0, 0, 60, (extra ushr 8).toByte(), extra.toByte()))
        out.write(ByteArray(extra))
        val b = out.toByteArray()
        b[2] = 0x81.toByte(); b[3] = 0x80.toByte() // QR RD RA
        b[6] = 0; b[7] = 1; b[8] = 0; b[9] = 1; b[10] = 0; b[11] = 0
        return b
    }

    @Test fun buildsWellFormedQuery() {
        assertTrue(DnsWire.isPlainQuery(q))
        assertEquals(0x1234, DnsWire.id(q))
        assertEquals(4096, DnsWire.clientUdpSize(q))
        assertEquals(1, DnsWire.questionCount(q))
    }

    @Test fun validatesMatchingResponse() {
        val r = response()
        assertTrue(DnsWire.isValidResponseFor(q, r))
        // Different question -> rejected
        val other = DnsWire.buildQuery(0x1234, "example.org", DnsWire.TYPE_A)
        assertFalse(DnsWire.isValidResponseFor(other, r))
        // A query is not a response
        assertFalse(DnsWire.isValidResponseFor(q, q))
        // Truncated garbage is rejected
        assertFalse(DnsWire.isValidResponseFor(q, r.copyOf(r.size - 3)))
    }

    @Test fun questionMatchIsCaseInsensitive() {
        val upper = DnsWire.buildQuery(1, "EXAMPLE.com", DnsWire.TYPE_A)
        val r = response()
        assertTrue(DnsWire.sameQuestion(upper, r))
    }

    @Test fun idRoundTrip() {
        val zero = DnsWire.withId(q, 0)
        assertEquals(0, DnsWire.id(zero))
        assertArrayEquals(q, DnsWire.withId(zero, 0x1234))
    }

    @Test fun servfailKeepsQuestion() {
        val s = DnsWire.servfail(q)
        assertTrue(DnsWire.isResponse(s))
        assertEquals(DnsWire.RCODE_SERVFAIL, DnsWire.rcode(s))
        assertEquals(0x1234, DnsWire.id(s))
        assertTrue(DnsWire.sameQuestion(q, s))
        assertEquals(0, DnsWire.answerCount(s))
    }

    @Test fun fitDropsAuthorityFirst() {
        val big = response(extra = 900)
        val fitted = DnsWire.fitToSize(big, 512)
        assertTrue(fitted.size <= 512)
        assertEquals(1, DnsWire.answerCount(fitted))
        assertEquals(0, DnsWire.u16(fitted, 8))
        assertTrue(DnsWire.isValidResponseFor(q, fitted))
        assertEquals(0, fitted[2].toInt() and 0x02) // not truncated
    }

    @Test fun fitSetsTcWhenAnswersTooBig() {
        val r = response()
        val fitted = DnsWire.fitToSize(r, DnsWire.questionEnd(r) + 4)
        assertEquals(0x02, fitted[2].toInt() and 0x02)
        assertEquals(0, DnsWire.answerCount(fitted))
    }

    @Test fun smallResponseUntouched() {
        val r = response()
        assertArrayEquals(r, DnsWire.fitToSize(r, 4096))
    }

    @Test fun rejectsMalformedNames() {
        val bad = q.copyOf().also { it[12] = 0x80.toByte() } // invalid label type
        assertFalse(DnsWire.isPlainQuery(bad))
        val loop = q.copyOf(14).also { it[12] = 0xC0.toByte(); it[13] = 12; it[4] = 0; it[5] = 1 }
        assertEquals(-1, DnsWire.questionEnd(loop))
    }

    @Test fun noEdnsMeans512() {
        val noEdns = q.copyOf(DnsWire.questionEnd(q)).also { it[10] = 0; it[11] = 0 }
        assertEquals(512, DnsWire.clientUdpSize(noEdns))
    }
}
