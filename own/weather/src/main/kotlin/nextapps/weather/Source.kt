package nextapps.weather

import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

/** The only two addresses this app talks to. */
object Source {

    fun search(name: String, language: String): String = get(
        "https://geocoding-api.open-meteo.com/v1/search?count=8&format=json&language=$language&name=" +
            URLEncoder.encode(name, "UTF-8")
    )

    fun forecast(city: City): String = get(
        "https://api.open-meteo.com/v1/forecast?forecast_days=5&timezone=auto" +
            "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m,wind_direction_10m,is_day" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
            // two decimals are about a kilometre: enough for the weather
            String.format(Locale.US, "&latitude=%.2f&longitude=%.2f", city.lat, city.lon)
    )

    private fun get(address: String): String {
        val connection = URL(address).openConnection() as HttpsURLConnection
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        try {
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
