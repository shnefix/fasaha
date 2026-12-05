package app.fasaha.listen

import app.fasaha.data.Repository
import app.fasaha.db.Chapter
import app.fasaha.domain.Sentences
import app.fasaha.platform.Prefs
import app.fasaha.platform.nowMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Speaks one piece of text at a time (Android text-to-speech; silent timer elsewhere and in tests). */
interface SpeechEngine {
    /** Speaks [text] at [rate] (1.0 = normal), then calls [onDone] (or [onDone] with an error). */
    fun speak(
        text: String,
        rate: Float,
        onDone: (error: Boolean) -> Unit,
    )

    fun stop()

    /**
     * Lines [text] up to start right after what is playing (no pause between sentences); [onStart]
     * when it begins, [onDone] when it ends. Returns false when this engine can't (then the caller
     * speaks it when the current one is done).
     */
    fun queue(
        text: String,
        rate: Float,
        onStart: () -> Unit,
        onDone: (error: Boolean) -> Unit,
    ): Boolean = false

    /** The narrator voices you can pick from (none where the platform has no voices). */

    fun voices(onReady: (List<NarratorVoice>) -> Unit) = onReady(emptyList())

    /** Uses the voice named [name] from now on, or the system default when null. */
    fun setVoice(name: String?) {}
}

/** One narrator voice: [name] is the platform's id, [label] is what the picker shows. */
data class NarratorVoice(
    val name: String,
    val label: String,
)

/** The sleep timer: off, minutes, or the end of the current chapter. */
sealed interface SleepTimer {
    data object Off : SleepTimer

    data class Until(
        val atMillis: Long,
    ) : SleepTimer

    data object EndOfChapter : SleepTimer
}

data class ListenState(
    val scriptId: Long = 0,
    val scriptTitle: String = "",
    val chapterIdx: Int = 0,
    val chapterTitle: String = "",
    /** Index into the chapter's sentences. */
    val sentence: Int = 0,
    /** The current sentence in the chapter body, for the light-up. */
    val range: IntRange = IntRange.EMPTY,
    val sentenceText: String = "",
    val playing: Boolean = false,
    /** True once something was started (shows the mini player). */
    val active: Boolean = false,
    val rate: Float = 1f,
    val sleep: SleepTimer = SleepTimer.Off,
)

/**
 * Listen: reads a script aloud sentence by sentence, moving on to the next chapter by itself.
 * The Android media service only drives this and mirrors [state] in the notification.
 */
class Listener(
    private val repo: Repository,
    private val engine: SpeechEngine,
    private val clock: () -> Long = ::nowMillis,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {
    private val _state = MutableStateFlow(ListenState(rate = Prefs.get(RATE)?.toFloatOrNull() ?: 1f))
    val state: StateFlow<ListenState> = _state

    private var chapters: List<Chapter> = emptyList()
    private var sentences: List<IntRange> = emptyList()

    /** Bumped on every new utterance, so a late onDone from a stopped one is ignored. */
    private var token = 0

    /** The sentence already lined up after the one playing (gapless), or -1. */
    private var queued = -1
    private var sleepJob: Job? = null

    /** Called when playback starts or stops (Android starts/stops the foreground service). */
    var onActive: (Boolean) -> Unit = {}

    val chapterBody: String get() = chapters.getOrNull(_state.value.chapterIdx)?.body.orEmpty()

    /** Starts reading [scriptId] at [chapterIdx], from the sentence containing [offset]. */
    fun play(
        scriptId: Long,
        chapterIdx: Int,
        offset: Int = 0,
    ) = start(scriptId, chapterIdx, reload = false) { sentences.indexOfFirst { offset <= it.last }.coerceAtLeast(0) }

    /** Resumes where it was saved (after a restart), or plays [scriptId] from its start. */
    fun resumeOrPlay(
        scriptId: Long,
        chapterIdx: Int,
    ) {
        val saved = Prefs.get(POSITION)?.split(":")?.mapNotNull { it.toLongOrNull() }
        if (saved != null && saved.size == 3 && saved[0] == scriptId && saved[1].toInt() == chapterIdx) {
            start(scriptId, chapterIdx, reload = true) { saved[2].toInt().coerceIn(0, (sentences.size - 1).coerceAtLeast(0)) }
        } else {
            play(scriptId, chapterIdx)
        }
    }

    /** Loads the script (when needed) and the chapter, then speaks from the sentence [at] picks. */
    private fun start(
        scriptId: Long,
        chapterIdx: Int,
        reload: Boolean,
        at: () -> Int,
    ) {
        scope.launch {
            if (reload || scriptId != _state.value.scriptId || chapters.isEmpty()) {
                chapters = repo.chapters(scriptId)
                _state.value = _state.value.copy(scriptId = scriptId, scriptTitle = repo.script(scriptId)?.title.orEmpty())
            }
            val ch = chapters.getOrNull(chapterIdx) ?: return@launch
            sentences = Sentences.all(ch.body)
            _state.value = _state.value.copy(chapterIdx = chapterIdx, chapterTitle = ch.title, active = true)
            speakAt(at())
        }
    }

    fun pause() {
        token++
        engine.stop()
        _state.value = _state.value.copy(playing = false)
        onActive(false)
    }

    fun resume() {
        if (!_state.value.active) return
        speakAt(_state.value.sentence)
    }

    fun toggle() = if (_state.value.playing) pause() else resume()

    fun next() = speakAt(_state.value.sentence + 1)

    fun previous() = speakAt((_state.value.sentence - 1).coerceAtLeast(0))

    /**
     * Ten seconds back: back over whole sentences until about ten seconds of reading is covered
     * (about 25 words at normal speed, more when reading faster).
     */
    fun back10() = speakAt(back10From(_state.value.sentence))

    internal fun back10From(current: Int): Int {
        val body = chapterBody
        val target = 25 * _state.value.rate
        var i = current.coerceAtMost(sentences.size)
        var words = 0
        while (i > 0 && words < target) {
            i--
            words += body.substring(sentences[i].first, sentences[i].last + 1).split(' ').count { it.isNotBlank() }
        }
        return i
    }

    /** Closes the player (the notification's close button). */
    fun close() {
        pause()
        sleepJob?.cancel()
        _state.value = _state.value.copy(active = false, sleep = SleepTimer.Off, range = IntRange.EMPTY)
    }

    /** [close] from any thread (used when the story being read is deleted). */
    fun closeLater() {
        scope.launch { close() }
    }

    fun voices(onReady: (List<NarratorVoice>) -> Unit) = engine.voices(onReady)

    /** The chosen narrator voice, or null for the system default. */
    fun voice(): String? = Prefs.get(VOICE)?.ifBlank { null }

    /** Picks a narrator and says a short line in it, so you can hear it. */
    fun setVoice(name: String?) {
        Prefs.set(VOICE, name ?: "")
        engine.setVoice(name)
        if (_state.value.playing) {
            speakAt(_state.value.sentence)
        } else {
            engine.speak("This is how I sound when I read your stories.", _state.value.rate) { }
        }
    }

    fun setRate(rate: Float) {
        _state.value = _state.value.copy(rate = rate)
        Prefs.set(RATE, rate.toString())
        if (_state.value.playing) speakAt(_state.value.sentence)
    }

    /** Sets the sleep timer: [minutes] > 0, 0 for off, or -1 for the end of the chapter. */
    fun sleep(minutes: Int) {
        sleepJob?.cancel()
        val timer =
            when {
                minutes > 0 -> SleepTimer.Until(clock() + minutes * 60_000L)
                minutes < 0 -> SleepTimer.EndOfChapter
                else -> SleepTimer.Off
            }
        _state.value = _state.value.copy(sleep = timer)
        if (timer is SleepTimer.Until) {
            sleepJob =
                scope.launch {
                    delay(minutes * 60_000L)
                    pause()
                    _state.value = _state.value.copy(sleep = SleepTimer.Off)
                }
        }
    }

    private fun speakAt(i: Int) {
        val st = _state.value
        if (i >= sentences.size) {
            // End of chapter: stop for the timer, or go on to the next chapter, or stop at the end.
            if (st.sleep == SleepTimer.EndOfChapter || st.chapterIdx + 1 >= chapters.size) {
                if (st.chapterIdx + 1 >= chapters.size) scope.launch { repo.markFinished(st.scriptId) }
                pause()
                _state.value = _state.value.copy(sleep = SleepTimer.Off)
                return
            }
            val nextIdx = st.chapterIdx + 1
            val ch = chapters[nextIdx]
            sentences = Sentences.all(ch.body)
            _state.value = st.copy(chapterIdx = nextIdx, chapterTitle = ch.title)
            speakAt(0)
            return
        }
        val my = ++token
        queued = -1
        show(i)
        onActive(true)
        engine.speak(textOf(i), _state.value.rate) { _ -> scope.launch { if (my == token && _state.value.playing) finished(my, i) } }
        lineUp(my, i + 1)
    }

    private fun textOf(i: Int): String = sentences[i].let { r -> chapterBody.substring(r.first, r.last + 1) }

    /** Lights up sentence [i] and remembers the place. */
    private fun show(i: Int) {
        _state.value = _state.value.copy(sentence = i, range = sentences[i], sentenceText = textOf(i), playing = true, active = true)
        Prefs.set(POSITION, "${_state.value.scriptId}:${_state.value.chapterIdx}:$i")
    }

    /** Queues sentence [j] behind the one playing, so there is no pause between them. */
    private fun lineUp(
        my: Int,
        j: Int,
    ) {
        if (j >= sentences.size) return
        val ok =
            engine.queue(
                textOf(j),
                _state.value.rate,
                onStart = {
                    scope.launch {
                        if (my == token && _state.value.playing) {
                            show(j)
                            lineUp(my, j + 1)
                        }
                    }
                },
                onDone = { _ -> scope.launch { if (my == token && _state.value.playing) finished(my, j) } },
            )
        if (ok) queued = j
    }

    /** Sentence [i] ended: the next one is already lined up, or is spoken now. */
    private fun finished(
        my: Int,
        i: Int,
    ) {
        if (my == token && queued > i) return
        speakAt(i + 1)
    }

    companion object {
        const val RATE = "listen.rate"
        const val VOICE = "listen.voice"
        const val POSITION = "listen.position"
    }
}

/** The platform voice. */
expect fun speechEngine(): SpeechEngine

/** Android: starts or updates the media service (notification, lock screen); nothing elsewhere. */
expect fun listenActive(playing: Boolean)

/** Says a word or sentence aloud once, in the narrator's voice (not part of Listen). */
internal expect fun sayAloud(text: String)

/** The "Say it" button: reads a word aloud, pausing Listen first so the two don't talk at once. */
object Speech {
    /** Set by the app: pauses Listen when it is playing. */
    var beforeSpeak: () -> Unit = {}

    fun speak(text: String) {
        beforeSpeak()
        sayAloud(text)
    }
}
