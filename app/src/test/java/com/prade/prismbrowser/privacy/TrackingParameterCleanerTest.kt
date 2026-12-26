package com.prade.prismbrowser.privacy

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackingParameterCleanerTest {

    @Test
    fun `when url has utm and fbclid parameters then strips them and preserves functional params`() {
        val result = TrackingParameterCleaner.clean(
            "https://example.com/article?id=42&utm_source=newsletter&fbclid=abc123&page=2#top",
        )
        assertEquals("https://example.com/article?id=42&page=2#top", result.cleanedUrl)
        assertEquals(2, result.strippedCount)
    }

    @Test
    fun `when url has only tracking parameters then removes query string cleanly`() {
        val result = TrackingParameterCleaner.clean(
            "https://example.com/video?gclid=xyz&si=token123",
        )
        assertEquals("https://example.com/video", result.cleanedUrl)
        assertEquals(2, result.strippedCount)
    }

    @Test
    fun `when url has no tracking parameters then returns unchanged`() {
        val input = "https://example.com/search?q=android+tv"
        val result = TrackingParameterCleaner.clean(input)
        assertEquals(input, result.cleanedUrl)
        assertEquals(0, result.strippedCount)
    }
}
