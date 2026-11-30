package app.fasaha.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.data.Repository
import app.fasaha.domain.SplitChapter
import app.fasaha.domain.Splitter
import app.fasaha.platform.rememberTextFilePicker
import app.fasaha.ui.AccentButton
import app.fasaha.ui.FCard
import app.fasaha.ui.Pill
import app.fasaha.ui.TopBar
import app.fasaha.ui.headingStyle
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.launch

@Composable
fun fieldColors() =
    LocalColors.current.let { c ->
        OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.accent,
            unfocusedBorderColor = c.lines,
            focusedTextColor = c.text,
            unfocusedTextColor = c.text,
            cursorColor = c.accent,
            focusedLabelColor = c.accent,
            unfocusedLabelColor = c.muted,
            focusedPlaceholderColor = c.muted,
            unfocusedPlaceholderColor = c.muted,
        )
    }

/** Paste or import a script, pick a title and a topic, then review the chapter split. */
@Composable
fun AddScriptScreen(
    repo: Repository,
    nav: Nav,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val topics by repo.topics().collectAsState(emptyList())
    var text by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("paste") }
    var topicId by remember { mutableStateOf<Long?>(null) }
    // Stops a quick double tap on Save from adding the story twice.
    var saving by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf(false) }
    var writing by remember { mutableStateOf(false) }
    var writeError by remember { mutableStateOf<String?>(null) }
    var writeJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val chapters = remember { mutableStateListOf<SplitChapter>() }
    LaunchedEffect(topics) { if (topicId == null) topicId = topics.firstOrNull()?.id }

    val pick =
        rememberTextFilePicker { f ->
            if (f != null) {
                text = f.text
                source = "file"
                if (title.isBlank()) title = Splitter.split(f.text).suggestedTitle ?: f.name.substringBeforeLast('.')
            }
        }

    Column(Modifier.fillMaxSize()) {
        TopBar(if (review) "Check the chapters" else "Add a script", onBack = { if (review) review = false else nav.back() })
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            if (!review) {
                LazyColumn(
                    Modifier.widthIn(max = 720.dp).fillMaxSize(),
                    contentPadding =
                        androidx.compose.foundation.layout
                            .PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill("Paste", selected = source == "paste") { source = "paste" }
                            Pill("Import a file", selected = source == "file") { pick() }
                            Pill("Write with AI", selected = source == "ai") { source = "ai" }
                        }
                    }
                    if (source == "ai") {
                        item {
                            WriteWithAi(
                                repo = repo,
                                writing = writing,
                                onStart = { topic, style ->
                                    writeError = null
                                    text = ""
                                    title = ""
                                    writeJob =
                                        scope.launch {
                                            writing = true
                                            runCatching { repo.words.writeScript(topic, style) { piece -> text += piece } }
                                                .onSuccess { full ->
                                                    Splitter.split(full).suggestedTitle?.let { title = it }
                                                }.onFailure { e ->
                                                    if (e !is kotlinx.coroutines.CancellationException) {
                                                        writeError =
                                                            e.message ?: "Writing failed."
                                                    }
                                                }
                                            writing = false
                                        }
                                },
                                onStop = {
                                    writeJob?.cancel()
                                    writing = false
                                },
                            )
                            writeError?.let { Text(it, style = uiStyle(13, color = c.muted), modifier = Modifier.padding(top = 6.dp)) }
                        }
                    }
                    item {
                        OutlinedTextField(
                            title,
                            { title = it },
                            label = { Text("Title") },
                            singleLine = true,
                            colors = fieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item {
                        Text("Topic", style = uiStyle(13, FontWeight.Bold, c.muted))
                        Spacer(Modifier.padding(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(topics, key = { it.id }) { t -> Pill(t.name, topicId == t.id, dot = Color(t.color)) { topicId = t.id } }
                        }
                    }
                    item {
                        OutlinedTextField(
                            text,
                            {
                                text = it
                                if (title.isBlank() && it.length > 40) Splitter.split(it).suggestedTitle?.let { t -> title = t }
                            },
                            label = { Text("Script text") },
                            placeholder = {
                                Text(
                                    "Paste the whole script here. Lines like CHAPTER 1: NAME, # headings or ---- split it into chapters.",
                                )
                            },
                            colors = fieldColors(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 280.dp),
                        )
                        Text(
                            "${Splitter.wordCount(text)} words",
                            style = uiStyle(12, color = c.muted),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    item {
                        AccentButton(
                            "Next: check chapters",
                            enabled = text.isNotBlank() && topicId != null && !writing,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val r = Splitter.split(text)
                            chapters.clear()
                            chapters += r.chapters
                            if (title.isBlank()) title = r.suggestedTitle ?: "Untitled script"
                            review = true
                        }
                    }
                }
            } else {
                LazyColumn(
                    Modifier.widthIn(max = 720.dp).fillMaxSize(),
                    contentPadding =
                        androidx.compose.foundation.layout
                            .PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Text(title, style = headingStyle(24))
                        Text(
                            "${chapters.size} chapters. Rename them, or join one to the chapter above it.",
                            style = uiStyle(14, color = c.muted),
                        )
                    }
                    itemsIndexed(chapters) { i, ch ->
                        FCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        ch.title,
                                        { chapters[i] = ch.copy(title = it) },
                                        singleLine = true,
                                        colors = fieldColors(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (i > 0) {
                                        IconButton(onClick = {
                                            val prev = chapters[i - 1]
                                            chapters[i - 1] = prev.copy(body = prev.body + "\n\n" + ch.body)
                                            chapters.removeAt(i)
                                        }) { Icon(Icons.Rounded.MergeType, "Join with the chapter above", tint = c.muted) }
                                    }
                                }
                                Text(
                                    "${Splitter.wordCount(ch.body)} words · " + ch.body.take(140).replace("\n", " ") + "…",
                                    style = uiStyle(13, color = c.muted),
                                    modifier = Modifier.padding(top = 8.dp),
                                    maxLines = 3,
                                )
                            }
                        }
                    }
                    item {
                        AccentButton("Save to library", enabled = chapters.isNotEmpty() && !saving, modifier = Modifier.fillMaxWidth()) {
                            if (saving) return@AccentButton
                            saving = true
                            scope.launch {
                                val topic = topicId
                                val id =
                                    topic?.let {
                                        runCatching {
                                            repo.addScript(
                                                it,
                                                title.ifBlank { "Untitled script" },
                                                source,
                                                text,
                                                chapters.toList(),
                                            )
                                        }.getOrNull()
                                    }
                                if (id == null) {
                                    // The topic was deleted meanwhile, or the save failed: let them try again.
                                    saving = false
                                    return@launch
                                }
                                repo.words.requestScan()
                                nav.back()
                                nav.go(Screen.Reader(id))
                            }
                        }
                    }
                }
            }
        }
    }
}
