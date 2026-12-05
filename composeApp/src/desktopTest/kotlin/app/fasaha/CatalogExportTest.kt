package app.fasaha

import app.fasaha.data.Catalog
import app.fasaha.data.CatalogEntry
import app.fasaha.data.CatalogIndex
import app.fasaha.data.DriverFactory
import app.fasaha.data.Repository
import app.fasaha.data.SeedScript
import app.fasaha.data.StoryPack
import app.fasaha.domain.Splitter
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Builds the downloadable story catalog from `stories/<id>.txt` (a `topic:` and `version:` line,
 * a blank line, then the script).
 *
 * `make catalog` runs this with `-PcatalogOut=…` and writes `catalog/index.json` and
 * `catalog/stories/<id>.json`; a plain test run checks that the committed catalog is up to date and
 * that every story installs into an empty library.
 */
class CatalogExportTest {
    /** The order topics are listed in on the Get stories page. */
    private val topicOrder =
        listOf(
            "History",
            "Science",
            "Psychology",
            "Nature",
            "Ideas",
            "History of tech",
            "Language",
            "Explorers",
            "Everyday inventions",
            "Ancient mysteries",
            "True crime",
        )

    private val pretty =
        Json {
            prettyPrint = true
            encodeDefaults = false
        }

    private fun read(file: File): StoryPack {
        val raw = file.readText()
        val head = raw.substringBefore("\n\n").lines().associate { it.substringBefore(":").trim() to it.substringAfter(":").trim() }
        val text = raw.substringAfter("\n\n").trim()
        return StoryPack(
            id = file.nameWithoutExtension,
            version = head.getValue("version").toInt(),
            title = text.lineSequence().first().trim(),
            topic = head.getValue("topic"),
            text = text,
        )
    }

    @Test
    fun catalogIsUpToDateAndInstalls() =
        runBlocking {
            val repoDir = File(System.getProperty("fasaha.repoDir"))
            val out = System.getProperty("fasaha.catalogOut")?.let { File(repoDir, it).canonicalFile }
            val catalog = File(repoDir, "catalog")
            val packs =
                File(repoDir, "stories")
                    .listFiles { f -> f.extension == "txt" }!!
                    .map(::read)
                    .sortedWith(compareBy<StoryPack>({ topicOrder.indexOf(it.topic).let { i -> if (i < 0) 99 else i } }, { it.title }))

            assertEquals(packs.size, packs.map { it.title }.toSet().size, "two stories have the same title")
            Catalog.LEGACY.values.forEach { id -> assertTrue(packs.any { it.id == id }, "stories/$id.txt is missing") }
            assertEquals(
                SeedScript.TEXT.trim(),
                packs.first { it.id == SeedScript.CATALOG_ID }.text,
                "the first-start story differs from its catalog copy",
            )

            val entries = mutableListOf<CatalogEntry>()
            for (pack in packs) {
                val chapters = Splitter.split(pack.text).chapters
                assertTrue(chapters.size >= 3, "${pack.id}: only ${chapters.size} chapters")
                assertTrue(chapters.none { it.body.contains("[") }, "${pack.id}: a [cue] is left in the text")
                assertTrue(chapters.none { it.title == "Introduction" }, "${pack.id}: the header is too long")

                val text = pretty.encodeToString(StoryPack.serializer(), pack) + "\n"
                val file = "stories/${pack.id}.json"
                val image = "covers/${pack.id}.png".takeIf { File(catalog, it).exists() || out != null }
                val coverBytes = image?.let { File(catalog, it).length() } ?: 0
                entries +=
                    CatalogEntry(
                        id = pack.id,
                        name = pack.title,
                        description =
                            pack.text
                                .lines()
                                .getOrNull(1)
                                .orEmpty()
                                .trim(),
                        topic = pack.topic,
                        version = pack.version,
                        chapters = chapters.size,
                        words = chapters.sumOf { c -> c.body.split(Regex("\\s+")).count { it.isNotBlank() } },
                        sizeKb = ((text.toByteArray().size + coverBytes) / 1024).toInt().coerceAtLeast(1),
                        file = file,
                        image = image,
                    )
                if (out != null) {
                    File(out, file).apply { parentFile.mkdirs() }.writeText(text)
                } else {
                    assertEquals(
                        text,
                        File(catalog, file).takeIf { it.exists() }?.readText(),
                        "catalog/$file is out of date: run `make catalog`",
                    )
                    assertTrue(
                        File(catalog, "covers/${pack.id}.png").exists(),
                        "catalog/covers/${pack.id}.png is missing: run `make catalog`",
                    )
                }

                // The story installs into an empty library, and installing it again changes nothing.
                val repo = Repository(DriverFactory().create(null))
                val parsed = Catalog.json.decodeFromString(StoryPack.serializer(), text)
                assertEquals(Catalog.Result.Added, repo.catalog.install(parsed), pack.id)
                assertEquals(Catalog.Result.Same, repo.catalog.install(parsed), "${pack.id} again")
                assertEquals(mapOf(pack.id to pack.version), repo.catalog.installed())
            }
            val index = pretty.encodeToString(CatalogIndex.serializer(), CatalogIndex(entries)) + "\n"
            if (out != null) {
                File(out, "index.json").writeText(index)
            } else {
                assertEquals(
                    index,
                    File(catalog, "index.json").takeIf { it.exists() }?.readText(),
                    "catalog/index.json is out of date: run `make catalog`",
                )
            }
        }
}
