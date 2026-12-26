package com.prade.prismbrowser.privacy

import com.prade.prismbrowser.model.BookmarkItem
import com.prade.prismbrowser.model.HistoryItem
import com.prade.prismbrowser.model.SpeedDialItem
import com.prade.prismbrowser.model.SuggestionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OmniboxSuggestionsProviderTest {

    @Test
    fun `localSuggestions prioritizes matching direct url, bookmarks, and history`() {
        val bookmarks = listOf(BookmarkItem("b1", "Android TV Docs", "https://developer.android.com/tv"))
        val history = listOf(HistoryItem("h1", "Android Releases", "https://source.android.com"))
        val dials = listOf(SpeedDialItem("s1", "GitHub", "https://github.com", "Code", 0xFF000000))

        val list = OmniboxSuggestionsProvider.localSuggestions(
            query = "android",
            bookmarks = bookmarks,
            history = history,
            speedDials = dials,
            searchEngine = SearchEngine.BING,
        )

        assertEquals(2, list.size)
        assertEquals(SuggestionSource.BOOKMARK, list[0].source)
        assertEquals(SuggestionSource.HISTORY, list[1].source)
    }

    @Test
    fun `parseOpenSearchSuggestions parses standard opensearch json array`() {
        val raw = """["compose",["compose tutorial","compose glassmorphism","compose android tv"]]"""
        val parsed = OmniboxSuggestionsProvider.parseOpenSearchSuggestions(raw, SearchEngine.GOOGLE)

        assertEquals(3, parsed.size)
        assertEquals("compose tutorial", parsed[0].text)
        assertEquals("https://www.google.com/search?q=compose+tutorial", parsed[0].url)
        assertEquals(SuggestionSource.SEARCH_ENGINE, parsed[0].source)
    }

    @Test
    fun `bing and ecosia search urls are formatted properly`() {
        assertEquals("https://www.bing.com/search?q=prism+browser", SearchEngine.BING.buildSearchUrl("prism browser"))
        assertEquals("https://www.ecosia.org/search?q=android+tv", SearchEngine.ECOSIA.buildSearchUrl("android tv"))
    }

    @Test
    fun `matchDefineQuery and parseDictionaryJson produce instant answer`() {
        assertEquals("ephemeral", OmniboxSuggestionsProvider.matchDefineQuery("define ephemeral"))
        assertNull(OmniboxSuggestionsProvider.matchDefineQuery("hello world"))

        val sample = """
            [
              {
                "word": "ephemeral",
                "phonetic": "/ɪˈfɛmərəl/",
                "meanings": [
                  {
                    "partOfSpeech": "adjective",
                    "definitions": [
                      { "definition": "Lasting for a very short time." }
                    ]
                  }
                ]
              }
            ]
        """.trimIndent()

        val answer = OmniboxSuggestionsProvider.parseDictionaryJson(sample, SearchEngine.DUCKDUCKGO)
        assertNotNull(answer)
        assertEquals("ephemeral (/ɪˈfɛmərəl/) • adjective", answer?.text)
        assertEquals("Lasting for a very short time.", answer?.subtitle)
        assertEquals(SuggestionSource.INSTANT_ANSWER, answer?.source)
    }

    @Test
    fun `matchCurrencyQuery and parseCurrencyJson compute converted amount`() {
        val cq = OmniboxSuggestionsProvider.matchCurrencyQuery("100 usd to inr")
        assertNotNull(cq)
        assertEquals("USD", cq?.from)
        assertEquals("INR", cq?.to)

        val sample = """{"base":"USD","date":"2026-12-23","rates":{"INR":85.5}}"""
        val answer = OmniboxSuggestionsProvider.parseCurrencyJson(sample, cq!!, SearchEngine.GOOGLE)
        assertNotNull(answer)
        assertEquals("100 USD = 8,550.00 INR", answer?.text)
        assertEquals("Frankfurter Exchange • 2026-12-23", answer?.subtitle)
        assertEquals(SuggestionSource.INSTANT_ANSWER, answer?.source)
    }
}
