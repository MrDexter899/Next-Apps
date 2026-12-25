package nextapps.rotation

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

/**
 * One alarm a day, just after midnight. `setAndAllowWhileIdle` needs no
 * permission and still fires in Doze; it is inexact, which costs nothing here
 * because the widget only changes when the date does.
 */
object Scheduler {

    private const val REQUEST = 42

    private fun intent(context: Context): PendingIntent {
        val tick = Intent(context, WidgetProvider::class.java).setAction(WidgetProvider.ACTION_TICK)
        return PendingIntent.getBroadcast(
            context,
            REQUEST,
            tick,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = ZonedDateTime.now(Cycle.ZONE)
        val midnight = now.toLocalDate().plusDays(1).atStartOfDay(Cycle.ZONE)
        // Two minutes past, so the alarm can never land on the old date.
        val at = midnight.toInstant().toEpochMilli() + 120_000L
        try {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(context))
        } catch (e: Exception) {
            manager.set(AlarmManager.RTC_WAKEUP, at, intent(context))
        }
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(intent(context))
    }
}
