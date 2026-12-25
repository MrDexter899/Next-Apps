package nextapps.web

import java.net.URI
import java.net.URLDecoder

/** What belongs to a site, and what is a tracker. No Android in here, so it can be tested on its own. */
object Rules {

    /** Sites that sign in or show their pages through a second name of their own. */
    private val FAMILY = listOf(
        setOf("facebook.com", "messenger.com", "fb.com"),
    )
    private val AMAZON = Regex("""amazon\.(com|[a-z]{2}|co\.[a-z]{2}|com\.[a-z]{2})""")

    /** "m.shop.example.com.eg" -> "example.com.eg". Good enough for the short second levels in use. */
    fun owner(host: String): String {
        val parts = host.lowercase().trimEnd('.').split(".")
        val short = parts.size >= 3 && parts.last().length == 2 && parts[parts.size - 2] in SECOND
        return parts.takeLast(if (short) 3 else 2).joinToString(".")
    }

    private val SECOND = setOf("com", "co", "net", "org", "gov", "edu", "ac", "me")

    fun belongs(site: String, host: String): Boolean {
        val a = owner(site)
        val b = owner(host)
        return a == b || FAMILY.any { a in it && b in it } || (AMAZON.matches(a) && AMAZON.matches(b))
    }

    /** Only the site itself may fill the screen of its box. */
    fun mayFill(site: String, scheme: String?, host: String) = scheme == "https" && belongs(site, host)

    /** Turns what was typed into "example.com/path", or null. */
    fun clean(typed: String): String? {
        val text = typed.trim().removePrefix("https://").removePrefix("http://").trimEnd('/')
        val host = runCatching { URI("https://$text").host }.getOrNull() ?: return null
        if (!host.contains('.') || host.last().isDigit() || text.contains('@')) return null
        return text
    }

    /** Facebook hides outside addresses behind its own counter page. This gives the real address back. */
    fun unwrap(url: String): String {
        val uri = runCatching { URI(url) }.getOrNull() ?: return url
        val host = uri.host ?: return url
        if (owner(host) != "facebook.com" || uri.path != "/l.php") return url
        val target = uri.rawQuery.orEmpty().split("&").firstOrNull { it.startsWith("u=") } ?: return url
        return runCatching { URLDecoder.decode(target.drop(2), "UTF-8") }.getOrNull()?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: url
    }

    /** A request is stopped when its host, or a parent of it, is on the list and is not the site itself. */
    fun blocked(site: String, host: String, path: String, list: Set<String>): Boolean {
        val h = host.lowercase().trimEnd('.')
        if (owner(h) == "facebook.com" && path.trimEnd('/') == "/tr") return true
        if (belongs(site, h)) return false
        var name = h
        while (true) {
            if (name in list) return true
            name = name.substringAfter('.', "")
            if (!name.contains('.')) return false
        }
    }
}
