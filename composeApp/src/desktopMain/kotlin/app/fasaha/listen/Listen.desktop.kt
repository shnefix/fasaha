package app.fasaha.listen

import java.util.Timer
import kotlin.concurrent.schedule

/** No voice on desktop: waits about as long as reading the sentence would take. */
actual fun speechEngine(): SpeechEngine =
    object : SpeechEngine {
        private var timer: Timer? = null

        override fun speak(
            text: String,
            rate: Float,
            onDone: (Boolean) -> Unit,
        ) {
            stop()
            val ms = (text.split(' ').size * 350 / rate).toLong().coerceAtLeast(300)
            timer = Timer(true).apply { schedule(ms) { onDone(false) } }
        }

        override fun stop() {
            timer?.cancel()
            timer = null
        }
    }

actual fun listenActive(playing: Boolean) {}
