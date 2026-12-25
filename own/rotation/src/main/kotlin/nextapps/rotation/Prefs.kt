package nextapps.rotation

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object Prefs {

    private const val FILE = "leave"

    private fun p(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** The Report Day the owner picked, or null before the first set-up. */
    fun anchor(c: Context): LocalDate? {
        val raw = p(c).getString("anchor", null) ?: return null
        return try {
            LocalDate.parse(raw)
        } catch (e: Exception) {
            null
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
                out.add(Override(LocalDate.parse(item.getString("d")), Kind.valueOf(item.getString("k")), item.optBoolean("r")))
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun setOverrides(c: Context, list: List<Override>) {
        val array = JSONArray()
        for (o in list) {
            array.put(JSONObject().put("d", o.date.toString()).put("k", o.kind.name).put("r", o.restart))
        }
        p(c).edit().putString("overrides", array.toString()).apply()
    }

    fun snapshot(c: Context): Snapshot? =
        anchor(c)?.let { Cycle.snapshot(rotation(c), it, overrides(c), Cycle.today()) }

    /** The name written on a day: the owner's own word, or the built-in one in the phone's language. */
    fun name(c: Context, kind: Kind): String =
        p(c).getString("name_" + kind.name, null)?.takeIf { it.isNotBlank() } ?: c.getString(WidgetProvider.shortLabel(kind))

    fun setName(c: Context, kind: Kind, value: String) {
        p(c).edit().putString("name_" + kind.name, value.trim().take(14)).apply()
    }

    fun colour(c: Context, kind: Kind): Int = p(c).getInt("colour_" + kind.name, Colors.default(kind))

    fun setColour(c: Context, kind: Kind, value: Int) {
        p(c).edit().putInt("colour_" + kind.name, value).apply()
    }
}
