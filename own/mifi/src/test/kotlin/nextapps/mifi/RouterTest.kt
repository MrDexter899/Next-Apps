package nextapps.mifi

import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URL
import java.security.KeyPairGenerator
import java.security.interfaces.RSAPublicKey
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.concurrent.thread

/** Made-up routers that answer the way the real ones are documented to. */
class RouterTest {

    private class Asked(val method: String, val path: String, val headers: Map<String, String>, val body: String) {
        var code = 200
        var text = ""
        val reply = mutableMapOf<String, String>()
        fun say(text: String) { this.text = text }
    }

    private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))

    @After fun stop() = server.close()

    private fun serve(handler: (Asked) -> Unit) = thread(isDaemon = true) {
        while (!server.isClosed) runCatching {
            server.accept().use { socket ->
                val input = socket.getInputStream().buffered()
                fun line(): String {
                    val out = StringBuilder()
                    while (true) { val c = input.read(); if (c < 0 || c == 10) break; if (c != 13) out.append(c.toChar()) }
                    return out.toString()
                }
                val (method, path) = line().split(" ")
                val headers = generateSequence { line().ifEmpty { null } }.associate { it.substringBefore(":").lowercase() to it.substringAfter(":").trim() }
                val body = ByteArray(headers["content-length"]?.toInt() ?: 0)
                var got = 0
                while (got < body.size) got += input.read(body, got, body.size - got)
                val asked = Asked(method, path, headers, String(body))
                handler(asked)
                val bytes = asked.text.toByteArray()
                val head = asked.reply.entries.joinToString("") { "${it.key}: ${it.value}\r\n" }
                socket.getOutputStream().write("HTTP/1.1 ${asked.code} X\r\n${head}Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray() + bytes)
            }
        }
    }

    // the app only accepts home addresses, so the test bends the last step to this computer
    private fun link() = Link("192.168.0.1") { URL("http://127.0.0.1:${server.localPort}${it.path}").openConnection() as HttpURLConnection }

    private fun tpAnswer(q: JSONObject): JSONObject = when (q.getString("module")) {
        "status" -> JSONObject("""{"result":0,"deviceInfo":{"model":"M0000"},"battery":{"charging":true,"voltage":"77"},"wan":{"totalStatistics":"5000000000.0","dailyStatistics":"1200000"}}""")
        "connectedDevices" -> JSONObject("""{"result":0,"connectedDevices":[{"name":"example-phone","mac":"00:00:00:00:00:01"},{"name":"","mac":"00:00:00:00:00:02"}]}""")
        "message" -> if (q.getInt("action") == 3) JSONObject("""{"result":0}""") else JSONObject().put("result", 0)
            .put("messageList", JSONArray().put(JSONObject().put("from", "Example").put("receivedTime", "2030-01-01 10:00:00").put("content", "مرحبا {a:\"b\"}")))
        "reboot" -> JSONObject("""{"result":0}""")
        else -> JSONObject("""{"result":-1}""")
    }

    private fun check(router: Router) {
        val info = router.info()
        assertEquals("M0000", info.name); assertEquals(77, info.battery); assertTrue(info.charging)
        assertEquals(5000000000L, info.total); assertEquals(1200000L, info.today)
        assertEquals(listOf("example-phone", "00:00:00:00:00:02"), info.devices)
        assertEquals("مرحبا {a:\"b\"}", info.messages!![0].text)
        router.send("000", "x"); router.restart()
    }

    private fun plainTpLink(wrapped: Boolean) {
        serve { x ->
            val raw = JSONObject(x.body)
            val q = if (!wrapped) raw else if (raw.has("data")) JSONObject(String(Base64.getDecoder().decode(raw.getString("data")))) else JSONObject()
            val a = when {
                q.optString("module") == "authenticator" && q.getInt("action") == 0 -> JSONObject("""{"nonce":"abc","result":1}""")
                q.optString("module") == "authenticator" ->
                    if (q.getString("digest") == TpLink.md5("right:abc")) JSONObject("""{"token":"T1","result":0}""") else JSONObject("""{"result":1}""")
                q.optString("token") == "T1" -> tpAnswer(q)
                else -> JSONObject("""{"result":-2}""")
            }
            x.say(if (wrapped) Base64.getEncoder().encodeToString(a.toString().toByteArray()) else a.toString())
        }
        val router = Router.find(link())
        assertThrows(WrongPassword::class.java) { router.login("wrong") }
        router.login("right"); check(router)
    }

    @Test fun olderTpLink() = plainTpLink(false)

    @Test fun wrappedTpLink() = plainTpLink(true)

    @Test fun newerTpLinkWithEncryption() {
        val pair = KeyPairGenerator.getInstance("RSA").apply { initialize(512) }.generateKeyPair()
        val open = Cipher.getInstance("RSA/ECB/PKCS1Padding").apply { init(Cipher.DECRYPT_MODE, pair.private) }
        var key = ""; var iv = ""
        fun aes(mode: Int, data: ByteArray) = Cipher.getInstance("AES/CBC/PKCS5Padding").run {
            init(mode, SecretKeySpec(key.toByteArray(), "AES"), IvParameterSpec(iv.toByteArray())); doFinal(data)
        }
        serve { x ->
            val raw = JSONObject(x.body)
            if (!raw.has("sign")) {
                val ok = raw.has("data") && JSONObject(String(Base64.getDecoder().decode(raw.getString("data")))).getInt("action") == 0
                x.say(if (!ok) "error" else JSONObject().put("nonce", "n1").put("seqNum", "1000")
                    .put("rsaMod", (pair.public as RSAPublicKey).modulus.toString(16)).put("rsaPubKey", "010001").toString())
                return@serve
            }
            val sign = String(raw.getString("sign").chunked(128).map { p -> open.doFinal(p.chunked(2).map { it.toInt(16).toByte() }.toByteArray()) }.reduce { a, b -> a + b })
            val fields = sign.split("&").associate { it.substringBefore("=") to it.substringAfter("=") }
            fields["key"]?.let { key = it }; fields["iv"]?.let { iv = it }
            assertEquals(TpLink.md5("adminright"), fields["h"])
            assertEquals(1000L + raw.getString("data").length, fields["s"]!!.toLong())
            val q = JSONObject(String(aes(Cipher.DECRYPT_MODE, Base64.getDecoder().decode(raw.getString("data")))))
            val a = if (q.getString("module") == "authenticator") JSONObject().put("token", "T2") else tpAnswer(q)
            x.say(Base64.getEncoder().encodeToString(aes(Cipher.ENCRYPT_MODE, a.toString().toByteArray())))
        }
        Router.find(link()).run { login("right"); check(this) }
    }

    private fun huawei(scram: Boolean) {
        var step = 0; var first = ""; var logged = false; var token = "tok0"
        serve { x ->
            val path = x.path; val body = x.body
            fun ok(s: String) = x.say("<?xml version=\"1.0\"?><response>$s</response>")
            fun error(c: Int) = x.say("<error><code>$c</code><message></message></error>")
            if (x.method == "POST") {
                if (x.headers["__requestverificationtoken"] != token) { error(125003); return@serve }
                token = "tok${++step}"; x.reply["__RequestVerificationToken"] = token
            }
            when {
                path == "/" -> x.say("<html><meta name=\"csrf_token\" content=\"$token\"/></html>")
                path == "/api/user/state-login" -> ok("<State>-1</State><password_type>4</password_type>" + if (scram) "<extern_password_type>1</extern_password_type>" else "<extern_password_type>0</extern_password_type>")
                path == "/api/user/challenge_login" -> { first = Huawei.parse(body).getElementsByTagName("firstnonce").item(0).textContent; ok("<salt>0011</salt><iterations>100</iterations><servernonce>${first}srv</servernonce>") }
                path == "/api/user/authentication_login" -> {
                    val (proof, signature) = Huawei.proof("right", byteArrayOf(0, 0x11), 100, first, first + "srv")
                    if (proof in body) { logged = true; ok("<serversignature>$signature</serversignature>") } else error(108006)
                }
                path == "/api/user/login" -> if ("<password_type>4<" in body) { logged = true; x.say("<response>OK</response>") } else error(108006)
                !logged -> error(100003)
                path == "/api/device/basic_information" -> ok("<devicename>B000</devicename>")
                path == "/api/monitoring/status" -> ok("<BatteryPercent></BatteryPercent><BatteryStatus></BatteryStatus>")
                path == "/api/monitoring/month_statistics" -> ok("<CurrentMonthDownload>3000</CurrentMonthDownload><CurrentMonthUpload>500</CurrentMonthUpload><CurrentDayUsed>40</CurrentDayUsed>")
                path == "/api/wlan/host-list" -> ok("<Hosts><Host><HostName>example-tv</HostName></Host></Hosts>")
                path == "/api/sms/sms-list" -> ok("<Count>1</Count><Messages><Message><Phone>Example</Phone><Date>2030-01-01 10:00:00</Date><Content>A &amp; B</Content></Message></Messages>")
                path == "/api/device/control" || path == "/api/sms/send-sms" -> x.say("<response>OK</response>")
                else -> error(100002)
            }
        }
        if (scram) assertThrows(WrongPassword::class.java) { Router.find(link()).login("wrong") }
        val router = Router.find(link()); router.login("right")
        val info = router.info()
        assertEquals("Huawei B000", info.name); assertNull(info.battery)
        assertEquals(3500L, info.month); assertEquals(40L, info.today); assertNull(info.total)
        assertEquals(listOf("example-tv"), info.devices); assertEquals("A & B", info.messages!![0].text)
        router.send("000", "<x>"); router.restart()
    }

    @Test fun newerHuawei() = huawei(true)

    @Test fun olderHuawei() = huawei(false)

    /** Numbers worked out with Python's hashlib and hmac, not with this code. */
    @Test fun huaweiProofMatchesPython() {
        val (proof, signature) = Huawei.proof("pässword", byteArrayOf(1, 2, 3, 4), 1000, "aa", "aabb")
        assertEquals("df43b514e94bcf0c1941df62ae1c71b560ed0cb902d427d59f5982ae05ccb5ee", proof); assertEquals("2a88525443b6a7e35d15c3c71a1e69d15a474ae6b2732a081696f9fe40add2f8", signature)
    }

    @Test fun onlyHomeAddressesAreAccepted() {
        listOf("192.168.0.1", "10.0.2.2:8080", "172.16.1.1").forEach { assertTrue(it, Link.isLocal(it)) }
        listOf("8.8.8.8", "example.com", "192.168.0.1.example.com", "192.168.0.1@example.com", "172.32.0.1", "127.0.0.1", "192.168.0.999", "192.168.0.1/x").forEach { assertFalse(it, Link.isLocal(it)) }
    }

    /** Bug: a Wi-Fi at the same address could ask for the saved password in the readable way, and got it. */
    @Test fun theSavedPasswordStaysWithItsOwnKindOfRouter() {
        val sent = mutableListOf<String>()
        serve { x ->
            sent += x.path
            x.say(if (x.path == "/") "<meta name=\"csrf_token\" content=\"t\"/>" else "<response><password_type>0</password_type></response>")
        }
        for (known in listOf("huawei-scram", "tplink", Router.READABLE)) assertThrows(OtherRouter::class.java) { Router.find(link()).login("right", known) }
        assertTrue(sent.none { it.contains("login") && !it.contains("state") })
    }

    /** Bug: after the router closed the session, the page came back empty and no new login was made. */
    @Test fun aClosedSessionIsNoticed() {
        serve { x -> x.say(if (x.path == "/") "<meta name=\"csrf_token\" content=\"t\"/>" else if ("state-login" in x.path) "<response><State>-1</State></response>" else "<error><code>125002</code></error>") }
        assertThrows(Exception::class.java) { Router.find(link()).info() }
    }

    @Test fun aRedirectIsNotFollowed() {
        serve { x -> x.code = 302; x.reply["Location"] = "http://example.com/" }
        assertThrows(UnknownRouter::class.java) { Router.find(link()) }
    }
}
