package app.fasaha.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.data.Repository
import app.fasaha.data.SearchResults
import app.fasaha.data.TextHit
import app.fasaha.ui.ColorTile
import app.fasaha.ui.FCard
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.LocalFonts
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.delay

/** Search by title and text, plus your highlights and saved words. */
@Composable
fun SearchScreen(
    repo: Repository,
    nav: Nav,
) {
    val c = LocalColors.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(SearchResults()) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LaunchedEffect(query) {
        delay(250)
        results = repo.search(query)
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { nav.back() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = c.text) }
            OutlinedTextField(
                query,
                { query = it },
                singleLine = true,
                placeholder = { Text("Search scripts, highlights, words") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = c.muted) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Clear", tint = c.muted) }
                },
                shape = CircleShape,
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = c.accent,
                        unfocusedBorderColor = c.lines,
                        cursorColor = c.accent,
                        focusedTextColor = c.text,
                        unfocusedTextColor = c.text,
                    ),
                modifier = Modifier.weight(1f).focusRequester(focus),
            )
        }
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when {
                query.trim().length < 2 ->
                    item {
                        Empty(
                            "Type at least 2 letters. Titles, the text of every chapter, your highlights and saved words are searched.",
                        )
                    }
                results.isEmpty -> item { Empty("Nothing found for “${query.trim()}”.") }
            }
            if (results.scripts.isNotEmpty()) {
                item { Heading("Scripts") }
                items(results.scripts, key = { "s${it.id}" }) { s ->
                    FCard(Modifier.fillMaxWidth(), onClick = { nav.go(Screen.Reader(s.id)) }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ColorTile(Color(s.topic_color), letter = s.title.take(1))
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(s.title, style = uiStyle(15, FontWeight.Bold), maxLines = 1)
                                Text("${s.topic_name} · ${s.chapters} chapters", style = uiStyle(13, color = c.muted))
                            }
                        }
                    }
                }
            }
            if (results.text.isNotEmpty()) {
                item { Heading("In the text") }
                items(results.text) { h -> TextHitCard(h) { nav.go(Screen.Reader(h.scriptId, h.chapterIdx, h.paragraph)) } }
            }
            if (results.highlights.isNotEmpty()) {
                item { Heading("Highlights") }
                items(results.highlights, key = { "h${it.id}" }) { h ->
                    FCard(Modifier.fillMaxWidth(), onClick = { nav.go(Screen.Reader(h.script_id, h.chapter_idx.toInt())) }) {
                        Column(Modifier.padding(16.dp)) {
                            Text(h.text, style = uiStyle(15).copy(fontFamily = LocalFonts.current.reading), maxLines = 4)
                            Text(h.script_title, style = uiStyle(12, color = c.muted), modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            if (results.words.isNotEmpty()) {
                item { Heading("Saved words") }
                items(results.words, key = { "w${it.id}" }) { w ->
                    FCard(Modifier.fillMaxWidth(), onClick = { w.script_id?.let { nav.go(Screen.Reader(it)) } }) {
                        Column(Modifier.padding(16.dp)) {
                            Text(w.surface, style = uiStyle(16, FontWeight.Bold))
                            w.meaning?.let { Text(it, style = uiStyle(13, color = c.muted)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, style = uiStyle(13, FontWeight.Bold, LocalColors.current.muted), modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun Empty(text: String) {
    Text(text, style = uiStyle(14, color = LocalColors.current.muted), modifier = Modifier.padding(vertical = 12.dp))
}

@Composable
private fun TextHitCard(
    h: TextHit,
    onClick: () -> Unit,
) {
    val c = LocalColors.current
    FCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(16.dp)) {
            Text("${h.scriptTitle} · ${h.chapterTitle}", style = uiStyle(12, FontWeight.Bold, c.muted), maxLines = 1)
            Spacer(Modifier.height(6.dp))
            val m = h.match
            Text(
                buildAnnotatedString {
                    if (m.first in h.snippet.indices && m.last in h.snippet.indices) {
                        append(h.snippet.substring(0, m.first))
                        withStyle(SpanStyle(background = c.highlight, fontWeight = FontWeight.Bold)) { append(h.snippet.substring(m)) }
                        append(h.snippet.substring(m.last + 1))
                    } else {
                        append(h.snippet)
                    }
                },
                style = uiStyle(15).copy(fontFamily = LocalFonts.current.reading),
            )
        }
    }
}
