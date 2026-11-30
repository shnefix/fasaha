package app.fasaha

import app.fasaha.ai.Ai
import app.fasaha.ai.AiTasks
import app.fasaha.data.DriverFactory
import app.fasaha.data.Words
import app.fasaha.db.FasahaDatabase
import app.fasaha.platform.MnemoAdded
import app.fasaha.platform.MnemoCard
import app.fasaha.platform.MnemoLink
import app.fasaha.platform.Secrets
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** A fake Mnemo inbox: dedupes by lemma like the real one. */
private class FakeMnemo : MnemoLink {
    val cards = mutableListOf<MnemoCard>()
    var renamed: Pair<String, String>? = null

    override fun available() = true

    override fun add(card: MnemoCard): MnemoAdded {
        val i = cards.indexOfFirst { it.lemma == card.lemma }
        if (i >= 0) return MnemoAdded(i + 1L, true)
        cards += card
        return MnemoAdded(cards.size.toLong(), false)
    }

    override fun status(noteIds: LongArray) = IntArray(noteIds.size) { 0 }

    override fun renameTopic(
        from: String,
        to: String,
    ): Boolean {
        renamed = from to to
        return true
    }
}

private object ExplainAi : Ai {
    override suspend fun ask(
        model: String,
        system: String,
        user: String,
        maxTokens: Long,
    ) = """{"pos":"adjective","ipa":"/ɔːˈdeɪʃəs/","meaning":"Bold.","example":"An audacious plan.",""" +
        """"family":[],"synonyms":[],"collocations":[]}"""
}

class MnemoTest {
    private lateinit var db: FasahaDatabase
    private lateinit var mnemo: FakeMnemo
    private lateinit var words: Words

    @BeforeTest
    fun setUp() {
        db = FasahaDatabase(DriverFactory().create(null))
        mnemo = FakeMnemo()
        words = Words(db.fasahaQueries, mnemo) { AiTasks(ExplainAi) }
        Secrets.setApiKey("test-key")
        val q = db.fasahaQueries
        q.insertTopic("History of tech", 0, 0, 0)
        q.insertScript(1, "S", "paste", "An Audacious proposal.", 0, 0)
        q.insertChapter(1, 0, "One", "An Audacious proposal.")
    }

    @AfterTest
    fun tearDown() = Secrets.setApiKey(null)

    @Test
    fun sendsCardWithBoldSentenceTopicAndLevel() =
        runBlocking<Unit> {
            words.save("audacious", "Audacious", "word", "An Audacious proposal.", 1, 1, "c1")
            assertFalse(words.sendToMnemo("audacious"))
            val c = mnemo.cards.single()
            assertEquals("audacious", c.word)
            assertEquals("Bold.", c.meaning)
            assertEquals("/ɔːˈdeɪʃəs/", c.ipa)
            assertEquals("An **Audacious** proposal.", c.sentence)
            assertEquals("History of tech", c.topic)
            assertEquals("c1", c.level)
            assertNotNull(
                words
                    .saved()
                    .first()
                    .single()
                    .mnemo_note_id,
            )
        }

    @Test
    fun sendAllSkipsWordsAlreadySentAndReportsDuplicates() =
        runBlocking<Unit> {
            words.save("audacious", "Audacious", "word", "An Audacious proposal.", 1, 1, "c1")
            words.save("proposal", "proposal", "word", "An Audacious proposal.", 1, 1, "mine")
            assertEquals(2 to null, words.sendAllToMnemo())
            assertEquals(0 to null, words.sendAllToMnemo())
            assertTrue(words.sendToMnemo("audacious"))
            assertEquals(2, mnemo.cards.size)
        }

    @Test
    fun renamingATopicRenamesItsSubDeck() =
        runBlocking<Unit> {
            words.renameTopicInMnemo("History of tech", "Tech history")
            assertEquals("History of tech" to "Tech history", mnemo.renamed)
        }
}
