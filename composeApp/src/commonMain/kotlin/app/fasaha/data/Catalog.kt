package app.fasaha.data

import app.fasaha.ai.ChapterScan
import app.fasaha.db.FasahaDatabase
import app.fasaha.domain.Splitter
import app.fasaha.platform.RELEASES_REPO
import app.fasaha.platform.httpGet
import app.fasaha.platform.nowMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The list of downloadable stories (`catalog/index.json` in the repo). */
@Serializable
data class CatalogIndex(
    val stories: List<CatalogEntry>,
)

@Serializable
data class CatalogEntry(
    val id: String,
    /** The story's title. */
    val name: String,
    /** Its subtitle: one line on what it is about. */
    val description: String = "",
    /** The topic (shelf) it goes on when downloaded. */
    val topic: String,
    val version: Int,
    val chapters: Int = 0,
    val words: Int = 0,
    /** Download size in kB, the cover included. */
    val sizeKb: Int = 0,
    /** Path of the [StoryPack] inside `catalog/`. */
    val file: String,
    /** Cover picture, path inside `catalog/` (`covers/<id>.png`). */
    val image: String? = null,
) {
    /** About how long it takes to listen to, at the narrator's normal speed. */
    val minutes: Int get() = (words / 150).coerceAtLeast(1)
}

/** One downloadable story: the script exactly as it is pasted, split into chapters on install. */
@Serializable
data class StoryPack(
    val id: String,
    val version: Int,
    val title: String,
    val topic: String,
    /** The full script: title, subtitle, narrator cue, then `CHAPTER n: NAME` sections. */
    val text: String,
    /**
     * Each chapter's hard words, level and summary, made once for everyone (`make catalog-scan`),
     * so a downloaded story is ready at once and costs no AI calls. Empty: scanned on the phone.
     */
    val scans: List<ChapterScan> = emptyList(),
)

/**
 * Stories that are downloaded instead of shipped with the app. They live in the repo's `catalog/`
 * folder (made by `make catalog` from `stories/`, see `tools/CatalogBuilder.kt`) and are read straight from GitHub, so a new story
 * or a new version of one needs no app release.
 *
 * Installing a newer version (an update) replaces the story's text and keeps what the user made of
 * it: its shelf, highlights (moved to the same sentence in the new text, or kept in Highlights when
 * the sentence is gone), bookmarks and saved words. A story the user deleted stays deleted until
 * they download it again.
 */
class Catalog(
    private val db: FasahaDatabase,
    private val words: Words,
) {
    private val q = db.fasahaQueries

    /** What [install] did. */
    enum class Result { Added, Updated, Same }

    /** Installed catalog stories on this device: id → version. */
    suspend fun installed(): Map<String, Int> =
        withContext(Dispatchers.IO) {
            q
                .catalogScripts()
                .executeAsList()
                .associate { it.catalog_id to (it.catalog_version ?: 1).toInt() }
        }

    /** The script id of an installed catalog story. */
    suspend fun scriptId(id: String): Long? = withContext(Dispatchers.IO) { q.scriptByCatalogId(id).executeAsOneOrNull()?.id }

    /** Downloads [entry] and installs it (or updates it to the newer version). */
    suspend fun download(
        entry: CatalogEntry,
        baseUrl: String = BASE_URL,
    ): Result {
        val pack = json.decodeFromString(StoryPack.serializer(), httpGet(baseUrl + entry.file).decodeToString())
        return install(pack)
    }

    /** Installs or updates [pack] (already downloaded). */
    suspend fun install(pack: StoryPack): Result {
        val result =
            withContext(Dispatchers.IO) {
                db.transactionWithResult {
                    val existing =
                        q.scriptByCatalogId(pack.id).executeAsOneOrNull()
                            // The same story added before it had a catalog id (built in, or pasted).
                            ?: q.scriptsByTitle(pack.title).executeAsList().firstOrNull { it.catalog_id == null }
                    when {
                        existing == null -> {
                            applyScans(add(pack), pack)
                            Result.Added
                        }
                        (existing.catalog_version ?: 1) >= pack.version && existing.catalog_id != null -> Result.Same
                        existing.raw_text == pack.text -> {
                            q.setCatalog(pack.id, pack.version.toLong(), existing.id)
                            Result.Same
                        }
                        else -> {
                            q.setCatalog(pack.id, existing.catalog_version ?: 1L, existing.id)
                            update(existing.id, pack)
                            applyScans(existing.id, pack)
                            Result.Updated
                        }
                    }
                }
            }
        // New text without scans in the pack is scanned on the phone.
        if (result != Result.Same && pack.scans.isEmpty()) words.requestScan()
        return result
    }

    /** Stores the pack's scans on the story's chapters, when it has one for each. */
    private fun applyScans(
        scriptId: Long,
        pack: StoryPack,
    ) {
        val chapters = q.chaptersOf(scriptId).executeAsList()
        if (pack.scans.size != chapters.size) return
        val known =
            q
                .knownWords()
                .executeAsList()
                .map { it.lemma }
                .toSet()
        chapters.forEachIndexed { i, c -> words.saveScan(c.id, c.body, pack.scans[i], known) }
    }

    /** Adds the story; returns its script id. */
    private fun add(pack: StoryPack): Long {
        val topics = q.allTopics().executeAsList()
        val topicId =
            topics.firstOrNull { it.name.equals(pack.topic, ignoreCase = true) }?.id
                ?: run {
                    q.insertTopic(pack.topic, TOPIC_COLORS[topics.size % TOPIC_COLORS.size], topics.size.toLong(), nowMillis())
                    q.lastId().executeAsOne()
                }
        val now = nowMillis()
        q.insertScript(topicId, pack.title, "catalog", pack.text, now, now)
        val id = q.lastId().executeAsOne()
        Splitter.split(pack.text).chapters.forEachIndexed { i, c -> q.insertChapter(id, i.toLong(), c.title, c.body) }
        q.setCatalog(pack.id, pack.version.toLong(), id)
        return id
    }

    /** Puts the new text in place of the old, keeping the user's highlights, bookmarks and shelf. */
    private fun update(
        scriptId: Long,
        pack: StoryPack,
    ) {
        val fresh = Splitter.split(pack.text).chapters
        val old = q.chaptersOf(scriptId).executeAsList()
        val highlights = q.highlightsOfScript(scriptId).executeAsList()
        val bookmarks = q.bookmarkPlaces(scriptId).executeAsList()

        // Chapters keep their ids where they can, so links from saved words stay valid.
        old.forEach { c ->
            q.deleteHardWordsOfChapter(c.id)
            q.deleteSummary(c.id)
            q.deleteSentenceNotes(c.id)
            q.deleteQuickCheck(c.id)
            q.deleteBookmarksOfChapter(c.id)
        }
        val ids =
            fresh.mapIndexed { i, c ->
                val same = old.getOrNull(i)
                if (same != null) {
                    q.replaceChapter(c.title, c.body, same.id)
                    same.id
                } else {
                    q.insertChapter(scriptId, i.toLong(), c.title, c.body)
                    q.lastId().executeAsOne()
                }
            }

        highlights.forEach { h ->
            val (idx, range) = relocate(h.text, h.chapter_idx.toInt(), fresh.map { it.body })
            q.moveHighlight(ids[idx], range.first.toLong(), range.last.toLong() + 1, h.id)
        }
        bookmarks.forEach { b ->
            val idx = b.chapter_idx.toInt().coerceAtMost(fresh.lastIndex)
            val paragraphs = fresh[idx].body.split("\n\n").size
            q.insertBookmark(ids[idx], b.paragraph.coerceAtMost(paragraphs - 1L), b.created_at)
        }
        old.drop(fresh.size).forEach { q.deleteChapter(it.id) }
        // Your place stays: the same chapter and paragraph, or the nearest that still exists.
        val script = q.scriptById(scriptId).executeAsOne()
        val chapter = script.last_chapter.coerceIn(0L, fresh.lastIndex.toLong())
        val paragraphs = fresh[chapter.toInt()].body.split("\n\n").size
        val paragraph = script.last_paragraph.coerceIn(0L, paragraphs - 1L)
        q.replaceScriptText(pack.title, pack.text, pack.version.toLong(), nowMillis(), chapter, paragraph, scriptId)
    }

    companion object {
        const val BASE_URL = "https://raw.githubusercontent.com/$RELEASES_REPO/main/catalog/"

        val json =
            Json {
                ignoreUnknownKeys = true
                encodeDefaults = false
            }

        suspend fun fetchIndex(baseUrl: String = BASE_URL): CatalogIndex =
            json.decodeFromString(CatalogIndex.serializer(), httpGet(baseUrl + "index.json").decodeToString())

        /** A story's cover picture, or null when it has none or it cannot be loaded. */
        suspend fun fetchImage(
            entry: CatalogEntry,
            baseUrl: String = BASE_URL,
        ): ByteArray? = entry.image?.let { runCatching { httpGet(baseUrl + it) }.getOrNull() }

        /**
         * Where a highlighted sentence is in the new text: the same chapter first, then any other.
         * When it is gone, the highlight keeps its text (still listed in Highlights) on the nearest
         * chapter, with an empty range so nothing is coloured in the reader.
         */
        internal fun relocate(
            text: String,
            oldChapter: Int,
            bodies: List<String>,
        ): Pair<Int, IntRange> {
            val near = oldChapter.coerceIn(0, bodies.lastIndex)
            val order = listOf(near) + bodies.indices.filter { it != near }
            for (i in order) {
                val at = bodies[i].indexOf(text)
                if (text.isNotBlank() && at >= 0) return i to (at until at + text.length)
            }
            return near to (0 until 0)
        }

        /**
         * The stories that used to be built into the app, by title → catalog id. On launch they are
         * marked as installed at version 1, so the catalog offers their newer versions as updates.
         */
        val LEGACY: Map<String, String> =
            mapOf(
                "The Long Road to Thinking Machines" to "long-road-to-thinking-machines",
                "The Weather Inside Your Head" to "weather-inside-your-head",
                "The Ocean Above Us" to "ocean-above-us",
                "The Art of Paying Attention" to "art-of-paying-attention",
                "The Clock That Found the Sea" to "clock-that-found-the-sea",
                "The Map That Stopped a Plague" to "map-that-stopped-a-plague",
                "The Press That Changed the World" to "press-that-changed-the-world",
                "The Road of Silk and Ideas" to "road-of-silk-and-ideas",
                "The Library at the Edge of the World" to "library-at-the-edge-of-the-world",
                "Light From the Past" to "light-from-the-past",
                "The Mould on the Plate" to "mould-on-the-plate",
                "The Clock in Every Cell" to "clock-in-every-cell",
                "The Secret of the Double Helix" to "secret-of-the-double-helix",
                "The Restless Ground" to "restless-ground",
                "The Mind That Sleeps" to "mind-that-sleeps",
                "The Hidden Network Beneath the Forest" to "hidden-network-beneath-the-forest",
                "The Bird That Chases the Sun" to "bird-that-chases-the-sun",
                "The Alien Intelligence of the Octopus" to "alien-intelligence-of-the-octopus",
                "When the Wolves Came Back" to "when-the-wolves-came-back",
                "The Cities Under the Sea" to "cities-under-the-sea",
                "The Marshmallow Test" to "marshmallow-test",
                "The Loop of Habit" to "loop-of-habit",
                "Lost in the Flow" to "lost-in-the-flow",
                "The Surprising Joy of Strangers" to "surprising-joy-of-strangers",
                "The Quiet Wisdom of the Stoics" to "quiet-wisdom-of-the-stoics",
                "Do Words Shape What We See?" to "do-words-shape-what-we-see",
                "The Enchantress of Numbers" to "enchantress-of-numbers",
                "The Machine That Broke the Code" to "machine-that-broke-the-code",
                "The Tiny Switch That Changed Everything" to "tiny-switch-that-changed-everything",
                "The Web That Was Given Away" to "web-that-was-given-away",
                "The Phone That Fit in a Pocket" to "phone-that-fit-in-a-pocket",
                "The Bug in the Machine" to "bug-in-the-machine",
                "The Stone That Spoke Three Languages" to "stone-that-spoke-three-languages",
                "The Dictionary That Took Nine Years" to "dictionary-that-took-nine-years",
                "How English Borrowed Its Words" to "how-english-borrowed-its-words",
                "The Ship Frozen in the Ice" to "ship-frozen-in-the-ice",
                "The Race to the Bottom of the World" to "race-to-the-bottom-of-the-world",
                "The Traveller Who Never Went Home" to "traveller-who-never-went-home",
                "The Chocolate Bar That Melted" to "chocolate-bar-that-melted",
                "The War of the Currents" to "war-of-the-currents",
                "The Box That Shrank the World" to "box-that-shrank-the-world",
                "The Computer From a Shipwreck" to "computer-from-a-shipwreck",
                "The City Buried in a Day" to "city-buried-in-a-day",
                "The Builders of Stonehenge" to "builders-of-stonehenge",
                "The Autumn of Fear" to "autumn-of-fear",
                "The Killer Who Asked About a Floppy Disk" to "killer-who-asked-about-a-floppy-disk",
                "The Family Tree That Caught a Killer" to "family-tree-that-caught-a-killer",
            )
    }

    /**
     * Run on launch: stories from the built-in days count as installed at version 1 (once they are,
     * the catalog's newer version shows as an update).
     */
    suspend fun adoptLegacy() =
        withContext(Dispatchers.IO) {
            db.transaction {
                LEGACY.forEach { (title, id) ->
                    if (q.scriptByCatalogId(id).executeAsOneOrNull() != null) return@forEach
                    val s = q.scriptsByTitle(title).executeAsList().firstOrNull { it.catalog_id == null } ?: return@forEach
                    q.setCatalog(id, 1, s.id)
                }
            }
        }
}
