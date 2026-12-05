package app.fasaha.platform

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import app.fasaha.WidgetsWorker
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

actual object Secrets {
    private const val ALIAS = "fasaha.ai.key"
    private const val PREF = "ai.key.enc"

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec
                .Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return gen.generateKey()
    }

    /** The decrypted key, kept in memory: a Keystore decryption is too slow to repeat on every screen. */
    @Volatile private var cached: String? = null

    @Volatile private var loaded = false

    actual fun apiKey(): String? {
        if (!loaded) {
            cached = decrypt()?.ifBlank { null }
            loaded = true
        }
        return cached
    }

    private fun decrypt(): String? =
        runCatching {
            val stored = Prefs.get(PREF) ?: return null
            val (iv, data) = stored.split(':').map { Base64.decode(it, Base64.NO_WRAP) }
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            c.doFinal(data).decodeToString()
        }.getOrNull()

    actual fun setApiKey(key: String?) {
        cached = key?.trim()?.ifBlank { null }
        loaded = true
        if (key.isNullOrBlank()) {
            Prefs.set(PREF, "")
            return
        }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val enc =
            Base64.encodeToString(c.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(c.doFinal(key.trim().toByteArray()), Base64.NO_WRAP)
        Prefs.set(PREF, enc)
    }
}

actual fun refreshWidgets() = WidgetsWorker.enqueue(appContext)
