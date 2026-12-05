package app.fasaha

import app.fasaha.ai.Ai
import app.fasaha.ai.AiException
import app.fasaha.ai.AiTasks
import app.fasaha.data.DriverFactory
import app.fasaha.data.Words
import app.fasaha.db.FasahaDatabase
import app.fasaha.domain.Splitter
import app.fasaha.platform.Secrets
import app.fasaha.ui.screens.growWord
import app.fasaha.ui.screens.wordAt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** A fake Claude: answers by prompt kind and counts calls. */
private class FakeAi : Ai {
    var calls = 0
    var offline = false

    override suspend fun ask(
        model: String,
        system: String,
        user: String,
        maxTokens: Long,
    ): String {
        calls++
        if (offline) throw AiException("offline", offline = true)
        return when {
            user.contains("Chapter: Broken") -> "Sorry, no JSON today."
            user.startsWith("Read this chapter") ->
                """```json
                {"level":"C1","summary":"Machines and minds.","words":[
                  {"surface":"audacious","lemma":"audacious","kind":"word","level":"C1"},
                  {"surface":"dried up","lemma":"dry up","kind":"phrase","level":"B2"},
                  {"surface":"modest","lemma":"modest","kind":"word","level":"B2"}]}
                ```"""
            user.startsWith("Explain") ->
                """{"pos":"adjective","ipa":"/ɔːˈdeɪʃəs/","meaning":"Bold and willing to take risks.","example":"An audacious plan.","family":["audacity"],"synonyms":["bold"],"collocations":["audacious plan"]}"""
            system.contains("Arabic") -> "جريء"
            else -> "{}"
        }
    }
}

class WordsTest {
    private lateinit var db: FasahaDatabase
    private lateinit var ai: FakeAi
    private lateinit var words: Words
    private val body = "An audacious proposal. Money dried up. A modest sketch, and another audacious idea."

    @BeforeTest
    fun setUp() {
        db = FasahaDatabase(DriverFactory().create(null))
        ai = FakeAi()
        words = Words(db.fasahaQueries) { AiTasks(ai) }
        Secrets.setApiKey("test-key")
        val q = db.fasahaQueries
        q.insertTopic("T", 0, 0, 0)
        q.insertScript(1, "S", "paste", body, 0, 0)
        q.insertChapter(1, 0, "One", body)
    }

    @AfterTest
    fun tearDown() = Secrets.setApiKey(null)

    @Test
    fun aChapterThatFailsDoesNotBlockTheOthers() =
        runBlocking {
            // Sorted first, so it is tried first.
            db.fasahaQueries.insertChapter(1, -1, "Broken", "Some text.")
            words.scanPending()
            assertEquals(4, words.hardWords(1).first().size, "the good chapter was still scanned")
            assertTrue(words.lastError.value != null, "the broken chapter's error is shown")
            val before = ai.calls
            repeat(5) { words.scanPending() }
            assertEquals(before + 2, ai.calls, "the broken chapter is tried at most 3 times in all")
        }

    @Test
    fun structuredOutputSchemasRequireEveryField() {
        val s =
            app.fasaha.ai
                .schemaOf(
                    app.fasaha.ai.ChapterScan
                        .serializer()
                        .descriptor,
                ).toString()
        assertTrue(s.contains("\"required\":[\"level\",\"summary\",\"words\"]"), s)
        assertTrue(s.contains("\"additionalProperties\":false"), s)
        assertTrue(s.contains("\"type\":\"array\""), s)
    }

    @Test
    fun scanMarksEveryPlaceSkipsKnownAndStoresSummaryAndLevel() =
        runBlocking {
            words.markKnown("modest")
            words.scanPending()
            val hard = words.hardWords(1).first()
            assertEquals(listOf("audacious", "dry up", "audacious"), hard.map { it.lemma })
            assertEquals("dried up", body.substring(hard[1].start.toInt(), hard[1].end.toInt()))
            assertEquals("Machines and minds.", words.summary(1).first())
            assertEquals(
                "C1",
                db.fasahaQueries
                    .chapterById(1)
                    .executeAsOne()
                    .level,
            )
            words.scanPending()
            assertEquals(1, ai.calls, "a scanned chapter is never sent again")
        }

    @Test
    fun offlineScanStaysQueued() =
        runBlocking {
            ai.offline = true
            words.scanPending()
            assertEquals(
                1,
                db.fasahaQueries
                    .unscannedChapters()
                    .executeAsList()
                    .size,
            )
            ai.offline = false
            words.scanPending()
            assertEquals(
                0,
                db.fasahaQueries
                    .unscannedChapters()
                    .executeAsList()
                    .size,
            )
        }

    @Test
    fun explanationsAndArabicAreCached() =
        runBlocking {
            val e = words.explain("audacious", "audacious", "An audacious proposal.")
            assertEquals("ɔːˈdeɪʃəs", e.ipa)
            assertEquals(listOf("audacity"), words.extra(e).family)
            words.explain("audacious", "audacious", "Another sentence.")
            assertEquals("جريء", words.arabic("audacious", "audacious", "x"))
            words.arabic("audacious", "audacious", "x")
            assertEquals(2, ai.calls)
        }

    @Test
    fun knownWordRemovesAiMarksAndSavingAndMarkingWork() =
        runBlocking {
            words.scanPending()
            words.markKnown("audacious")
            assertTrue(words.hardWords(1).first().none { it.lemma == "audacious" })
            words.mark(1, body, "sketch", "word")
            assertEquals(
                "me",
                words
                    .hardWords(1)
                    .first()
                    .first { it.lemma == "sketch" }
                    .marked_by,
            )
            words.save("sketch", "sketch", "word", "A modest sketch.", 1, 1, "mine")
            words.save("sketch", "sketch", "word", "A modest sketch.", 1, 1, "mine")
            assertEquals(1, words.saved().first().size, "no duplicates")
        }

    @Test
    fun noKeyGivesAClearMessage() =
        runBlocking {
            Secrets.setApiKey(null)
            val e = assertFailsWith<AiException> { words.explain("x", "x", "x") }
            assertTrue("Settings" in e.message!!)
        }

    @Test
    fun findAllIsWholeWordAndCaseInsensitive() {
        assertEquals(listOf(0..1), Words.findAll("An ant", "an"))
        assertEquals(2, Words.findAll(Splitter.clean("Audacious. audacious!"), "audacious").size)
    }

    @Test
    fun wordSelection() {
        val t = "It's a well-known, quiet revolution."
        assertEquals("well-known", wordAt(t, 9)!!.let { t.substring(it) })
        assertEquals("It's", wordAt(t, 1)!!.let { t.substring(it) })
        val r = growWord(t, wordAt(t, 9)!!, right = true)
        assertEquals("well-known, quiet", t.substring(r))
    }
}
