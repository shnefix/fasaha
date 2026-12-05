package app.fasaha.data

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** What a restore brought back. */
data class RestoreResult(
    val scripts: Int,
    val highlights: Int,
    val words: Int,
)

/**
 * The JSON backup: every table, row by row, read with the table's own column list so new
 * columns are included without changes here. Restoring replaces everything in one transaction,
 * so a bad file leaves the old data as it was.
 */
class Backup(
    private val driver: SqlDriver,
    private val transacter: app.cash.sqldelight.Transacter,
) {
    /** Parents before children, so foreign keys hold while restoring. */
    private val tables =
        listOf(
            "topic",
            "script",
            "chapter",
            "highlight",
            "hard_word",
            "known_word",
            "word_entry",
            "saved_word",
            "summary",
            "sentence_note",
            "bookmark",
            "reading_log",
            "practice",
            "quick_check",
            "tombstone",
        )

    private class Column(
        val name: String,
        val integer: Boolean,
    )

    private fun columns(table: String): List<Column> =
        driver
            .executeQuery(
                null,
                "PRAGMA table_info($table)",
                { c ->
                    val out = mutableListOf<Column>()
                    while (c.next().value) {
                        out +=
                            Column(
                                c.getString(1)!!,
                                c
                                    .getString(2)
                                    .orEmpty()
                                    .uppercase()
                                    .startsWith("INT"),
                            )
                    }
                    QueryResult.Value(out)
                },
                0,
            ).value

    fun export(): String {
        val root =
            buildJsonObject {
                put("app", "Fasaha")
                put("version", FORMAT)
                for (t in tables) {
                    val cols = columns(t)
                    if (cols.isEmpty()) continue
                    val rows =
                        driver
                            .executeQuery(
                                null,
                                "SELECT ${cols.joinToString { it.name }} FROM $t",
                                { c ->
                                    val out = mutableListOf<JsonObject>()
                                    while (c.next().value) {
                                        out +=
                                            JsonObject(
                                                cols
                                                    .mapIndexed { i, col ->
                                                        col.name to
                                                            if (col.integer) {
                                                                c.getLong(i)?.let { JsonPrimitive(it) } ?: JsonNull
                                                            } else {
                                                                c.getString(i)?.let { JsonPrimitive(it) } ?: JsonNull
                                                            }
                                                    }.toMap(),
                                            )
                                    }
                                    QueryResult.Value(out)
                                },
                                0,
                            ).value
                    put(t, JsonArray(rows))
                }
            }
        return json.encodeToString(JsonObject.serializer(), root)
    }

    /** Thrown by [restore] when this phone's data changed after [restore]'s caller read it. */
    class LocalChanged : Exception("The library changed during the sync.")

    /**
     * Replaces all data with the backup in [text]. Throws (and changes nothing) if it isn't a Fasaha
     * backup. With [unchanged], the data is first checked, inside the same transaction, to be what
     * the caller based [text] on; if a write slipped in meanwhile it throws [LocalChanged] instead
     * of losing that write.
     */
    fun restore(
        text: String,
        unchanged: ((current: String) -> Boolean)? = null,
    ): RestoreResult {
        val root =
            runCatching { json.parseToJsonElement(text).jsonObject }
                .getOrNull()
                ?.takeIf { it["app"]?.jsonPrimitive?.content == "Fasaha" }
                ?: throw IllegalArgumentException("This isn't a Fasaha backup file.")
        val count = { t: String -> root[t]?.jsonArray?.size ?: 0 }
        try {
            transacter.transaction {
                if (unchanged != null && !unchanged(export())) throw LocalChanged()
                for (t in tables.reversed()) driver.execute(null, "DELETE FROM $t", 0)
                for (t in tables) {
                    val rows = root[t]?.jsonArray ?: continue
                    val cols = columns(t).associateBy { it.name }
                    for (r in rows) {
                        val row = r.jsonObject.filterKeys { it in cols }
                        if (row.isEmpty()) continue
                        val names = row.keys.toList()
                        driver.execute(
                            null,
                            "INSERT INTO $t (${names.joinToString()}) VALUES (${names.joinToString { "?" }})",
                            names.size,
                        ) {
                            names.forEachIndexed { i, n ->
                                val v = row[n]
                                when {
                                    v == null || v is JsonNull -> if (cols[n]!!.integer) bindLong(i, null) else bindString(i, null)
                                    cols[n]!!.integer -> bindLong(i, v.jsonPrimitive.longOrNull ?: v.jsonPrimitive.long)
                                    else -> bindString(i, v.jsonPrimitive.content)
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: LocalChanged) {
            throw e
        } catch (e: Exception) {
            throw IllegalArgumentException("The backup could not be restored: ${e.message}")
        }
        // The raw inserts don't tell the screens; this does, so every list reloads.
        driver.notifyListeners(*tables.toTypedArray())
        return RestoreResult(count("script"), count("highlight"), count("saved_word"))
    }

    companion object {
        const val FORMAT = 1
        private val json = Json { prettyPrint = false }
    }
}
