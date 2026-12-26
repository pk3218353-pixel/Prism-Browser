package com.prade.prismbrowser.privacy

import com.prade.prismbrowser.model.BookmarkItem
import com.prade.prismbrowser.model.HistoryItem
import com.prade.prismbrowser.model.OmniboxSuggestion
import com.prade.prismbrowser.model.SpeedDialItem
import com.prade.prismbrowser.model.SuggestionSource
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Generates instant local suggestions (Bookmarks, History, Speed Dials, direct URL),
 * live instant answers (Dictionary via dictionaryapi.dev & Currency via Frankfurter),
 * plus live remote OpenSearch autocomplete from the selected search engine.
 */
object OmniboxSuggestionsProvider {

    private val DEFINE_REGEX = Regex("^(?:define|meaning)\\s+([a-zA-Z-]{2,32})$", RegexOption.IGNORE_CASE)
    private val CURRENCY_REGEX = Regex(
        "^(\\d+(?:\\.\\d+)?)\\s*([a-zA-Z]{3})\\s+(?:to|in)\\s+([a-zA-Z]{3})$",
        RegexOption.IGNORE_CASE,
    )

    data class CurrencyQuery(val amount: Double, val from: String, val to: String)

    fun matchDefineQuery(query: String): String? =
        DEFINE_REGEX.matchEntire(query.trim())?.groupValues?.get(1)?.lowercase()

    fun matchCurrencyQuery(query: String): CurrencyQuery? {
        val m = CURRENCY_REGEX.matchEntire(query.trim()) ?: return null
        val amount = m.groupValues[1].toDoubleOrNull() ?: return null
        val from = m.groupValues[2].uppercase(Locale.US)
        val to = m.groupValues[3].uppercase(Locale.US)
        if (from == to) return null
        return CurrencyQuery(amount, from, to)
    }

    fun localSuggestions(
        query: String,
        bookmarks: List<BookmarkItem>,
        history: List<HistoryItem>,
        speedDials: List<SpeedDialItem>,
        searchEngine: SearchEngine,
    ): List<OmniboxSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        val results = mutableListOf<OmniboxSuggestion>()
        val seenUrls = mutableSetOf<String>()

        if (UrlResolver.isLikelyUrl(trimmed)) {
            val resolved = UrlResolver.resolveInput(trimmed, searchEngine)
            results += OmniboxSuggestion(
                text = trimmed,
                subtitle = "Open $resolved",
                url = resolved,
                source = SuggestionSource.DIRECT_URL,
            )
            seenUrls += resolved
        }

        bookmarks.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.url.contains(trimmed, ignoreCase = true)
        }.take(3).forEach { bm ->
            if (seenUrls.add(bm.url)) {
                results += OmniboxSuggestion(
                    text = bm.title,
                    subtitle = bm.url,
                    url = bm.url,
                    source = SuggestionSource.BOOKMARK,
                )
            }
        }

        history.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.url.contains(trimmed, ignoreCase = true)
        }.take(3).forEach { item ->
            if (seenUrls.add(item.url)) {
                results += OmniboxSuggestion(
                    text = item.title.ifBlank { item.url },
                    subtitle = item.url,
                    url = item.url,
                    source = SuggestionSource.HISTORY,
                )
            }
        }

        speedDials.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.url.contains(trimmed, ignoreCase = true)
        }.take(2).forEach { sd ->
            if (seenUrls.add(sd.url)) {
                results += OmniboxSuggestion(
                    text = sd.title,
                    subtitle = sd.url,
                    url = sd.url,
                    source = SuggestionSource.SPEED_DIAL,
                )
            }
        }

        return results
    }

    suspend fun fetchRemoteSuggestions(
        query: String,
        searchEngine: SearchEngine,
    ): List<OmniboxSuggestion> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()

        val instantDeferred = async { fetchInstantAnswer(trimmed, searchEngine) }
        val openSearchDeferred = async { fetchOpenSearch(trimmed, searchEngine) }

        val instant = instantDeferred.await()
        val remote = openSearchDeferred.await()
        listOfNotNull(instant) + remote
    }

    private fun fetchInstantAnswer(query: String, searchEngine: SearchEngine): OmniboxSuggestion? {
        matchCurrencyQuery(query)?.let { cq ->
            val url = "https://api.frankfurter.dev/v1/latest?base=${cq.from}&symbols=${cq.to}"
            val raw = httpGet(url) ?: return null
            return parseCurrencyJson(raw, cq, searchEngine)
        }

        matchDefineQuery(query)?.let { word ->
            val encoded = URLEncoder.encode(word, StandardCharsets.UTF_8.name())
            val url = "https://api.dictionaryapi.dev/api/v2/entries/en/$encoded"
            val raw = httpGet(url) ?: return null
            return parseDictionaryJson(raw, searchEngine)
        }

        return null
    }

    private fun fetchOpenSearch(query: String, searchEngine: SearchEngine): List<OmniboxSuggestion> {
        val body = httpGet(searchEngine.buildSuggestUrl(query)) ?: return emptyList()
        return parseOpenSearchSuggestions(body, searchEngine)
    }

    private fun httpGet(endpoint: String): String? {
        return runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 2500
                readTimeout = 2500
                setRequestProperty("User-Agent", "PrismBrowser/1.2")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    fun parseCurrencyJson(
        rawJson: String,
        query: CurrencyQuery,
        searchEngine: SearchEngine,
    ): OmniboxSuggestion? {
        return runCatching {
            val root = JSONObject(rawJson)
            val rate = root.getJSONObject("rates").getDouble(query.to)
            val converted = query.amount * rate
            val date = root.optString("date", "")
            val formattedAmount = if (query.amount % 1.0 == 0.0) {
                String.format(Locale.US, "%.0f", query.amount)
            } else {
                String.format(Locale.US, "%.2f", query.amount)
            }
            val formattedResult = String.format(Locale.US, "%,.2f", converted)
            OmniboxSuggestion(
                text = "$formattedAmount ${query.from} = $formattedResult ${query.to}",
                subtitle = if (date.isNotBlank()) "Frankfurter Exchange • $date" else "Frankfurter Exchange",
                url = searchEngine.buildSearchUrl("${query.amount} ${query.from} to ${query.to}"),
                source = SuggestionSource.INSTANT_ANSWER,
            )
        }.getOrNull()
    }

    fun parseDictionaryJson(
        rawJson: String,
        searchEngine: SearchEngine,
    ): OmniboxSuggestion? {
        return runCatching {
            val arr = JSONArray(rawJson)
            if (arr.length() == 0) return null
            val first = arr.getJSONObject(0)
            val word = first.getString("word")
            val phonetic = first.optString("phonetic", "")
            val firstMeaning = first.optJSONArray("meanings")?.optJSONObject(0) ?: return null
            val pos = firstMeaning.optString("partOfSpeech", "")
            val definition = firstMeaning.optJSONArray("definitions")
                ?.optJSONObject(0)
                ?.optString("definition")
                ?.takeIf { it.isNotBlank() }
                ?: return null

            val header = buildString {
                append(word)
                if (phonetic.isNotBlank()) append(" ($phonetic)")
                if (pos.isNotBlank()) append(" • $pos")
            }
            OmniboxSuggestion(
                text = header,
                subtitle = definition,
                url = searchEngine.buildSearchUrl("define $word"),
                source = SuggestionSource.INSTANT_ANSWER,
            )
        }.getOrNull()
    }

    /**
     * Parses OpenSearch JSON format: ["query", ["suggestion1", "suggestion2", ...]]
     */
    fun parseOpenSearchSuggestions(
        rawJson: String,
        searchEngine: SearchEngine,
    ): List<OmniboxSuggestion> {
        return runCatching {
            val root = JSONArray(rawJson)
            if (root.length() < 2) return emptyList()
            val array = root.optJSONArray(1) ?: return emptyList()
            buildList {
                for (i in 0 until array.length().coerceAtMost(6)) {
                    val phrase = array.optString(i).trim()
                    if (phrase.isNotEmpty()) {
                        add(
                            OmniboxSuggestion(
                                text = phrase,
                                subtitle = "Search ${searchEngine.displayName}",
                                url = searchEngine.buildSearchUrl(phrase),
                                source = SuggestionSource.SEARCH_ENGINE,
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
