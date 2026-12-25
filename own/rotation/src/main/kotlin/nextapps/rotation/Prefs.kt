package nextapps.rotation

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object Prefs {

    private const val FILE = "leave"

    /** A neutral start; the real one is set in the app on the first run. */
    val DEFAULT_ANCHOR: LocalDate = LocalDate.of(2026, 1, 1)

    private fun p(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun anchor(c: Context): LocalDate {
        val raw = p(c).getString("anchor", null) ?: return DEFAULT_ANCHOR
        return try {
            LocalDate.parse(raw)
        } catch (e: Exception) {
            DEFAULT_ANCHOR
        }
    }

    fun setAnchor(c: Context, date: LocalDate) {
        p(c).edit().putString("anchor", date.toString()).apply()
    }

    /** How many months the widget is showing away from the current one. */
    fun monthOffset(c: Context): Int = p(c).getInt("month_offset", 0)

    fun setMonthOffset(c: Context, value: Int) {
        p(c).edit().putInt("month_offset", value.coerceIn(-12, 12)).apply()
    }

    fun rotation(c: Context): Rotation {
        val prefs = p(c)
        return Rotation(
            day1 = prefs.getInt("len_day1", 1),
            work = prefs.getInt("len_work", 4),
            clear = prefs.getInt("len_clear", 1),
            leave = prefs.getInt("len_leave", 3)
        )
    }

    fun setLength(c: Context, kind: Kind, value: Int) {
        val key = when (kind) {
            Kind.DAY1 -> "len_day1"
            Kind.WORK -> "len_work"
            Kind.CLEAR -> "len_clear"
            Kind.LEAVE -> "len_leave"
        }
        p(c).edit().putInt(key, value.coerceIn(0, 30)).apply()
    }

    fun overrides(c: Context): List<Override> {
        val raw = p(c).getString("overrides", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val out = ArrayList<Override>(array.length())
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                out.add(Override(LocalDate.parse(item.getString("d")), Kind.valueOf(item.getString("k"))))
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun setOverrides(c: Context, list: List<Override>) {
        val array = JSONArray()
        for (o in list) {
            array.put(JSONObject().put("d", o.date.toString()).put("k", o.kind.name))
        }
        p(c).edit().putString("overrides", array.toString()).apply()
    }

    fun snapshot(c: Context): Snapshot? =
        Cycle.snapshot(rotation(c), anchor(c), overrides(c), Cycle.today())
}
