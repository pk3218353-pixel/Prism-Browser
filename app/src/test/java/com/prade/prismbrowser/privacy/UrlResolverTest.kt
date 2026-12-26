package com.prade.prismbrowser.privacy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlResolverTest {

    @Test
    fun `when domain is entered without scheme then resolves to https`() {
        val result = UrlResolver.resolveInput("example.com/docs", SearchEngine.DUCKDUCKGO)
        assertEquals("https://example.com/docs", result)
    }

    @Test
    fun `when localhost is entered then keeps http without forcing https`() {
        val result = UrlResolver.resolveInput(
            "localhost:8080/status",
            SearchEngine.DUCKDUCKGO,
            upgradeHttpToHttps = true,
        )
        assertEquals("http://localhost:8080/status", result)
    }

    @Test
    fun `when plain query is entered then builds search engine url`() {
        val result = UrlResolver.resolveInput("jetpack compose glass", SearchEngine.DUCKDUCKGO)
        assertEquals("https://duckduckgo.com/?q=jetpack+compose+glass", result)
    }

    @Test
    fun `when http url is upgraded then converts remote host to https`() {
        val result = UrlResolver.resolveInput(
            "http://example.org/news",
            SearchEngine.DUCKDUCKGO,
            upgradeHttpToHttps = true,
        )
        assertEquals("https://example.org/news", result)
    }

    @Test
    fun `extractHost returns lowercase host without port`() {
        assertEquals("sub.example.com", UrlResolver.extractHost("https://Sub.Example.com:8443/path"))
        assertNull(UrlResolver.extractHost("not-a-url"))
    }
}
