package com.prade.prismbrowser.vpn

import com.prade.prismbrowser.model.DohProvider
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DnsPacketCodecTest {

    @Test
    fun `parseIpv4UdpDns extracts domain and builds valid NXDOMAIN reply`() {
        // Minimal DNS query for "ads.doubleclick.net"
        val dns = byteArrayOf(
            0x12, 0x34, 0x01, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            3, 'a'.code.toByte(), 'd'.code.toByte(), 's'.code.toByte(),
            11, 'd'.code.toByte(), 'o'.code.toByte(), 'u'.code.toByte(), 'b'.code.toByte(), 'l'.code.toByte(),
            'e'.code.toByte(), 'c'.code.toByte(), 'l'.code.toByte(), 'i'.code.toByte(), 'c'.code.toByte(), 'k'.code.toByte(),
            3, 'n'.code.toByte(), 'e'.code.toByte(), 't'.code.toByte(),
            0, 0x00, 0x01, 0x00, 0x01,
        )

        val totalLen = 20 + 8 + dns.size
        val buf = ByteBuffer.allocate(totalLen)
        buf.put(0x45.toByte())
        buf.put(0x00.toByte())
        buf.putShort(totalLen.toShort())
        buf.putShort(1)
        buf.putShort(0x4000)
        buf.put(64)
        buf.put(17) // UDP
        buf.putShort(0)
        buf.put(byteArrayOf(10, 111, 222.toByte(), 1))
        buf.put(byteArrayOf(10, 111, 222.toByte(), 2))
        buf.putShort(51234.toShort())
        buf.putShort(53.toShort())
        buf.putShort((8 + dns.size).toShort())
        buf.putShort(0)
        buf.put(dns)

        val packet = buf.array()
        val parsed = DnsPacketCodec.parseIpv4UdpDns(packet, packet.size)
        assertNotNull(parsed)
        assertEquals("ads.doubleclick.net", parsed?.queryDomain)

        val nx = DnsPacketCodec.buildNxDomainDnsResponse(parsed!!.dnsPayload)
        assertEquals(0x83.toByte(), nx[3]) // RA=1, RCODE=3 (NXDOMAIN)

        val replyIp = DnsPacketCodec.wrapDnsReplyAsIpv4Udp(parsed, nx)
        assertEquals(totalLen, replyIp.size)
        assertEquals(10.toByte(), replyIp[16]) // Dst IP swapped back to 10.111.222.1
    }

    @Test
    fun `doh providers use ip literal endpoints to avoid vpn dns deadlock`() {
        DohProvider.entries.forEach { provider ->
            assertTrue(
                "Expected IP literal endpoint for ${provider.name}, got ${provider.endpoint}",
                provider.endpoint.startsWith("https://${provider.dnsIp}/"),
            )
        }
    }
}
