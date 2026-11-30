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

class ListenTest {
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
