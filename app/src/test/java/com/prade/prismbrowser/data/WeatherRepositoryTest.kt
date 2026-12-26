package com.prade.prismbrowser.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherRepositoryTest {

    @Test
    fun `parseWttrJson extracts city, temperatures, condition, humidity, and wind`() {
        val sample = """
            {
              "current_condition": [
                {
                  "temp_C": "27",
                  "FeelsLikeC": "29",
                  "humidity": "62",
                  "windspeedKmph": "14",
                  "weatherDesc": [{ "value": "Partly cloudy" }]
                }
              ],
              "nearest_area": [
                { "areaName": [{ "value": "Bengaluru" }] }
              ],
              "weather": [
                { "maxtempC": "30", "mintempC": "19" }
              ]
            }
        """.trimIndent()

        val info = WeatherRepository.parseWttrJson(sample)
        assertEquals("Bengaluru", info.locationName)
        assertEquals(27, info.temperatureC)
        assertEquals(29, info.feelsLikeC)
        assertEquals("Partly cloudy", info.condition)
        assertEquals(30, info.highC)
        assertEquals(19, info.lowC)
        assertEquals(62, info.humidityPercent)
        assertEquals(14, info.windKmh)
    }

    @Test
    fun `parseOpenMeteoJson extracts current metrics and daily min max`() {
        val sample = """
            {
              "current": {
                "temperature_2m": 21.4,
                "apparent_temperature": 20.6,
                "relative_humidity_2m": 58,
                "weather_code": 3,
                "wind_speed_10m": 12.2
              },
              "daily": {
                "temperature_2m_max": [24.6],
                "temperature_2m_min": [14.2]
              }
            }
        """.trimIndent()

        val info = WeatherRepository.parseOpenMeteoJson(sample, "Berlin")
        assertEquals("Berlin", info.locationName)
        assertEquals(21, info.temperatureC)
        assertEquals(21, info.feelsLikeC)
        assertEquals("Partly cloudy", info.condition)
        assertEquals(25, info.highC)
        assertEquals(14, info.lowC)
        assertEquals(58, info.humidityPercent)
        assertEquals(12, info.windKmh)
    }
}
