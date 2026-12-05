package app.fasaha.data

import app.fasaha.db.FasahaQueries
import app.fasaha.platform.nowMillis

/**
 * What a row is on every phone (ids differ between phones). Sync merges match rows by these, and
 * deletions are recorded by them ([tombstone]) so a merge doesn't bring a deleted row back.
 */
object SyncKeys {
    /** A catalog story is one story whatever its version; any other script is its title and length. */
    fun script(
        catalogId: String?,
        title: String,
        rawText: String,
    ): String {
        val id = catalogId.orEmpty().ifEmpty { Catalog.LEGACY[title].orEmpty() }
        return if (id.isNotEmpty()) "catalog:$id" else "$title|${rawText.length}"
    }

    fun topic(name: String) = name.lowercase()

    /** A place in a story: the script and the chapter number. */
    fun chapter(
        script: String,
        chapterIdx: String,
    ) = "$script|$chapterIdx"

    fun highlight(
        chapter: String,
        start: String,
        end: String,
    ) = "$chapter|$start|$end"

    fun bookmark(
        chapter: String,
        paragraph: String,
    ) = "$chapter|$paragraph"
}

/** Records that the row [key] of [table] was deleted on this phone, now. */
internal fun FasahaQueries.tombstone(
    table: String,
    key: String,
) = putTombstone(table, key, nowMillis())

/** Records a script's deletion. */
internal fun FasahaQueries.tombstoneScript(id: Long) {
    val s = scriptById(id).executeAsOneOrNull() ?: return
    tombstone("script", SyncKeys.script(s.catalog_id, s.title, s.raw_text))
}

/** The sync key of chapter [chapterId]'s place, or null when it is gone. */
internal fun FasahaQueries.chapterKey(chapterId: Long): String? =
    chapterPlace(chapterId).executeAsOneOrNull()?.let { c ->
        SyncKeys.chapter(SyncKeys.script(c.catalog_id, c.title, c.raw_text), c.idx.toString())
    }
