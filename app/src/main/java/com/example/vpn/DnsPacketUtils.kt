package com.example.vpn

/**
 * Bounds-checked IPv4 AND IPv6 UDP/DNS packet parser and synthetic response builder
 * (RFC 791, RFC 8200, RFC 1035). Supports 0.0.0.0 / :: sinkhole answers, NXDOMAIN, SERVFAIL,
 * and RFC 8484 wireformat query generation. Strictly RAM-only.
 */
object DnsPacketUtils {

    data class ParsedDnsPacket(
        val ipVersion: Int, // 4 or 6
        val ipHeaderLength: Int,
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val dnsPayload: ByteArray,
        val queryDomain: String,
        val queryType: Int,
        val questionEndOffset: Int,
    )

    fun parseUdpDnsQuery(packet: ByteArray, length: Int): ParsedDnsPacket? {
        if (length < 28) return null
        val version = (packet[0].toInt() and 0xF0) ushr 4
        return when (version) {
            4 -> parseIpv4UdpDnsQuery(packet, length)
            6 -> parseIpv6UdpDnsQuery(packet, length)
            else -> null
        }
    }

    fun parseIpv4UdpDnsQuery(packet: ByteArray, length: Int): ParsedDnsPacket? {
        if (length < 28) return null
        val version = (packet[0].toInt() and 0xF0) ushr 4
        if (version != 4) return null

        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8 + 12) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17) return null // UDP

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)

        val srcPort = readUInt16(packet, ihl)
        val dstPort = readUInt16(packet, ihl + 2)
        if (dstPort != 53) return null

        val udpLength = readUInt16(packet, ihl + 4)
        val dnsOffset = ihl + 8
        val dnsLength = (udpLength - 8).coerceAtMost(length - dnsOffset)
        if (dnsLength < 12) return null

        val dnsPayload = packet.copyOfRange(dnsOffset, dnsOffset + dnsLength)
        val parsed = parseDnsQuestion(dnsPayload) ?: return null

        return ParsedDnsPacket(
            ipVersion = 4,
            ipHeaderLength = ihl,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dnsPayload,
            queryDomain = parsed.domain,
            queryType = parsed.qType,
            questionEndOffset = parsed.questionEndOffset,
        )
    }

    fun parseIpv6UdpDnsQuery(packet: ByteArray, length: Int): ParsedDnsPacket? {
        if (length < 40 + 8 + 12) return null
        val version = (packet[0].toInt() and 0xF0) ushr 4
        if (version != 6) return null

        val nextHeader = packet[6].toInt() and 0xFF
        if (nextHeader != 17) return null // UDP (skip extension headers safely)

        val srcIp = packet.copyOfRange(8, 24)
        val dstIp = packet.copyOfRange(24, 40)

        val udpOffset = 40
        val srcPort = readUInt16(packet, udpOffset)
        val dstPort = readUInt16(packet, udpOffset + 2)
        if (dstPort != 53) return null

        val udpLength = readUInt16(packet, udpOffset + 4)
        val dnsOffset = udpOffset + 8
        val dnsLength = (udpLength - 8).coerceAtMost(length - dnsOffset)
        if (dnsLength < 12) return null

        val dnsPayload = packet.copyOfRange(dnsOffset, dnsOffset + dnsLength)
        val parsed = parseDnsQuestion(dnsPayload) ?: return null

        return ParsedDnsPacket(
            ipVersion = 6,
            ipHeaderLength = 40,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dnsPayload,
            queryDomain = parsed.domain,
            queryType = parsed.qType,
            questionEndOffset = parsed.questionEndOffset,
        )
    }

    data class QuestionInfo(
        val domain: String,
        val qType: Int,
        val questionEndOffset: Int,
    )

    fun parseDnsQuestion(dns: ByteArray): QuestionInfo? {
        if (dns.size < 12) return null
        val qdCount = readUInt16(dns, 4)
        if (qdCount < 1) return null

        val labels = mutableListOf<String>()
        var offset = 12
        var jumped = false
        var endOffset = 12
        var guard = 0

        while (offset < dns.size && guard < 128) {
            guard++
            val len = dns[offset].toInt() and 0xFF
            if (len == 0) {
                offset++
                if (!jumped) endOffset = offset
                break
            }
            if ((len and 0xC0) == 0xC0) {
                if (offset + 1 >= dns.size) return null
                if (!jumped) endOffset = offset + 2
                val ptr = ((len and 0x3F) shl 8) or (dns[offset + 1].toInt() and 0xFF)
                if (ptr >= dns.size) return null
                offset = ptr
                jumped = true
                continue
            }
            if (offset + 1 + len > dns.size) return null
            val label = String(dns, offset + 1, len, Charsets.US_ASCII)
            labels.add(label)
            offset += 1 + len
            if (!jumped) endOffset = offset
        }

        val qType = if (endOffset + 2 <= dns.size) readUInt16(dns, endOffset) else 1
        val questionEnd = (endOffset + 4).coerceAtMost(dns.size)
        val domain = labels.joinToString(".").lowercase()
        return if (domain.isNotEmpty()) QuestionInfo(domain, qType, questionEnd) else null
    }

    /**
     * Synthesizes a fast sinkhole DNS reply:
     * - A (1)    -> 0.0.0.0 (TTL 60s)
     * - AAAA (28)-> ::      (TTL 60s)
     * - Other    -> NXDOMAIN (RCODE=3)
     */
    fun buildSinkholeResponse(parsed: ParsedDnsPacket): ByteArray {
        val qEnd = parsed.questionEndOffset.coerceIn(12, parsed.dnsPayload.size)
        return when (parsed.queryType) {
            1 -> buildZeroAddressAnswer(parsed.dnsPayload, qEnd, type = 1, rdataLen = 4)
            28 -> buildZeroAddressAnswer(parsed.dnsPayload, qEnd, type = 28, rdataLen = 16)
            else -> buildNxDomainResponse(parsed.dnsPayload, qEnd)
        }
    }

    private fun buildZeroAddressAnswer(
        queryDns: ByteArray,
        questionEnd: Int,
        type: Int,
        rdataLen: Int,
    ): ByteArray {
        val answerLen = 12 + rdataLen // ptr(2) + type(2) + class(2) + ttl(4) + rdlen(2) + zeros
        val out = ByteArray(questionEnd + answerLen)
        System.arraycopy(queryDns, 0, out, 0, questionEnd)

        val rd = queryDns[2].toInt() and 0x01
        out[2] = (0x80 or rd).toByte() // QR=1, RD copied
        out[3] = 0x80.toByte()         // RA=1, RCODE=0 (NOERROR)
        out[4] = 0; out[5] = 1         // QDCOUNT=1
        out[6] = 0; out[7] = 1         // ANCOUNT=1
        out[8] = 0; out[9] = 0         // NSCOUNT=0
        out[10] = 0; out[11] = 0       // ARCOUNT=0

        var p = questionEnd
        out[p++] = 0xC0.toByte(); out[p++] = 0x0C.toByte() // Name pointer to offset 12
        writeUInt16(out, p, type); p += 2
        writeUInt16(out, p, 1); p += 2 // Class IN
        // TTL = 60 seconds
        out[p++] = 0; out[p++] = 0; out[p++] = 0; out[p++] = 60
        writeUInt16(out, p, rdataLen) // RDATA is already zero-initialized (0.0.0.0 / ::)
        return out
    }

    fun buildNxDomainResponse(queryDns: ByteArray, questionEnd: Int = queryDns.size): ByteArray {
        if (queryDns.size < 12) return queryDns.copyOf()
        val end = questionEnd.coerceIn(12, queryDns.size)
        val response = queryDns.copyOfRange(0, end)
        val rd = queryDns[2].toInt() and 0x01
        response[2] = (0x80 or rd).toByte()
        response[3] = 0x83.toByte() // RA=1, RCODE=3 (NXDOMAIN)
        response[4] = 0; response[5] = 1
        response[6] = 0; response[7] = 0
        response[8] = 0; response[9] = 0
        response[10] = 0; response[11] = 0
        return response
    }

    fun buildServFailResponse(queryDns: ByteArray, questionEnd: Int = queryDns.size): ByteArray {
        if (queryDns.size < 12) return queryDns.copyOf()
        val end = questionEnd.coerceIn(12, queryDns.size)
        val response = queryDns.copyOfRange(0, end)
        val rd = queryDns[2].toInt() and 0x01
        response[2] = (0x80 or rd).toByte()
        response[3] = 0x82.toByte() // RA=1, RCODE=2 (SERVFAIL)
        response[4] = 0; response[5] = 1
        response[6] = 0; response[7] = 0
        response[8] = 0; response[9] = 0
        response[10] = 0; response[11] = 0
        return response
    }

    /**
     * Extracts CNAME (Type 5) target hostnames from an upstream DNS answer packet
     * to detect and block first-party CNAME ad/tracker cloaking.
     */
    fun extractCnameTargets(dns: ByteArray): List<String> {
        if (dns.size < 12) return emptyList()
        val qdCount = readUInt16(dns, 4)
        val anCount = readUInt16(dns, 6)
        if (anCount == 0 || anCount > 32) return emptyList()

        var offset = 12
        repeat(qdCount) {
            offset = skipDnsName(dns, offset)
            if (offset < 0 || offset + 4 > dns.size) return emptyList()
            offset += 4
        }

        val cnames = mutableListOf<String>()
        repeat(anCount) {
            offset = skipDnsName(dns, offset)
            if (offset < 0 || offset + 10 > dns.size) return cnames
            val type = readUInt16(dns, offset)
            val rdLength = readUInt16(dns, offset + 8)
            val rdataOffset = offset + 10
            if (rdataOffset + rdLength > dns.size) return cnames
            if (type == 5 && rdLength > 0) {
                readDnsName(dns, rdataOffset)?.let { target ->
                    if (target.isNotEmpty()) cnames.add(target)
                }
            }
            offset = rdataOffset + rdLength
        }
        return cnames
    }

    /**
     * Returns true when an upstream filtering resolver (e.g. AdGuard DNS) returned
     * a sinkholed zero address (0.0.0.0 or ::) for an A/AAAA answer.
     */
    fun isZeroSinkholeAnswer(dns: ByteArray): Boolean {
        if (dns.size < 12) return false
        val qdCount = readUInt16(dns, 4)
        val anCount = readUInt16(dns, 6)
        if (anCount == 0 || anCount > 16) return false

        var offset = 12
        repeat(qdCount) {
            offset = skipDnsName(dns, offset)
            if (offset < 0 || offset + 4 > dns.size) return false
            offset += 4
        }

        repeat(anCount) {
            offset = skipDnsName(dns, offset)
            if (offset < 0 || offset + 10 > dns.size) return false
            val type = readUInt16(dns, offset)
            val rdLength = readUInt16(dns, offset + 8)
            val rdataOffset = offset + 10
            if (rdataOffset + rdLength > dns.size) return false
            if ((type == 1 && rdLength == 4) || (type == 28 && rdLength == 16)) {
                var allZero = true
                for (i in 0 until rdLength) {
                    if (dns[rdataOffset + i].toInt() != 0) {
                        allZero = false
                        break
                    }
                }
                if (allZero) return true
            }
            offset = rdataOffset + rdLength
        }
        return false
    }

    private fun skipDnsName(dns: ByteArray, start: Int): Int {
        var offset = start
        var guard = 0
        while (offset < dns.size && guard < 128) {
            guard++
            val len = dns[offset].toInt() and 0xFF
            if (len == 0) return offset + 1
            if ((len and 0xC0) == 0xC0) {
                return if (offset + 1 < dns.size) offset + 2 else -1
            }
            offset += 1 + len
        }
        return -1
    }

    private fun readDnsName(dns: ByteArray, start: Int): String? {
        val labels = mutableListOf<String>()
        var offset = start
        var guard = 0
        while (offset < dns.size && guard < 128) {
            guard++
            val len = dns[offset].toInt() and 0xFF
            if (len == 0) break
            if ((len and 0xC0) == 0xC0) {
                if (offset + 1 >= dns.size) return null
                val ptr = ((len and 0x3F) shl 8) or (dns[offset + 1].toInt() and 0xFF)
                if (ptr >= dns.size) return null
                offset = ptr
                continue
            }
            if (offset + 1 + len > dns.size) return null
            labels.add(String(dns, offset + 1, len, Charsets.US_ASCII))
            offset += 1 + len
        }
        return if (labels.isNotEmpty()) labels.joinToString(".").lowercase() else null
    }

    fun buildResponsePacket(original: ParsedDnsPacket, dnsResponse: ByteArray): ByteArray {
        return if (original.ipVersion == 6) {
            buildIpv6UdpResponsePacket(original, dnsResponse)
        } else {
            buildIpv4UdpResponsePacket(original, dnsResponse)
        }
    }

    fun buildIpv4UdpResponsePacket(
        original: ParsedDnsPacket,
        dnsResponse: ByteArray,
    ): ByteArray {
        val ipHeaderLen = 20
        val udpHeaderLen = 8
        val totalLen = ipHeaderLen + udpHeaderLen + dnsResponse.size
        val out = ByteArray(totalLen)

        out[0] = 0x45.toByte()
        out[1] = 0x00
        writeUInt16(out, 2, totalLen)
        writeUInt16(out, 4, 0)
        writeUInt16(out, 6, 0x4000)
        out[8] = 64.toByte()
        out[9] = 17.toByte()
        out[10] = 0; out[11] = 0
        System.arraycopy(original.dstIp, 0, out, 12, 4)
        System.arraycopy(original.srcIp, 0, out, 16, 4)
        val ipChecksum = computeChecksum(out, 0, ipHeaderLen)
        writeUInt16(out, 10, ipChecksum)

        val udpLen = udpHeaderLen + dnsResponse.size
        writeUInt16(out, ipHeaderLen, original.dstPort)
        writeUInt16(out, ipHeaderLen + 2, original.srcPort)
        writeUInt16(out, ipHeaderLen + 4, udpLen)
        writeUInt16(out, ipHeaderLen + 6, 0) // Optional for IPv4

        System.arraycopy(dnsResponse, 0, out, ipHeaderLen + udpHeaderLen, dnsResponse.size)
        return out
    }

    /**
     * Builds a valid RFC 8200 IPv6 + UDP response packet with mandatory pseudo-header checksum.
     */
    fun buildIpv6UdpResponsePacket(
        original: ParsedDnsPacket,
        dnsResponse: ByteArray,
    ): ByteArray {
        val ipHeaderLen = 40
        val udpHeaderLen = 8
        val udpLen = udpHeaderLen + dnsResponse.size
        val out = ByteArray(ipHeaderLen + udpLen)

        // IPv6 Header
        out[0] = 0x60.toByte() // Version 6
        out[1] = 0; out[2] = 0; out[3] = 0
        writeUInt16(out, 4, udpLen) // Payload length
        out[6] = 17.toByte() // Next header: UDP
        out[7] = 64.toByte() // Hop limit
        System.arraycopy(original.dstIp, 0, out, 8, 16)  // src = original dst
        System.arraycopy(original.srcIp, 0, out, 24, 16) // dst = original src

        // UDP Header
        writeUInt16(out, ipHeaderLen, original.dstPort)
        writeUInt16(out, ipHeaderLen + 2, original.srcPort)
        writeUInt16(out, ipHeaderLen + 4, udpLen)
        writeUInt16(out, ipHeaderLen + 6, 0)

        System.arraycopy(dnsResponse, 0, out, ipHeaderLen + udpHeaderLen, dnsResponse.size)

        // Mandatory IPv6 UDP checksum over pseudo-header + UDP segment
        var sum = 0
        sum = addBytesToSum(sum, out, 8, 32) // src(16) + dst(16)
        sum += udpLen
        sum += 17 // Next Header UDP
        sum = addBytesToSum(sum, out, ipHeaderLen, udpLen)
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        var checksum = sum.inv() and 0xFFFF
        if (checksum == 0) checksum = 0xFFFF
        writeUInt16(out, ipHeaderLen + 6, checksum)
        return out
    }

    /**
     * Generates a minimal RFC 1035 binary DNS A-record query for real RFC 8484 DoH latency probing.
     */
    fun buildSimpleQuery(domain: String = "example.com"): ByteArray {
        val labels = domain.trim().trimEnd('.').split('.').filter { it.isNotEmpty() }
        val qnameLen = labels.sumOf { 1 + it.length } + 1
        val out = ByteArray(12 + qnameLen + 4)
        out[0] = 0x1A; out[1] = 0x2B // Tx ID
        out[2] = 0x01; out[3] = 0x00 // RD=1
        out[4] = 0x00; out[5] = 0x01 // QDCOUNT=1
        var p = 12
        for (label in labels) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out[p++] = bytes.size.toByte()
            System.arraycopy(bytes, 0, out, p, bytes.size)
            p += bytes.size
        }
        out[p++] = 0 // Root terminator
        out[p++] = 0; out[p++] = 1 // QTYPE = A
        out[p++] = 0; out[p] = 1   // QCLASS = IN
        return out
    }

    private fun computeChecksum(buf: ByteArray, offset: Int, length: Int): Int {
        var sum = addBytesToSum(0, buf, offset, length)
        while ((sum ushr 16) != 0) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return sum.inv() and 0xFFFF
    }

    private fun addBytesToSum(initial: Int, buf: ByteArray, offset: Int, length: Int): Int {
        var sum = initial
        var i = offset
        val end = offset + length
        while (i < end) {
            val high = buf[i].toInt() and 0xFF
            val low = if (i + 1 < end) buf[i + 1].toInt() and 0xFF else 0
            sum += (high shl 8) or low
            i += 2
        }
        return sum
    }

    private fun readUInt16(buf: ByteArray, offset: Int): Int {
        return ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)
    }

    private fun writeUInt16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 1] = (value and 0xFF).toByte()
    }
}
