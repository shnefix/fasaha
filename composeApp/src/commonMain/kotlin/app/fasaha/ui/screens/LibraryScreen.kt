package app.fasaha.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.data.CatalogState
import app.fasaha.data.ReadingStats
import app.fasaha.data.Repository
import app.fasaha.db.AllScripts
import app.fasaha.platform.Prefs
import app.fasaha.ui.CardShape
import app.fasaha.ui.EmptyState
import app.fasaha.ui.FCard
import app.fasaha.ui.ProgressLine
import app.fasaha.ui.RoundIconButton
import app.fasaha.ui.ScreenHeader
import app.fasaha.ui.headingStyle
import app.fasaha.ui.rememberFlowState
import app.fasaha.ui.theme.Illustration
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.ThemeId
import app.fasaha.ui.uiStyle

/** The home page: kept as plain as possible. Organising happens on the Manage page. */
@Composable
fun LibraryScreen(
    repo: Repository,
    nav: Nav,
) {
    val all by rememberFlowState(null) { repo.scripts() }
    val scripts = all?.let { homeOrder(it) }

    val index by CatalogState.index.collectAsState()
    val installed by produceState(emptyMap<String, Int>(), all, index) { value = repo.catalog.installed() }
    val updates = remember(installed, index) { CatalogState.updates(installed) }

    // Continue skips finished stories: the next one begun, or else the next one not started.
    val unfinished = scripts.orEmpty().filter { it.finished_at == null }
    val cont = unfinished.firstOrNull { it.opened_at != null } ?: unfinished.firstOrNull()
    // The story on the Continue card isn't listed again below it.
    val shown = scripts.orEmpty().filter { it.id != cont?.id }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
            contentPadding =
                PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ScreenHeader("Fasaha") {
                    RoundIconButton(Icons.Rounded.Search, "Search", filled = false) { nav.go(Screen.Search) }
                    Spacer(Modifier.width(8.dp))
                    RoundIconButton(Icons.Rounded.Download, "Get stories", filled = false) { nav.go(Screen.GetStories) }
                    Spacer(Modifier.width(8.dp))
                    RoundIconButton(Icons.Rounded.Tune, "Manage stories", filled = false) { nav.go(Screen.Manage) }
                }
            }
            if (updates.isNotEmpty()) {
                item { NewVersionsCard(updates.size) { nav.go(Screen.GetStories) } }
            }
            if (cont != null) {
                item { ContinueCard(cont) { nav.go(Screen.Reader(cont.id)) } }
            }
            if (!scripts.isNullOrEmpty()) item(key = "stats") { ReadingCard(repo) { nav.go(Screen.Stats) } }
            if (scripts != null && scripts.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Rounded.AutoStories,
                        "No stories here",
                        "Add a story, or change what the home page shows.",
                        action = "Manage stories",
                    ) { nav.go(Screen.Manage) }
                }
            }
            // Three shelves: stories already begun, the ones not started yet, and the finished ones.
            val done = shown.filter { it.finished_at != null }
            val started = shown.filter { it.finished_at == null && it.opened_at != null }
            val fresh = shown.filter { it.finished_at == null && it.opened_at == null }
            if (started.isNotEmpty()) item(key = "shelf-started") { Shelf("In progress", started) { nav.go(Screen.Reader(it)) } }
            if (fresh.isNotEmpty()) item(key = "shelf-new") { Shelf("Not started", fresh) { nav.go(Screen.Reader(it)) } }
            if (done.isNotEmpty()) item(key = "shelf-done") { Shelf("Finished", done) { nav.go(Screen.Reader(it)) } }
        }
    }
}

/** A titled sideways row of book covers. */
@Composable
private fun Shelf(
    title: String,
    list: List<AllScripts>,
    open: (Long) -> Unit,
) {
    val c = LocalColors.current
    Column {
        Text(
            title.uppercase(),
            style = uiStyle(12, FontWeight.Bold, c.muted).copy(letterSpacing = 1.sp),
            modifier = Modifier.padding(start = 2.dp, top = 6.dp, bottom = 8.dp),
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            // Let the covers run to the screen edge while scrolling.
            modifier =
                Modifier.layout { m, k ->
                    val extra = 20.dp.roundToPx()
                    val p = m.measure(k.copy(maxWidth = k.maxWidth + extra * 2))
                    layout(p.width - extra * 2, p.height) { p.place(-extra, 0) }
                },
            contentPadding =
                PaddingValues(horizontal = 20.dp),
        ) {
            items(list, key = { it.id }) { s -> Book(s) { open(s.id) } }
        }
    }
}

/** One cover: the topic colour, the title, the chapter and a progress ring. */
@Composable
private fun Book(
    s: AllScripts,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    // Covers take the theme's card colours: started stories like the Continue card, new ones like other cards.
    val started = s.opened_at != null
    val finished = s.finished_at != null
    val oled = c.id == ThemeId.OledTidepool
    val cover = if (started) c.card1 else c.card2
    val outline = if (started) c.card1Outline else c.card2Outline
    val ink = if (started && !oled) c.onCard1 else c.text
    val ring = if (oled || !started) c.accent else ink
    val progress = storyProgress(s)
    Box(
        Modifier
            .width(112.dp)
            .height(156.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(cover)
            .then(if (outline != null) Modifier.border(1.dp, outline, RoundedCornerShape(18.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        if (s.opened_at != null) {
            Canvas(Modifier.size(24.dp).align(Alignment.TopEnd)) {
                val w = 3.5.dp.toPx()
                val inset = Size(size.width - w, size.height - w)
                val tl = Offset(w / 2, w / 2)
                drawArc(ink.copy(alpha = 0.25f), 0f, 360f, false, tl, inset, style = Stroke(w))
                drawArc(ring, -90f, 360f * progress, false, tl, inset, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        // The topic, as a small dot in its colour.
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(s.topic_color))
                .align(Alignment.TopStart),
        )
        Column(Modifier.align(Alignment.BottomStart)) {
            Text(s.title, style = headingStyle(15).copy(color = ink, lineHeight = 18.sp), maxLines = 4, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(
                when {
                    finished -> "Finished · read again"
                    s.opened_at == null -> "${s.chapters} chapters"
                    else -> "Ch ${s.last_chapter + 1} of ${s.chapters}"
                },
                style = uiStyle(12, color = ink.copy(alpha = 0.75f)),
            )
        }
    }
}

/** How far into the story: the chapters before the current one, or all of it when finished. */
internal fun storyProgress(s: AllScripts): Float =
    when {
        s.finished_at != null -> 1f
        s.opened_at == null || s.chapters == 0L -> 0f
        else -> s.last_chapter.toFloat() / s.chapters
    }

/** The stories the home page shows, in the order chosen on the Manage page. */
internal fun homeOrder(all: List<AllScripts>): List<AllScripts> {
    val topic = Prefs.get(Prefs.HOME_TOPIC)?.toLongOrNull()
    val list = if (topic == null) all else all.filter { it.topic_id == topic }
    return when (Prefs.get(Prefs.HOME_ORDER)) {
        "az" -> list.sortedBy { it.title.lowercase() }
        "topic" -> list.sortedWith(compareBy<AllScripts> { it.topic_name.lowercase() }.thenBy { it.title.lowercase() })
        else -> list
    }
}

@Composable
private fun ContinueCard(
    s: AllScripts,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    val oled = c.id == ThemeId.OledTidepool
    val onCard = if (oled) c.text else c.onCard1
    FCard(Modifier.fillMaxWidth(), fill = c.card1, outline = c.card1Outline, shape = CardShape, onClick = onClick) {
        Column {
            // The picture has its own space, so it never runs through the title.
            Illustration(
                c.id,
                Modifier
                    .padding(8.dp)
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(18.dp)),
            )
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)) {
                Text(
                    if (s.opened_at == null) "Start reading" else "Chapter ${s.last_chapter + 1} of ${s.chapters}",
                    style = uiStyle(13, FontWeight.Medium, onCard.copy(alpha = 0.75f)),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    s.title,
                    style =
                        headingStyle(24).copy(
                            color = onCard,
                            fontStyle = if (c.id == ThemeId.Marquee) FontStyle.Italic else FontStyle.Normal,
                        ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                ProgressLine(
                    storyProgress(s),
                    onCard.copy(alpha = 0.2f),
                    if (oled) c.accent else onCard,
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** The streak and this week's minutes; opens the full stats. */
@Composable
private fun ReadingCard(
    repo: Repository,
    onOpen: () -> Unit,
) {
    val c = LocalColors.current
    val changes by repo.learn.changes.collectAsState()
    var stats by remember { mutableStateOf<ReadingStats?>(null) }
    LaunchedEffect(changes) { stats = repo.learn.stats() }
    val s = stats ?: return
    FCard(Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Reading stats", style = uiStyle(13, FontWeight.Bold, c.muted))
                Text(
                    "${s.streak}-day streak · ${s.minutesThisWeek} min this week",
                    style = uiStyle(15, FontWeight.Bold),
                )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.muted)
        }
    }
}

/** Stories on the shelf have newer versions in the catalog. */
@Composable
private fun NewVersionsCard(
    count: Int,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    FCard(Modifier.fillMaxWidth(), fill = c.card3, outline = null, onClick = onClick) {
        Column(Modifier.padding(18.dp)) {
            Text(
                if (count == 1) "A story has a new version" else "$count stories have new versions",
                style = headingStyle(20).copy(color = c.background),
            )
            Text("Your highlights stay. Tap to see them.", style = uiStyle(14, color = c.background))
        }
    }
}
