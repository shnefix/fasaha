package app.fasaha.listen

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import app.fasaha.ListenService
import app.fasaha.platform.Prefs
import app.fasaha.platform.appContext
import java.util.Locale

/** Android text-to-speech, one sentence per utterance. */
private object AndroidSpeech : SpeechEngine {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: (() -> Unit)? = null
    private val callbacks = mutableMapOf<String, (Boolean) -> Unit>()
    private val starts = mutableMapOf<String, () -> Unit>()
    private var n = 0

    private fun engine(): TextToSpeech =
        tts ?: TextToSpeech(appContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.language = Locale.US
                applyVoice(Prefs.get(Listener.VOICE)?.ifBlank { null })
                pending?.invoke()
            } else {
                callbacks.values.toList().forEach { it(true) }
                callbacks.clear()
            }
            pending = null
        }.also { t ->
            tts = t
            t.setOnUtteranceProgressListener(
                object : UtteranceProgressListener() {
                    override fun onStart(id: String) {
                        synchronized(callbacks) { starts.remove(id) }?.invoke()
                    }

                    override fun onDone(id: String) {
                        synchronized(callbacks) { callbacks.remove(id) }?.invoke(false)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String) {
                        synchronized(callbacks) { callbacks.remove(id) }?.invoke(true)
                    }

                    override fun onStop(
                        id: String,
                        interrupted: Boolean,
                    ) {
                        synchronized(callbacks) {
                            callbacks.remove(id)
                            starts.remove(id)
                        }
                    }
                },
            )
        }

    override fun speak(
        text: String,
        rate: Float,
        onDone: (Boolean) -> Unit,
    ) {
        val id = "s${++n}"
        val go = {
            val t = engine()
            t.setSpeechRate(rate)
            synchronized(callbacks) { callbacks[id] = onDone }
            t.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), id)
            Unit
        }
        engine()
        if (ready) go() else pending = go
    }

    override fun queue(
        text: String,
        rate: Float,
        onStart: () -> Unit,
        onDone: (Boolean) -> Unit,
    ): Boolean {
        val t = tts ?: return false
        if (!ready) return false
        val id = "s${++n}"
        synchronized(callbacks) {
            callbacks[id] = onDone
            starts[id] = onStart
        }
        t.setSpeechRate(rate)
        return t.speak(text, TextToSpeech.QUEUE_ADD, Bundle(), id) == TextToSpeech.SUCCESS
    }

    /** One word or sentence, in the narrator's voice, at normal speed. */
    fun say(text: String) = speak(text, 1f) {}

    private fun applyVoice(name: String?) {
        val t = tts ?: return
        val v = name?.let { n -> runCatching { t.voices }.getOrNull()?.firstOrNull { it.name == n } }
        if (v != null) t.voice = v else t.language = Locale.US
    }

    override fun setVoice(name: String?) {
        if (ready) applyVoice(name)
    }

    override fun voices(onReady: (List<NarratorVoice>) -> Unit) {
        val go = {
            val all =
                runCatching { engine().voices }
                    .getOrNull()
                    .orEmpty()
                    .filter { it.locale.language == "en" && !it.features.contains("notInstalled") }
                    .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { accentOf(it.locale) }, { it.name }))
            val count = mutableMapOf<String, Int>()
            onReady(
                all.map { v ->
                    val kind = "${accentOf(v.locale)} ${genderOf(v.name) ?: "voice"}"
                    val n = (count[kind] ?: 0) + 1
                    count[kind] = n
                    NarratorVoice(v.name, "$kind $n" + if (v.isNetworkConnectionRequired) " (online)" else "")
                },
            )
        }
        engine()
        if (ready) go() else pending = go
    }

    /**
     * Google's voices don't say whether they're a man or a woman, but their short codes are
     * stable (for example "en-us-x-iom-local"), so the known ones are labelled here.
     */
    private fun genderOf(name: String): String? {
        val code = name.split("-").getOrNull(3) ?: return null
        return when (code) {
            "iom", "iol", "tpd", "rjs", "gbd", "gbg", "aub", "aud", "end", "ahp" -> "man"
            "sfg", "tpc", "tpf", "iob", "iog", "gba", "gbc", "auc", "aua", "ene", "cxx" -> "woman"
            else -> null
        }
    }

    private fun accentOf(l: Locale): String =
        when (l.country) {
            "US" -> "American"
            "GB" -> "British"
            "AU" -> "Australian"
            "IN" -> "Indian"
            "NG" -> "Nigerian"
            "CA" -> "Canadian"
            "IE" -> "Irish"
            "ZA" -> "South African"
            else -> l.displayCountry.ifBlank { "English" }
        }

    override fun stop() {
        pending = null
        synchronized(callbacks) {
            callbacks.clear()
            starts.clear()
        }
        tts?.stop()
    }
}

actual fun speechEngine(): SpeechEngine = AndroidSpeech

actual fun listenActive(playing: Boolean) {
    if (playing && !ListenService.running) {
        ContextCompat.startForegroundService(appContext, Intent(appContext, ListenService::class.java))
    }
}

internal actual fun sayAloud(text: String) = AndroidSpeech.say(text)
