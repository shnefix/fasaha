package app.fasaha.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.data.Repository
import app.fasaha.db.AllScripts
import app.fasaha.platform.Prefs
import app.fasaha.platform.Updater
import app.fasaha.ui.AccentButton
import app.fasaha.ui.CardShape
import app.fasaha.ui.FCard
import app.fasaha.ui.ProgressLine
import app.fasaha.ui.RoundIconButton
import app.fasaha.ui.ScreenHeader
import app.fasaha.ui.headingStyle
import app.fasaha.ui.theme.Illustration
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.ThemeId
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.launch

/** The home page: kept as plain as possible. Organising happens on the Manage page. */
@Composable
fun LibraryScreen(
    repo: Repository,
    nav: Nav,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val all by repo.scripts().collectAsState(null)
    val scripts = all?.let { homeOrder(it) }

    val cont = scripts.orEmpty().firstOrNull { it.opened_at != null } ?: scripts.orEmpty().firstOrNull()
    // The story on the Continue card isn't listed again below it.
    val shown = scripts.orEmpty().filter { it.id != cont?.id }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
            contentPadding =
                androidx.compose.foundation.layout
                    .PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ScreenHeader("Fasaha") {
                    RoundIconButton(Icons.Rounded.Tune, "Manage stories", filled = false) { nav.go(Screen.Manage) }
                }
            }
            nav.update?.let { u ->
                item { UpdateCard(u.versionName, u.notes) { scope.launch { Updater.install(u) } } }
            }
            if (cont != null) {
                item { ContinueCard(cont) { nav.go(Screen.Reader(cont.id)) } }
            }
            if (scripts != null && cont == null) {
                item {
                    app.fasaha.ui.EmptyState(
                        Icons.Rounded.AutoStories,
                        "No stories here",
                        "Add a story, or change what the home page shows.",
                        action = "Manage stories",
                    ) { nav.go(Screen.Manage) }
                }
            }
            items(shown, key = { it.id }) { s ->
                FCard(Modifier.fillMaxWidth(), onClick = { nav.go(Screen.Reader(s.id)) }) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text(s.title, style = uiStyle(16, FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (s.opened_at == null) "${s.chapters} chapters" else "Chapter ${s.last_chapter + 1} of ${s.chapters}",
                            style = uiStyle(13, color = c.muted),
                        )
                        if (s.opened_at != null && s.chapters > 0) {
                            Spacer(Modifier.height(8.dp))
                            ProgressLine((s.last_chapter + 1f) / s.chapters, c.lines, c.accent, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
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
                    if (s.chapters == 0L) 0f else (s.last_chapter + (if (s.opened_at == null) 0f else 1f)) / s.chapters,
                    onCard.copy(alpha = 0.2f),
                    if (oled) c.accent else onCard,
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun UpdateCard(
    version: String,
    notes: String,
    onUpdate: () -> Unit,
) {
    val c = LocalColors.current
    FCard(Modifier.fillMaxWidth(), fill = c.card3, outline = null) {
        Column(Modifier.padding(18.dp)) {
            Text("$version is ready", style = headingStyle(20).copy(color = c.background))
            if (notes.isNotBlank()) Text(notes, style = uiStyle(14, color = c.background), maxLines = 4)
            Spacer(Modifier.height(10.dp))
            AccentButton("Update", onClick = onUpdate)
        }
    }
}
