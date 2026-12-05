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
 * matched by what they are, not by id (ids differ between phones): a script by its catalog id (or
 * its title and length), a chapter by its script and number, a highlight by its place, a word by its
 * lemma. Remote rows that are new get fresh ids, and their links are re-pointed. Nothing is
 * deleted here except what either phone recorded as deleted (its tombstones); when only one phone
 * changed, the sync takes that side whole instead.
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
            Spec("topic", true, key = { SyncKeys.topic(it.s("name")) }),
            Spec(
                "script",
                true,
                links = mapOf("topic_id" to "topic"),
                // Not the creation time: the same script added on two phones (like the starter one) is one script.
                key = ::scriptKey,
                both = { local, r ->
                    // A phone on an older app has not marked its built-in stories yet.
                    val l = local.keepFilled(r, "catalog_id", "catalog_version", "finished_at")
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
            Spec(
                "tombstone",
                false,
                key = { "${it.s("tbl")}|${it.s("key")}" },
                both = { l, r -> if ((r.l("at") ?: 0) > (l.l("at") ?: 0)) r else l },
            ),
        )

    private val json = Json { prettyPrint = false }

    private fun scriptKey(row: JsonObject): String = SyncKeys.script(row.s("catalog_id"), row.s("title"), row.s("raw_text"))

    private fun JsonObject.version() = l("catalog_version") ?: 1L

    /** Tables whose rows hang off a chapter: they go with it. */
    private val chapterChildren = listOf("highlight", "hard_word", "summary", "sentence_note", "bookmark", "quick_check")

    /**
     * When the phones have different versions of a catalog story, the older copy goes before the
     * merge, so the newer text and its chapters come through whole instead of mixing with the old.
     */
    private fun dropOlderStories(
        lo: JsonObject,
        re: JsonObject,
    ): Pair<JsonObject, JsonObject> {
        fun scripts(o: JsonObject) =
            (o["script"] as? JsonArray)
                ?.map { it.jsonObject }
                .orEmpty()
                .filter { scriptKey(it).startsWith("catalog:") }
                .associateBy(::scriptKey)
        val a = scripts(lo)
        val b = scripts(re)
        val dropLocal = mutableSetOf<Long>()
        val dropRemote = mutableSetOf<Long>()
        for ((k, l) in a) {
            val r = b[k] ?: continue
            when {
                l.version() < r.version() -> l.l("id")?.let { dropLocal += it }
                r.version() < l.version() -> r.l("id")?.let { dropRemote += it }
            }
        }
        return without(lo, dropLocal) to without(re, dropRemote)
    }

    /** [o] without the scripts [ids], their chapters and everything on those chapters. */
    private fun without(
        o: JsonObject,
        ids: Set<Long>,
    ): JsonObject {
        if (ids.isEmpty()) return o

        fun rows(t: String) = (o[t] as? JsonArray)?.map { it.jsonObject }.orEmpty()
        val chapters = rows("chapter").filter { it.l("script_id") in ids }.mapNotNull { it.l("id") }.toSet()
        val out = o.toMutableMap()
        out["script"] = JsonArray(rows("script").filter { it.l("id") !in ids })
        out["chapter"] = JsonArray(rows("chapter").filter { it.l("script_id") !in ids })
        chapterChildren.forEach { t -> out[t] = JsonArray(rows(t).filter { it.l("chapter_id") !in chapters }) }
        out["saved_word"] =
            JsonArray(
                rows("saved_word").map { w ->
                    var r = w
                    if (w.l("script_id") in ids) r = r.with("script_id" to JsonNull)
                    if (w.l("chapter_id") in chapters) r = r.with("chapter_id" to JsonNull)
                    r
                },
            )
        return JsonObject(out)
    }

    private fun rows(
        o: JsonObject,
        t: String,
    ) = (o[t] as? JsonArray)?.map { it.jsonObject }.orEmpty()

    /** When each table's rows were made, to tell a row deleted later from one added again after. */
    private val madeAt =
        mapOf(
            "topic" to "created_at",
            "script" to "created_at",
            "highlight" to "created_at",
            "bookmark" to "created_at",
            "saved_word" to "saved_at",
            "known_word" to "added_at",
        )

    /** Every deletion either phone recorded: table|key to when (the latest one wins). */
    private fun tombstones(vararg sides: JsonObject): Map<String, Long> {
        val out = mutableMapOf<String, Long>()
        for (o in sides) {
            for (r in rows(o, "tombstone")) {
                val k = "${r.s("tbl")}|${r.s("key")}"
                val at = r.l("at") ?: 0
                if (at > (out[k] ?: Long.MIN_VALUE)) out[k] = at
            }
        }
        return out
    }

    /**
     * [o] without the rows deleted on either phone after they were made (a row made again after its
     * deletion stays). A deleted topic takes its scripts with it, and a script its chapters.
     */
    private fun withoutDeleted(
        o: JsonObject,
        dead: Map<String, Long>,
    ): JsonObject {
        if (dead.isEmpty()) return o

        fun gone(
            table: String,
            key: String,
            row: JsonObject,
        ): Boolean = dead["$table|$key"]?.let { at -> (row.l(madeAt.getValue(table)) ?: 0) <= at } ?: false
        val topics = rows(o, "topic")
        val scripts = rows(o, "script")
        val deadTopics = topics.filter { gone("topic", SyncKeys.topic(it.s("name")), it) }.mapNotNull { it.l("id") }.toSet()
        val deadScripts =
            scripts
                .filter { it.l("topic_id") in deadTopics || gone("script", scriptKey(it), it) }
                .mapNotNull { it.l("id") }
                .toSet()
        val scriptKeys = scripts.associate { it.l("id") to scriptKey(it) }
        val places =
            rows(o, "chapter").associate { c ->
                c.l("id") to scriptKeys[c.l("script_id")]?.let { SyncKeys.chapter(it, c.s("idx")) }
            }
        val out = without(o, deadScripts).toMutableMap()
        out["topic"] = JsonArray(topics.filter { it.l("id") !in deadTopics })
        out["highlight"] =
            JsonArray(
                rows(JsonObject(out), "highlight").filterNot { h ->
                    val place = places[h.l("chapter_id")] ?: return@filterNot false
                    gone("highlight", SyncKeys.highlight(place, h.s("start"), h.s("end")), h)
                },
            )
        out["bookmark"] =
            JsonArray(
                rows(JsonObject(out), "bookmark").filterNot { b ->
                    val place = places[b.l("chapter_id")] ?: return@filterNot false
                    gone("bookmark", SyncKeys.bookmark(place, b.s("paragraph")), b)
                },
            )
        out["saved_word"] = JsonArray(rows(JsonObject(out), "saved_word").filterNot { gone("saved_word", it.s("lemma"), it) })
        out["known_word"] = JsonArray(rows(JsonObject(out), "known_word").filterNot { gone("known_word", it.s("lemma"), it) })
        return JsonObject(out)
    }

    fun merge(
        local: String,
        remote: String,
    ): String {
        val l0 = json.parseToJsonElement(local).jsonObject
        val r0 = json.parseToJsonElement(remote).jsonObject
        val dead = tombstones(l0, r0)
        val (lo, re) = dropOlderStories(withoutDeleted(l0, dead), withoutDeleted(r0, dead))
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
