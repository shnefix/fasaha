package app.fasaha.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.db.SqlDriver
import app.fasaha.db.AllHighlights
import app.fasaha.db.AllScripts
import app.fasaha.db.Chapter
import app.fasaha.db.FasahaDatabase
import app.fasaha.db.FasahaQueries
import app.fasaha.db.Highlight
import app.fasaha.db.SavedWords
import app.fasaha.db.Script
import app.fasaha.db.Topic
import app.fasaha.domain.SplitChapter
import app.fasaha.domain.Splitter
import app.fasaha.listen.Listener
import app.fasaha.listen.Speech
import app.fasaha.listen.listenActive
import app.fasaha.listen.speechEngine
import app.fasaha.platform.Prefs
import app.fasaha.platform.nowMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/** Topic colours, picked in turn for new topics (ARGB). */
val TOPIC_COLORS =
    listOf(0xFF62E3E0, 0xFFFFD166, 0xFFF4A582, 0xFFB8B5F0, 0xFF7CC6A4, 0xFFE0574A, 0xFF5FA8E8, 0xFFD8EC7A)

class Repository(
    private val driver: SqlDriver,
) {
    private val db = FasahaDatabase(driver)

    /** Phase 6: JSON export and restore of everything. */
    val backup by lazy { Backup(driver, db) }

    /** Phase 7: sync across phones through the Google account. */
    val sync by lazy { Sync(backup) }
    private val q = db.fasahaQueries
    private val io = Dispatchers.IO

    /** Phase 2 word features. */
    val words = Words(q)

    /** Phase 5: reading stats, highlight cards, quick checks, practice and learned words. */
    val learn = Learn(q)

    /** Downloadable stories (`catalog/` on GitHub). */
    val catalog = Catalog(db, words)

    /** Story downloads that keep going when you leave the Get stories page. */
    val downloads by lazy { Downloads(catalog) }

    /** Listen (phase 5): one player for the whole app, shared with the Android media service. */
    private val listenerLazy =
        lazy {
            Listener(this, speechEngine()).also { l ->
                l.onActive = { listenActive(it) }
            }
        }
    val listener: Listener by listenerLazy

    init {
        // "Say it" on a word pauses Listen first, so the two never talk over each other.
        Speech.beforeSpeak = { if (listenerLazy.isInitialized() && listener.state.value.playing) listener.pause() }
    }

    /** After a delete: stops Listen if the story it was reading is gone. */
    private fun stopListenIfGone() {
        if (!listenerLazy.isInitialized()) return
        val st = listener.state.value
        if (st.active && q.scriptById(st.scriptId).executeAsOneOrNull() == null) listener.closeLater()
    }

    suspend fun search(query: String): SearchResults = withContext(io) { q.search(query) }

    fun topics(): Flow<List<Topic>> = q.allTopics().asFlow().mapToList(io)

    fun scripts(): Flow<List<AllScripts>> = q.allScripts().asFlow().mapToList(io)

    fun highlights(): Flow<List<AllHighlights>> = q.allHighlights().asFlow().mapToList(io)

    fun chapterHighlights(chapterId: Long): Flow<List<Highlight>> = q.highlightsOfChapter(chapterId).asFlow().mapToList(io)

    suspend fun script(id: Long): Script? = withContext(io) { q.scriptById(id).executeAsOneOrNull() }

    suspend fun chapters(scriptId: Long): List<Chapter> = withContext(io) { q.chaptersOf(scriptId).executeAsList() }

    suspend fun addTopic(name: String): Long =
        withContext(io) {
            db.transactionWithResult {
                val n = q.allTopics().executeAsList().size
                q.insertTopic(name.trim(), TOPIC_COLORS[n % TOPIC_COLORS.size], n.toLong(), nowMillis())
                q.lastId().executeAsOne()
            }
        }

    suspend fun updateTopic(
        id: Long,
        name: String,
        color: Long,
    ) = withContext(io) {
        val old = q.topicName(id).executeAsOneOrNull()
        q.updateTopic(name.trim(), color, id)
        if (old != null) words.renameTopicInMnemo(old, name.trim())
    }

    suspend fun deleteTopic(id: Long) =
        withContext(io) {
            db.transaction {
                q.topicName(id).executeAsOneOrNull()?.let { q.tombstone("topic", SyncKeys.topic(it)) }
                q.scriptsOfTopic(id).executeAsList().forEach { q.tombstoneScript(it.id) }
                q.deleteTopic(id)
            }
            stopListenIfGone()
        }

    /** Saves a script with its chapters; returns the new script id. */
    suspend fun addScript(
        topicId: Long,
        title: String,
        source: String,
        rawText: String,
        chapters: List<SplitChapter>,
    ): Long =
        withContext(io) {
            db.transactionWithResult {
                val now = nowMillis()
                q.insertScript(topicId, title.trim(), source, rawText, now, now)
                val id = q.lastId().executeAsOne()
                chapters.forEachIndexed { i, c -> q.insertChapter(id, i.toLong(), c.title, c.body) }
                id
            }
        }

    /** Today's sentence: one highlight, the same all day, a different one each day. */
    suspend fun dailySentence(day: Long): AllHighlights? =
        withContext(io) {
            val all = q.allHighlights().executeAsList()
            if (all.isEmpty()) null else all.sortedBy { it.id }[(day % all.size).toInt()]
        }

    suspend fun moveScript(
        id: Long,
        topicId: Long,
    ) = withContext(io) { q.moveScript(topicId, nowMillis(), id) }

    suspend fun deleteScript(id: Long) =
        withContext(io) {
            db.transaction {
                q.tombstoneScript(id)
                q.deleteScript(id)
            }
            stopListenIfGone()
        }

    suspend fun savePosition(
        scriptId: Long,
        chapter: Int,
        paragraph: Int,
    ) = withContext(io) { q.savePosition(chapter.toLong(), paragraph.toLong(), nowMillis(), scriptId) }

    /** The story was read or heard to its last line: it moves to the Finished shelf. */
    suspend fun markFinished(scriptId: Long) =
        withContext(io) {
            if (q.scriptById(scriptId).executeAsOneOrNull()?.finished_at == null) q.setFinished(nowMillis(), scriptId)
        }

    /** Opening a finished story reads it again from the start. */
    suspend fun startAgain(scriptId: Long) =
        withContext(io) {
            db.transaction {
                q.setFinished(null, scriptId)
                q.savePosition(0, 0, nowMillis(), scriptId)
            }
        }

    suspend fun addHighlight(
        chapterId: Long,
        start: Int,
        end: Int,
        text: String,
    ) = withContext(io) { q.insertHighlight(chapterId, start.toLong(), end.toLong(), text, null, nowMillis()) }

    suspend fun setNote(
        id: Long,
        note: String?,
    ) = withContext(io) { q.updateNote(note?.trim()?.ifBlank { null }, id) }

    suspend fun deleteHighlight(id: Long) =
        withContext(io) {
            db.transaction {
                q.highlightPlace(id).executeAsOneOrNull()?.let { h ->
                    val chapter = SyncKeys.chapter(SyncKeys.script(h.catalog_id, h.title, h.raw_text), h.chapter_idx.toString())
                    q.tombstone("highlight", SyncKeys.highlight(chapter, h.start.toString(), h.end.toString()))
                }
                q.deleteHighlight(id)
            }
        }

    /**
     * On every start. The first start adds the default topics and the AI history story; stories
     * from the built-in days are marked as catalog stories, so their new versions show as updates.
     */
    suspend fun seedIfNeeded() =
        withContext(io) {
            // The library itself says whether this is a first start: lost preferences must
            // never add the starter topics and story a second time.
            if (Prefs.get(Prefs.SEEDED) == null && q.allTopics().executeAsList().isNotEmpty()) Prefs.set(Prefs.SEEDED, "6")
            if (Prefs.get(Prefs.SEEDED) == null) {
                val topicIds = listOf(SeedScript.TOPIC, "Science", "Psychology").map { addTopic(it) }
                val split = Splitter.split(SeedScript.TEXT)
                val id = addScript(topicIds.first(), SeedScript.TITLE, "catalog", SeedScript.TEXT, split.chapters)
                q.setCatalog(SeedScript.CATALOG_ID, 1, id)
                Prefs.set(Prefs.SEEDED, "6")
            }
            catalog.adoptLegacy()
        }
}

/** One place in a chapter where the searched text appears. */
data class TextHit(
    val scriptId: Long,
    val scriptTitle: String,
    val chapterIdx: Int,
    val chapterTitle: String,
    val paragraph: Int,
    /** A short piece of the text around the match, and where the match sits in it. */
    val snippet: String,
    val match: IntRange,
)

data class SearchResults(
    val scripts: List<AllScripts> = emptyList(),
    val text: List<TextHit> = emptyList(),
    val highlights: List<AllHighlights> = emptyList(),
    val words: List<SavedWords> = emptyList(),
) {
    val isEmpty get() = scripts.isEmpty() && text.isEmpty() && highlights.isEmpty() && words.isEmpty()
}

/** Searches titles, chapter text, highlights and saved words for [query] (case-insensitive). */
fun FasahaQueries.search(query: String): SearchResults {
    val q = query.trim()
    if (q.length < 2) return SearchResults()
    val hits =
        chaptersContaining(q).executeAsList().flatMap { c ->
            Words
                .findAll(c.body, q)
                .ifEmpty { Regex(Regex.escape(q), RegexOption.IGNORE_CASE).findAll(c.body).map { it.range }.toList() }
                .take(3)
                .map { r -> hitAt(c.body, r, c.script_id, c.script_title, c.idx.toInt(), c.title) }
        }
    return SearchResults(
        scripts = allScripts().executeAsList().filter { it.title.contains(q, ignoreCase = true) },
        text = hits.take(40),
        highlights =
            allHighlights()
                .executeAsList()
                .filter {
                    it.text.contains(q, ignoreCase = true) || it.note.orEmpty().contains(q, true)
                }.take(20),
        words =
            savedWords()
                .executeAsList()
                .filter {
                    it.lemma.contains(q, true) || it.surface.contains(q, true) || it.meaning.orEmpty().contains(q, true)
                }.take(20),
    )
}

/** A snippet of the paragraph around [r], about 60 characters each side, cut at spaces. */
internal fun hitAt(
    body: String,
    r: IntRange,
    scriptId: Long,
    scriptTitle: String,
    chapterIdx: Int,
    chapterTitle: String,
): TextHit {
    val pStart = body.lastIndexOf("\n\n", r.first).let { if (it < 0) 0 else it + 2 }
    val pEnd = body.indexOf("\n\n", r.last).let { if (it < 0) body.length else it }
    var from = (r.first - 60).coerceAtLeast(pStart)
    if (from > pStart) from = body.indexOf(' ', from).let { if (it in from until r.first) it + 1 else from }
    var to = (r.last + 1 + 80).coerceAtMost(pEnd)
    if (to < pEnd) to = body.lastIndexOf(' ', to).let { if (it > r.last) it else to }
    val lead = if (from > pStart) "…" else ""
    val start = r.first - from + lead.length
    return TextHit(
        scriptId = scriptId,
        scriptTitle = scriptTitle,
        chapterIdx = chapterIdx,
        chapterTitle = chapterTitle,
        paragraph = body.substring(0, r.first).split("\n\n").size - 1,
        snippet = lead + body.substring(from, to) + if (to < pEnd) "…" else "",
        match = start until start + (r.last - r.first + 1),
    )
}
