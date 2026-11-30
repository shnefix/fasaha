package app.fasaha

import app.fasaha.data.DriverFactory
import app.fasaha.data.Repository
import app.fasaha.domain.SplitChapter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Phase 6: search, and the JSON backup round trip. */
class PolishTest {
    private fun repo(): Repository {
        val r = Repository(DriverFactory().create(null))
        runBlocking { r.addTopic("Space") }
        return r
    }

    private val body = "The first rocket rose slowly.\n\nLater, a scathing review called the mission reckless and costly."

    @Test
    fun searchFindsTitlesTextHighlightsAndWords() =
        runBlocking<Unit> {
            val r = repo()
            val id = r.addScript(1, "Rockets and Reviews", "paste", body, listOf(SplitChapter("One", body)))
            val ch = r.chapters(id).first()
            r.addHighlight(ch.id, body.indexOf("a scathing"), body.indexOf(" called"), "a scathing review")
            r.words.save("scathing", "scathing", "word", "a scathing review", id, ch.id, "c1")

            val res = r.search("SCATHING")
            assertTrue(res.scripts.isEmpty())
            val hit = res.text.single()
            assertEquals(1, hit.paragraph)
            assertEquals("scathing", hit.snippet.substring(hit.match))
            assertEquals(1, res.highlights.size)
            assertEquals(1, res.words.size)
            assertEquals(1, r.search("rockets").scripts.size)
            assertTrue(r.search("x").isEmpty, "one letter searches nothing")
        }

    @Test
    fun backupRoundTripRestoresEverything() =
        runBlocking<Unit> {
            val a = repo()
            val id = a.addScript(1, "Rockets", "paste", body, listOf(SplitChapter("One", body)))
            val ch = a.chapters(id).first()
            a.addHighlight(ch.id, 0, 9, "The first")
            a.words.save("scathing", "scathing", "word", "a scathing review", id, ch.id, "c1")
            a.learn.log(120, 40)
            val file = a.backup.export()

            val b = Repository(DriverFactory().create(null))
            b.addTopic("Old topic")
            val result = b.backup.restore(file)
            assertEquals(1, result.scripts)
            assertEquals(1, result.highlights)
            assertEquals(1, result.words)
            assertEquals(listOf("Space"), b.topics().first().map { it.name })
            assertEquals(body, b.chapters(id).first().body)
            assertEquals(
                2,
                b.learn
                    .stats()
                    .week
                    .last(),
            )
        }

    @Test
    fun restoreRefusesOtherFilesAndKeepsData() =
        runBlocking<Unit> {
            val r = repo()
            r.addScript(1, "Keep me", "paste", "Text.", listOf(SplitChapter("One", "Text.")))
            assertFailsWith<IllegalArgumentException> { r.backup.restore("""{"app":"Other"}""") }
            assertFailsWith<IllegalArgumentException> { r.backup.restore("not json") }
            assertEquals(1, r.search("keep me").scripts.size)
        }
}
