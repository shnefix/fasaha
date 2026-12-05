package app.fasaha.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import app.fasaha.ai.AiAccess
import app.fasaha.ai.AiException
import app.fasaha.ai.AiTasks
import app.fasaha.ai.ChapterScan
import app.fasaha.ai.WordInfo
import app.fasaha.ai.WriteStyle
import app.fasaha.ai.createAi
import app.fasaha.db.Bookmark
import app.fasaha.db.FasahaQueries
import app.fasaha.db.Hard_word
import app.fasaha.db.Known_word
import app.fasaha.db.SavedWords
import app.fasaha.db.Sentence_note
import app.fasaha.db.Word_entry
import app.fasaha.domain.Sentences
import app.fasaha.platform.MnemoCard
import app.fasaha.platform.MnemoLink
import app.fasaha.platform.Prefs
import app.fasaha.platform.Secrets
import app.fasaha.platform.isAvailable
import app.fasaha.platform.mnemoLink
import app.fasaha.platform.nowMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** A place where a word appears: for "You met this word in N scripts". */
data class Sighting(
    val scriptId: Long,
    val scriptTitle: String,
    val chapterIdx: Int,
    val sentence: String,
)

/**
 * Phase 2: hard words, the word sheet, saved and known words, summaries, sentence notes and bookmarks.
 * AI calls go through [tasks]; [aiFactory] is swapped in tests.
 */
class Words(
    private val q: FasahaQueries,
    private val mnemo: MnemoLink = mnemoLink(),
    private val aiFactory: (String) -> AiTasks = { AiTasks(createAi(it)) },
) {
    private val io = Dispatchers.IO
    private val json = Json { ignoreUnknownKeys = true }
    private val ai = AiAccess(aiFactory)
    private val scanLock = Mutex()

    /** Chapters whose scan failed in this run of the app (tried again after a restart), and how often. */
    private val failures = mutableMapOf<Long, Int>()

    /** Number of chapters still waiting for their AI scan (shown as "Marking words…"). */
    private val _pending = MutableStateFlow(0)
    val pending: StateFlow<Int> = _pending

    /** Bumped when there may be new chapters to scan; the app runs [scanPending] on each change. */
    val scanRequests = MutableStateFlow(0)

    fun requestScan() {
        scanRequests.value++
    }

    /** The last scan error, e.g. a refused key. */
    val lastError = MutableStateFlow<String?>(null)

    fun hasKey(): Boolean = !Secrets.apiKey().isNullOrBlank()

    private fun tasks(): AiTasks = ai.tasks()

    /** Checks [key] with the AI service before it is saved. Throws [AiException] when it doesn't work. */
    suspend fun checkKey(key: String) = ai.check(key)

    /** Write with AI: a whole script on [topic] in [style], streamed to [onText]. */
    suspend fun writeScript(
        topic: String,
        style: WriteStyle,
        onText: (String) -> Unit,
    ): String = tasks().writeScript(topic, style, onText)

    var summariesOn: Boolean
        get() = Prefs.get(Prefs.SUMMARIES) != "0"
        set(v) = Prefs.set(Prefs.SUMMARIES, if (v) "1" else "0")

    // ---- Hard-word marking ----

    /**
     * Scans every chapter not scanned yet: hard words, level and summary in one call per chapter.
     * When a call can't work now (offline, key refused, too many requests), the queue waits for the
     * next run. When one chapter fails on its own, the others go on; that chapter is tried again in
     * later runs, at most [MAX_TRIES] times until the app restarts, so it never blocks the rest or
     * keeps costing calls.
     */
    suspend fun scanPending() =
        withContext(io) {
            if (!hasKey()) return@withContext
            scanLock.withLock {
                val todo = q.unscannedChapters().executeAsList().filter { (failures[it.id] ?: 0) < MAX_TRIES }
                _pending.value = todo.size
                var chapterError: String? = null
                var stopError: String? = null
                for (c in todo) {
                    try {
                        val skip = q.knownWords().executeAsList().map { it.lemma }
                        val scan = tasks().scanChapter(c.title, c.body, skip)
                        saveScan(c.id, c.body, scan, skip.toSet())
                        failures.remove(c.id)
                    } catch (e: AiException) {
                        if (e.stopsQueue) {
                            stopError = e.message
                            break
                        }
                        failures[c.id] = (failures[c.id] ?: 0) + 1
                        chapterError = e.message
                    } catch (e: Exception) {
                        failures[c.id] = (failures[c.id] ?: 0) + 1
                        chapterError = "Marking words failed: ${e.message}"
                    } finally {
                        _pending.value = (_pending.value - 1).coerceAtLeast(0)
                    }
                }
                lastError.value = stopError ?: chapterError
                _pending.value = q.unscannedChapters().executeAsList().count { (failures[it.id] ?: 0) < MAX_TRIES }
            }
        }

    /** Stores one chapter's scan: its hard words (except [known] ones), summary and level. */
    internal fun saveScan(
        chapterId: Long,
        body: String,
        scan: ChapterScan,
        known: Set<String>,
    ) = q.transaction {
        q.deleteHardWordsOfChapter(chapterId)
        for (w in scan.words) {
            val lemma = w.lemma.trim().lowercase()
            if (lemma.isEmpty() || lemma in known) continue
            for (r in findAll(body, w.surface)) {
                q.insertHardWord(chapterId, r.first.toLong(), (r.last + 1).toLong(), body.substring(r), lemma, w.kind, "ai")
            }
        }
        if (scan.summary.isNotBlank()) q.putSummary(chapterId, scan.summary.trim())
        q.setScanned(normalLevel(scan.level), chapterId)
    }

    private fun normalLevel(l: String): String = Regex("""[ABC][12]""").find(l.uppercase())?.value ?: "B2"

    fun hardWords(chapterId: Long): Flow<List<Hard_word>> = q.hardWordsOfChapter(chapterId).asFlow().mapToList(io)

    fun savedLemmas(): Flow<List<String>> = q.savedLemmas().asFlow().mapToList(io)

    fun summary(chapterId: Long): Flow<String?> = q.summaryOf(chapterId).asFlow().mapToOneOrNull(io)

    /** "Mark as hard word": marks every place [surface] appears in the chapter. */
    suspend fun mark(
        chapterId: Long,
        body: String,
        surface: String,
        kind: String,
    ) = withContext(io) {
        val lemma = surface.trim().lowercase()
        q.removeKnown(lemma)
        q.transaction {
            for (r in findAll(body, surface.trim())) {
                q.deleteHardWordAt(chapterId, (r.last + 1).toLong(), r.first.toLong())
                q.insertHardWord(chapterId, r.first.toLong(), (r.last + 1).toLong(), body.substring(r), lemma, kind, "me")
            }
        }
    }

    /** Removes the marks of [w] in its chapter. */
    suspend fun unmark(w: Hard_word) =
        withContext(io) {
            q.transaction {
                q.hardWordsOfChapter(w.chapter_id).executeAsList().filter { it.lemma == w.lemma }.forEach {
                    q.deleteHardWordAt(it.chapter_id, it.end, it.start)
                }
            }
        }

    // ---- Known words ----

    fun known(): Flow<List<Known_word>> = q.knownWords().asFlow().mapToList(io)

    /** "I know this word": no underline anywhere, now or in later scans. */
    suspend fun markKnown(lemma: String) =
        withContext(io) {
            q.transaction {
                q.addKnown(lemma, nowMillis())
                q.deleteHardWordsByLemma(lemma)
            }
        }

    suspend fun unknow(lemma: String) =
        withContext(io) {
            q.transaction {
                q.tombstone("known_word", lemma)
                q.removeKnown(lemma)
            }
        }

    // ---- Word sheet ----

    fun entry(lemma: String): Flow<Word_entry?> = q.wordEntry(lemma).asFlow().mapToOneOrNull(io)

    /** The cached explanation, or one fetched now (a word never costs a second call). */
    suspend fun explain(
        lemma: String,
        surface: String,
        sentence: String,
    ): Word_entry =
        withContext(io) {
            q.wordEntry(lemma).executeAsOneOrNull()?.let { return@withContext it }
            val info = tasks().explainWord(surface, sentence)
            q.putWordEntry(
                lemma,
                info.pos,
                info.ipa.trim('/'),
                info.meaning,
                info.example,
                json.encodeToString(WordInfo.serializer(), info),
                null,
                nowMillis(),
            )
            q.wordEntry(lemma).executeAsOne()
        }

    fun extra(e: Word_entry): WordInfo = runCatching { json.decodeFromString(WordInfo.serializer(), e.extra) }.getOrDefault(WordInfo())

    suspend fun arabic(
        lemma: String,
        surface: String,
        sentence: String,
    ): String =
        withContext(io) {
            q
                .wordEntry(lemma)
                .executeAsOneOrNull()
                ?.arabic
                ?.let { return@withContext it }
            val a = tasks().arabic(surface, sentence)
            q.setArabic(a, lemma)
            a
        }

    /** Every other place the word appears in the library. */
    suspend fun sightings(
        lemma: String,
        surface: String,
        exceptChapter: Long,
    ): List<Sighting> =
        withContext(io) {
            val needle = surface.lowercase().takeIf { it.length >= lemma.length } ?: lemma
            val chapters = (q.chaptersContaining(lemma).executeAsList() + q.chaptersContaining(needle).executeAsList()).distinctBy { it.id }
            chapters.mapNotNull { c ->
                if (c.id == exceptChapter) return@mapNotNull null
                val r = findAll(c.body, lemma).firstOrNull() ?: findAll(c.body, needle).firstOrNull() ?: return@mapNotNull null
                val s = Sentences.at(c.body, r.first)
                Sighting(c.script_id, c.script_title, c.idx.toInt(), c.body.substring(s.first, s.last + 1))
            }
        }

    // ---- Saved words ----

    fun saved(): Flow<List<SavedWords>> = q.savedWords().asFlow().mapToList(io)

    suspend fun save(
        lemma: String,
        surface: String,
        kind: String,
        sentence: String,
        scriptId: Long,
        chapterId: Long,
        level: String,
    ) = withContext(io) { q.saveWord(lemma, surface, kind, sentence, scriptId, chapterId, level, nowMillis()) }

    suspend fun unsave(lemma: String) =
        withContext(io) {
            q.transaction {
                q.tombstone("saved_word", lemma)
                q.unsaveWord(lemma)
            }
        }

    // ---- Mnemo ----

    fun mnemoAvailable(): Boolean = mnemo.isAvailable()

    /**
     * Sends a saved word to Mnemo as a vocab card (fetching its explanation first if needed).
     * Returns true when Mnemo already had it. Throws when Mnemo or the AI can't be reached.
     */
    suspend fun sendToMnemo(lemma: String): Boolean =
        withContext(io) {
            var w = q.savedWordForMnemo(lemma).executeAsOneOrNull() ?: error("“$lemma” isn't saved.")
            if (w.meaning == null) {
                explain(w.lemma, w.surface, w.sentence)
                w = q.savedWordForMnemo(lemma).executeAsOne()
            }
            val i = w.sentence.indexOf(w.surface, ignoreCase = true)
            val bold =
                if (i < 0) {
                    w.sentence
                } else {
                    w.sentence.substring(0, i) + "**" + w.sentence.substring(i, i + w.surface.length) + "**" +
                        w.sentence.substring(i + w.surface.length)
                }
            val added =
                mnemo.add(
                    MnemoCard(
                        word = if (w.kind == "phrase") w.surface else w.lemma,
                        lemma = w.lemma,
                        meaning = w.meaning.orEmpty(),
                        ipa = w.ipa.orEmpty().let { if (it.isBlank()) "" else "/$it/" },
                        example = w.example.orEmpty(),
                        sentence = bold,
                        topic = w.topic_name.orEmpty(),
                        level = w.level,
                    ),
                )
            q.setMnemoNote(added.noteId, lemma)
            added.duplicate
        }

    /** Sends every saved word not in Mnemo yet. Returns how many went, and the first error. */
    suspend fun sendAllToMnemo(): Pair<Int, String?> =
        withContext(io) {
            var sent = 0
            var firstError: String? = null
            for (lemma in q.notInMnemo().executeAsList()) {
                runCatching { sendToMnemo(lemma) }
                    .onSuccess { sent++ }
                    .onFailure { if (firstError == null) firstError = it.message ?: "Couldn't send “$lemma”." }
            }
            sent to firstError
        }

    /** Keeps the topic's sub-deck in Mnemo in step with a renamed topic. */
    suspend fun renameTopicInMnemo(
        from: String,
        to: String,
    ) = withContext(io) { if (from != to) runCatching { mnemo.renameTopic(from, to) } }

    // ---- Sentences ----

    suspend fun explainSentence(
        chapterId: Long,
        range: IntRange,
        sentence: String,
    ): Sentence_note =
        withContext(io) {
            val s = range.first.toLong()
            val e = (range.last + 1).toLong()
            q.sentenceNote(chapterId, s, e).executeAsOneOrNull()?.let { return@withContext it }
            val info = tasks().explainSentence(sentence)
            q.putSentenceNote(chapterId, s, e, info.plain, info.meaning, null)
            q.sentenceNote(chapterId, s, e).executeAsOne()
        }

    suspend fun sentenceArabic(
        note: Sentence_note,
        sentence: String,
    ): String =
        withContext(io) {
            note.arabic?.let { return@withContext it }
            val a = tasks().arabicSentence(sentence)
            q.putSentenceNote(note.chapter_id, note.start, note.end, note.plain, note.meaning, a)
            a
        }

    // ---- Bookmarks ----

    fun bookmarks(scriptId: Long) = q.bookmarksOfScript(scriptId).asFlow().mapToList(io)

    suspend fun toggleBookmark(
        chapterId: Long,
        paragraph: Int,
        on: Boolean,
    ) = withContext(io) {
        if (on) {
            q.toggleBookmarkAdd(chapterId, paragraph.toLong(), nowMillis())
        } else {
            q.transaction {
                q.chapterKey(chapterId)?.let { q.tombstone("bookmark", SyncKeys.bookmark(it, paragraph.toString())) }
                q.deleteBookmark(chapterId, paragraph.toLong())
            }
        }
    }

    fun chapterBookmarks(
        scriptId: Long,
        chapterId: Long,
    ): Flow<List<Bookmark>> =
        q
            .bookmarksOfScript(
                scriptId,
            ) { id, chapter_id, paragraph, created_at, _, _, _ -> Bookmark(id, chapter_id, paragraph, created_at) }
            .asFlow()
            .mapToList(io)

    companion object {
        private const val MAX_TRIES = 3

        /** One whole-word, case-insensitive pattern for any of [words] (longest first), or null for none. */
        fun anyOf(words: Collection<String>): Regex? {
            val alternatives =
                words
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .sortedByDescending { it.length }
            if (alternatives.isEmpty()) return null
            return Regex(
                """(?<![\p{L}\p{N}])(?:""" + alternatives.joinToString("|") { Regex.escape(it) } + """)(?![\p{L}\p{N}])""",
                RegexOption.IGNORE_CASE,
            )
        }

        /** Every whole-word, case-insensitive match of [needle] in [body]. */
        fun findAll(
            body: String,
            needle: String,
        ): List<IntRange> {
            val n = needle.trim()
            if (n.isEmpty()) return emptyList()
            val re = Regex("""(?<![\p{L}\p{N}])""" + Regex.escape(n) + """(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
            return re.findAll(body).map { it.range }.toList()
        }
    }
}
