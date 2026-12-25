package nextapps.mifi

data class Message(val from: String, val time: String, val text: String)

/** Everything a router told us. A null means it does not give that. */
data class Info(
    val name: String,
    val today: Long? = null,
    val month: Long? = null,
    val total: Long? = null,
    val session: Long? = null,
    val battery: Int? = null,
    val charging: Boolean = false,
    val devices: List<String>? = null,
    val messages: List<Message>? = null
)

class WrongPassword : Exception()
class UnknownRouter : Exception()
/** Not the kind of router that the password was saved for, so it does not get it by itself. */
class OtherRouter : Exception()
class NotLocal : Exception()
class RouterError(message: String) : Exception(message)

interface Router {
    /** How the password was given. "huawei-plain" is the one way that anybody on the Wi-Fi can read. */
    val kind: String

    /** With [known], the password is only given in the same way as before, and never in the readable way. */
    fun login(password: String, known: String? = null)
    fun info(): Info
    fun send(to: String, text: String)
    fun restart()

    fun check(known: String?) {
        if (known != null && (known != kind || kind == READABLE)) throw OtherRouter()
    }

    companion object {
        const val READABLE = "huawei-plain"

        /** Asks the router who it is, without sending the password. */
        fun find(link: Link): Router =
            TpLink.probe(link) ?: Huawei.probe(link) ?: throw UnknownRouter()
    }
}
