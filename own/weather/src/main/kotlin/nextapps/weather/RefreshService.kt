package nextapps.weather

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import kotlin.concurrent.thread

/** Fetches the weather once, as soon as there is a connection. */
class RefreshService : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        thread {
            val ok = runCatching { Store(this).refresh() }.isSuccess
            WidgetProvider.draw(this)
            jobFinished(params, !ok)
        }
        return true
    }

    override fun onStopJob(params: JobParameters) = true

    companion object {
        fun ask(context: Context) {
            if (Store(context).city == null) return
            context.getSystemService(JobScheduler::class.java).schedule(
                JobInfo.Builder(1, ComponentName(context, RefreshService::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build()
            )
        }
    }
}
