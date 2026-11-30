package app.fasaha.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.db.SqlDriver
import app.fasaha.db.AllHighlights
import app.fasaha.db.AllScripts
import app.fasaha.db.Chapter
import app.fasaha.db.FasahaDatabase
import app.fasaha.db.Highlight
import app.fasaha.db.Script
import app.fasaha.db.Topic
import app.fasaha.domain.SplitChapter
import app.fasaha.domain.Splitter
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
    driver: SqlDriver,
) {
    private val db = FasahaDatabase(driver)
    private val q = db.fasahaQueries
    private val io = Dispatchers.IO

    /** Phase 2 word features. */
    val words = Words(q)

    /** Phase 5: reading stats, highlight cards, quick checks, practice and learned words. */
    val learn = Learn(q)

    /** Listen (phase 5): one player for the whole app, shared with the Android media service. */
    val listener by lazy {
        app.fasaha.listen.Listener(this, app.fasaha.listen.speechEngine()).also { l ->
            l.onActive = { app.fasaha.listen.listenActive(it) }
        }
    }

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

    suspend fun deleteTopic(id: Long) = withContext(io) { q.deleteTopic(id) }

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

    suspend fun deleteScript(id: Long) = withContext(io) { q.deleteScript(id) }

    suspend fun savePosition(
        scriptId: Long,
        chapter: Int,
        paragraph: Int,
    ) = withContext(io) { q.savePosition(chapter.toLong(), paragraph.toLong(), nowMillis(), scriptId) }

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

    suspend fun deleteHighlight(id: Long) = withContext(io) { q.deleteHighlight(id) }

    /** First start: the default topics and the AI history script. */
    suspend fun seedIfNeeded() =
        withContext(io) {
            if (Prefs.get(Prefs.SEEDED) != null) return@withContext
            val topicIds = listOf(SeedScript.TOPIC, "Science", "Psychology").map { addTopic(it) }
            val split = Splitter.split(SeedScript.TEXT)
            addScript(topicIds.first(), SeedScript.TITLE, "paste", SeedScript.TEXT, split.chapters)
            Prefs.set(Prefs.SEEDED, "1")
        }
}
