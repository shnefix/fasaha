package app.fasaha

import app.fasaha.data.SeedScript
import app.fasaha.domain.Sentences
import app.fasaha.domain.Splitter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SplitterTest {
    @Test
    fun aiHistoryScriptSplitsIntoSixChaptersAndAConclusion() {
        val r = Splitter.split(SeedScript.TEXT)
        assertEquals("The Long Road to Thinking Machines", r.suggestedTitle)
        assertEquals(
            listOf(
                "Chapter 1: The Dream",
                "Chapter 2: Hype and the First Winter",
                "Chapter 3: Rules and Boom",
                "Chapter 4: Quiet Builders",
                "Chapter 5: The Deep Learning Explosion",
                "Chapter 6: The Age of Language Models",
                "Conclusion",
            ),
            r.chapters.map { it.title },
        )
        assertTrue(
            r.chapters
                .first()
                .body
                .startsWith("In the shadow of the Second World War"),
        )
    }

    @Test
    fun cuesAreRemoved() {
        val r = Splitter.split(SeedScript.TEXT)
        r.chapters.forEach { c ->
            assertFalse("[" in c.body, "cue left in ${c.title}")
            assertFalse("MUSIC SWELLS" in c.body)
        }
        assertEquals("He said hello.", Splitter.clean("He said [pause] hello."))
    }

    @Test
    fun markdownHeadingsSplitAndTopHeadingIsTheTitle() {
        val text =
            """
            # My Script

            ## First part
            One **bold** line
            wrapped here.

            ## Second part
            Two.
            """.trimIndent()
        val r = Splitter.split(text)
        assertEquals("My Script", r.suggestedTitle)
        assertEquals(listOf("First part", "Second part"), r.chapters.map { it.title })
        assertEquals("One bold line wrapped here.", r.chapters[0].body)
    }

    @Test
    fun separatorsSplitIntoParts() {
        val r = Splitter.split("Alpha text.\n\n----\n\nBeta text.\n====\nGamma.")
        assertEquals(listOf("Part 1", "Part 2", "Part 3"), r.chapters.map { it.title })
        assertEquals("Gamma.", r.chapters[2].body)
    }

    @Test
    fun plainTextIsCutBySize() {
        val para = (1..300).joinToString(" ") { "word" } + "."
        val text = List(12) { para }.joinToString("\n\n")
        val r = Splitter.split(text)
        assertEquals(3, r.chapters.size)
        assertTrue(r.chapters.all { Splitter.wordCount(it.body) <= Splitter.WORDS_PER_PART })
    }

    @Test
    fun paragraphsAreSeparatedByOneBlankLine() {
        val body = Splitter.split(SeedScript.TEXT).chapters[0].body
        assertFalse("\n\n\n" in body)
        assertTrue(body.split("\n\n").none { "\n" in it })
    }
}

class SentencesTest {
    private val body = "First one. Second “quoted.” Third?\n\nNew paragraph here."

    @Test
    fun findsTheSentenceUnderAnOffset() {
        val r = Sentences.at(body, body.indexOf("Second") + 2)
        assertEquals("Second “quoted.”", body.substring(r.first, r.last + 1))
        val f = Sentences.at(body, 0)
        assertEquals("First one.", body.substring(f.first, f.last + 1))
    }

    @Test
    fun stopsAtParagraphEnds() {
        val r = Sentences.at(body, body.indexOf("New"))
        assertEquals("New paragraph here.", body.substring(r.first, r.last + 1))
    }

    @Test
    fun extendsAndShrinks() {
        val first = Sentences.at(body, 0)
        val two = Sentences.extendForward(body, first)
        assertEquals("First one. Second “quoted.”", body.substring(two.first, two.last + 1))
        val back = Sentences.extendBackward(body, Sentences.at(body, body.indexOf("Third")))
        assertEquals("Second “quoted.” Third?", body.substring(back.first, back.last + 1))
        assertEquals(first, Sentences.shrinkForward(body, two))
    }

    @Test
    fun builtInScriptsSplitIntoChapters() {
        for (s in app.fasaha.data.MoreScripts.all) {
            val r = Splitter.split(s.text)
            assertEquals(4, r.chapters.size, s.title)
            assertTrue(r.chapters.none { it.body.contains("[NARRATOR") }, s.title)
        }
    }

    @Test
    fun storiesSplitIntoThreeChapters() {
        val stories =
            app.fasaha.data.Stories1.all + app.fasaha.data.Stories2.all + app.fasaha.data.Stories3.all + app.fasaha.data.Stories4.all
        assertTrue(stories.size >= 20)
        assertEquals(stories.size, stories.map { it.title }.toSet().size)
        for (s in stories) {
            val r = Splitter.split(s.text)
            assertEquals(3, r.chapters.size, s.title)
            assertTrue(r.chapters.none { it.body.contains("[NARRATOR") }, s.title)
        }
    }
}
