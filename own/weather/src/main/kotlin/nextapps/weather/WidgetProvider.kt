package nextapps.weather

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

class WidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        draw(context)
        RefreshService.ask(context)
    }

    companion object {
        private val DAY = intArrayOf(R.id.day0, R.id.day1, R.id.day2, R.id.day3, R.id.day4)
        private val ICON = intArrayOf(R.id.dayIcon0, R.id.dayIcon1, R.id.dayIcon2, R.id.dayIcon3, R.id.dayIcon4)
        private val HIGH = intArrayOf(R.id.high0, R.id.high1, R.id.high2, R.id.high3, R.id.high4)
        private val LOW = intArrayOf(R.id.low0, R.id.low1, R.id.low2, R.id.low3, R.id.low4)

        fun draw(context: Context) {
            val widget = ComponentName(context, WidgetProvider::class.java)
            AppWidgetManager.getInstance(context).updateAppWidget(widget, views(context))
        }

        fun views(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget)
            val store = Store(context)
            val weather = store.weather
            views.setTextViewText(R.id.city, store.city?.name ?: context.getString(R.string.set_city))
            if (weather != null) {
                val side = context.resources.getStringArray(R.array.directions)[Parse.eighth(weather.windFrom)]
                views.setImageViewResource(R.id.icon, Parse.icon(weather.code, weather.isDay))
                views.setTextViewText(R.id.temp, Parse.degrees(weather.temp))
                views.setTextViewText(R.id.wind, Parse.digits(context.getString(R.string.wind, weather.wind, side, Parse.arrow(weather.windFrom))))
                views.setTextViewText(R.id.humidity, Parse.digits(context.getString(R.string.humidity, weather.humidity)))
                views.setTextViewText(
                    R.id.updated,
                    Parse.digits(context.getString(R.string.updated, DateFormat.getTimeFormat(context).format(Date(store.time))))
                )
                val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
                for (i in DAY.indices) {
                    val day = weather.days.getOrNull(i)
                    views.setViewVisibility(ICON[i], if (day == null) View.INVISIBLE else View.VISIBLE)
                    if (day == null) continue
                    views.setTextViewText(DAY[i], day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale))
                    views.setImageViewResource(ICON[i], Parse.icon(day.code, true))
                    views.setTextViewText(HIGH[i], Parse.degrees(day.high))
                    views.setTextViewText(LOW[i], Parse.degrees(day.low))
                }
            }
            views.setOnClickPendingIntent(
                R.id.root,
                PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            )
            return views
        }
    }
}
