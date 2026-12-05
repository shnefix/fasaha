package app.fasaha.data

import app.fasaha.platform.readAppFile
import app.fasaha.platform.writeAppFile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Story texts travel apart from the sync snapshot: each text is stored in the cloud once, named by
 * its hash, and the snapshot only names it. So a sync sends the small part that changed (your
 * place, highlights, words), not every story again.
 */
internal object SyncBlobs {
    /** The big text columns: table to column. */
    private val fields = mapOf("script" to "raw_text", "chapter" to "body")

    /** In a packed row, `<column>#blob` holds the text's hash in place of the column. */
    private const val REF = "#blob"

    private val json = Json { prettyPrint = false }

    class Packed(
        val json: String,
        /** Hash to text, for every text the snapshot names. */
        val blobs: Map<String, String>,
    )

    /** [this] with the entry [from] swapped for [to] = [value], in the same place (so hashes match). */
    private fun JsonObject.swap(
        from: String,
        to: String,
        value: String,
    ) = JsonObject(entries.associate { (k, v) -> if (k == from) to to JsonPrimitive(value) else k to v })

    private fun JsonObject.text(col: String) = this[col]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content

    fun pack(
        full: String,
        hash: (String) -> String,
    ): Packed {
        val root = json.parseToJsonElement(full).jsonObject.toMutableMap()
        val blobs = mutableMapOf<String, String>()
        for ((table, col) in fields) {
            val rows = root[table] as? JsonArray ?: continue
            root[table] =
                JsonArray(
                    rows.map { r ->
                        val row = r.jsonObject
                        val text = row.text(col) ?: return@map row
                        val h = hash(text)
                        blobs[h] = text
                        row.swap(col, "$col$REF", h)
                    },
                )
        }
        return Packed(json.encodeToString(JsonObject.serializer(), JsonObject(root)), blobs)
    }

    /** The texts a packed snapshot names (none for an older, unpacked one). */
    fun hashesIn(packed: String): Set<String> {
        val root = json.parseToJsonElement(packed).jsonObject
        return fields
            .flatMap { (table, col) ->
                (root[table] as? JsonArray).orEmpty().mapNotNull { it.jsonObject.text("$col$REF") }
            }.toSet()
    }

    /** This phone's texts by hash, so only texts it doesn't have are downloaded. */
    fun texts(
        full: String,
        hash: (String) -> String,
    ): Map<String, String> = pack(full, hash).blobs

    /** Puts the texts back in a packed snapshot. Throws when one is missing. */
    fun unpack(
        packed: String,
        texts: Map<String, String>,
    ): String {
        val root = json.parseToJsonElement(packed).jsonObject.toMutableMap()
        for ((table, col) in fields) {
            val rows = root[table] as? JsonArray ?: continue
            root[table] =
                JsonArray(
                    rows.map { r ->
                        val row = r.jsonObject
                        val h = row.text("$col$REF") ?: return@map row
                        val text = texts[h] ?: error("A story text is missing from the cloud copy.")
                        row.swap("$col$REF", col, text)
                    },
                )
        }
        return json.encodeToString(JsonObject.serializer(), JsonObject(root))
    }
}

/** The texts already in the cloud (so they aren't sent again), one hash per line. */
internal object SentBlobs {
    private const val FILE = "sync-sent.txt"
    private var cache: MutableSet<String>? = null

    @kotlin.jvm.Synchronized
    fun all(): Set<String> =
        cache ?: (
            runCatching { readAppFile(FILE) }
                .getOrNull()
                .orEmpty()
                .lines()
                .filter { it.isNotBlank() }
                .toMutableSet()
        ).also { cache = it }

    @kotlin.jvm.Synchronized
    fun add(hashes: Collection<String>) {
        val set = all() as MutableSet<String>
        if (set.addAll(hashes)) runCatching { writeAppFile(FILE, set.joinToString("\n")) }
    }

    @kotlin.jvm.Synchronized
    fun clear() {
        cache = mutableSetOf()
        runCatching { writeAppFile(FILE, "") }
    }
}
