package nextapps.weather

import android.content.Context
import org.json.JSONObject

/** What is kept on the phone: the chosen city and the last answer. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("weather", Context.MODE_PRIVATE)

    var city: City?
        get() = prefs.getString("city", null)?.let {
            val o = JSONObject(it)
            City(o.getString("name"), o.getString("place"), o.getDouble("lat"), o.getDouble("lon"))
        }
        set(value) {
            val o = JSONObject().put("name", value!!.name).put("place", value.place).put("lat", value.lat).put("lon", value.lon)
            // the old city's weather must not show under the new name
            prefs.edit().putString("city", o.toString()).remove("answer").remove("time").apply()
        }

    val time: Long get() = prefs.getLong("time", 0)

    val weather: Weather? get() = prefs.getString("answer", null)?.let { runCatching { Parse.weather(it) }.getOrNull() }

    /** Asks for the weather now. Throws when there is no connection. */
    fun refresh() {
        val city = city ?: return
        val answer = Source.forecast(city)
        Parse.weather(answer)
        if (this.city == city) prefs.edit().putString("answer", answer).putLong("time", System.currentTimeMillis()).apply()
    }
}
