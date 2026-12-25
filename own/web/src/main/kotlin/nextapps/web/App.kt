package nextapps.web

import android.app.Application
import android.webkit.WebView

/** Gives each site's process its own storage folder before any page can open. */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val site = getProcessName().substringAfter(':', "")
        if (site.isNotEmpty()) WebView.setDataDirectorySuffix(site)
    }
}
