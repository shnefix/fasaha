package app.fasaha.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.fasaha.ai.AiException
import app.fasaha.ai.AiTasks
import app.fasaha.ai.HighlightCard
import app.fasaha.ai.PracticeFeedback
import app.fasaha.ai.QuickCheck
import app.fasaha.ai.createAi
import app.fasaha.db.FasahaQueries
import app.fasaha.db.Practice
import app.fasaha.db.RecentSaved
import app.fasaha.platform.MnemoCard
import app.fasaha.platform.MnemoLink
import app.fasaha.platform.Prefs
import app.fasaha.platform.Secrets
import app.fasaha.platform.mnemoLink
import app.fasaha.platform.nowMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlin.time.Clock

/** Reading numbers for the Stats screen and the streak widget. */
data class ReadingStats(
    /** Days in a row with at least a minute of reading, ending today (or yesterday). */
    val streak: Int,
    /** Minutes read on each of the last 7 days, oldest first; the last one is today. */
    val week: List<Int>,
    val minutesThisWeek: Int,
    val wordsThisWeek: Int,
    val newWordsThisWeek: Int,
    /** Saved words Mnemo counts as learned (mature). */
    val learned: Int,
)

/**
 * Phase 5, "Learn more": the reading log and streak, cards from highlights, the quick check
 * after a chapter, "Write with your words", and the learned state read back from Mnemo.
 */
class Learn(
    private val q: FasahaQueries,
    private val mnemo: MnemoLink = mnemoLink(),
    private val aiFactory: (String) -> AiTasks = { AiTasks(createAi(it)) },
    /** Today as days since 1970 in the phone's time zone (swapped in tests). */
    private val today: () -> Long = ::localDay,
) {
    private val io = Dispatchers.IO
    private val json = Json { ignoreUnknownKeys = true }
    private var cached: Pair<String, AiTasks>? = null

    private fun tasks(): AiTasks {
        val key = Secrets.apiKey() ?: throw AiException("Add your AI key in Settings to use this.")
        cached?.let { (k, t) -> if (k == key) return t }
        return aiFactory(key).also { cached = key to it }
    }

    // ---- Reading log, stats and streak ----

    /** Bumped on every log write so the stats screen and widget can refresh. */
    private var logged = 0L
    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes

    /** Adds reading time and words to today's row. */
    suspend fun log(
        seconds: Long,
        words: Long = 0,
    ) = withContext(io) {
        if (seconds <= 0 && words <= 0) return@withContext
        val d = today()
        q.transaction {
            q.startDay(d)
            q.logReading(seconds.coerceAtLeast(0), words.coerceAtLeast(0), d)
        }
        _changes.value++
        // The streak widget: redraw every 5 minutes of reading (and the first minute, when a day starts counting).
        logged += seconds
        if (seconds > 0 && (logged % 300 == 0L || logged == 60L)) runCatching { app.fasaha.platform.refreshWidgets() }
    }

    suspend fun stats(): ReadingStats =
        withContext(io) {
            val t = today()
            val rows = q.readingSince(t - 6).executeAsList().associateBy { it.day }
            val week = (6 downTo 0).map { ((rows[t - it]?.seconds ?: 0L) / 60).toInt() }
            val weekStartMillis = nowMillis() - 7L * 86_400_000L
            ReadingStats(
                streak = streak(q.readingDays().executeAsList(), t),
                week = week,
                minutesThisWeek = week.sum(),
                wordsThisWeek = rows.values.sumOf { it.words_read }.toInt(),
                newWordsThisWeek = q.savedSince(weekStartMillis).executeAsOne().toInt(),
                learned = q.learnedLemmas().executeAsList().size,
            )
        }

    // ---- Learned state from Mnemo ----

    fun learnedLemmas(): Flow<List<String>> = q.learnedLemmas().asFlow().mapToList(io)

    /** Asks Mnemo how each sent word is doing. Quietly does nothing when Mnemo isn't there. */
    suspend fun refreshLearned() =
        withContext(io) {
            val sent = q.sentNotes().executeAsList()
            if (sent.isEmpty()) return@withContext
            val states =
                runCatching {
                    if (!mnemo.available()) return@withContext
                    mnemo.status(sent.map { it.mnemo_note_id!! }.toLongArray())
                }.getOrNull() ?: return@withContext
            q.transaction {
                sent.forEachIndexed { i, w -> states.getOrNull(i)?.let { q.setMnemoState(it.toLong(), w.lemma) } }
            }
        }

    // ---- Cards from highlights ----

    /** Asks the AI for a card from [highlight]; show it before [sendCard]. */
    suspend fun makeCard(
        highlight: String,
        context: String,
        blank: Boolean,
    ): HighlightCard = withContext(io) { tasks().highlightCard(highlight, context, blank) }

    /** Sends a highlight card to Mnemo, in the script's topic deck. */
    suspend fun sendCard(
        card: HighlightCard,
        highlight: String,
        scriptId: Long,
    ) = withContext(io) {
        val topic =
            q
                .scriptById(scriptId)
                .executeAsOneOrNull()
                ?.let { s -> q.topicName(s.topic_id).executeAsOneOrNull() }
                .orEmpty()
        mnemo.add(
            MnemoCard(
                word = card.front,
                lemma = card.front,
                meaning = card.back,
                ipa = "",
                example = "",
                sentence = highlight,
                topic = topic,
                level = "highlight",
            ),
        )
    }

    fun mnemoAvailable(): Boolean = runCatching { mnemo.available() }.getOrDefault(false)

    // ---- Quick check after a chapter ----

    /** The chapter's check, made once by the AI and then kept. */
    suspend fun quickCheck(
        chapterId: Long,
        title: String,
        body: String,
    ): QuickCheck =
        withContext(io) {
            q.quickCheckOf(chapterId).executeAsOneOrNull()?.let { saved ->
                runCatching { json.decodeFromString(QuickCheck.serializer(), saved) }.getOrNull()?.let { return@withContext it }
            }
            val words =
                q
                    .hardWordsOfChapter(chapterId)
                    .executeAsList()
                    .map { it.surface }
                    .distinctBy { it.lowercase() }
            val check = tasks().quickCheck(title, body, words)
            val clean =
                check.copy(
                    questions = check.questions.filter { it.options.size >= 2 && it.answer in it.options.indices }.take(3),
                    pairs =
                        check.pairs.filter { it.word.isNotBlank() && it.meaning.isNotBlank() }.distinctBy { it.word.lowercase() }.take(
                            5,
                        ),
                )
            if (clean.questions.isEmpty() && clean.pairs.isEmpty()) throw AiException("The check could not be made. Try again.")
            q.putQuickCheck(chapterId, json.encodeToString(QuickCheck.serializer(), clean))
            clean
        }

    // ---- Write with your words ----

    /** True once a week (or the first time) when there's at least one saved word to practise. */
    fun practiceDue(): Boolean {
        val last = Prefs.get(PRACTICE_AT)?.toLongOrNull() ?: 0L
        return nowMillis() - last > 7L * 86_400_000L
    }

    suspend fun practiceWords(): List<RecentSaved> = withContext(io) { q.recentSaved(3).executeAsList() }

    suspend fun checkPractice(
        lemma: String,
        meaning: String,
        sentence: String,
    ): PracticeFeedback =
        withContext(io) {
            val f = tasks().practice(lemma, meaning, sentence.trim())
            q.insertPractice(lemma, sentence.trim(), if (f.correct) 1 else 0, f.feedback, f.better, nowMillis())
            Prefs.set(PRACTICE_AT, nowMillis().toString())
            f
        }

    fun practiceOf(lemma: String): Flow<List<Practice>> = q.practiceOf(lemma).asFlow().mapToList(io)

    companion object {
        private const val PRACTICE_AT = "practice.at"

        /** Days in a row ending today, or ending yesterday when today has no reading yet. */
        fun streak(
            daysDesc: List<Long>,
            today: Long,
        ): Int {
            val set = daysDesc.toSet()
            var d = if (today in set) today else today - 1
            var n = 0
            while (d in set) {
                n++
                d--
            }
            return n
        }
    }
}

fun localDay(): Long =
    Clock.System
        .now()
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date
        .toEpochDays()
        .toLong()
