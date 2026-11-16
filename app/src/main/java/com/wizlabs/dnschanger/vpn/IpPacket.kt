package com.wizlabs.dnschanger.vpn

/**
 * A UDP datagram read from the tunnel. Only IPv4/IPv6 + UDP is parsed: the VPN routes nothing but
 * the virtual DNS server addresses into the tunnel, so anything else is dropped.
 */
class UdpPacket(
    val ipv6: Boolean,
    val src: ByteArray,
    val dst: ByteArray,
    val srcPort: Int,
    val dstPort: Int,
    val payload: ByteArray,
)

object IpPacket {
    private const val UDP = 17
    private const val IPV4_HEADER = 20
    private const val IPV6_HEADER = 40

    private fun u16(b: ByteArray, at: Int) = ((b[at].toInt() and 0xFF) shl 8) or (b[at + 1].toInt() and 0xFF)

    /** Parses [len] bytes of [buf] as an IP packet carrying UDP; null for anything else or malformed input. */
    fun parseUdp(buf: ByteArray, len: Int): UdpPacket? {
        if (len < 1) return null
        return when ((buf[0].toInt() and 0xF0) ushr 4) {
            4 -> parse4(buf, len)
            6 -> parse6(buf, len)
            else -> null
        }
    }

    private fun parse4(b: ByteArray, len: Int): UdpPacket? {
        if (len < IPV4_HEADER + 8) return null
        val ihl = (b[0].toInt() and 0x0F) * 4
        if (ihl < IPV4_HEADER || len < ihl + 8) return null
        if (b[9].toInt() and 0xFF != UDP) return null
        val total = u16(b, 2).coerceAtMost(len)
        // Fragments (MF set or non-zero offset) are never DNS queries from the system resolver.
        if (u16(b, 6) and 0x3FFF != 0) return null
        val udpLen = u16(b, ihl + 4)
        if (udpLen < 8 || ihl + udpLen > total) return null
        return UdpPacket(
            ipv6 = false,
            src = b.copyOfRange(12, 16), dst = b.copyOfRange(16, 20),
            srcPort = u16(b, ihl), dstPort = u16(b, ihl + 2),
            payload = b.copyOfRange(ihl + 8, ihl + udpLen),
        )
    }

    private fun parse6(b: ByteArray, len: Int): UdpPacket? {
        if (len < IPV6_HEADER + 8) return null
        // Extension headers are not expected on resolver traffic; only a direct UDP next-header is accepted.
        if (b[6].toInt() and 0xFF != UDP) return null
        val payloadLen = u16(b, 4)
        if (IPV6_HEADER + payloadLen > len) return null
        val udpLen = u16(b, IPV6_HEADER + 4)
        if (udpLen < 8 || udpLen > payloadLen) return null
        return UdpPacket(
            ipv6 = true,
            src = b.copyOfRange(8, 24), dst = b.copyOfRange(24, 40),
            srcPort = u16(b, IPV6_HEADER), dstPort = u16(b, IPV6_HEADER + 2),
            payload = b.copyOfRange(IPV6_HEADER + 8, IPV6_HEADER + udpLen),
        )
    }

    /** Builds the reply packet for [request]: addresses and ports swapped, [payload] as UDP data, checksums set. */
    fun buildReply(request: UdpPacket, payload: ByteArray): ByteArray =
        if (request.ipv6) build6(request.dst, request.src, request.dstPort, request.srcPort, payload)
        else build4(request.dst, request.src, request.dstPort, request.srcPort, payload)

    fun build4(src: ByteArray, dst: ByteArray, srcPort: Int, dstPort: Int, payload: ByteArray): ByteArray {
        val udpLen = 8 + payload.size
        val total = IPV4_HEADER + udpLen
        val p = ByteArray(total)
        p[0] = 0x45; p[2] = (total ushr 8).toByte(); p[3] = total.toByte()
        p[6] = 0x40 // DF
        p[8] = 64; p[9] = UDP.toByte()
        src.copyInto(p, 12); dst.copyInto(p, 16)
        val ipSum = checksum(p, 0, IPV4_HEADER, 0)
        p[10] = (ipSum ushr 8).toByte(); p[11] = ipSum.toByte()
        writeUdp(p, IPV4_HEADER, srcPort, dstPort, payload)
        var pseudo = sumWords(src, 0, 4) + sumWords(dst, 0, 4) + UDP + udpLen
        setUdpChecksum(p, IPV4_HEADER, udpLen, pseudo)
        return p
    }

    fun build6(src: ByteArray, dst: ByteArray, srcPort: Int, dstPort: Int, payload: ByteArray): ByteArray {
        val udpLen = 8 + payload.size
        val p = ByteArray(IPV6_HEADER + udpLen)
        p[0] = 0x60
        p[4] = (udpLen ushr 8).toByte(); p[5] = udpLen.toByte()
        p[6] = UDP.toByte(); p[7] = 64
        src.copyInto(p, 8); dst.copyInto(p, 24)
        writeUdp(p, IPV6_HEADER, srcPort, dstPort, payload)
        val pseudo = sumWords(src, 0, 16) + sumWords(dst, 0, 16) + UDP + udpLen
        setUdpChecksum(p, IPV6_HEADER, udpLen, pseudo)
        return p
    }

    private fun writeUdp(p: ByteArray, at: Int, srcPort: Int, dstPort: Int, payload: ByteArray) {
        val len = 8 + payload.size
        p[at] = (srcPort ushr 8).toByte(); p[at + 1] = srcPort.toByte()
        p[at + 2] = (dstPort ushr 8).toByte(); p[at + 3] = dstPort.toByte()
        p[at + 4] = (len ushr 8).toByte(); p[at + 5] = len.toByte()
        payload.copyInto(p, at + 8)
    }

    private fun setUdpChecksum(p: ByteArray, at: Int, udpLen: Int, pseudo: Long) {
        var sum = checksum(p, at, udpLen, pseudo)
        if (sum == 0) sum = 0xFFFF // 0 means "no checksum" in UDP; required for IPv6
        p[at + 6] = (sum ushr 8).toByte(); p[at + 7] = sum.toByte()
    }

    private fun sumWords(b: ByteArray, from: Int, len: Int): Long {
        var s = 0L
        var i = from
        while (i + 1 < from + len) { s += u16(b, i); i += 2 }
        if (i < from + len) s += (b[i].toInt() and 0xFF) shl 8
        return s
    }

    /** RFC 1071 one's-complement checksum of [len] bytes at [from], plus [initial] (pseudo-header). */
    fun checksum(b: ByteArray, from: Int, len: Int, initial: Long): Int {
        var s = initial + sumWords(b, from, len)
        while (s ushr 16 != 0L) s = (s and 0xFFFF) + (s ushr 16)
        return (s.inv() and 0xFFFF).toInt()
    }
}
