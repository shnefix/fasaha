package app.fasaha.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import app.fasaha.ui.theme.LocalFonts
import app.fasaha.ui.uiStyle

@Composable
fun HighlightsScreen(
    repo: Repository,
    nav: Nav,
) {
    val c = LocalColors.current
    val all by rememberFlowState(emptyList()) { repo.highlights() }
    val scripts by rememberFlowState(emptyList()) { repo.scripts() }
    val saved by rememberFlowState(emptyList()) { repo.words.saved() }
    var topic by remember { mutableStateOf<Long?>(null) }
    val topics = all.map { it.topic_id to (it.topic_name to it.topic_color) }.distinctBy { it.first }
    val shown = all.filter { topic == null || it.topic_id == topic }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().widthIn(max = 720.dp).align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { ScreenHeader("Highlights") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat("${all.size}", "highlights", Modifier.weight(1f))
                    Stat("${saved.size}", "saved words", Modifier.weight(1f))
                    Stat("${scripts.size}", "scripts", Modifier.weight(1f))
                }
            }
            if (topics.size > 1) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { Pill("All", topic == null) { topic = null } }
                        items(topics, key = { it.first }) { (id, t) -> Pill(t.first, topic == id, dot = Color(t.second)) { topic = id } }
                    }
                }
            }
            if (shown.isEmpty()) {
                item {
                    EmptyState(
                        Icons.Rounded.FormatQuote,
                        "No highlights yet",
                        "In the reader, press and hold a sentence, then tap Highlight. The lines you love collect here.",
                    )
                }
            }
            items(shown, key = { it.id }) { h ->
                FCard(Modifier.fillMaxWidth(), onClick = { nav.go(Screen.Reader(h.script_id, h.chapter_idx.toInt())) }) {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            h.text,
                            style =
                                TextStyle(
                                    fontFamily = LocalFonts.current.reading,
                                    fontSize = 17.sp,
                                    lineHeight = 26.sp,
                                    color = c.text,
                                ),
                        )
                        h.note?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, style = uiStyle(14, FontWeight.Medium, c.accent))
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("${h.script_title}, ${h.chapter_title}", style = uiStyle(12, color = c.muted))
                    }
                }
            }
        }
    }
}

@Composable
private fun Stat(
    value: String,
    label: String,
    modifier: Modifier,
) {
    val c = LocalColors.current
    FCard(modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = headingStyle(26).copy(color = c.card3))
            Text(label, style = uiStyle(12, color = c.muted))
        }
    }
}
