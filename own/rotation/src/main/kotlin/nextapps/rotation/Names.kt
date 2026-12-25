package nextapps.rotation

import android.content.Context
import java.time.LocalDate

/**
 * Every name and date phrase comes out of resources, so the whole language is
 * one folder away: drop res/values-ar/strings.xml and res/values-ar/arrays.xml
 * next to these and Android picks the right one per device.
 */
object Names {

    fun weekday(context: Context, date: LocalDate): String =
        context.resources.getStringArray(R.array.week_short)[date.dayOfWeek.value - 1]

    fun month(context: Context, date: LocalDate): String =
        context.resources.getStringArray(R.array.month_short)[date.monthValue - 1]

    /** «Fri 18 Dec» */
    fun dayMonth(context: Context, date: LocalDate): String = context.getString(
        R.string.fmt_day_month,
        weekday(context, date),
        date.dayOfMonth.toString(),
        month(context, date)
    )

    /** «December 2026» */
    fun monthYear(context: Context, date: LocalDate): String = context.getString(
        R.string.month_year,
        context.resources.getStringArray(R.array.month_long)[date.monthValue - 1],
        date.year.toString()
    )

    /** «Thu 17 Dec – Sat 19 Dec» */
    fun range(context: Context, start: LocalDate, end: LocalDate): String = context.getString(
        R.string.fmt_range,
        dayMonth(context, start),
        dayMonth(context, end)
    )

    /** «Vacation Fri 18 Dec – Sun 20 Dec» */
    fun window(context: Context, start: LocalDate, end: LocalDate): String = context.getString(
        R.string.vacation_window,
        dayMonth(context, start),
        dayMonth(context, end)
    )
}
