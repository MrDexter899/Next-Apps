package nextapps.mifi

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class Answer(val code: Int, val body: String, val headers: Map<String, List<String>>)

/** The only way out of this app: plain http to one address inside the home network. */
class Link(address: String, private val open: (URL) -> HttpURLConnection) {

    val base: String
    private var cookie = ""

    init {
        val host = address.trim().removePrefix("http://").trimEnd('/')
        if (!isLocal(host)) throw NotLocal()
        base = "http://$host"
    }

    fun call(path: String, body: String? = null, headers: Map<String, String> = emptyMap()): Answer {
        val connection = open(URL(base + path))
        connection.connectTimeout = 8000
        connection.readTimeout = 15000
        connection.instanceFollowRedirects = false // a redirect could lead out of the network
        connection.useCaches = false
        connection.setRequestProperty("Referer", "$base/")
        connection.setRequestProperty("X-Requested-With", "XMLHttpRequest")
        if (cookie.isNotEmpty()) connection.setRequestProperty("Cookie", cookie)
        headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
        try {
            if (body != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = connection.responseCode
            val stream = if (code >= 400) connection.errorStream else connection.inputStream
            val out = ByteArrayOutputStream()
            stream?.use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > 2_000_000) throw RouterError("answer too long")
                }
            }
            val fields = connection.headerFields.filterKeys { it != null }.mapKeys { it.key.lowercase() }
            fields["set-cookie"]?.let { list -> cookie = list.joinToString("; ") { it.substringBefore(';') } }
            return Answer(code, out.toString("UTF-8"), fields)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private val ADDRESS = Regex("""(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})(:\d{1,5})?""")

        /** Only number addresses from the private ranges: a name could point anywhere. */
        fun isLocal(host: String): Boolean {
            val m = ADDRESS.matchEntire(host) ?: return false
            val (a, b, c, d) = m.groupValues.subList(1, 5).map(String::toInt)
            if (listOf(a, b, c, d).any { it > 255 }) return false
            return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168)
        }
    }
}
