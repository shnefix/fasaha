package app.fasaha.ai

import app.fasaha.platform.Prefs
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** How a script is written: a built-in style or one you saved. */
@Serializable
data class WriteStyle(
    val name: String,
    val tone: String,
    /** CEFR level of the English, e.g. "B2". */
    val level: String = "B2-C1",
    val length: ScriptLength = ScriptLength.Medium,
    val chapters: Int = 5,
    val builtIn: Boolean = false,
)

@Serializable
enum class ScriptLength(
    val label: String,
    val words: Int,
) {
    Short("Short", 1500),
    Medium("Medium", 3000),
    Long("Long", 5000),
}

object Styles {
    private const val KEY = "styles.custom"
    private val json = Json { ignoreUnknownKeys = true }

    val builtIn =
        listOf(
            WriteStyle(
                "Dramatic narrator",
                "A dramatic documentary narrator: vivid scenes, suspense, strong verbs, rich and expressive vocabulary, " +
                    "short punchy sentences mixed with long flowing ones.",
                builtIn = true,
            ),
            WriteStyle(
                "Documentary",
                "A calm, clear documentary voice: precise facts, dates and names, well explained ideas, an even tone.",
                builtIn = true,
            ),
            WriteStyle(
                "Podcast story",
                "A warm podcast storyteller talking to one listener: conversational, curious, with small asides, " +
                    "questions to the listener and natural idioms.",
                length = ScriptLength.Medium,
                builtIn = true,
            ),
            WriteStyle(
                "Simple English B1",
                "Simple, clear English for a B1 learner: short sentences, common words, one idea at a time, " +
                    "but still an interesting story.",
                level = "B1",
                length = ScriptLength.Short,
                chapters = 4,
                builtIn = true,
            ),
        )

    fun custom(): List<WriteStyle> =
        runCatching { json.decodeFromString(ListSerializer(WriteStyle.serializer()), Prefs.get(KEY) ?: "[]") }.getOrDefault(emptyList())

    fun all(): List<WriteStyle> = builtIn + custom()

    /** Saves [style] (replacing one with the same name). */
    fun save(style: WriteStyle) {
        val list = custom().filter { it.name != style.name } + style.copy(builtIn = false)
        Prefs.set(KEY, json.encodeToString(ListSerializer(WriteStyle.serializer()), list))
    }

    fun delete(name: String) {
        Prefs.set(KEY, json.encodeToString(ListSerializer(WriteStyle.serializer()), custom().filter { it.name != name }))
    }
}

/** Writes a script about a topic, in the format the splitter understands. */
object ScriptWriter {
    fun system(style: WriteStyle): String =
        """
        You write English scripts for an adult learner who reads them to enrich their English.
        Style: ${style.tone}
        English level: ${style.level}. Use a good number of rich, useful words and idioms at that level or a bit above,
        always clear from the context.

        Format, exactly:
        - The first line is the script's title, alone, with no "#" and no quotes.
        - Then an empty line, then one or two short sentences of introduction.
        - Then each chapter starts on its own line as: CHAPTER <n>: <CHAPTER NAME IN CAPITALS>
        - The last chapter may instead start with: CONCLUSION
        - Plain paragraphs only: no Markdown, no bullet lists, no stage directions or [CUES].
        Write nothing before the title and nothing after the last paragraph.
        """.trimIndent()

    fun user(
        topic: String,
        style: WriteStyle,
    ): String = "Write a script about: ${topic.trim()}\nAbout ${style.length.words} words, in ${style.chapters} chapters."

    fun maxTokens(style: WriteStyle): Long = (style.length.words * 2 + 1000).toLong()
}
