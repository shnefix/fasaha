package app.fasaha.listen

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import app.fasaha.ListenService
import app.fasaha.platform.appContext
import java.util.Locale

/** Android text-to-speech, one sentence per utterance. */
private object AndroidSpeech : SpeechEngine {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: (() -> Unit)? = null
    private val callbacks = mutableMapOf<String, (Boolean) -> Unit>()
    private var n = 0

    private fun engine(): TextToSpeech =
        tts ?: TextToSpeech(appContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.language = Locale.US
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
                    override fun onStart(id: String) {}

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
                        synchronized(callbacks) { callbacks.remove(id) }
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

    override fun stop() {
        pending = null
        synchronized(callbacks) { callbacks.clear() }
        tts?.stop()
    }
}

actual fun speechEngine(): SpeechEngine = AndroidSpeech

actual fun listenActive(playing: Boolean) {
    if (playing && !ListenService.running) {
        ContextCompat.startForegroundService(appContext, Intent(appContext, ListenService::class.java))
    }
}
