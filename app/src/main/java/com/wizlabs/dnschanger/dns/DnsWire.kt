package com.wizlabs.dnschanger.dns

/**
 * Minimal DNS wire-format helpers (RFC 1035 / 6891). The speed test and health check send each query to the
 * provider unchanged, so only the header, the question and the section boundaries are parsed.
 */
object DnsWire {
    const val TYPE_A = 1
    const val TYPE_AAAA = 28
    private const val TYPE_OPT = 41
    const val RCODE_NOERROR = 0
    const val RCODE_SERVFAIL = 2
    const val RCODE_NXDOMAIN = 3
    private const val HEADER = 12

    fun u16(b: ByteArray, at: Int) = ((b[at].toInt() and 0xFF) shl 8) or (b[at + 1].toInt() and 0xFF)
    private fun put16(b: ByteArray, at: Int, v: Int) { b[at] = (v ushr 8).toByte(); b[at + 1] = v.toByte() }

    fun id(msg: ByteArray) = u16(msg, 0)
    fun withId(msg: ByteArray, id: Int): ByteArray = msg.copyOf().also { put16(it, 0, id) }
    fun isResponse(msg: ByteArray) = msg.size >= HEADER && (msg[2].toInt() and 0x80) != 0
    fun rcode(msg: ByteArray) = msg[3].toInt() and 0x0F
    fun questionCount(msg: ByteArray) = u16(msg, 4)
    fun answerCount(msg: ByteArray) = u16(msg, 6)

    /** A well-formed standard query: header present, QR=0, opcode 0, exactly one question. */
    fun isPlainQuery(msg: ByteArray): Boolean {
        if (msg.size < HEADER + 5 || isResponse(msg)) return false
        if ((msg[2].toInt() ushr 3) and 0x0F != 0) return false
        if (questionCount(msg) != 1) return false
        return skipName(msg, HEADER).let { it in 0..(msg.size - 4) }
    }

    /** Builds a recursive query for [name] (A or AAAA) with an EDNS0 OPT record (4096-byte UDP). */
    fun buildQuery(id: Int, name: String, type: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream(64)
        out.write(id ushr 8); out.write(id); out.write(0x01); out.write(0x00) // RD
        out.write(0); out.write(1); repeat(4) { out.write(0) }; out.write(0); out.write(1) // QD=1, AR=1
        for (label in name.trimEnd('.').split('.')) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            require(bytes.size in 1..63) { "bad label" }
            out.write(bytes.size); out.write(bytes)
        }
        out.write(0)
        out.write(type ushr 8); out.write(type); out.write(0); out.write(1) // class IN
        out.write(byteArrayOf(0, 0, TYPE_OPT.toByte(), 0x10, 0x00, 0, 0, 0, 0, 0, 0))
        return out.toByteArray()
    }

    /** Offset just past the name at [start], or -1 if malformed. Compression pointers end a name. */
    fun skipName(msg: ByteArray, start: Int): Int {
        var p = start
        var guard = 0
        while (p < msg.size && guard++ < 128) {
            val len = msg[p].toInt() and 0xFF
            when {
                len == 0 -> return p + 1
                len and 0xC0 == 0xC0 -> return if (p + 2 <= msg.size) p + 2 else -1
                len and 0xC0 != 0 -> return -1
                else -> p += len + 1
            }
        }
        return -1
    }

    /** Offset just past the question section (one question), or -1. */
    fun questionEnd(msg: ByteArray): Int {
        if (msg.size < HEADER) return -1
        val n = skipName(msg, HEADER)
        return if (n < 0 || n + 4 > msg.size) -1 else n + 4
    }

    /** Offset past [count] resource records starting at [start], or -1. */
    private fun skipRecords(msg: ByteArray, start: Int, count: Int): Int {
        var p = start
        repeat(count) {
            p = skipName(msg, p)
            if (p < 0 || p + 10 > msg.size) return -1
            val rdLen = u16(msg, p + 8)
            p += 10 + rdLen
            if (p > msg.size) return -1
        }
        return p
    }

    /** The question bytes (name + type + class), compared case-insensitively to match a response to its query. */
    fun sameQuestion(query: ByteArray, response: ByteArray): Boolean {
        val qe = questionEnd(query); val re = questionEnd(response)
        if (qe < 0 || re < 0 || qe != re || questionCount(response) != 1) return false
        for (i in HEADER until qe) {
            var a = query[i].toInt() and 0xFF; var b = response[i].toInt() and 0xFF
            if (a in 0x41..0x5A) a += 32
            if (b in 0x41..0x5A) b += 32
            if (a != b) return false
        }
        return true
    }

    /** A response from the provider is usable only if it is a response, to this exact question, and well-formed. */
    fun isValidResponseFor(query: ByteArray, response: ByteArray): Boolean {
        if (!isResponse(response) || !sameQuestion(query, response)) return false
        val an = u16(response, 6); val ns = u16(response, 8); val ar = u16(response, 10)
        return skipRecords(response, questionEnd(response), an + ns + ar) >= 0
    }

    /** UDP payload size the client advertised in its EDNS0 OPT record, or 512 without EDNS. */
    fun clientUdpSize(query: ByteArray): Int {
        val qe = questionEnd(query)
        if (qe < 0) return 512
        val an = u16(query, 6); val ns = u16(query, 8); val ar = u16(query, 10)
        var p = skipRecords(query, qe, an + ns)
        if (p < 0) return 512
        repeat(ar) {
            val n = skipName(query, p)
            if (n < 0 || n + 10 > query.size) return 512
            if (u16(query, n) == TYPE_OPT) return u16(query, n + 2).coerceIn(512, 65535)
            p = n + 10 + u16(query, n + 8)
        }
        return 512
    }

    /**
     * Makes [response] fit in [max] bytes for the UDP reply. First drops the authority and additional
     * sections (answers stay intact: compression pointers only point backwards). If the answers alone
     * are still too large, returns a header + question with the TC bit set, as RFC 1035 requires.
     */
    fun fitToSize(response: ByteArray, max: Int): ByteArray {
        if (response.size <= max) return response
        val qe = questionEnd(response)
        val ae = if (qe < 0) -1 else skipRecords(response, qe, answerCount(response))
        if (ae in 1..max) {
            return response.copyOf(ae).also { put16(it, 8, 0); put16(it, 10, 0) }
        }
        val end = if (qe in 1..max) qe else HEADER
        return response.copyOf(end).also {
            it[2] = (it[2].toInt() or 0x02).toByte() // TC
            if (end == HEADER) put16(it, 4, 0)
            put16(it, 6, 0); put16(it, 8, 0); put16(it, 10, 0)
        }
    }

    /** SERVFAIL answer to [query], sent when the provider can't be reached so apps fail fast instead of hanging. */
    fun servfail(query: ByteArray): ByteArray {
        val qe = questionEnd(query)
        val out = query.copyOf(if (qe > 0) qe else HEADER)
        out[2] = (0x80 or (query[2].toInt() and 0x01)).toByte() // QR + copy RD
        out[3] = (0x80 or RCODE_SERVFAIL).toByte() // RA + SERVFAIL
        if (qe <= 0) put16(out, 4, 0)
        put16(out, 6, 0); put16(out, 8, 0); put16(out, 10, 0)
        return out
    }
}
