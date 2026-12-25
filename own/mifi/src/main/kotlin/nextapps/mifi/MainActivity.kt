package nextapps.mifi

import android.app.Activity
import android.app.AlertDialog
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.text.InputType
import android.text.format.Formatter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import nextapps.shared.Page
import java.net.HttpURLConnection
import java.net.Inet4Address
import kotlin.concurrent.thread
import nextapps.shared.R as S

class MainActivity : Activity() {

    private val vault by lazy { Vault(this) }
    private var router: Router? = null
    private var busy = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (vault.address == null) setup() else load()
    }

    private fun wifi(): Network? {
        val manager = getSystemService(ConnectivityManager::class.java)
        @Suppress("DEPRECATION")
        return manager.allNetworks.firstOrNull {
            manager.getNetworkCapabilities(it)?.run {
                // a VPN that runs over Wi-Fi calls itself Wi-Fi too
                hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            } == true
        }
    }

    private fun gateway(): String {
        val manager = getSystemService(ConnectivityManager::class.java)
        val routes = wifi()?.let { manager.getLinkProperties(it)?.routes }.orEmpty()
        return routes.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }?.gateway?.hostAddress ?: "192.168.0.1"
    }

    /** The request goes out over Wi-Fi only, never over mobile data or a VPN. */
    private fun link(address: String): Link {
        val network = wifi() ?: throw NoWifi()
        return Link(address) { network.openConnection(it) as HttpURLConnection }
    }

    private class NoWifi : Exception()

    private fun reason(e: Throwable): String = when (e) {
        is NoWifi -> getString(R.string.no_wifi)
        is WrongPassword -> getString(R.string.wrong_password)
        is UnknownRouter -> getString(R.string.unknown)
        is OtherRouter -> getString(R.string.other_router)
        is NotLocal -> getString(R.string.not_local)
        else -> getString(R.string.failed, e.message ?: e.javaClass.simpleName)
    }

    private fun setup(problem: String = "") {
        val page = Page(this, getString(R.string.title))
        val address = page.field("", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI, vault.address ?: gateway())
        val password = page.field(
            "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        )
        val label = { text: Int -> page.text(getString(text), 13f, S.color.dim) }
        val message = page.text(problem, 14f, S.color.accent)
        page.card(label(R.string.address), address, label(R.string.password), password, message, page.button(getString(R.string.connect)) {
            message.text = getString(R.string.waiting)
            val host = address.text.toString().trim()
            val secret = password.text.toString()
            work({
                val found = Router.find(link(host))
                found.login(secret)
                router = found
                vault.save(host, secret, found.kind)
                found.info()
            }, { show(it) }) { message.text = reason(it) }
        })
        page.note(getString(R.string.privacy))
        page.about(getString(R.string.about))
    }

    private fun load() {
        val page = Page(this, getString(R.string.title))
        page.card(page.text(getString(R.string.waiting)))
        work({ connected { it.info() } }, { show(it) }) { e ->
            // a wrong password is never tried again by itself: the router would lock
            if (e is WrongPassword || e is OtherRouter) setup(reason(e)) else problem(reason(e))
        }
    }

    private fun problem(text: String) {
        val page = Page(this, getString(R.string.title))
        page.card(page.text(text))
        page.wide(getString(R.string.refresh)) { load() }
        footer(page)
    }

    /** Uses the open session, and opens a new one once if the router has forgotten it. */
    private fun <T> connected(call: (Router) -> T): T {
        router?.let { open -> runCatching { return call(open) } }
        val fresh = Router.find(link(vault.address!!))
        fresh.login(vault.password() ?: throw WrongPassword(), vault.kind ?: Router.READABLE)
        router = fresh
        return call(fresh)
    }

    private fun show(info: Info) {
        val page = Page(this, info.name.trim())
        val size = { bytes: Long -> Formatter.formatShortFileSize(this, bytes) }
        info.battery?.let {
            page.card(page.row(getString(R.string.battery), getString(if (info.charging) R.string.charging else R.string.percent, it)))
        }
        val data = listOf(
            R.string.today to info.today, R.string.month to info.month, R.string.session to info.session, R.string.total to info.total
        ).filter { it.second != null }
        if (data.isNotEmpty()) {
            page.card(heading(page, R.string.data), *data.map { page.row(getString(it.first), size(it.second!!)) }.toTypedArray())
        }
        info.devices?.let { list ->
            page.card(page.text(getString(R.string.devices, list.size), 17f, bold = true), *list.map { page.text(it, 15f, S.color.dim) }.toTypedArray())
        }
        info.messages?.let { messages(page, it) }
        page.wide(getString(R.string.refresh)) { load() }
        page.wide(getString(R.string.restart), quiet = true) { restart() }
        footer(page)
    }

    private fun heading(page: Page, text: Int): TextView = page.text(getString(text), 17f, bold = true)

    private fun messages(page: Page, list: List<Message>) {
        val card = page.card(heading(page, R.string.messages))
        if (list.isEmpty()) card.addView(page.text(getString(R.string.no_messages), 15f, S.color.dim))
        list.forEach {
            card.addView(page.text("${it.from}  ${it.time}", 13f, S.color.dim).apply { setPadding(0, page.dp(10), 0, 0) })
            card.addView(page.text(it.text, 15f).apply { setTextIsSelectable(true) })
        }
        card.addView(page.button(getString(R.string.write), quiet = true) { write(page) }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = page.dp(12) })
    }

    private fun write(page: Page) {
        val to = page.field(getString(R.string.to), InputType.TYPE_CLASS_PHONE)
        val text = page.field(getString(R.string.text), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(page.dp(20), page.dp(12), page.dp(20), 0)
            listOf<EditText>(to, text).forEach { addView(it) }
        }
        AlertDialog.Builder(this).setTitle(R.string.write).setView(box)
            .setPositiveButton(R.string.send) { _, _ ->
                val number = to.text.toString().trim()
                val body = text.text.toString()
                // sent once only: trying again by itself could send, and cost, twice
                if (number.isNotEmpty() && body.isNotEmpty()) work({ (router ?: throw RouterError("-")).send(number, body) }, { toast(getString(R.string.sent)) }) { toast(reason(it)) }
            }
            .setNegativeButton(R.string.cancel, null).show()
    }

    private fun restart() {
        AlertDialog.Builder(this).setMessage(R.string.restart_sure)
            .setPositiveButton(R.string.restart) { _, _ ->
                work({ (router ?: throw RouterError("-")).restart(); router = null }, { problem(getString(R.string.restarting)) }) { toast(reason(it)) }
            }
            .setNegativeButton(R.string.cancel, null).show()
    }

    private fun footer(page: Page) {
        page.wide(getString(R.string.forget), quiet = true) { vault.forget(); router = null; setup() }
        page.about(getString(R.string.about))
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private fun <T> work(call: () -> T, done: (T) -> Unit, failed: (Throwable) -> Unit) {
        if (busy) return
        busy = true
        thread {
            val result = runCatching(call)
            runOnUiThread {
                busy = false
                if (!isDestroyed) result.fold(done, failed)
            }
        }
    }
}
