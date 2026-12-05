package app.fasaha

import app.fasaha.data.Catalog
import app.fasaha.data.DriverFactory
import app.fasaha.data.Repository
import app.fasaha.data.SeedScript
import app.fasaha.data.StoryPack
import app.fasaha.domain.Splitter
import app.fasaha.tools.CatalogBuilder
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks the committed catalog (`make catalog`, see [CatalogBuilder]) is up to date with
 * `stories/`, and that every story installs into an empty library.
 */
class CatalogExportTest {
    private val repoDir = File(System.getProperty("fasaha.repoDir"))
    private val catalog = File(repoDir, "catalog")

    @Test
    fun storiesAreWellFormed() {
        val packs = CatalogBuilder.packs(repoDir)
        assertEquals(packs.size, packs.map { it.title }.toSet().size, "two stories have the same title")
        Catalog.LEGACY.values.forEach { id -> assertTrue(packs.any { it.id == id }, "stories/$id.txt is missing") }
        assertEquals(
            SeedScript.TEXT.trim(),
            packs.first { it.id == SeedScript.CATALOG_ID }.text,
            "the first-start story differs from its catalog copy",
        )
        for (pack in packs) {
            val chapters = Splitter.split(pack.text).chapters
            assertTrue(chapters.size >= 3, "${pack.id}: only ${chapters.size} chapters")
            assertTrue(chapters.none { it.body.contains("[") }, "${pack.id}: a [cue] is left in the text")
            assertTrue(chapters.none { it.title == "Introduction" }, "${pack.id}: the header is too long")
            assertTrue(File(catalog, "covers/${pack.id}.png").exists(), "catalog/covers/${pack.id}.png is missing: run `make catalog`")
        }
    }

    @Test
    fun catalogIsUpToDateAndInstalls() =
        runBlocking {
            for (f in CatalogBuilder.build(repoDir)) {
                assertEquals(
                    f.text,
                    File(catalog, f.path).takeIf { it.exists() }?.readText(),
                    "catalog/${f.path} is out of date: run `make catalog`",
                )
                if (f.path == "index.json") continue
                // The story installs into an empty library, and installing it again changes nothing.
                val repo = Repository(DriverFactory().create(null))
                val pack = Catalog.json.decodeFromString(StoryPack.serializer(), f.text)
                assertEquals(Catalog.Result.Added, repo.catalog.install(pack), pack.id)
                assertEquals(Catalog.Result.Same, repo.catalog.install(pack), "${pack.id} again")
                assertEquals(mapOf(pack.id to pack.version), repo.catalog.installed())
            }
        }
}
