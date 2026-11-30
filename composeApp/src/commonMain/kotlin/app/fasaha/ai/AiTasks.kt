package app.fasaha.ai

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class FoundWord(
    val surface: String,
    val lemma: String,
    val kind: String = "word",
    val level: String = "B2",
)

@Serializable
data class ChapterScan(
    val level: String = "B2",
    val summary: String = "",
    val words: List<FoundWord> = emptyList(),
)

@Serializable
data class WordInfo(
    val pos: String = "",
    val ipa: String = "",
    val meaning: String = "",
    val example: String = "",
    val family: List<String> = emptyList(),
    val synonyms: List<String> = emptyList(),
    val opposites: List<String> = emptyList(),
    val strength: String = "",
    val collocations: List<String> = emptyList(),
)

@Serializable
data class SentenceInfo(
    val plain: String = "",
    val meaning: String = "",
)

/** The prompts for Phase 2. Every answer is JSON, parsed leniently. */
class AiTasks(
    private val ai: Ai,
) {
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

    /** Pulls the JSON out of an answer, even if it came wrapped in a code fence or a sentence. */
    internal fun extractJson(text: String): String {
        val t =
            text
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
        val start = t.indexOfFirst { it == '{' || it == '[' }
        val end = t.indexOfLast { it == '}' || it == ']' }
        return if (start >= 0 && end > start) t.substring(start, end + 1) else t
    }

    private suspend inline fun <reified T> askJson(
        system: String,
        user: String,
        maxTokens: Long,
    ): T {
        val answer = ai.ask(Models.FAST, system, user, maxTokens)
        return try {
            json.decodeFromString<T>(extractJson(answer))
        } catch (e: Exception) {
            throw AiException("The AI answer could not be read. Try again.")
        }
    }

    suspend fun scanChapter(
        title: String,
        body: String,
        skip: Collection<String>,
    ): ChapterScan =
        askJson(
            system =
                """
                You help an English learner (around B2) read texts they love.
                Answer with JSON only, no other text.
                """.trimIndent(),
            user =
                buildString {
                    appendLine("Read this chapter and return:")
                    appendLine("""{"level": CEFR level of the text (B1, B2, C1 or C2),""")
                    appendLine(""" "summary": a 2-line summary in simple English,""")
                    appendLine(
                        """ "words": [{"surface": exact text as it appears, "lemma": dictionary form in lower case, "kind": "word" or "phrase", "level": "B2", "C1" or "C2"}]}""",
                    )
                    appendLine()
                    appendLine("For words: list words and idioms at CEFR B2 level and above that a B2 learner may not know.")
                    appendLine("Include idioms and strong phrases as kind \"phrase\". Skip names of people and places,")
                    appendLine("and technical terms the text already explains. Each lemma once. At most 40 items.")
                    if (skip.isNotEmpty()) appendLine("The reader already knows these, skip them: ${skip.take(300).joinToString(", ")}")
                    appendLine()
                    appendLine("Chapter: $title")
                    appendLine(body)
                },
            maxTokens = 4000,
        )

    suspend fun explainWord(
        word: String,
        sentence: String,
    ): WordInfo =
        askJson(
            system = "You explain English words to a B2 learner in simple English. Answer with JSON only.",
            user =
                """
                Explain "$word" as it is used in this sentence:
                "$sentence"

                Return {"pos": part of speech, "ipa": British IPA without slashes,
                "meaning": one simple sentence that fits THIS sentence only,
                "example": one new example sentence,
                "family": 2 to 4 related word forms,
                "synonyms": 2 or 3 simple synonyms, "opposites": 1 or 2 opposites (or none),
                "strength": a short note on strength or tone, for example "scathing is stronger than critical" (or empty),
                "collocations": 3 to 5 common word partners, for example "a scathing review"}
                """.trimIndent(),
            maxTokens = 1200,
        )

    suspend fun arabic(
        word: String,
        sentence: String,
    ): String =
        ai
            .ask(
                Models.FAST,
                "You translate English to Arabic. Answer with the Arabic only: no English, no quotes, no explanation.",
                "Give the Arabic meaning of \"$word\" as it is used in this sentence, in a few words:\n\"$sentence\"",
                300,
            ).trim()

    suspend fun explainSentence(sentence: String): SentenceInfo =
        askJson(
            system = "You help a B2 English learner understand hard sentences. Answer with JSON only.",
            user =
                """
                Sentence: "$sentence"
                Return {"plain": the sentence rewritten in plain, simple English,
                "meaning": what it means or suggests, in one or two short sentences}
                """.trimIndent(),
            maxTokens = 800,
        )

    suspend fun arabicSentence(sentence: String): String =
        ai
            .ask(
                Models.FAST,
                "You translate English to Arabic. Answer with the Arabic translation only.",
                sentence,
                800,
            ).trim()

    /** Writes a whole script, streaming the text to [onText] as it comes. */
    suspend fun writeScript(
        topic: String,
        style: WriteStyle,
        onText: (String) -> Unit,
    ): String = ai.stream(Models.WRITER, ScriptWriter.system(style), ScriptWriter.user(topic, style), ScriptWriter.maxTokens(style), onText)
}
