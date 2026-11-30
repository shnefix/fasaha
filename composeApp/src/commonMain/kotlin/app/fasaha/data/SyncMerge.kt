package app.fasaha.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Merges two backups (see [Backup]) when both phones changed since the last sync. Rows are
 * matched by what they are, not by id (ids differ between phones): a script by its title and
 * creation time, a chapter by its script and number, a highlight by its place, a word by its
 * lemma. Remote rows that are new get fresh ids, and their links are re-pointed. Nothing is
 * deleted here; when only one phone changed, the sync takes that side whole instead.
 */
object SyncMerge {
    private class Spec(
        val table: String,
        /** True when the table has an `id` column that other tables point at. */
        val hasId: Boolean,
        /** Columns that point at another table's id: column to table. */
        val links: Map<String, String> = emptyMap(),
        /** Links that may be null when the parent isn't there (instead of dropping the row). */
        val optional: Set<String> = emptySet(),
        val key: (JsonObject) -> String,
        /** Combines a row both sides have; the local row is the base. */
        val both: (local: JsonObject, remote: JsonObject) -> JsonObject = { l, _ -> l },
    )

    private fun JsonObject.s(c: String) =
        this[c]
            ?.takeUnless { it is JsonNull }
            ?.jsonPrimitive
            ?.content
            .orEmpty()

    private fun JsonObject.l(c: String) = this[c]?.takeUnless { it is JsonNull }?.jsonPrimitive?.longOrNull

    private fun JsonObject.with(vararg pairs: Pair<String, JsonElement?>) =
        JsonObject(
            this + pairs.associate { (k, v) -> k to (v ?: JsonNull) },
        )

    private fun JsonObject.keepFilled(
        remote: JsonObject,
        vararg cols: String,
    ) = with(*cols.map { c -> c to (this[c]?.takeUnless { it is JsonNull } ?: remote[c]) }.toTypedArray())

    private val specs =
        listOf(
            Spec("topic", true, key = { it.s("name").lowercase() }),
            Spec(
                "script",
                true,
                links = mapOf("topic_id" to "topic"),
                // Not the creation time: the same script added on two phones (like the starter one) is one script.
                key = { "${it.s("title")}|${it.s("raw_text").length}" },
                both = { l, r ->
                    // The reading place: whichever phone opened it last.
                    if ((r.l("opened_at") ?: 0) > (l.l("opened_at") ?: 0)) {
                        l.with("opened_at" to r["opened_at"], "last_chapter" to r["last_chapter"], "last_paragraph" to r["last_paragraph"])
                    } else {
                        l
                    }
                },
            ),
            Spec(
                "chapter",
                true,
                links = mapOf("script_id" to "script"),
                key = { "${it.s("script_id")}|${it.s("idx")}" },
                both = { l, r ->
                    if ((l.l("scanned") ?: 0) == 0L &&
                        (r.l("scanned") ?: 0) == 1L
                    ) {
                        l.with("scanned" to r["scanned"], "level" to r["level"])
                    } else {
                        l
                    }
                },
            ),
            Spec(
                "highlight",
                true,
                links = mapOf("chapter_id" to "chapter"),
                key = { "${it.s("chapter_id")}|${it.s("start")}|${it.s("end")}" },
                both = { l, r -> l.keepFilled(r, "note") },
            ),
            Spec(
                "hard_word",
                true,
                links = mapOf("chapter_id" to "chapter"),
                key = { "${it.s("chapter_id")}|${it.s("start")}|${it.s("end")}|${it.s("lemma")}" },
            ),
            Spec("known_word", false, key = { it.s("lemma") }),
            Spec("word_entry", false, key = { it.s("lemma") }, both = { l, r -> l.keepFilled(r, "arabic") }),
            Spec(
                "saved_word",
                true,
                links = mapOf("script_id" to "script", "chapter_id" to "chapter"),
                optional = setOf("script_id", "chapter_id"),
                key = { it.s("lemma") },
                both = { l, r -> l.keepFilled(r, "mnemo_note_id", "mnemo_state") },
            ),
            Spec("summary", false, links = mapOf("chapter_id" to "chapter"), key = { it.s("chapter_id") }),
            Spec(
                "sentence_note",
                false,
                links = mapOf("chapter_id" to "chapter"),
                key = { "${it.s("chapter_id")}|${it.s("start")}|${it.s("end")}" },
                both = { l, r -> l.keepFilled(r, "arabic") },
            ),
            Spec(
                "bookmark",
                true,
                links = mapOf("chapter_id" to "chapter"),
                key = { "${it.s("chapter_id")}|${it.s("paragraph")}" },
            ),
            Spec(
                "reading_log",
                false,
                key = { it.s("day") },
                both = { l, r ->
                    l.with(
                        "seconds" to JsonPrimitive(maxOf(l.l("seconds") ?: 0, r.l("seconds") ?: 0)),
                        "words_read" to JsonPrimitive(maxOf(l.l("words_read") ?: 0, r.l("words_read") ?: 0)),
                    )
                },
            ),
            Spec("practice", true, key = { "${it.s("lemma")}|${it.s("created_at")}" }),
            Spec("quick_check", false, links = mapOf("chapter_id" to "chapter"), key = { it.s("chapter_id") }),
        )

    private val json = Json { prettyPrint = false }

    fun merge(
        local: String,
        remote: String,
    ): String {
        val lo = json.parseToJsonElement(local).jsonObject
        val re = json.parseToJsonElement(remote).jsonObject
        val out = lo.toMutableMap()
        // Remote id to local id, per table.
        val ids = mutableMapOf<String, MutableMap<Long, Long>>()
        for (spec in specs) {
            val rows = (lo[spec.table] as? JsonArray)?.map { it.jsonObject }.orEmpty().toMutableList()
            val byKey = rows.withIndex().associate { (i, r) -> spec.key(r) to i }.toMutableMap()
            val map = ids.getOrPut(spec.table) { mutableMapOf() }
            var nextId = (rows.mapNotNull { it.l("id") }.maxOrNull() ?: 0) + 1
            for (raw in (re[spec.table] as? JsonArray)?.map { it.jsonObject }.orEmpty()) {
                // Point the links at this phone's ids; drop rows whose parent didn't come across.
                var row = raw
                var ok = true
                for ((col, parent) in spec.links) {
                    val v = raw.l(col) ?: continue
                    val mapped = ids[parent]?.get(v)
                    row =
                        when {
                            mapped != null -> row.with(col to JsonPrimitive(mapped))
                            col in spec.optional -> row.with(col to JsonNull)
                            else -> {
                                ok = false
                                row
                            }
                        }
                }
                if (!ok) continue
                val k = spec.key(row)
                val at = byKey[k]
                if (at != null) {
                    if (spec.hasId) raw.l("id")?.let { map[it] = rows[at].l("id")!! }
                    rows[at] = spec.both(rows[at], row)
                } else {
                    if (spec.hasId) {
                        raw.l("id")?.let { map[it] = nextId }
                        row = row.with("id" to JsonPrimitive(nextId++))
                    }
                    byKey[k] = rows.size
                    rows += row
                }
            }
            out[spec.table] = JsonArray(rows)
        }
        return json.encodeToString(JsonObject.serializer(), JsonObject(out))
    }

    /** Ids aren't the same across phones, so equal content is compared without them. */
    internal fun rowCount(
        backup: String,
        table: String,
    ): Int =
        json
            .parseToJsonElement(backup)
            .jsonObject[table]
            ?.jsonArray
            ?.size ?: 0
}
