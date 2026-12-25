package nextapps.rotation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Boot, a changed clock, a changed zone, or this app being updated. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WidgetProvider.refreshAll(context)
        Scheduler.schedule(context)
    }
}
