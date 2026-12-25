package nextapps.mifi

import org.w3c.dom.Element
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Huawei routers with the HiLink page (the B5xx family and others).
 *
 * The protocol follows the LGPL-3.0 Python library "huawei-lte-api", written again here.
 */
class Huawei private constructor(private val link: Link) : Router {

    private val tokens = ArrayDeque<String>()

    private class Refused(val code: Int) : Exception("code $code")

    override var kind = ""
        private set

    override fun login(password: String, known: String?) {
        newSession()
        val state = get("user/state-login")
        val type = state.value("password_type")?.toIntOrNull() ?: 0
        val scram = state.value("extern_password_type")?.let { it == "1" } ?: (type == 4)
        try {
            kind = "huawei-scram"
            if (scram) check(known)
            if (!scram || !scramLogin(password)) {
                kind = if (type == 4) "huawei-hash" else Router.READABLE
                check(known)
                if (tokens.isEmpty()) newSession()
                post("user/login", "<Username>admin</Username><Password>${oldPassword(password, type)}</Password><password_type>$type</password_type>", fresh = true)
            }
        } catch (e: Refused) {
            // 108001 and its neighbours: wrong name, wrong password, too many tries
            throw if (e.code in 108001..108007) WrongPassword() else RouterError("code ${e.code}")
        }
    }

    /** False when this router does not know the newer login. */
    private fun scramLogin(password: String): Boolean {
        val nonce = hex(ByteArray(32).also { SecureRandom().nextBytes(it) })
        val challenge = try {
            post("user/challenge_login", "<username>admin</username><firstnonce>$nonce</firstnonce><mode>1</mode>", fresh = true)
        } catch (e: Refused) {
            if (e.code == 100002 || e.code == 100003) return false
            throw e
        }
        val salt = challenge.value("salt") ?: return false
        val server = challenge.value("servernonce") ?: return false
        val rounds = challenge.value("iterations")?.toIntOrNull() ?: return false
        if (rounds > 1_000_000) return false
        val (proof, signature) = proof(password, unhex(salt), rounds, nonce, server)
        val answer = post("user/authentication_login", "<clientproof>$proof</clientproof><finalnonce>$server</finalnonce>", fresh = true)
        // the router proves that it knows the password too
        if (answer.value("serversignature") != signature) throw RouterError("the router did not prove who it is")
        return true
    }

    private fun oldPassword(password: String, type: Int): String =
        if (type == 4) base64(hex(sha256(("admin" + base64(hex(sha256(password.toByteArray()))) + (tokens.firstOrNull() ?: "")).toByteArray())))
        else base64(password)

    override fun info(): Info {
        val status = get("monitoring/status") // needed, so that a closed session is noticed
        val month = optional("monitoring/month_statistics")
        val traffic = optional("monitoring/traffic-statistics")
        val percent = status.value("BatteryPercent")?.toIntOrNull()
        return Info(
            name = "Huawei " + (optional("device/basic_information")?.value("devicename") ?: ""),
            today = month?.sum("CurrentDayUsed"),
            month = month?.sum("CurrentMonthDownload", "CurrentMonthUpload"),
            total = traffic?.sum("TotalDownload", "TotalUpload"),
            session = traffic?.sum("CurrentDownload", "CurrentUpload"),
            // home models send an empty battery
            battery = percent?.takeIf { it in 1..100 },
            charging = status.value("BatteryStatus") == "1",
            devices = hosts(),
            messages = runCatching { inbox() }.getOrNull()
        )
    }

    private fun hosts(): List<String>? {
        val wifi = optional("wlan/host-list")?.all("Host")
        val list = if (wifi.isNullOrEmpty()) optional("lan/HostInfo")?.all("Host") ?: wifi else wifi
        return list?.filter { (it.value("Active") ?: "1") != "0" }?.map {
            it.value("HostName") ?: it.value("IpAddress") ?: it.value("MacAddress") ?: "?"
        }
    }

    private fun inbox(): List<Message> = post(
        "sms/sms-list",
        "<PageIndex>1</PageIndex><ReadCount>20</ReadCount><BoxType>1</BoxType><SortType>0</SortType><Ascending>0</Ascending><UnreadPreferred>0</UnreadPreferred>"
    ).all("Message").map { Message(it.value("Phone").orEmpty(), it.value("Date").orEmpty(), it.value("Content").orEmpty()) }

    override fun send(to: String, text: String) {
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        post(
            "sms/send-sms",
            "<Index>-1</Index><Phones><Phone>${escape(to)}</Phone></Phones><Sca></Sca><Content>${escape(text)}</Content>" +
                "<Length>${text.length}</Length><Reserved>1</Reserved><Date>$date</Date>"
        )
    }

    override fun restart() {
        post("device/control", "<Control>1</Control>")
    }

    // ---- requests

    private fun newSession() {
        tokens.clear()
        val page = link.call("/").body
        TOKEN.findAll(page).forEach { tokens.add(it.groupValues[1]) }
        if (tokens.isEmpty()) get("webserver/SesTokInfo").value("TokInfo")?.let { tokens.add(it) }
    }

    private fun optional(path: String): Element? = runCatching { get(path) }.getOrNull()

    private fun get(path: String): Element {
        val headers = if (tokens.size == 1) mapOf("__RequestVerificationToken" to tokens.first()) else emptyMap()
        return read(link.call("/api/$path", null, headers))
    }

    private fun post(path: String, body: String, fresh: Boolean = false): Element {
        val token = tokens.removeFirstOrNull()
        val headers = mutableMapOf("Content-Type" to "application/xml")
        if (token != null) headers["__RequestVerificationToken"] = token
        val answer = link.call("/api/$path", "<?xml version=\"1.0\" encoding=\"utf-8\"?><request>$body</request>", headers)
        if (fresh) tokens.clear()
        val one = answer.headers["__requestverificationtokenone"]?.firstOrNull()
        val two = answer.headers["__requestverificationtokentwo"]?.firstOrNull()
        val next = answer.headers["__requestverificationtoken"]?.firstOrNull()
        if (one != null) { tokens.add(one); two?.let { tokens.add(it) } } else next?.split("#")?.filter { it.isNotEmpty() }?.let { tokens.addAll(it) }
        // a used token is only good again when the router gave no other one
        if (tokens.isEmpty() && token != null) tokens.add(token)
        return read(answer)
    }

    companion object {
        private val TOKEN = Regex("""name="csrf_token"\s+content="(\S+?)"""")

        fun probe(link: Link): Router? {
            val router = Huawei(link)
            return runCatching {
                router.newSession()
                router.get("user/state-login")
                router
            }.getOrNull()
        }

        private fun read(answer: Answer): Element {
            if (answer.code != 200) throw RouterError("http ${answer.code}")
            val root = parse(answer.body)
            if (root.tagName == "error") throw Refused(root.value("code")?.toIntOrNull() ?: 0)
            if (root.tagName != "response") throw RouterError("unexpected answer")
            return root
        }

        fun parse(xml: String): Element {
            val clean = xml.trim('\uFEFF', ' ', '\n', '\r').filter { it >= ' ' || it == '\n' || it == '\t' || it == '\r' }
            // no document type: it could make the reader open other files
            if (clean.contains("<!DOCTYPE", ignoreCase = true) || clean.contains("<!ENTITY")) throw RouterError("unexpected answer")
            return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(clean.byteInputStream()).documentElement
        }

        private fun Element.all(tag: String): List<Element> =
            getElementsByTagName(tag).let { list -> (0 until list.length).map { list.item(it) as Element } }

        private fun Element.value(tag: String): String? =
            getElementsByTagName(tag).item(0)?.textContent?.trim()?.ifEmpty { null }

        private fun Element.sum(vararg tags: String): Long? =
            tags.mapNotNull { value(it)?.toLongOrNull() }.ifEmpty { null }?.sum()

        /** SCRAM as Huawei does it: key and message are the other way round compared with the standard. */
        fun proof(password: String, salt: ByteArray, rounds: Int, first: String, server: String): Pair<String, String> {
            val message = "$first,$server,$server".toByteArray()
            val salted = pbkdf2(password.toByteArray(), salt, rounds)
            val clientKey = hmac("Client Key".toByteArray(), salted)
            val signature = hmac(message, sha256(clientKey))
            val proof = ByteArray(32) { (clientKey[it].toInt() xor signature[it].toInt()).toByte() }
            return hex(proof) to hex(hmac(message, hmac("Server Key".toByteArray(), salted)))
        }

        /** Written out, because Android's own version changes passwords that are not plain ASCII. */
        private fun pbkdf2(password: ByteArray, salt: ByteArray, rounds: Int): ByteArray {
            val mac = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(password, "HmacSHA256")) }
            var u = mac.doFinal(salt + byteArrayOf(0, 0, 0, 1))
            val out = u.copyOf()
            repeat(rounds - 1) {
                u = mac.doFinal(u)
                for (i in out.indices) out[i] = (out[i].toInt() xor u[i].toInt()).toByte()
            }
            return out
        }

        private fun hmac(key: ByteArray, message: ByteArray): ByteArray =
            Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(key, "HmacSHA256")) }.doFinal(message)

        private fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)
        private fun hex(data: ByteArray) = data.joinToString("") { "%02x".format(it) }
        private fun unhex(text: String) = text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        private fun base64(text: String): String = Base64.getEncoder().encodeToString(text.toByteArray())
        private fun escape(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    }
}
