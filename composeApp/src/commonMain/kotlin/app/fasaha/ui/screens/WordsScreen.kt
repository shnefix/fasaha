package app.fasaha.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.data.Repository
import app.fasaha.ui.EmptyState
import app.fasaha.ui.FCard
import app.fasaha.ui.Pill
import app.fasaha.ui.ScreenHeader
import app.fasaha.ui.headingStyle
import app.fasaha.ui.rememberFlowState
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.launch

/** Saved words and phrases, and the "I know this word" list. */
@Composable
fun WordsScreen(
    repo: Repository,
    nav: Nav,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val saved by rememberFlowState(emptyList()) { repo.words.saved() }
    val known by rememberFlowState(emptyList()) { repo.words.known() }
    var tab by remember { mutableStateOf(0) }
    var sending by remember { mutableStateOf(false) }
    var sendMsg by remember { mutableStateOf<String?>(null) }
    val waiting = saved.count { it.mnemo_note_id == null }
    var practising by remember { mutableStateOf(false) }
    val practiceDue = remember(saved.size) { saved.isNotEmpty() && repo.words.hasKey() && repo.learn.practiceDue() }
    LaunchedEffect(Unit) { repo.learn.refreshLearned() }
    val shown = saved.filter { tab == 0 || (tab == 1 && it.kind == "word") || (tab == 2 && it.kind == "phrase") }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ScreenHeader("Words") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("All ${saved.size}", tab == 0) { tab = 0 }
                    Pill("Words", tab == 1) { tab = 1 }
                    Pill("Phrases", tab == 2) { tab = 2 }
                }
            }
            if (practiceDue) {
                item {
                    FCard(Modifier.fillMaxWidth(), fill = c.card1, outline = c.card1Outline, onClick = { practising = true }) {
                        val ink = if (c.card1Outline != null) c.text else c.onCard1
                        Column(Modifier.padding(18.dp)) {
                            Text("This week's practice", style = uiStyle(12, FontWeight.Bold, ink.copy(alpha = 0.75f)))
                            Text("Write with your words", style = headingStyle(22).copy(color = ink))
                            Text("A sentence with each of your 3 newest words.", style = uiStyle(13, color = ink.copy(alpha = 0.8f)))
                        }
                    }
                }
            }
            if (waiting > 0) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "$waiting not in Mnemo yet",
                            style = uiStyle(14, color = c.muted),
                            modifier = Modifier.weight(1f),
                        )
                        if (sending) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = c.accent, strokeWidth = 2.dp)
                        } else {
                            Pill("Send all to Mnemo", true) {
                                scope.launch {
                                    sending = true
                                    val (n, err) = repo.words.sendAllToMnemo()
                                    sendMsg =
                                        buildString {
                                            append("Sent $n ${if (n == 1) "word" else "words"} to Mnemo.")
                                            if (err != null) append(" Some didn't go: $err")
                                        }
                                    sending = false
                                }
                            }
                        }
                    }
                }
            }
            sendMsg?.let { m -> item { Text(m, style = uiStyle(13, color = c.muted)) } }
            if (shown.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Rounded.Translate,
                        if (saved.isEmpty()) "No saved words yet" else "Nothing here yet",
                        "Tap an underlined word in the reader, then Save word. Press and hold any word to explain it yourself.",
                    )
                }
            }
            items(shown, key = { it.id }) { w ->
                FCard(
                    Modifier.fillMaxWidth(),
                    onClick = { w.script_id?.let { sid -> nav.go(Screen.Reader(sid)) } },
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(w.surface, style = headingStyle(20), modifier = Modifier.weight(1f))
                            Text(
                                when {
                                    w.mnemo_state == 2L -> "Learned"
                                    w.mnemo_note_id != null -> "In Mnemo"
                                    else -> "Not in Mnemo yet"
                                },
                                style =
                                    uiStyle(
                                        12,
                                        FontWeight.Medium,
                                        when {
                                            w.mnemo_state == 2L -> c.card3
                                            w.mnemo_note_id != null -> c.success
                                            else -> c.muted
                                        },
                                    ),
                            )
                        }
                        w.meaning?.let { Text(it, style = uiStyle(14, color = c.text), modifier = Modifier.padding(top = 4.dp)) }
                        Spacer(Modifier.height(6.dp))
                        Text("“${w.sentence}”", style = uiStyle(13, color = c.muted), maxLines = 2)
                        w.script_title?.let { Text(it, style = uiStyle(12, color = c.muted), modifier = Modifier.padding(top = 4.dp)) }
                        // Your practice sentences with this word, newest first.
                        val mine by rememberFlowState(emptyList(), w.lemma) { repo.learn.practiceOf(w.lemma) }
                        mine.take(2).forEach { p ->
                            Text(
                                "You: “${p.sentence}”",
                                style = uiStyle(13, color = if (p.correct == 1L) c.text else c.muted),
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                }
            }
            item {
                Text("Words you know", style = headingStyle(20), modifier = Modifier.padding(top = 16.dp))
                Text(
                    if (known.isEmpty()) {
                        "Words you mark with “I know this word” are listed here and never underlined again."
                    } else {
                        "Tap one to underline it again in new scans."
                    },
                    style = uiStyle(13, color = c.muted),
                )
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    known.forEach { k -> Pill("${k.lemma}  ↺") { scope.launch { repo.words.unknow(k.lemma) } } }
                }
            }
        }
    }
    if (practising) PracticeSheet(repo) { practising = false }
}
