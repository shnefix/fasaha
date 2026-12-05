package app.fasaha.tools

import app.fasaha.ai.ChapterScan
import app.fasaha.data.CatalogEntry
import app.fasaha.data.CatalogIndex
import app.fasaha.data.StoryPack
import app.fasaha.domain.Splitter
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest

/** The AI scans of one story (`stories/scans/<id>.json`), made by `make catalog-scan`. */
@Serializable
data class StoryScans(
    /** SHA-256 of the story text they were made from: a changed story needs new scans. */
    val textHash: String,
    val chapters: List<ChapterScan>,
)

/**
 * Builds the downloadable catalog from `stories/<id>.txt` (a `topic:` and `version:` line, a blank
 * line, then the script): `catalog/index.json` and `catalog/stories/<id>.json`, each pack with the
 * story's hard words, level and summaries when `stories/scans/` has them for the current text.
 */
object CatalogBuilder {
    /** The order topics are listed in on the Get stories page. */
    val topicOrder =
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

    val pretty =
        Json {
            prettyPrint = true
            encodeDefaults = false
        }

    fun sha256(text: String): String =
        MessageDigest
            .getInstance(
                "SHA-256",
            ).digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }

    /** A story file, without its scans. */
    fun read(file: File): StoryPack {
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

    /** Every story, in catalog order, with its scans when they match its text. */
    fun packs(repoDir: File): List<StoryPack> =
        File(repoDir, "stories")
            .listFiles { f -> f.extension == "txt" }!!
            .map(::read)
            .map { p -> scans(repoDir, p)?.let { p.copy(scans = it) } ?: p }
            .sortedWith(compareBy<StoryPack>({ topicOrder.indexOf(it.topic).let { i -> if (i < 0) 99 else i } }, { it.title }))

    fun scanFile(
        repoDir: File,
        id: String,
    ) = File(repoDir, "stories/scans/$id.json")

    /** The story's scans, or null when there are none for its current text. */
    fun scans(
        repoDir: File,
        pack: StoryPack,
    ): List<ChapterScan>? {
        val f = scanFile(repoDir, pack.id).takeIf { it.exists() } ?: return null
        val s = pretty.decodeFromString(StoryScans.serializer(), f.readText())
        val chapters = Splitter.split(pack.text).chapters.size
        return s.chapters.takeIf { s.textHash == sha256(pack.text) && it.size == chapters }
    }

    /** One file of the catalog: its path inside `catalog/` and its text. */
    class Output(
        val path: String,
        val text: String,
    )

    /** The catalog's files (packs, then the index). Covers are made by `scripts/catalog/covers.py`. */
    fun build(
        repoDir: File,
        catalogDir: File = File(repoDir, "catalog"),
    ): List<Output> {
        val out = mutableListOf<Output>()
        val entries = mutableListOf<CatalogEntry>()
        for (pack in packs(repoDir)) {
            val chapters = Splitter.split(pack.text).chapters
            val text = pretty.encodeToString(StoryPack.serializer(), pack) + "\n"
            val file = "stories/${pack.id}.json"
            val image = "covers/${pack.id}.png"
            val coverBytes = File(catalogDir, image).takeIf { it.exists() }?.length() ?: 0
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
            out += Output(file, text)
        }
        out += Output("index.json", pretty.encodeToString(CatalogIndex.serializer(), CatalogIndex(entries)) + "\n")
        return out
    }
}

/** `make catalog`: writes the catalog. Arguments: the repository folder and the output folder. */
fun main(args: Array<String>) {
    val repoDir = File(args.getOrElse(0) { "." }).canonicalFile
    val outDir = File(repoDir, args.getOrElse(1) { "catalog" }).canonicalFile
    val files = CatalogBuilder.build(repoDir, outDir)
    files.forEach { File(outDir, it.path).apply { parentFile.mkdirs() }.writeText(it.text) }
    println("Wrote ${files.size - 1} stories and the index to $outDir")
}
