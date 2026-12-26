package com.prade.prismbrowser.privacy

import com.prade.prismbrowser.model.TrackerCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TrackerBlocklistTest {

    @Test
    fun `when third party analytics subdomain is requested then matches tracker`() {
        val match = TrackerBlocklist.matchTracker("ssl.google-analytics.com", "example.com")
        assertNotNull(match)
        assertEquals("google-analytics.com", match?.matchedDomain)
        assertEquals(TrackerCategory.ANALYTICS, match?.category)
    }

    @Test
    fun `when request is first party then does not block`() {
        val match = TrackerBlocklist.matchTracker("cdn.doubleclick.net", "doubleclick.net")
        assertNull(match)
    }

    @Test
    fun `when benign third party cdn is requested then does not block`() {
        val match = TrackerBlocklist.matchTracker("cdn.jsdelivr.net", "example.com")
        assertNull(match)
    }
}
