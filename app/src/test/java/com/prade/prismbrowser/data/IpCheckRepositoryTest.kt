package com.prade.prismbrowser.data

import org.junit.Assert.assertEquals
import org.junit.Test

class IpCheckRepositoryTest {

    @Test
    fun `parseGeoJsJson extracts ip, city, country, and isp`() {
        val sample = """
            {
              "ip": "203.0.113.42",
              "country": "Germany",
              "city": "Frankfurt am Main",
              "organization_name": "Hetzner Online GmbH"
            }
        """.trimIndent()

        val info = IpCheckRepository.parseGeoJsJson(sample)
        assertEquals("203.0.113.42", info.ip)
        assertEquals("Frankfurt am Main", info.city)
        assertEquals("Germany", info.country)
        assertEquals("Hetzner Online GmbH", info.isp)
    }
}
