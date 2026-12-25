package nextapps.mifi

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.math.BigInteger
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.RSAPublicKeySpec
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * TP-Link pocket routers (M7000, M7200, M7350 and their family).
 *
 * The protocol follows the MIT licensed Python client "tplink-m7200". Older firmware speaks the same
 * messages as plain JSON; newer firmware wraps them in base64 and, after the challenge, in AES and RSA.
 */
class TpLink private constructor(private val link: Link, private val challenge: JSONObject, private val wrapped: Boolean) : Router {

    private val random = SecureRandom()
    private var token = ""
    private var hash = ""
    private var seq = 0L
    private var aesKey = ""
    private var aesIv = ""
    private val encrypted = challenge.has("rsaMod")

    override val kind = if (encrypted) "tplink-encrypted" else "tplink"

    override fun login(password: String, known: String?) {
        check(known)
        val body = JSONObject().put("module", "authenticator").put("action", 1)
            .put("digest", md5("$password:${challenge.getString("nonce")}"))
        val answer = if (encrypted) {
            hash = md5("admin$password")
            seq = challenge.getString("seqNum").toLong()
            aesKey = digits()
            aesIv = digits()
            secret(AUTH, body, "key=$aesKey&iv=$aesIv&")
        } else {
            plain(link, AUTH, body, wrapped)
        }
        token = answer.optString("token")
        if (token.isEmpty()) throw WrongPassword()
    }

    override fun info(): Info {
        val status = ask("status", 0)
        // a closed session answers without any of these: then the app logs in again
        if (!status.has("deviceInfo") && !status.has("wan")) throw RouterError("no answer to status")
        val wan = status.optJSONObject("wan") ?: JSONObject()
        val battery = status.optJSONObject("battery")
        return Info(
            name = status.optJSONObject("deviceInfo")?.optString("model").orEmpty().ifEmpty { "TP-Link" },
            today = bytes(wan, "dailyStatistics"),
            total = bytes(wan, "totalStatistics"),
            battery = battery?.optString("voltage")?.toIntOrNull()?.takeIf { it in 0..100 },
            charging = battery?.opt("charging").let { it == true || it == 1 || it == "1" || it == "true" },
            devices = runCatching { devices(ask("connectedDevices", 0)) }.getOrNull(),
            messages = runCatching {
                val page = JSONObject().put("pageNumber", 1).put("amountPerPage", 8).put("box", 0)
                messages(ask("message", 2, page))
            }.getOrNull()
        )
    }

    override fun send(to: String, text: String) {
        val time = SimpleDateFormat("yyyy,MM,dd,HH,mm,ss", Locale.US).format(Date())
        ok(ask("message", 3, JSONObject().put("sendMessage", JSONObject().put("to", to).put("textContent", text).put("sendTime", time))))
    }

    override fun restart() = ok(ask("reboot", 0))

    private fun ok(answer: JSONObject) {
        val result = answer.optInt("result", -1)
        if (result < 0) throw RouterError("result $result")
    }

    private fun ask(module: String, action: Int, more: JSONObject? = null): JSONObject {
        val body = JSONObject().put("token", token).put("module", module).put("action", action)
        more?.keys()?.forEach { body.put(it, more.get(it)) }
        return if (encrypted) secret(WEB, body, "") else plain(link, WEB, body, wrapped)
    }

    private fun secret(path: String, body: JSONObject, prefix: String): JSONObject {
        val data = Base64.getEncoder().encodeToString(aes(Cipher.ENCRYPT_MODE, body.toString().toByteArray()))
        val sign = rsa("${prefix}h=$hash&s=${seq + data.length}")
        val answer = post(link, path, JSONObject().put("data", data).put("sign", sign).toString())
        try {
            return JSONObject(String(aes(Cipher.DECRYPT_MODE, Base64.getMimeDecoder().decode(answer.trim()))))
        } catch (e: java.security.GeneralSecurityException) {
            throw if (path == AUTH) WrongPassword() else RouterError("unreadable answer")
        } catch (e: IllegalArgumentException) {
            throw if (path == AUTH) WrongPassword() else RouterError("unreadable answer")
        }
    }

    private fun aes(mode: Int, data: ByteArray): ByteArray = Cipher.getInstance("AES/CBC/PKCS5Padding").run {
        init(mode, SecretKeySpec(aesKey.toByteArray(), "AES"), IvParameterSpec(aesIv.toByteArray()))
        doFinal(data)
    }

    /** The router's key is only 512 bits, so the text goes in pieces. */
    private fun rsa(text: String): String {
        val modulus = BigInteger(challenge.getString("rsaMod"), 16)
        val exponent = BigInteger(challenge.optString("rsaPubKey").ifEmpty { "010001" }, 16)
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(modulus, exponent)))
        val size = (modulus.bitLength() + 7) / 8 - 11
        return text.chunked(size) // only plain letters and digits, so one letter is one byte
            .joinToString("") { piece -> cipher.doFinal(piece.toByteArray()).joinToString("") { "%02x".format(it) } }
    }

    private fun digits() = (1..16).joinToString("") { random.nextInt(10).toString() }

    companion object {
        private const val AUTH = "/cgi-bin/auth_cgi"
        private const val WEB = "/cgi-bin/web_cgi"

        /** The challenge is asked for in both shapes. Neither has anything secret in it. */
        fun probe(link: Link): Router? {
            val ask = JSONObject().put("module", "authenticator").put("action", 0)
            for (wrapped in listOf(false, true)) {
                val answer = runCatching { plain(link, AUTH, ask, wrapped) }.getOrNull() ?: continue
                if (answer.has("nonce")) return TpLink(link, answer, wrapped)
            }
            return null
        }

        private fun plain(link: Link, path: String, body: JSONObject, wrapped: Boolean): JSONObject {
            val text = body.toString()
            val sent = if (wrapped) JSONObject().put("data", Base64.getEncoder().encodeToString(text.toByteArray())).toString() else text
            val answer = post(link, path, sent).trim()
            return try {
                JSONObject(answer)
            } catch (e: JSONException) {
                JSONObject(String(Base64.getMimeDecoder().decode(answer)))
            }
        }

        private fun post(link: Link, path: String, body: String): String {
            val answer = link.call(path, body, mapOf("Content-Type" to "application/json"))
            if (answer.code != 200) throw RouterError("http ${answer.code}")
            return answer.body
        }

        fun md5(text: String): String =
            MessageDigest.getInstance("MD5").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

        private fun bytes(o: JSONObject, name: String): Long? = o.optString(name).toDoubleOrNull()?.toLong()

        private fun list(o: JSONObject, vararg names: String): JSONArray? = names.firstNotNullOfOrNull { o.optJSONArray(it) }

        fun devices(o: JSONObject): List<String>? = list(o, "connectedDevices", "devices", "deviceList", "clientList")?.let { all ->
            (0 until all.length()).mapNotNull { all.optJSONObject(it) }.map { d ->
                listOf("name", "hostname", "ip", "mac").firstNotNullOfOrNull { d.optString(it).ifBlank { null } } ?: "?"
            }
        }

        fun messages(o: JSONObject): List<Message> {
            val all = o.optJSONArray("messageList") ?: return emptyList()
            return (0 until all.length()).map { all.getJSONObject(it) }.map {
                Message(it.optString("from"), it.optString("receivedTime"), it.optString("content"))
            }
        }
    }
}
