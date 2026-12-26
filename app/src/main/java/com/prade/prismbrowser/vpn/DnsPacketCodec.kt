package com.prade.prismbrowser.vpn

import java.nio.ByteBuffer

/**
 * Minimal, pure-Kotlin IPv4 + UDP + DNS wire-format codec for Prism's Local DoH VPN.
 * Parses outgoing DNS queries from TUN packets and builds valid IPv4/UDP reply packets.
 */
object DnsPacketCodec {

    data class ParsedDnsPacket(
        val version: Int,
        val headerLengthBytes: Int,
        val protocol: Int,
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val dnsPayload: ByteArray,
        val queryDomain: String?,
    )

    fun parseIpv4UdpDns(packet: ByteArray, length: Int): ParsedDnsPacket? {
        if (length < 28) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return null

        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17) return null // UDP only

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)

        val srcPort = ((packet[ihl].toInt() and 0xFF) shl 8) or (packet[ihl + 1].toInt() and 0xFF)
        val dstPort = ((packet[ihl + 2].toInt() and 0xFF) shl 8) or (packet[ihl + 3].toInt() and 0xFF)
        if (dstPort != 53) return null

        val udpLength = ((packet[ihl + 4].toInt() and 0xFF) shl 8) or (packet[ihl + 5].toInt() and 0xFF)
        val dnsStart = ihl + 8
        val dnsEnd = (ihl + udpLength).coerceAtMost(length)
        if (dnsEnd <= dnsStart + 12) return null

        val dnsPayload = packet.copyOfRange(dnsStart, dnsEnd)
        val domain = extractDnsQueryDomain(dnsPayload)

        return ParsedDnsPacket(
            version = version,
            headerLengthBytes = ihl,
            protocol = protocol,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dnsPayload,
            queryDomain = domain,
        )
    }

    fun extractDnsQueryDomain(dns: ByteArray): String? {
        if (dns.size < 13) return null
        var idx = 12
        val labels = mutableListOf<String>()
        while (idx < dns.size) {
            val len = dns[idx].toInt() and 0xFF
            idx++
            if (len == 0) break
            if ((len and 0xC0) != 0 || idx + len > dns.size) return null
            labels += String(dns, idx, len, Charsets.US_ASCII)
            idx += len
        }
        return if (labels.isEmpty()) null else labels.joinToString(".").lowercase()
    }

    /**
     * Synthesizes a minimal DNS NXDOMAIN (RCODE=3) response for blocked tracker domains.
     */
    fun buildNxDomainDnsResponse(queryDns: ByteArray): ByteArray {
        if (queryDns.size < 12) return queryDns
        val reply = queryDns.copyOf()
        // QR = 1 (Response), preserve RD (bit 0 of byte 2), set RA=1, RCODE=3 (NXDOMAIN)
        reply[2] = ((queryDns[2].toInt() and 0x01) or 0x81).toByte()
        reply[3] = 0x83.toByte()
        // Zero ANCOUNT, NSCOUNT, ARCOUNT
        reply[6] = 0
        reply[7] = 0
        reply[8] = 0
        reply[9] = 0
        reply[10] = 0
        reply[11] = 0
        return reply
    }

    fun wrapDnsReplyAsIpv4Udp(request: ParsedDnsPacket, dnsReply: ByteArray): ByteArray {
        val ipHeaderLen = 20
        val udpHeaderLen = 8
        val totalLen = ipHeaderLen + udpHeaderLen + dnsReply.size
        val buffer = ByteBuffer.allocate(totalLen)

        // IPv4 Header
        buffer.put(0x45.toByte()) // Version 4, IHL 5
        buffer.put(0x00.toByte()) // DSCP / ECN
        buffer.putShort(totalLen.toShort())
        buffer.putShort(0x0000.toShort()) // Identification
        buffer.putShort(0x4000.toShort()) // Don't fragment
        buffer.put(64.toByte()) // TTL
        buffer.put(17.toByte()) // UDP
        buffer.putShort(0.toShort()) // Checksum placeholder
        buffer.put(request.dstIp) // Swap src/dst
        buffer.put(request.srcIp)

        // Compute IPv4 header checksum
        val bytes = buffer.array()
        val ipChecksum = computeChecksum(bytes, 0, ipHeaderLen)
        bytes[10] = (ipChecksum ushr 8).toByte()
        bytes[11] = (ipChecksum and 0xFF).toByte()

        // UDP Header (checksum 0 is valid for IPv4 UDP)
        buffer.position(ipHeaderLen)
        buffer.putShort(request.dstPort.toShort())
        buffer.putShort(request.srcPort.toShort())
        buffer.putShort((udpHeaderLen + dnsReply.size).toShort())
        buffer.putShort(0.toShort())
        buffer.put(dnsReply)

        return bytes
    }

    private fun computeChecksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        while (i < offset + length - 1) {
            val word = ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        if ((length and 1) != 0) {
            sum += (data[offset + length - 1].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return (sum.inv() and 0xFFFF).toInt()
    }
}
