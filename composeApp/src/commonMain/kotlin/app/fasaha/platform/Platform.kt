package app.fasaha.platform

import androidx.compose.runtime.Composable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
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

/** Replaces the file whole: a crash leaves the old copy or the new one, never half of each. */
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

/**
 * Tiny key/value preferences in `prefs.json`. Reads come from memory; writes update memory at
 * once and reach the file on a background thread (the file is replaced whole, never half-written).
 */
object Prefs {
    private const val FILE = "prefs.json"
    private var cache: MutableMap<String, String>? = null
    private var dirty = false
    private val writer = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    private fun parse(text: String?): Map<String, String>? =
        text?.let { t -> runCatching { Json.parseToJsonElement(t).jsonObject.mapValues { (_, v) -> v.jsonPrimitive.content } }.getOrNull() }

    private fun load(): MutableMap<String, String> =
        cache ?: run {
            val text = runCatching { readAppFile(FILE) }.getOrNull()
            val parsed = parse(text)
            // Keep an unreadable file for rescue instead of writing over it.
            if (text != null && parsed == null) runCatching { writeAppFile("$FILE.unreadable", text) }
            (parsed ?: emptyMap()).toMutableMap().also { cache = it }
        }

    @kotlin.jvm.Synchronized
    fun get(key: String): String? = load()[key]

    @kotlin.jvm.Synchronized
    fun set(
        key: String,
        value: String,
    ) {
        val map = load()
        if (map[key] == value) return
        map[key] = value
        if (!dirty) {
            dirty = true
            writer.launch { flush() }
        }
    }

    /** What to write, or null when the file is up to date. */
    @kotlin.jvm.Synchronized
    private fun pending(): String? {
        if (!dirty) return null
        dirty = false
        return Json.encodeToString(JsonObject(load().mapValues { JsonPrimitive(it.value) }))
    }

    /** Writes waiting changes to the file now (the background writer calls this too). */
    fun flush() = PrefsFile.write(::pending)

    private object PrefsFile {
        /** One writer at a time, so an older copy never lands after a newer one. */
        @kotlin.jvm.Synchronized
        fun write(next: () -> String?) {
            val text = next() ?: return
            runCatching { writeAppFile(FILE, text) }
        }
    }

    const val THEME = "theme"
    const val TEXT_SIZE = "text.size"
    const val LINE_HEIGHT = "line.height"
    const val SEEDED = "seeded"

    /** How the home page lists stories: "recent", "az" or "topic". */
    const val HOME_ORDER = "home.order"

    /** Show only this topic's stories on the home page (a topic id), or every story when unset. */
    const val HOME_TOPIC = "home.topic"

    /** A version the user chose to skip: not offered again on launch. */
    const val UPDATE_SKIPPED = "update.skipped"
    const val SUMMARIES = "summaries"
}

/** Downloads [url] (a public GitHub file); throws on a network error or a non-200 answer. */
expect suspend fun httpGet(url: String): ByteArray
