package app.fasaha

import app.fasaha.ai.Ai
import app.fasaha.ai.AiTasks
import app.fasaha.ai.Models
import app.fasaha.ai.ScriptLength
import app.fasaha.ai.ScriptWriter
import app.fasaha.ai.Styles
import app.fasaha.ai.WriteStyle
import app.fasaha.domain.Splitter
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WriterTest {
    private val script =
        """
        The Web Before the Web

        A short story of how computers learned to talk.

        CHAPTER 1: A NETWORK FOR SURVIVAL
        In the late 1960s, a handful of researchers had an audacious idea.

        CHAPTER 2: PACKETS
        Messages were broken into small pieces.

        CONCLUSION
        Today, it is everywhere.
        """.trimIndent()

    @Test
    fun streamsPiecesAndTheResultSplitsIntoChapters() =
        runBlocking<Unit> {
            var usedModel = ""
            val ai =
                object : Ai {
                    override suspend fun ask(
                        model: String,
                        system: String,
                        user: String,
                        maxTokens: Long,
                    ) = error("not used")

                    override suspend fun stream(
                        model: String,
                        system: String,
                        user: String,
                        maxTokens: Long,
                        onText: (String) -> Unit,
                    ): String {
                        usedModel = model
                        assertTrue("internet" in user)
                        assertTrue("CHAPTER <n>" in system)
                        script.chunked(17).forEach(onText)
                        return script
                    }
                }
            val pieces = StringBuilder()
            val full =
                AiTasks(ai).writeScript("The history of the internet", Styles.builtIn.first()) { pieces.append(it) }
            assertEquals(script, pieces.toString())
            val split = Splitter.split(full)
            assertEquals("The Web Before the Web", split.suggestedTitle)
            assertEquals(3, split.chapters.size)
            assertEquals(Models.WRITER, usedModel)
        }

    @Test
    fun fourBuiltInStylesAndRoomForLongScripts() {
        assertEquals(4, Styles.builtIn.size)
        val long = WriteStyle("x", "y", length = ScriptLength.Long)
        assertTrue(ScriptWriter.maxTokens(long) > ScriptLength.Long.words * 1.5)
    }
}
