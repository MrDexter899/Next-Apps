package nextapps.mifi

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Keeps the router's password encrypted, with a key that never leaves the phone's own key store. */
class Vault(context: Context) {
    private val prefs = context.getSharedPreferences("router", Context.MODE_PRIVATE)

    val address: String? get() = prefs.getString("address", null)

    val kind: String? get() = prefs.getString("kind", null)

    fun save(address: String, password: String, kind: String) {
        val cipher = Cipher.getInstance(KIND).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val sealed = cipher.iv + cipher.doFinal(password.toByteArray())
        prefs.edit().putString("address", address).putString("kind", kind).putString("password", Base64.getEncoder().encodeToString(sealed)).apply()
    }

    fun password(): String? = runCatching {
        val sealed = Base64.getDecoder().decode(prefs.getString("password", null) ?: return null)
        val cipher = Cipher.getInstance(KIND)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, sealed, 0, 12))
        String(cipher.doFinal(sealed, 12, sealed.size - 12))
    }.getOrNull()

    fun forget() = prefs.edit().clear().apply()

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey("router", null) as SecretKey?)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(
                KeyGenParameterSpec.Builder("router", KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()
            )
            generateKey()
        }
    }

    private companion object { const val KIND = "AES/GCM/NoPadding" }
}
