package com.prade.prismbrowser.privacy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterListEngineTest {

    @Test
    fun `matchesAbpRule matches domain anchor and substring rules`() {
        assertTrue(
            FilterListEngine.matchesAbpRule(
                "||ads.example.com^",
                "https://sub.ads.example.com/banner.js",
                "sub.ads.example.com",
            ),
        )
        assertFalse(
            FilterListEngine.matchesAbpRule(
                "||ads.example.com^",
                "https://example.com/app.js",
                "example.com",
            ),
        )
        assertTrue(
            FilterListEngine.matchesAbpRule(
                "*/tracking-pixel.png",
                "https://cdn.site.org/assets/tracking-pixel.png",
                "cdn.site.org",
            ),
        )
    }

    @Test
    fun `matchCustomOrBuiltinRule catches third party pagead paths`() {
        val match = FilterListEngine.matchCustomOrBuiltinRule(
            fullUrl = "https://other.net/pagead/view?id=1",
            requestHost = "other.net",
            pageHost = "news.org",
            customRules = emptyList(),
        )
        assertNotNull(match)
    }
}
