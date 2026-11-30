package app.fasaha

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.fasaha.data.SeedScript
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs on the phone in the test install (`app.fasaha.debug`), which has its own database,
 * so your real Fasaha is never touched. Uses the seeded script that every new install gets.
 */
@RunWith(AndroidJUnit4::class)
class OnDeviceTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun waitFor(
        matcher: SemanticsMatcher,
        timeoutMs: Long = 15_000,
    ) {
        try {
            rule.waitUntil(timeoutMs) { rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        } catch (e: ComposeTimeoutException) {
            val tree = runCatching { rule.onRoot().printToString() }.getOrElse { "(no tree)" }
            throw AssertionError("Timed out waiting for $matcher. Screen:\n$tree", e)
        }
    }

    private fun repo() = RepoHolder.get(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun libraryOpensTheReaderAndSearchFindsText() {
        waitFor(hasText("Fasaha"))
        // Search lives on the Manage page now, to keep the home page plain.
        rule.onNode(hasContentDescription("Manage stories")).performClick()
        waitFor(hasText("Home page order"))
        rule.onNode(hasContentDescription("Search")).performClick()
        waitFor(hasSetTextAction())
        rule.onNode(hasSetTextAction()).performTextInput("AlphaGo")
        waitFor(hasText("In the text"))
        // Opening a result goes to the reader.
        rule.onAllNodes(hasText(SeedScript.TITLE, substring = true))[0].performClick()
        waitFor(hasText("Chapter", substring = true))
    }

    @Test
    fun settingsShowsStatsBackupAndAddScript() {
        waitFor(hasText("Fasaha"))
        rule.onNode(hasContentDescription("Settings")).performClick()
        waitFor(hasText("Reading stats"))
        waitFor(hasText("Add a script"))
        rule.onNodeWithText("Reading stats").performClick()
        waitFor(hasText("Reading streak"))
    }

    @Test
    fun backupRoundTripOnTheRealDatabase() =
        runBlocking {
            val r = repo()
            r.seedIfNeeded()
            val before = r.search("AlphaGo").text.size
            assertTrue("the seeded script mentions AlphaGo", before > 0)
            val file = r.backup.export()
            val result = r.backup.restore(file)
            assertTrue(result.scripts >= 1)
            assertEquals(before, r.search("AlphaGo").text.size)
        }

    @Test
    fun readingTimeIsLoggedForTheStreak() =
        runBlocking {
            val r = repo()
            r.learn.log(90, 50)
            val s = r.learn.stats()
            assertTrue(s.week.last() >= 1)
            assertTrue(s.streak >= 1)
        }
}
