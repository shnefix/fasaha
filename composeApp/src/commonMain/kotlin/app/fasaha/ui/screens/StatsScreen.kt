package app.fasaha.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fasaha.Nav
import app.fasaha.data.ReadingStats
import app.fasaha.data.Repository
import app.fasaha.data.localDay
import app.fasaha.ui.FCard
import app.fasaha.ui.TopBar
import app.fasaha.ui.headingStyle
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle

private val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

/** Day letter for an epoch day (1970-01-01 was a Thursday). */
internal fun dayLetter(epochDay: Long): String = dayLetters[(((epochDay + 3) % 7 + 7) % 7).toInt()]

/** Reading stats: the streak, minutes per day this week, words read, new words and learned words. */
@Composable
fun StatsScreen(
    repo: Repository,
    nav: Nav,
) {
    val c = LocalColors.current
    val changes by repo.learn.changes.collectAsState()
    var stats by remember { mutableStateOf<ReadingStats?>(null) }
    LaunchedEffect(Unit) { repo.learn.refreshLearned() }
    LaunchedEffect(changes) { stats = repo.learn.stats() }

    Column(Modifier.fillMaxSize()) {
        TopBar("Reading stats", onBack = { nav.back() })
        val s = stats ?: return@Column
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                FCard(Modifier.fillMaxWidth(), fill = c.card1, outline = c.card1Outline) {
                    Column(Modifier.padding(20.dp)) {
                        val ink = if (c.card1Outline != null) c.text else c.onCard1
                        Text("Reading streak", style = uiStyle(13, FontWeight.Medium, ink.copy(alpha = 0.75f)))
                        Text(
                            if (s.streak == 1) "1 day" else "${s.streak} days",
                            style = headingStyle(40).copy(color = if (c.card1Outline != null) c.card3 else ink),
                        )
                        Text(
                            if (s.week.last() > 0) "You read today. Keep it going." else "Read a minute today to keep it going.",
                            style = uiStyle(13, color = ink.copy(alpha = 0.75f)),
                        )
                    }
                }
            }
            item {
                FCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        Text("This week", style = uiStyle(13, FontWeight.Bold, c.muted))
                        Spacer(Modifier.height(4.dp))
                        Text("${s.minutesThisWeek} min", style = headingStyle(26))
                        Spacer(Modifier.height(16.dp))
                        WeekBars(s.week)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tile("words read", s.wordsThisWeek, Modifier.weight(1f))
                    Tile("new words", s.newWordsThisWeek, Modifier.weight(1f))
                    Tile("learned", s.learned, Modifier.weight(1f))
                }
            }
            item {
                Text(
                    "Words read and new words are for the last 7 days. Learned words are the saved words Mnemo counts as learned.",
                    style = uiStyle(12, color = c.muted),
                )
            }
        }
    }
}

/** Minutes per day as rounded bars, today in the accent colour. */
@Composable
internal fun WeekBars(week: List<Int>) {
    val c = LocalColors.current
    val max = (week.maxOrNull() ?: 0).coerceAtLeast(10)
    val today = localDay()
    Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        week.forEachIndexed { i, m ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight((m.toFloat() / max).coerceIn(0.04f, 1f))
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (i == week.lastIndex) c.accent else c.lines),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(dayLetter(today - (week.lastIndex - i)), style = uiStyle(11, color = c.muted))
            }
        }
    }
}

@Composable
private fun Tile(
    label: String,
    value: Int,
    modifier: Modifier,
) {
    val c = LocalColors.current
    FCard(modifier) {
        Column(Modifier.padding(14.dp)) {
            Text("$value", style = headingStyle(24).copy(color = c.card3))
            Text(label, style = uiStyle(12, color = c.muted))
        }
    }
}
