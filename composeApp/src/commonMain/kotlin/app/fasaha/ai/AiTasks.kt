package app.fasaha.ai

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.serializer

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

/** A Mnemo card made from a highlight: [front] is asked, [back] is the answer. */
@Serializable
data class HighlightCard(
    val front: String = "",
    val back: String = "",
    /** The strong word that was blanked (fill-in-the-blank only). */
    val word: String = "",
)

@Serializable
data class CheckQuestion(
    val question: String = "",
    val options: List<String> = emptyList(),
    val answer: Int = 0,
)

@Serializable
data class CheckPair(
    val word: String = "",
    val meaning: String = "",
)

/** The quick check after a chapter: 3 questions on its ideas and a match game for its words. */
@Serializable
data class QuickCheck(
    val questions: List<CheckQuestion> = emptyList(),
    val pairs: List<CheckPair> = emptyList(),
)

/** Gentle feedback on a practice sentence. */
@Serializable
data class PracticeFeedback(
    val correct: Boolean = true,
    val feedback: String = "",
    val better: String = "",
)

/**
 * A JSON Schema for a serializable class, for structured outputs: every field required, no others.
 * Lists become arrays; strings, numbers and booleans map to their JSON types.
 */
@OptIn(ExperimentalSerializationApi::class)
internal fun schemaOf(d: SerialDescriptor): JsonObject =
    when (d.kind) {
        StructureKind.CLASS ->
            buildJsonObject {
                put("type", "object")
                putJsonObject("properties") {
                    for (i in 0 until d.elementsCount) put(d.getElementName(i), schemaOf(d.getElementDescriptor(i)))
                }
                putJsonArray("required") { for (i in 0 until d.elementsCount) add(d.getElementName(i)) }
                put("additionalProperties", false)
            }
        StructureKind.LIST ->
            buildJsonObject {
                put("type", "array")
                put("items", schemaOf(d.getElementDescriptor(0)))
            }
        PrimitiveKind.BOOLEAN -> buildJsonObject { put("type", "boolean") }
        PrimitiveKind.INT, PrimitiveKind.LONG, PrimitiveKind.SHORT, PrimitiveKind.BYTE -> buildJsonObject { put("type", "integer") }
        PrimitiveKind.FLOAT, PrimitiveKind.DOUBLE -> buildJsonObject { put("type", "number") }
        else -> buildJsonObject { put("type", "string") }
    }

/** The prompts for Phase 2. Every answer is JSON in a fixed shape (structured outputs), read leniently. */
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
        val schema = schemaOf(serializer<T>().descriptor).toString()
        val answer = ai.askStructured(Models.FAST, system, user, maxTokens, schema)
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
            // Room for the thinking and up to 40 words: a cut-off answer can't be used.
            maxTokens = 8000,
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
            maxTokens = 2000,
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

    /** Checks the key (a free call); throws [AiException] when it is refused or can't be checked. */
    suspend fun checkKey() = ai.checkKey()

    // ---- Phase 5 ----

    /** A card from a highlight: a fill-in-the-blank on its strong word, or "say it in your own words". */
    suspend fun highlightCard(
        highlight: String,
        context: String,
        blank: Boolean,
    ): HighlightCard =
        askJson(
            system = "You make flashcards for a B2 English learner. Answer with JSON only.",
            user =
                if (blank) {
                    """
                    Highlight: "$highlight"
                    Context: "$context"
                    Pick the single strongest, most useful word or short phrase in the highlight (B2 or above).
                    Return {"word": that word exactly as written,
                    "front": the highlight with that word replaced by "_____",
                    "back": the word, then " — " and its meaning here in a few simple words}
                    """.trimIndent()
                } else {
                    """
                    Highlight: "$highlight"
                    Context: "$context"
                    Return {"front": "Say this idea in your own words: " followed by a short, plain summary of the idea
                    (not the original wording, at most 12 words),
                    "back": the original highlight, then a blank line and one simple sentence explaining the idea}
                    """.trimIndent()
                },
            maxTokens = 600,
        )

    /** 3 questions about a chapter's ideas, and up to 5 of [words] with short meanings for a match game. */
    suspend fun quickCheck(
        title: String,
        body: String,
        words: List<String>,
    ): QuickCheck =
        askJson(
            system = "You write short, friendly reading checks for a B2 English learner. Answer with JSON only.",
            user =
                buildString {
                    appendLine("Chapter: $title")
                    appendLine(body.take(12000))
                    appendLine()
                    appendLine("""Return {"questions": exactly 3 items {"question", "options": 3 short options, "answer": index 0-2},""")
                    appendLine(""" "pairs": up to 5 items {"word", "meaning": 2 to 5 simple words, as used in the chapter}}""")
                    appendLine("Questions are about the main ideas, not small details. Vary the index of the right answer.")
                    if (words.isNotEmpty()) {
                        appendLine("Use these words for pairs: ${words.take(8).joinToString(", ")}")
                    } else {
                        appendLine("For pairs, pick strong B2+ words from the chapter.")
                    }
                },
            maxTokens = 1500,
        )

    /** Checks a sentence the learner wrote with [word]. */
    suspend fun practice(
        word: String,
        meaning: String,
        sentence: String,
    ): PracticeFeedback =
        askJson(
            system = "You are a kind English teacher. Correct gently and briefly. Answer with JSON only.",
            user =
                """
                The learner wrote a sentence using "$word"${if (meaning.isNotBlank()) " (meaning: $meaning)" else ""}:
                "$sentence"
                Return {"correct": true if the word is used correctly, "feedback": one short, encouraging sentence
                about the use of the word (and one grammar fix if needed),
                "better": one improved, natural version of their sentence}
                """.trimIndent(),
            maxTokens = 600,
        )

    /** Writes a whole script, streaming the text to [onText] as it comes. */
    suspend fun writeScript(
        topic: String,
        style: WriteStyle,
        onText: (String) -> Unit,
    ): String = ai.stream(Models.WRITER, ScriptWriter.system(style), ScriptWriter.user(topic, style), ScriptWriter.maxTokens(style), onText)
}
