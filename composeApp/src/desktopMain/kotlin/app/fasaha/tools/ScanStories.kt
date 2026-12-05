package app.fasaha.tools

import app.fasaha.ai.AiTasks
import app.fasaha.ai.createAi
import app.fasaha.domain.Splitter
import app.fasaha.platform.Secrets
import kotlinx.coroutines.runBlocking
import java.io.File

/**
 * `make catalog-scan`: asks the AI once for each story's hard words, level and chapter summaries,
 * and keeps them in `stories/scans/`, so phones get them with the story instead of every reader
 * paying for the same scan. Only stories without scans for their current text are scanned.
 * Uses `ANTHROPIC_API_KEY`, or the key saved in the desktop app.
 */
fun main(args: Array<String>) =
    runBlocking {
        val repoDir = File(args.getOrElse(0) { "." }).canonicalFile
        val key = Secrets.apiKey() ?: error("Set ANTHROPIC_API_KEY (or save a key in the desktop app) first.")
        val ai = AiTasks(createAi(key))
        val todo = CatalogBuilder.packs(repoDir).filter { it.scans.isEmpty() }
        println("${todo.size} stories to scan")
        for ((n, pack) in todo.withIndex()) {
            val chapters = Splitter.split(pack.text).chapters
            val scans = chapters.map { c -> ai.scanChapter(c.title, c.body, emptyList()) }
            val file = CatalogBuilder.scanFile(repoDir, pack.id).apply { parentFile.mkdirs() }
            file.writeText(
                CatalogBuilder.pretty.encodeToString(StoryScans.serializer(), StoryScans(CatalogBuilder.sha256(pack.text), scans)) + "\n",
            )
            println("${n + 1}/${todo.size} ${pack.title}")
        }
    }
