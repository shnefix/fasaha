package app.fasaha.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.data.Repository
import app.fasaha.db.AllScripts
import app.fasaha.platform.Updater
import app.fasaha.ui.AccentButton
import app.fasaha.ui.BottomNav
import app.fasaha.ui.CardShape
import app.fasaha.ui.ColorTile
import app.fasaha.ui.FCard
import app.fasaha.ui.Pill
import app.fasaha.ui.ProgressLine
import app.fasaha.ui.headingStyle
import app.fasaha.ui.theme.Illustration
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.ThemeId
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    repo: Repository,
    nav: Nav,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val topics by repo.topics().collectAsState(emptyList())
    val scripts by repo.scripts().collectAsState(null)
    val highlights by repo.highlights().collectAsState(emptyList())
    val scanError by repo.words.lastError.collectAsState()
    var daily by remember { mutableStateOf<app.fasaha.db.AllHighlights?>(null) }
    LaunchedEffect(highlights.size) { daily = repo.dailySentence(app.fasaha.platform.nowMillis() / 86_400_000L) }
    var filter by remember { mutableStateOf<Long?>(null) }
    var addingTopic by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AllScripts?>(null) }

    val shown = scripts.orEmpty().filter { filter == null || it.topic_id == filter }
    val cont = scripts.orEmpty().firstOrNull { it.opened_at != null } ?: scripts.orEmpty().firstOrNull()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
            contentPadding =
                androidx.compose.foundation.layout
                    .PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Fasaha", style = headingStyle(22), modifier = Modifier.weight(1f))
                    Pill(
                        if (highlights.size ==
                            1
                        ) {
                            "1 highlight"
                        } else {
                            "${highlights.size} highlights"
                        },
                        onClick = { nav.tab(Screen.Highlights) },
                    )
                    IconButton(onClick = { nav.go(Screen.Settings) }) { Icon(Icons.Rounded.Settings, "Settings", tint = c.muted) }
                }
            }
            nav.update?.let { u ->
                item { UpdateCard(u.versionName, u.notes) { scope.launch { Updater.install(u) } } }
            }
            item {
                Text(greeting(), style = headingStyle(32), modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { Pill("All", selected = filter == null) { filter = null } }
                    items(topics, key = { it.id }) { t ->
                        Pill(t.name, selected = filter == t.id, dot = Color(t.color)) { filter = if (filter == t.id) null else t.id }
                    }
                    item { Pill("+ Topic") { addingTopic = true } }
                }
            }
            if (filter == null && !repo.words.hasKey()) {
                item {
                    FCard(Modifier.fillMaxWidth(), onClick = { nav.go(Screen.Settings) }) {
                        Text(
                            "Add your AI key in Settings to mark hard words and explain them.",
                            style = uiStyle(14, color = c.muted),
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else if (filter == null && scanError != null) {
                item { Text(scanError!!, style = uiStyle(13, color = c.muted)) }
            }
            daily?.takeIf { filter == null }?.let { d ->
                item {
                    FCard(Modifier.fillMaxWidth(), onClick = { nav.go(Screen.Reader(d.script_id, d.chapter_idx.toInt())) }) {
                        Column(Modifier.padding(18.dp)) {
                            Text("Today's sentence", style = uiStyle(12, FontWeight.Bold, c.accent))
                            Spacer(Modifier.height(6.dp))
                            Text(
                                d.text,
                                style =
                                    androidx.compose.ui.text.TextStyle(
                                        fontFamily = app.fasaha.ui.theme.LocalFonts.current.reading,
                                        fontSize = 16.sp,
                                        lineHeight = 25.sp,
                                        color = c.text,
                                    ),
                                maxLines = 5,
                            )
                            Text(d.script_title, style = uiStyle(12, color = c.muted), modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            if (cont != null && filter == null) {
                item { ContinueCard(cont) { nav.go(Screen.Reader(cont.id)) } }
            }
            if (scripts != null && shown.isEmpty()) {
                item {
                    Text(
                        if (filter == null) "No scripts yet. Tap + to paste one or import a file." else "No scripts in this topic yet.",
                        style = uiStyle(15, color = c.muted),
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            items(shown, key = { it.id }) { s ->
                FCard(
                    Modifier.fillMaxWidth().combinedClickable(onLongClick = { deleting = s }, onClick = { nav.go(Screen.Reader(s.id)) }),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        ColorTile(Color(s.topic_color), letter = s.title.take(1))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = uiStyle(15, FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(
                                    s.topic_name,
                                    "${s.chapters} chapters",
                                    s.level,
                                    s.new_words.takeIf { it > 0 }?.let { "$it new words for you" },
                                ).joinToString(" · "),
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
        FloatingActionButton(
            onClick = { nav.go(Screen.Add) },
            containerColor = c.accent,
            contentColor = c.onAccent,
            shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 96.dp),
        ) { Icon(Icons.Rounded.Add, "Add script") }
        BottomNav(nav, Modifier.align(Alignment.BottomCenter).widthIn(max = 480.dp).fillMaxWidth())
    }

    if (addingTopic) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { addingTopic = false },
            title = { Text("New topic") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text("Space, Business…") }) },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    scope.launch { repo.addTopic(name) }
                    addingTopic = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { addingTopic = false }) { Text("Cancel") } },
        )
    }
    deleting?.let { s ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete “${s.title}”?") },
            text = { Text("Its chapters and highlights are deleted too. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repo.deleteScript(s.id) }
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ContinueCard(
    s: AllScripts,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    FCard(Modifier.fillMaxWidth().height(210.dp), fill = c.card1, outline = c.card1Outline, shape = CardShape, onClick = onClick) {
        Illustration(c.id, Modifier.fillMaxSize())
        Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
            val onCard = if (c.id == ThemeId.OledTidepool) c.text else c.onCard1
            Text(
                if (s.opened_at == null) "Start reading" else "Continue, chapter ${s.last_chapter + 1} of ${s.chapters}",
                style = uiStyle(13, FontWeight.Medium, onCard.copy(alpha = 0.85f)),
            )
            Text(
                s.title,
                style =
                    headingStyle(24).copy(
                        color = onCard,
                        fontStyle = if (c.id == ThemeId.Marquee) FontStyle.Italic else FontStyle.Normal,
                    ),
            )
            Spacer(Modifier.height(10.dp))
            ProgressLine(
                if (s.chapters == 0L) 0f else (s.last_chapter + (if (s.opened_at == null) 0f else 1f)) / s.chapters,
                onCard.copy(alpha = 0.25f),
                if (c.id == ThemeId.OledTidepool) c.accent else onCard,
                Modifier.fillMaxWidth(),
            )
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

private fun greeting(): String {
    val h =
        Clock.System
            .now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .hour
    return when (h) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }
}
