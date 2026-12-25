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
class NotLocal : Exception()
class RouterError(message: String) : Exception(message)

interface Router {
    fun login(password: String)
    fun info(): Info
    fun send(to: String, text: String)
    fun restart()

    companion object {
        /** Asks the router who it is, without sending the password. */
        fun find(link: Link): Router =
            TpLink.probe(link) ?: Huawei.probe(link) ?: throw UnknownRouter()
    }
}
