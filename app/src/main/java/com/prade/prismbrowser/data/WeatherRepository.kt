package com.prade.prismbrowser.data

import com.prade.prismbrowser.model.WeatherInfo
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object WeatherRepository {

    suspend fun fetchCurrentWeather(cityOverride: String = ""): Result<WeatherInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val citySegment = if (cityOverride.isNotBlank()) {
                    URLEncoder.encode(cityOverride.trim(), StandardCharsets.UTF_8.name())
                } else {
                    ""
                }
                val jsonText = fetchText("https://wttr.in/$citySegment?format=j1")
                parseWttrJson(jsonText, cityOverride)
            }.recoverCatching {
                fetchViaOpenMeteo(cityOverride)
            }
        }

    private fun fetchViaOpenMeteo(cityOverride: String): WeatherInfo {
        val (lat, lon, resolvedCity) = resolveCoordinates(cityOverride)
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m" +
            "&daily=temperature_2m_max,temperature_2m_min&timezone=auto"
        val jsonText = fetchText(url)
        return parseOpenMeteoJson(jsonText, resolvedCity)
    }

    private fun resolveCoordinates(cityOverride: String): Triple<Double, Double, String> {
        if (cityOverride.isNotBlank()) {
            val encoded = URLEncoder.encode(cityOverride.trim(), StandardCharsets.UTF_8.name())
            val geoJson = fetchText("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1")
            val first = JSONObject(geoJson).optJSONArray("results")?.optJSONObject(0)
            if (first != null) {
                return Triple(
                    first.getDouble("latitude"),
                    first.getDouble("longitude"),
                    first.optString("name", cityOverride.trim()),
                )
            }
        }

        val geoJs = JSONObject(fetchText("https://get.geojs.io/v1/ip/geo.json"))
        val lat = geoJs.optString("latitude").toDoubleOrNull() ?: 28.6139
        val lon = geoJs.optString("longitude").toDoubleOrNull() ?: 77.2090
        val city = geoJs.optString("city").takeIf { it.isNotBlank() } ?: "Local Weather"
        return Triple(lat, lon, city)
    }

    private fun fetchText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 6000
            setRequestProperty("User-Agent", "PrismBrowser/1.2")
        }
        return try {
            if (conn.responseCode !in 200..299) {
                error("Weather HTTP ${conn.responseCode}")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun parseWttrJson(rawJson: String, fallbackCity: String = ""): WeatherInfo {
        val root = JSONObject(rawJson)
        val current = root.getJSONArray("current_condition").getJSONObject(0)
        val areaName = root.optJSONArray("nearest_area")
            ?.optJSONObject(0)
            ?.optJSONArray("areaName")
            ?.optJSONObject(0)
            ?.optString("value")
            ?.takeIf { it.isNotBlank() }
            ?: fallbackCity.ifBlank { "Local Weather" }

        val condition = current.optJSONArray("weatherDesc")
            ?.optJSONObject(0)
            ?.optString("value")
            ?.takeIf { it.isNotBlank() }
            ?: "Clear"

        val dayForecast = root.optJSONArray("weather")?.optJSONObject(0)
        val tempC = current.optString("temp_C").toIntOrNull() ?: 22
        val feelsC = current.optString("FeelsLikeC").toIntOrNull() ?: tempC
        val maxC = dayForecast?.optString("maxtempC")?.toIntOrNull() ?: tempC
        val minC = dayForecast?.optString("mintempC")?.toIntOrNull() ?: tempC
        val humidity = current.optString("humidity").toIntOrNull() ?: 50
        val wind = current.optString("windspeedKmph").toIntOrNull() ?: 10

        return WeatherInfo(
            locationName = areaName,
            temperatureC = tempC,
            feelsLikeC = feelsC,
            condition = condition,
            highC = maxC,
            lowC = minC,
            humidityPercent = humidity,
            windKmh = wind,
        )
    }

    fun parseOpenMeteoJson(rawJson: String, cityName: String): WeatherInfo {
        val root = JSONObject(rawJson)
        val current = root.getJSONObject("current")
        val daily = root.optJSONObject("daily")

        val tempC = current.getDouble("temperature_2m").roundToInt()
        val feelsC = current.optDouble("apparent_temperature", tempC.toDouble()).roundToInt()
        val humidity = current.optInt("relative_humidity_2m", 50)
        val wind = current.optDouble("wind_speed_10m", 10.0).roundToInt()
        val code = current.optInt("weather_code", 0)

        val maxC = daily?.optJSONArray("temperature_2m_max")?.optDouble(0)?.roundToInt() ?: tempC
        val minC = daily?.optJSONArray("temperature_2m_min")?.optDouble(0)?.roundToInt() ?: tempC

        return WeatherInfo(
            locationName = cityName.ifBlank { "Local Weather" },
            temperatureC = tempC,
            feelsLikeC = feelsC,
            condition = wmoCodeLabel(code),
            highC = maxC,
            lowC = minC,
            humidityPercent = humidity,
            windKmh = wind,
        )
    }

    private fun wmoCodeLabel(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2, 3 -> "Partly cloudy"
        45, 48 -> "Foggy"
        in 51..57 -> "Drizzle"
        in 61..67 -> "Rain"
        in 71..77 -> "Snow"
        in 80..82 -> "Rain showers"
        in 95..99 -> "Thunderstorm"
        else -> "Fair"
    }
}
