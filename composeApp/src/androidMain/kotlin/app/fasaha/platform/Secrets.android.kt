package app.fasaha.platform

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.speech.tts.TextToSpeech
import android.util.Base64
import kotlinx.coroutines.launch
import java.security.KeyStore
import java.util.Locale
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

    actual fun apiKey(): String? =
        runCatching {
            val stored = Prefs.get(PREF) ?: return null
            val (iv, data) = stored.split(':').map { Base64.decode(it, Base64.NO_WRAP) }
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
            c.doFinal(data).decodeToString()
        }.getOrNull()

    actual fun setApiKey(key: String?) {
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

actual object Speech {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null

    actual val available: Boolean = true

    actual fun speak(text: String) {
        val t = tts
        if (t == null) {
            pending = text
            tts =
                TextToSpeech(appContext) { status ->
                    ready = status == TextToSpeech.SUCCESS
                    if (ready) {
                        tts?.language = Locale.UK
                        // The narrator picked in the player reads words here too.
                        Prefs.get(app.fasaha.listen.Listener.VOICE)?.ifBlank { null }?.let { n ->
                            tts?.voices?.firstOrNull { it.name == n }?.let { tts?.voice = it }
                        }
                        pending?.let { tts?.speak(it, TextToSpeech.QUEUE_FLUSH, null, "fasaha") }
                        pending = null
                    }
                }
        } else if (ready) {
            Prefs.get(app.fasaha.listen.Listener.VOICE)?.ifBlank { null }?.let { n ->
                t.voices?.firstOrNull { it.name == n }?.let { if (t.voice?.name != n) t.voice = it }
            }
            t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "fasaha")
        }
    }
}

actual fun refreshWidgets() {
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch { app.fasaha.updateWidgets(appContext) }
}
