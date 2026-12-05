package app.fasaha

import app.fasaha.data.CatalogEntry
import app.fasaha.data.Downloads
import kotlin.test.Test
import kotlin.test.assertEquals

class DownloadsTest {
    private fun entry(n: Int) = CatalogEntry(id = "s$n", name = "Story $n", topic = "T", version = 1, file = "f")

    @Test
    fun theSummarySaysWhatFailed() {
        val list = (1..5).map(::entry)
        assertEquals("5 stories added to your shelf.", Downloads.summary(list, 0, emptyList(), null))
        assertEquals("5 stories updated.", Downloads.summary(list, 5, emptyList(), null))
        assertEquals(
            "3 of 5 done. Couldn't get Story 2, Story 4 (timeout). Check your connection and try again.",
            Downloads.summary(list, 0, listOf("Story 2", "Story 4"), "timeout"),
        )
        assertEquals("Story 1 is on your shelf.", Downloads.summary(list.take(1), 0, emptyList(), null))
    }
}
