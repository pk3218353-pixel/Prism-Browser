package com.prade.prismbrowser.data

import android.util.Xml
import com.prade.prismbrowser.model.NewsArticle
import com.prade.prismbrowser.model.NewsCategory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

object NewsRepository {

    suspend fun fetchHeadlines(category: NewsCategory): Result<List<NewsArticle>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (feedUrl, sourceName) = when (category) {
                    NewsCategory.TOP -> "https://feeds.bbci.co.uk/news/world/rss.xml" to "BBC World"
                    NewsCategory.TECH -> "https://feeds.bbci.co.uk/news/technology/rss.xml" to "BBC Tech"
                    NewsCategory.SCIENCE -> "https://feeds.bbci.co.uk/news/science_and_environment/rss.xml" to "BBC Science"
                }

                val xmlText = fetchText(feedUrl)
                parseRssFeed(xmlText, sourceName, category).take(10)
            }
        }

    private fun fetchText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 6000
            setRequestProperty("User-Agent", "PrismBrowser/1.0")
        }
        return try {
            if (conn.responseCode !in 200..299) {
                error("News HTTP ${conn.responseCode}")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun parseRssFeed(
        xmlText: String,
        sourceName: String,
        category: NewsCategory,
    ): List<NewsArticle> {
        val articles = mutableListOf<NewsArticle>()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            setInput(StringReader(xmlText))
        }

        var inItem = false
        var title = ""
        var link = ""
        var pubDate = ""
        var imageUrl = ""
        var currentTag = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.lowercase()
                    if (currentTag == "item") {
                        inItem = true
                        title = ""
                        link = ""
                        pubDate = ""
                        imageUrl = ""
                    } else if (inItem && imageUrl.isEmpty() &&
                        (currentTag == "media:thumbnail" ||
                            currentTag == "thumbnail" ||
                            currentTag == "media:content" ||
                            currentTag == "enclosure")
                    ) {
                        val candidate = parser.getAttributeValue(null, "url").orEmpty().trim()
                        if (candidate.startsWith("http")) {
                            imageUrl = candidate
                        }
                    }
                }

                XmlPullParser.TEXT -> {
                    if (inItem) {
                        val text = parser.text.orEmpty().trim()
                        if (text.isNotEmpty()) {
                            when (currentTag) {
                                "title" -> title += text
                                "link" -> link += text
                                "pubdate" -> pubDate += text
                            }
                        }
                    }
                }

                XmlPullParser.END_TAG -> {
                    if (parser.name.equals("item", ignoreCase = true) && inItem) {
                        if (title.isNotBlank() && link.startsWith("http")) {
                            articles += NewsArticle(
                                id = link,
                                title = title.trim(),
                                source = sourceName,
                                url = link.trim(),
                                category = category,
                                publishedLabel = pubDate.take(16).trim(),
                                imageUrl = imageUrl,
                            )
                        }
                        inItem = false
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return articles
    }
}
