package app.fasaha

import app.fasaha.ai.ChapterScan
import app.fasaha.ai.FoundWord
import app.fasaha.data.Backup
import app.fasaha.data.Catalog
import app.fasaha.data.DriverFactory
import app.fasaha.data.Repository
import app.fasaha.data.StoryPack
import app.fasaha.data.SyncMerge
import app.fasaha.db.FasahaDatabase
import app.fasaha.domain.Splitter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Installing and updating catalog stories: what the user made of a story survives an update. */
class CatalogTest {
    private val v1 =
        StoryPack(
            id = "clock-that-found-the-sea",
            version = 1,
            title = "The Clock That Found the Sea",
            topic = "History",
            text =
                """
                The Clock That Found the Sea
                How a carpenter solved longitude

                [NARRATOR: warm.]

                CHAPTER 1: LOST

                Sailors were lost at sea. Ships struck the rocks.

                The prize was huge.

                CHAPTER 2: TIME

                Harrison built clocks. They kept time on a rolling ship.

                CHAPTER 3: TRIUMPH

                The watch lost only seconds. He was paid at last.
                """.trimIndent(),
        )

    private val v2 =
        v1.copy(
            version = 2,
            text =
                """
                The Clock That Found the Sea
                How a carpenter solved longitude

                [NARRATOR: warm.]

                CHAPTER 1: LOST ON THE OCEAN

                In 1707 a fleet was lost in fog. Ships struck the rocks.

                CHAPTER 2: THE PRIZE

                Parliament offered a fortune.

                CHAPTER 3: A CARPENTER

                Harrison built clocks.

                CHAPTER 4: THE WATCH

                The watch lost only seconds.

                CONCLUSION

                Persistence won.
                """.trimIndent(),
        )

    private fun phone(): Pair<Repository, Backup> {
        val driver = DriverFactory().create(null)
        return Repository(driver) to Backup(driver, FasahaDatabase(driver))
    }

    @Test
    fun updateKeepsHighlightsBookmarksAndShelf() =
        runBlocking {
            val (repo, _) = phone()
            assertEquals(Catalog.Result.Added, repo.catalog.install(v1))
            val id =
                repo
                    .scripts()
                    .first()
                    .single()
                    .id
            // The user moves it to their own shelf, highlights two sentences and bookmarks a place.
            val shelf = repo.addTopic("Favourites")
            repo.moveScript(id, shelf)
            val chapters = repo.chapters(id)
            val kept = "Ships struck the rocks."
            val gone = "The prize was huge."
            chapters[0].body.let { b -> repo.addHighlight(chapters[0].id, b.indexOf(kept), b.indexOf(kept) + kept.length, kept) }
            chapters[0].body.let { b -> repo.addHighlight(chapters[0].id, b.indexOf(gone), b.indexOf(gone) + gone.length, gone) }
            repo.words.toggleBookmark(chapters[2].id, 0, true)
            repo.savePosition(id, 2, 0)

            assertEquals(Catalog.Result.Updated, repo.catalog.install(v2))
            assertEquals(mapOf(v1.id to 2), repo.catalog.installed())
            val s = repo.scripts().first().single()
            assertEquals(id, s.id, "the same story, not a second one")
            assertEquals(shelf, s.topic_id, "it stays on the user's shelf")
            assertEquals(5L, s.chapters)
            val now = repo.chapters(id)
            assertEquals(Splitter.split(v2.text).chapters.map { it.body }, now.map { it.body })

            val highlights = repo.highlights().first()
            assertEquals(setOf(kept, gone), highlights.map { it.text }.toSet(), "both highlights are still listed")
            val moved = repo.chapterHighlights(now[0].id).first().first { it.text == kept }
            assertEquals(kept, now[0].body.substring(moved.start.toInt(), moved.end.toInt()), "moved to the same sentence")
            val orphan = repo.chapterHighlights(now[0].id).first().first { it.text == gone }
            assertEquals(orphan.start, orphan.end, "a sentence that is gone colours nothing")
            assertEquals(
                1,
                repo.words
                    .bookmarks(id)
                    .first()
                    .size,
                "the bookmark stays",
            )
            assertEquals(2L, repo.script(id)!!.last_chapter, "your place stays where it was")
            assertEquals(Catalog.Result.Same, repo.catalog.install(v2))
        }

    @Test
    fun aPackWithScansIsReadyWithoutAnAiCall() =
        runBlocking {
            val (repo, _) = phone()
            val scans =
                Splitter.split(v1.text).chapters.map {
                    ChapterScan(level = "B2", summary = "About ${it.title}.", words = listOf(FoundWord("rocks", "rock")))
                }
            val before = repo.words.scanRequests.value
            assertEquals(Catalog.Result.Added, repo.catalog.install(v1.copy(scans = scans)))
            assertEquals(before, repo.words.scanRequests.value, "nothing to scan on the phone")
            val ch =
                repo.chapters(
                    repo
                        .scripts()
                        .first()
                        .single()
                        .id,
                )
            assertEquals(
                listOf("rock"),
                repo.words
                    .hardWords(ch[0].id)
                    .first()
                    .map { it.lemma },
            )
            assertEquals(1L, ch[0].let { repo.chapters(it.script_id).first().scanned })
            assertEquals("About ${ch[1].title}.", repo.words.summary(ch[1].id).first())
        }

    @Test
    fun builtInStoriesAreAdoptedAndOfferedTheUpdate() =
        runBlocking {
            val (repo, _) = phone()
            // As the old app added it: no catalog id.
            val topic = repo.addTopic("History")
            repo.addScript(topic, v1.title, "paste", v1.text, Splitter.split(v1.text).chapters)
            assertEquals(emptyMap(), repo.catalog.installed())
            repo.catalog.adoptLegacy()
            assertEquals(mapOf(v1.id to 1), repo.catalog.installed())
            assertEquals(Catalog.Result.Updated, repo.catalog.install(v2))
            assertEquals(1, repo.scripts().first().size)
        }

    @Test
    fun syncKeepsTheNewerVersionWithoutADuplicate() =
        runBlocking {
            val (a, backupA) = phone()
            val (b, backupB) = phone()
            a.catalog.install(v1)
            b.catalog.install(v1)
            a.catalog.install(v2)
            // Both phones changed something since the last sync, so the two are merged.
            b.addTopic("Other")
            for ((local, remote) in listOf(backupB.export() to backupA.export(), backupA.export() to backupB.export())) {
                val (repo, backup) = phone()
                backup.restore(SyncMerge.merge(local, remote))
                val scripts = repo.scripts().first()
                assertEquals(1, scripts.size, "one story, not two")
                assertEquals(mapOf(v1.id to 2), repo.catalog.installed())
                assertEquals(Splitter.split(v2.text).chapters.map { it.body }, repo.chapters(scripts[0].id).map { it.body })
            }
        }

    @Test
    fun anOldAppsCopyMergesWithTheMarkedOne() =
        runBlocking {
            val (a, backupA) = phone()
            val (b, backupB) = phone()
            a.catalog.install(v1)
            val topic = b.addTopic("History")
            b.addScript(topic, v1.title, "paste", v1.text, Splitter.split(v1.text).chapters)
            val (repo, backup) = phone()
            backup.restore(SyncMerge.merge(backupA.export(), backupB.export()))
            assertEquals(1, repo.scripts().first().size)
            assertTrue(repo.catalog.installed().containsKey(v1.id))
        }
}
