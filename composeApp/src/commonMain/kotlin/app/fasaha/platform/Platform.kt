package app.fasaha.platform

import androidx.compose.runtime.Composable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock

fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

/** Folder for the SQLite file and preferences, created if needed. */
expect fun appDataDir(): String

expect fun readAppFile(name: String): String?

expect fun writeAppFile(
    name: String,
    text: String,
)

/** A text file the user picked. */
class PickedFile(
    val name: String,
    val text: String,
)

/** Returns a function that opens the file picker; [onPicked] gets null on cancel. Call in composition. */
@Composable
expect fun rememberTextFilePicker(onPicked: (PickedFile?) -> Unit): () -> Unit

/**
 * Returns a function that asks where to save a file named `name` and writes `text` there.
 * [onDone] gets true when it was saved, false on cancel or failure. Call in composition.
 */
@Composable
expect fun rememberFileSaver(onDone: (Boolean) -> Unit): (name: String, text: String) -> Unit

/** Tiny key/value preferences in `prefs.json`. */
object Prefs {
    private const val FILE = "prefs.json"
    private var cache: MutableMap<String, String>? = null

    private fun load(): MutableMap<String, String> =
        cache ?: (
            runCatching {
                readAppFile(FILE)?.let { Json.parseToJsonElement(it).jsonObject.mapValues { (_, v) -> v.jsonPrimitive.content } }
            }.getOrNull()?.toMutableMap() ?: mutableMapOf()
        ).also { cache = it }

    @kotlin.jvm.Synchronized
    fun get(key: String): String? = load()[key]

    @kotlin.jvm.Synchronized
    fun set(
        key: String,
        value: String,
    ) {
        val map = load()
        map[key] = value
        runCatching { writeAppFile(FILE, Json.encodeToString(JsonObject(map.mapValues { JsonPrimitive(it.value) }))) }
    }

    const val THEME = "theme"
    const val TEXT_SIZE = "text.size"
    const val LINE_HEIGHT = "line.height"
    const val SEEDED = "seeded"

    /** How the home page lists stories: "recent", "az" or "topic". */
    const val HOME_ORDER = "home.order"

    /** Show only this topic's stories on the home page (a topic id), or every story when unset. */
    const val HOME_TOPIC = "home.topic"
    const val UPDATE_CHECKED_AT = "update.checkedAt"

    /** A version the user chose to skip: not offered again on launch. */
    const val UPDATE_SKIPPED = "update.skipped"
    const val LAST_VERSION = "lastVersion"
    const val SUMMARIES = "summaries"
}

/** Downloads [url] (a public GitHub file); throws on a network error or a non-200 answer. */
expect suspend fun httpGet(url: String): ByteArray
