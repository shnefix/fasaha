package app.fasaha

import app.fasaha.ai.Ai
import app.fasaha.ai.AiTasks
import app.fasaha.data.DriverFactory
import app.fasaha.data.Learn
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
import kotlin.test.assertTrue

/** Mnemo that reports every note as learned and records added cards. */
private class LearnedMnemo : MnemoLink {
    val cards = mutableListOf<MnemoCard>()

    override fun available() = true

    override fun add(card: MnemoCard): MnemoAdded {
        cards += card
        return MnemoAdded(cards.size.toLong(), false)
    }

    override fun status(noteIds: LongArray) = IntArray(noteIds.size) { 2 }

    override fun renameTopic(
        from: String,
        to: String,
    ) = false
}

/** Answers each prompt with a fixed JSON and counts the calls. */
private class ScriptedAi : Ai {
    var calls = 0

    override suspend fun ask(
        model: String,
        system: String,
        user: String,
        maxTokens: Long,
    ): String {
        calls++
        return when {
            "questions" in user ->
                """{"questions":[{"question":"Why?","options":["a","b","c"],"answer":1},{"question":"Bad","options":["x"],"answer":4}],""" +
                    """"pairs":[{"word":"scathing","meaning":"very critical"},{"word":"humble","meaning":"modest"}]}"""
            "_____" in user -> """{"word":"scathing","front":"A _____ verdict.","back":"scathing — very critical"}"""
            else -> """{"correct":true,"feedback":"Nice use.","better":"A better one."}"""
        }
    }
}

class LearnTest {
    private lateinit var db: FasahaDatabase
    private lateinit var ai: ScriptedAi
    private lateinit var mnemo: LearnedMnemo
    private var day = 20_000L
    private lateinit var learn: Learn

    @BeforeTest
    fun setUp() {
        db = FasahaDatabase(DriverFactory().create(null))
        ai = ScriptedAi()
        mnemo = LearnedMnemo()
        learn = Learn(db.fasahaQueries, mnemo, { AiTasks(ai) }, { day })
        Secrets.setApiKey("test-key")
        val q = db.fasahaQueries
        q.insertTopic("History of tech", 0, 0, 0)
        q.insertScript(1, "S", "paste", "A scathing verdict.", 0, 0)
        q.insertChapter(1, 0, "One", "A scathing verdict.")
    }

    @AfterTest
    fun tearDown() = Secrets.setApiKey(null)

    @Test
    fun streakCountsDaysInARowEndingTodayOrYesterday() {
        assertEquals(3, Learn.streak(listOf(10, 9, 8, 6), 10))
        assertEquals(3, Learn.streak(listOf(9, 8, 7), 10))
        assertEquals(0, Learn.streak(listOf(8, 7), 10))
        assertEquals(0, Learn.streak(emptyList(), 10))
    }

    @Test
    fun logAddsUpTimeAndWordsPerDay() =
        runBlocking<Unit> {
            day = 100
            learn.log(60, 120)
            day = 101
            learn.log(30)
            learn.log(45, 10)
            val s = learn.stats()
            assertEquals(2, s.streak)
            assertEquals(listOf(0, 0, 0, 0, 0, 1, 1), s.week)
            assertEquals(130, s.wordsThisWeek)
        }

    @Test
    fun quickCheckIsMadeOnceThenCachedAndCleaned() =
        runBlocking<Unit> {
            val first = learn.quickCheck(1, "One", "A scathing verdict.")
            assertEquals(1, first.questions.size, "the bad question is dropped")
            assertEquals(2, first.pairs.size)
            val again = learn.quickCheck(1, "One", "A scathing verdict.")
            assertEquals(first, again)
            assertEquals(1, ai.calls)
        }

    @Test
    fun highlightCardGoesToMnemoInTheTopicDeck() =
        runBlocking<Unit> {
            val card = learn.makeCard("A scathing verdict.", "A scathing verdict.", blank = true)
            assertEquals("A _____ verdict.", card.front)
            learn.sendCard(card, "A scathing verdict.", 1)
            val sent = mnemo.cards.single()
            assertEquals("A _____ verdict.", sent.word)
            assertEquals("History of tech", sent.topic)
            assertEquals("highlight", sent.level)
        }

    @Test
    fun practiceIsSavedAndLearnedStateComesFromMnemo() =
        runBlocking<Unit> {
            val q = db.fasahaQueries
            q.saveWord("scathing", "scathing", "word", "A scathing verdict.", 1, 1, "c1", 0)
            q.setMnemoNote(7, "scathing")
            app.fasaha.platform.Prefs
                .set("practice.at", "0")
            assertTrue(learn.practiceDue())
            val f = learn.checkPractice("scathing", "very critical", "  Her review was scathing. ")
            assertTrue(f.correct)
            assertEquals(
                "Her review was scathing.",
                learn
                    .practiceOf("scathing")
                    .first()
                    .single()
                    .sentence,
            )
            assertTrue(!learn.practiceDue())
            learn.refreshLearned()
            assertEquals(listOf("scathing"), learn.learnedLemmas().first())
            assertEquals(1, learn.stats().learned)
        }
}
