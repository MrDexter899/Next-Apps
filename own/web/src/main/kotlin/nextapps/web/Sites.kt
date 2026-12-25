package nextapps.web

import android.app.ActivityManager
import android.content.Context
import android.os.Process
import android.telephony.TelephonyManager
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class Site(val slot: Int, val name: String, val address: String)

/** The list of sites. A slot is the box a site lives in. */
class Sites(private val context: Context) {
    private val prefs = context.getSharedPreferences("sites", Context.MODE_PRIVATE)

    fun all(): List<Site> {
        val saved = prefs.getString("list", null) ?: return first().also(::save)
        val list = JSONArray(saved)
        return (0 until list.length()).map { list.getJSONObject(it) }.map { Site(it.getInt("slot"), it.getString("name"), it.getString("address")) }
    }

    private fun save(list: List<Site>) {
        val out = JSONArray()
        list.forEach { out.put(JSONObject().put("slot", it.slot).put("name", it.name).put("address", it.address)) }
        prefs.edit().putString("list", out.toString()).commit()
    }

    /** The three sites to start with, in the version for the phone's country. */
    private fun first(): List<Site> {
        val network = context.getSystemService(TelephonyManager::class.java)?.networkCountryIso.orEmpty()
        val (amazon, dubizzle) = when (network.ifEmpty { Locale.getDefault().country }.lowercase()) {
            "eg" -> "www.amazon.eg" to "www.dubizzle.com.eg"
            "ae" -> "www.amazon.ae" to "www.dubizzle.com"
            "sa" -> "www.amazon.sa" to "www.dubizzle.com"
            else -> "www.amazon.com" to "www.dubizzle.com"
        }
        return listOf(Site(1, "Facebook", "m.facebook.com"), Site(2, "Amazon", amazon), Site(3, "dubizzle", dubizzle))
    }

    fun add(name: String, address: String): Boolean {
        val list = all()
        val slot = (1..SLOTS).firstOrNull { n -> list.none { it.slot == n } } ?: return false
        erase(slot) // nothing of an earlier site may be left in the box
        save(list + Site(slot, name.ifBlank { address }, address))
        return true
    }

    fun remove(site: Site) {
        erase(site.slot)
        save(all().filter { it.slot != site.slot })
    }

    /** Stops the site and deletes its box: cookies, sign-in, storage and cache. */
    fun erase(slot: Int) {
        val manager = context.getSystemService(ActivityManager::class.java)
        val process = "${context.packageName}:site$slot"
        manager.appTasks.filter { it.taskInfo.baseActivity?.className == "nextapps.web.Site$slot" }.forEach { it.finishAndRemoveTask() }
        manager.runningAppProcesses.orEmpty().filter { it.processName == process }.forEach { Process.killProcess(it.pid) }
        val end = System.currentTimeMillis() + 3000
        while (System.currentTimeMillis() < end && manager.runningAppProcesses.orEmpty().any { it.processName == process }) Thread.sleep(50)
        for (root in listOf(context.dataDir, context.cacheDir)) {
            root.listFiles().orEmpty().filter { it.name.endsWith("_site$slot") }.forEach(File::deleteRecursively)
            File(root, "WebView").listFiles().orEmpty().filter { it.name.endsWith("_site$slot") }.forEach(File::deleteRecursively)
        }
    }

    companion object { const val SLOTS = 10 }
}
