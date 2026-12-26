package com.prade.prismbrowser.vpn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WireGuardConfigHelperTest {

    private val sampleConf = """
        [Interface]
        PrivateKey = AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=
        Address = 10.66.66.2/32
        DNS = 94.140.14.14

        [Peer]
        PublicKey = BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB=
        Endpoint = 203.0.113.10:51820
        AllowedIPs = 0.0.0.0/0
    """.trimIndent()

    @Test
    fun `applySplitTunnelConfig injects IncludedApplications for browser only mode`() {
        val browserOnly = WireGuardTunnelManager.applySplitTunnelConfig(
            rawConfig = sampleConf,
            packageName = "com.prade.prismbrowser.debug",
            browserOnly = true,
        )
        assertTrue(browserOnly.contains("IncludedApplications = com.prade.prismbrowser.debug"))

        val wholeDevice = WireGuardTunnelManager.applySplitTunnelConfig(
            rawConfig = browserOnly,
            packageName = "com.prade.prismbrowser.debug",
            browserOnly = false,
        )
        assertFalse(wholeDevice.contains("IncludedApplications"))
    }

    @Test
    fun `isValidWireGuardConfig and extractEndpointHost parse standard config`() {
        assertTrue(WireGuardTunnelManager.isValidWireGuardConfig(sampleConf))
        assertEquals("203.0.113.10", WireGuardTunnelManager.extractEndpointHost(sampleConf))
        assertFalse(WireGuardTunnelManager.isValidWireGuardConfig("[Interface]\nPrivateKey=abc"))
    }
}
