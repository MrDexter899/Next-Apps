package nextapps.weather

import org.json.JSONObject
import java.time.LocalDate
import kotlin.math.roundToInt

data class City(val name: String, val place: String, val lat: Double, val lon: Double)

data class Day(val date: LocalDate, val code: Int, val high: Int, val low: Int)

data class Weather(
    val temp: Int, val code: Int, val isDay: Boolean, val wind: Int, val windFrom: Int, val humidity: Int, val days: List<Day>
)

/** Reads the answers of Open-Meteo. No Android in here, so it can be tested on its own. */
object Parse {

    fun cities(json: String): List<City> {
        val list = JSONObject(json).optJSONArray("results") ?: return emptyList()
        return (0 until list.length()).map { list.getJSONObject(it) }.map {
            val place = listOf(it.optString("admin1"), it.optString("country")).filter(String::isNotEmpty).distinct()
            City(it.getString("name"), place.joinToString(", "), it.getDouble("latitude"), it.getDouble("longitude"))
        }
    }

    fun weather(json: String): Weather {
        val root = JSONObject(json)
        val now = root.getJSONObject("current")
        val daily = root.getJSONObject("daily")
        val dates = daily.getJSONArray("time")
        val days = (0 until dates.length()).map {
            Day(
                LocalDate.parse(dates.getString(it)),
                daily.getJSONArray("weather_code").getInt(it),
                daily.getJSONArray("temperature_2m_max").getDouble(it).roundToInt(),
                daily.getJSONArray("temperature_2m_min").getDouble(it).roundToInt()
            )
        }
        return Weather(
            now.getDouble("temperature_2m").roundToInt(), now.getInt("weather_code"), now.getInt("is_day") == 1,
            now.getDouble("wind_speed_10m").roundToInt(), now.getInt("wind_direction_10m"),
            now.getInt("relative_humidity_2m"), days
        )
    }

    /** The mark in front keeps the minus on the left side in Arabic too. */
    fun degrees(value: Int): String = "\u200E$value\u00b0"

    /** One kind of digits everywhere, whatever the phone's language does. */
    fun digits(text: String): String = text.map { if (it in '\u0660'..'\u0669') '0' + (it - '\u0660') else it }.joinToString("")

    /** Which of the eight directions, 0 = north, clockwise. */
    fun eighth(degrees: Int): Int = Math.floorMod((degrees / 45.0).roundToInt(), 8)

    /** An arrow that points where the wind is going. */
    fun arrow(degrees: Int): String = "\u2193\u2199\u2190\u2196\u2191\u2197\u2192\u2198"[eighth(degrees)].toString()

    /** The picture for a WMO weather code. */
    fun icon(code: Int, isDay: Boolean): Int = when (code) {
        0, 1 -> if (isDay) R.drawable.wx_clear else R.drawable.wx_night
        2 -> R.drawable.wx_partly
        3 -> R.drawable.wx_cloud
        45, 48 -> R.drawable.wx_fog
        in 71..77, 85, 86 -> R.drawable.wx_snow
        in 95..99 -> R.drawable.wx_storm
        else -> if (code in 51..82) R.drawable.wx_rain else R.drawable.wx_cloud
    }
}
