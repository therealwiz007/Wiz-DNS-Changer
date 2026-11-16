package com.wizlabs.dnschanger

import com.wizlabs.dnschanger.vpn.IpPacket
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.InetAddress

class IpPacketTest {
    private val client4 = InetAddress.getByName("10.111.222.1").address
    private val dns4 = InetAddress.getByName("10.111.222.2").address
    private val client6 = InetAddress.getByName("fd77:697a:646e::1").address
    private val dns6 = InetAddress.getByName("fd77:697a:646e::2").address
    private val payload = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13)

    @Test fun ipv4RoundTrip() {
        val pkt = IpPacket.build4(client4, dns4, 40000, 53, payload)
        val parsed = assertNotNull(IpPacket.parseUdp(pkt, pkt.size)).let { IpPacket.parseUdp(pkt, pkt.size)!! }
        assertEquals(false, parsed.ipv6)
        assertEquals(40000, parsed.srcPort); assertEquals(53, parsed.dstPort)
        assertArrayEquals(dns4, parsed.dst); assertArrayEquals(payload, parsed.payload)
        // Header checksum verifies to zero.
        assertEquals(0, IpPacket.checksum(pkt, 0, 20, 0))
    }

    @Test fun ipv4UdpChecksumValid() {
        val pkt = IpPacket.build4(client4, dns4, 40000, 53, payload)
        val udpLen = pkt.size - 20
        var pseudo = 0L
        for (i in 0 until 4 step 2) { pseudo += ((client4[i].toInt() and 0xFF) shl 8) or (client4[i + 1].toInt() and 0xFF); pseudo += ((dns4[i].toInt() and 0xFF) shl 8) or (dns4[i + 1].toInt() and 0xFF) }
        pseudo += 17 + udpLen
        assertEquals(0, IpPacket.checksum(pkt, 20, udpLen, pseudo))
    }

    @Test fun replySwapsAddresses() {
        val raw = IpPacket.build4(client4, dns4, 40000, 53, payload)
        val req = IpPacket.parseUdp(raw, raw.size)!!
        val out = IpPacket.buildReply(req, payload)
        val reply = IpPacket.parseUdp(out, out.size)!!
        assertArrayEquals(dns4, reply.src); assertArrayEquals(client4, reply.dst)
        assertEquals(53, reply.srcPort); assertEquals(40000, reply.dstPort)
    }

    @Test fun ipv6RoundTripAndChecksum() {
        val pkt = IpPacket.build6(client6, dns6, 51000, 53, payload)
        val parsed = IpPacket.parseUdp(pkt, pkt.size)!!
        assertEquals(true, parsed.ipv6)
        assertArrayEquals(payload, parsed.payload)
        assertArrayEquals(dns6, parsed.dst)
        val udpLen = pkt.size - 40
        var pseudo = 0L
        for (i in 0 until 16 step 2) {
            pseudo += ((client6[i].toInt() and 0xFF) shl 8) or (client6[i + 1].toInt() and 0xFF)
            pseudo += ((dns6[i].toInt() and 0xFF) shl 8) or (dns6[i + 1].toInt() and 0xFF)
        }
        pseudo += 17 + udpLen
        assertEquals(0, IpPacket.checksum(pkt, 40, udpLen, pseudo))
    }

    @Test fun rejectsNonUdpAndFragments() {
        val tcp = IpPacket.build4(client4, dns4, 1, 53, payload).also { it[9] = 6 }
        assertNull(IpPacket.parseUdp(tcp, tcp.size))
        val frag = IpPacket.build4(client4, dns4, 1, 53, payload).also { it[6] = 0x20 } // MF
        assertNull(IpPacket.parseUdp(frag, frag.size))
        assertNull(IpPacket.parseUdp(ByteArray(10), 10))
        val v6tcp = IpPacket.build6(client6, dns6, 1, 53, payload).also { it[6] = 6 }
        assertNull(IpPacket.parseUdp(v6tcp, v6tcp.size))
    }

    @Test fun rejectsLengthLies() {
        val pkt = IpPacket.build4(client4, dns4, 1, 53, payload)
        assertNull(IpPacket.parseUdp(pkt, 25)) // shorter than UDP length
    }
}
