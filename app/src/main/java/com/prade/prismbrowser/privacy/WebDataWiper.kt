package com.prade.prismbrowser.privacy

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Performs an ephemeral "Fire Wipe" of WebView caches, cookies, storage, and history,
 * inspired by DuckDuckGo Android's WebViewDataManager.
 */
object WebDataWiper {

    suspend fun wipeAll(context: Context, activeWebViews: Collection<WebView>) {
        withContext(Dispatchers.Main) {
            activeWebViews.forEach { webView ->
                runCatching {
                    webView.stopLoading()
                    webView.clearCache(true)
                    webView.clearHistory()
                    webView.clearFormData()
                    webView.clearSslPreferences()
                }
            }
            runCatching { WebStorage.getInstance().deleteAllData() }
            runCatching {
                WebViewDatabase.getInstance(context).clearHttpAuthUsernamePassword()
            }
            runCatching {
                val cookieManager = CookieManager.getInstance()
                cookieManager.removeAllCookies(null)
                cookieManager.flush()
            }
        }
    }
}
