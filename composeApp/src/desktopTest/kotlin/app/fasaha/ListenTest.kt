package app.fasaha

import app.fasaha.data.DriverFactory
import app.fasaha.data.Repository
import app.fasaha.domain.Sentences
import app.fasaha.listen.Listener
import app.fasaha.listen.SleepTimer
import app.fasaha.listen.SpeechEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Says each sentence instantly and records it. */
private class FakeVoice : SpeechEngine {
    val said = mutableListOf<String>()

    override fun speak(
        text: String,
        rate: Float,
        onDone: (Boolean) -> Unit,
    ) {
        said += text
        onDone(false)
    }

    override fun stop() {}
}

/** Lines sentences up like Android does; the test fires the start and done events itself. */
private class QueueVoice : SpeechEngine {
    val spoken = mutableListOf<String>()
    val queued = mutableListOf<Pair<String, Pair<() -> Unit, (Boolean) -> Unit>>>()
    var lastDone: ((Boolean) -> Unit)? = null

    override fun speak(
        text: String,
        rate: Float,
        onDone: (Boolean) -> Unit,
    ) {
        spoken += text
        queued.clear()
        lastDone = onDone
    }

    override fun queue(
        text: String,
        rate: Float,
        onStart: () -> Unit,
        onDone: (Boolean) -> Unit,
    ): Boolean {
        queued += text to (onStart to onDone)
        return true
    }

    override fun stop() {}
}

class ListenTest {
    @Test
    fun theNextSentenceIsLinedUpSoThereIsNoPause() =
        runBlocking<Unit> {
            val repo = Repository(DriverFactory().create(null))
            val topic = repo.addTopic("T")
            val id = repo.addScript(topic, "S", "paste", "x", chaptersOf("CHAPTER 1: A\nFirst. Second. Third."))
            val voice = QueueVoice()
            val l = Listener(repo, voice, scope = CoroutineScope(Dispatchers.Default))
            l.play(id, 0)
            withTimeout(5000) { while (voice.queued.isEmpty()) delay(10) }
            assertEquals(listOf("First."), voice.spoken)
            assertEquals(listOf("Second."), voice.queued.map { it.first })
            // First ends: nothing new is spoken, Second is already lined up and starts by itself.
            voice.lastDone!!(false)
            voice.queued[0].second.first()
            withTimeout(5000) { while (voice.queued.size < 2) delay(10) }
            assertEquals(1, l.state.value.sentence, "the light follows the queued sentence")
            assertEquals(listOf("First."), voice.spoken)
            assertEquals("Third.", voice.queued[1].first)
        }

    @Test
    fun backTenSecondsCoversAboutTwentyFiveWords() =
        runBlocking<Unit> {
            val repo = Repository(DriverFactory().create(null))
            val topic = repo.addTopic("T")
            val five = "One two three four five."
            val body = List(10) { five }.joinToString(" ")
            val id = repo.addScript(topic, "S", "paste", "x", chaptersOf("CHAPTER 1: A\n$body"))
            val l = Listener(repo, FakeVoice(), scope = CoroutineScope(Dispatchers.Default))
            l.play(id, 0)
            withTimeout(5000) { while (!l.state.value.active) delay(10) }
            l.pause()
            assertEquals(4, l.back10From(9), "five 5-word sentences back")
            assertEquals(0, l.back10From(2), "never before the chapter start")
        }

    @Test
    fun sentencesAreFoundInOrder() {
        val body = "One. Two? Three!\n\nFour"
        assertEquals(listOf("One.", "Two?", "Three!", "Four"), Sentences.all(body).map { body.substring(it) })
    }

    @Test
    fun readsToTheEndMovingThroughChaptersThenStops() =
        runBlocking<Unit> {
            val repo = Repository(DriverFactory().create(null))
            val topic = repo.addTopic("T")
            val id = repo.addScript(topic, "S", "paste", "x", chaptersOf("CHAPTER 1: A\nFirst. Second.\n\nCHAPTER 2: B\nThird."))
            val voice = FakeVoice()
            val l = Listener(repo, voice, scope = CoroutineScope(Dispatchers.Default))
            l.play(id, 0)
            withTimeout(5000) { while (l.state.value.playing || voice.said.size < 3) delay(10) }
            assertEquals(listOf("First.", "Second.", "Third."), voice.said)
            assertFalse(l.state.value.playing)
            withTimeout(5000) { while (repo.script(id)?.finished_at == null) delay(10) }
        }

    @Test
    fun aFinishedStoryShowsAsFinishedAndStartsAgainWhenOpened() =
        runBlocking<Unit> {
            val repo = Repository(DriverFactory().create(null))
            val topic = repo.addTopic("T")
            val id = repo.addScript(topic, "S", "paste", "x", chaptersOf("CHAPTER 1: A\nFirst.\n\nCHAPTER 2: B\nThird."))
            repo.savePosition(id, 1, 0)
            repo.markFinished(id)
            val done = repo.scripts().first().single()
            assertEquals(
                1f,
                app.fasaha.ui.screens
                    .storyProgress(done),
            )
            repo.startAgain(id)
            val again = repo.script(id)!!
            assertEquals(null, again.finished_at)
            assertEquals(0L, again.last_chapter)
            assertEquals(
                0f,
                app.fasaha.ui.screens
                    .storyProgress(repo.scripts().first().single()),
            )
        }

    @Test
    fun endOfChapterTimerStopsBeforeTheNextChapter() =
        runBlocking<Unit> {
            val repo = Repository(DriverFactory().create(null))
            val topic = repo.addTopic("T")
            val id = repo.addScript(topic, "S", "paste", "x", chaptersOf("CHAPTER 1: A\nFirst.\n\nCHAPTER 2: B\nThird."))
            val voice = FakeVoice()
            val l = Listener(repo, voice, scope = CoroutineScope(Dispatchers.Default))
            l.sleep(-1)
            l.play(id, 0)
            withTimeout(5000) { while (voice.said.isEmpty() || l.state.value.playing) delay(10) }
            assertEquals(listOf("First."), voice.said)
            assertEquals(SleepTimer.Off, l.state.value.sleep)
        }
}

private fun chaptersOf(text: String) =
    app.fasaha.domain.Splitter
        .split(text)
        .chapters
