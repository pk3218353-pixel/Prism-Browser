package com.prade.prismbrowser.data

import com.prade.prismbrowser.model.PublicIpInfo
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Checks visible public IP, location, and ISP using GeoJS (Auth: No, HTTPS),
 * with an ipify fallback. When Tor is active, routes the lookup through Tor's SOCKS5
 * proxy so the returned IP reflects the actual Tor exit node.
 */
object IpCheckRepository {

    suspend fun fetchPublicIp(socksProxyPort: Int? = null): Result<PublicIpInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val geoJson = fetchText("https://get.geojs.io/v1/ip/geo.json", socksProxyPort)
                parseGeoJsJson(geoJson)
            }.recoverCatching {
                val ipifyJson = fetchText("https://api.ipify.org?format=json", socksProxyPort)
                val ip = JSONObject(ipifyJson).getString("ip")
                PublicIpInfo(ip = ip)
            }
        }

    fun parseGeoJsJson(rawJson: String): PublicIpInfo {
        val obj = JSONObject(rawJson)
        return PublicIpInfo(
            ip = obj.getString("ip"),
            city = obj.optString("city", ""),
            country = obj.optString("country", ""),
            isp = obj.optString("organization_name", ""),
        )
    }

    private fun fetchText(url: String, socksProxyPort: Int?): String {
        val parsedUrl = URL(url)
        val conn = if (socksProxyPort != null && socksProxyPort > 0) {
            val proxy = Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", socksProxyPort))
            parsedUrl.openConnection(proxy) as HttpURLConnection
        } else {
            parsedUrl.openConnection() as HttpURLConnection
        }.apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "PrismBrowser/1.3")
        }
        return try {
            if (conn.responseCode !in 200..299) {
                error("IP check HTTP ${conn.responseCode}")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
