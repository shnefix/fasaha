package app.fasaha.ui.screens

import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.fasaha.Nav
import app.fasaha.data.Repository
import app.fasaha.db.Chapter
import app.fasaha.db.Highlight
import app.fasaha.db.Script
import app.fasaha.domain.Sentences
import app.fasaha.ui.AccentButton
import app.fasaha.ui.FCard
import app.fasaha.ui.Pill
import app.fasaha.ui.SheetShape
import app.fasaha.ui.TopBar
import app.fasaha.ui.headingStyle
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.LocalFonts
import app.fasaha.ui.theme.ThemeId
import app.fasaha.ui.theme.ThemeState
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

private class Para(
    val index: Int,
    val start: Int,
    val text: String,
)

private fun paragraphs(body: String): List<Para> {
    val out = mutableListOf<Para>()
    var pos = 0
    body.split("\n\n").forEachIndexed { i, p ->
        out += Para(i, pos, p)
        pos += p.length + 2
    }
    return out
}

@OptIn(FlowPreview::class, ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    repo: Repository,
    nav: Nav,
    theme: ThemeState,
    scriptId: Long,
    startChapter: Int?,
) {
    var script by remember { mutableStateOf<Script?>(null) }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var chapterIdx by remember { mutableStateOf(-1) }
    var startParagraph by remember { mutableStateOf(0) }
    LaunchedEffect(scriptId) {
        val s = repo.script(scriptId)
        if (s == null) {
            nav.back()
            return@LaunchedEffect
        }
        chapters = repo.chapters(scriptId)
        script = s
        val last = s.last_chapter.toInt().coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
        chapterIdx = startChapter?.coerceIn(0, chapters.size - 1) ?: last
        startParagraph = if (startChapter == null || startChapter == last) s.last_paragraph.toInt() else 0
    }
    val s = script ?: return
    val chapter = chapters.getOrNull(chapterIdx) ?: return
    var showAa by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TopBar(chapter.title, onBack = { nav.back() }) {
            IconButton(onClick = { showAa = true }) { Icon(Icons.Rounded.FormatSize, "Text settings", tint = LocalColors.current.text) }
        }
        ChapterTabs(chapters, chapterIdx) {
            chapterIdx = it
            startParagraph = 0
        }
        key(chapter.id) {
            ChapterView(repo, theme, s, chapter, chapterIdx, chapters.size, startParagraph) {
                chapterIdx = it
                startParagraph = 0
            }
        }
    }
    if (showAa) {
        ModalBottomSheet(onDismissRequest = { showAa = false }, containerColor = LocalColors.current.screen, shape = SheetShape) {
            TextSettings(theme)
        }
    }
}

@Composable
private fun ChapterTabs(
    chapters: List<Chapter>,
    current: Int,
    onPick: (Int) -> Unit,
) {
    val state = rememberLazyListState()
    LaunchedEffect(current) { state.animateScrollToItem(current.coerceAtLeast(0)) }
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 8.dp),
    ) {
        itemsIndexed(chapters) { i, c ->
            val label =
                Regex("""^chapter\s+(\w+)\s*[:.\-–—]\s*(.+)$""", RegexOption.IGNORE_CASE)
                    .matchEntire(c.title)
                    ?.let { "${it.groupValues[1]}. ${it.groupValues[2]}" } ?: c.title
            Pill(label, selected = i == current) { onPick(i) }
        }
    }
}

@OptIn(FlowPreview::class, ExperimentalMaterial3Api::class)
@Composable
private fun ChapterView(
    repo: Repository,
    theme: ThemeState,
    script: Script,
    chapter: Chapter,
    index: Int,
    count: Int,
    startParagraph: Int,
    onChapter: (Int) -> Unit,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val body = chapter.body
    val paras = remember(body) { paragraphs(body) }
    val highlights by repo.chapterHighlights(chapter.id).collectAsState(emptyList())
    val list = rememberLazyListState(initialFirstVisibleItemIndex = if (startParagraph > 0) startParagraph + 1 else 0)
    var selection by remember { mutableStateOf<IntRange?>(null) }
    var openHighlight by remember { mutableStateOf<Highlight?>(null) }

    // Remember the place: the chapter and the first paragraph on screen.
    LaunchedEffect(chapter.id) {
        repo.savePosition(script.id, index, startParagraph)
        snapshotFlow { list.firstVisibleItemIndex }
            .debounce(500)
            .collect { repo.savePosition(script.id, index, (it - 1).coerceIn(0, paras.size - 1)) }
    }

    val readingStyle =
        TextStyle(
            fontFamily = LocalFonts.current.reading,
            fontSize = theme.textSize.sp,
            lineHeight = (theme.textSize * theme.lineHeight).sp,
            color = c.text,
        )
    val selectionColor = c.accent.copy(alpha = 0.38f)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp).align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 160.dp),
        ) {
            item {
                Text(
                    "Chapter ${index + 1} of $count",
                    style = uiStyle(13, FontWeight.Medium, c.muted),
                )
                Text(chapter.title, style = headingStyle(28), modifier = Modifier.padding(top = 4.dp, bottom = 20.dp))
            }
            itemsIndexed(paras, key = { _, p -> p.index }) { _, p ->
                val end = p.start + p.text.length
                val annotated =
                    remember(p, highlights, selection, c) {
                        buildAnnotatedString {
                            append(p.text)
                            for (h in highlights) {
                                val a = maxOf(h.start.toInt(), p.start)
                                val b = minOf(h.end.toInt(), end)
                                if (a < b) addStyle(SpanStyle(background = c.highlight), a - p.start, b - p.start)
                            }
                            selection?.let { r ->
                                val a = maxOf(r.first, p.start)
                                val b = minOf(r.last + 1, end)
                                if (a < b) addStyle(SpanStyle(background = selectionColor), a - p.start, b - p.start)
                            }
                        }
                    }
                Paragraph(annotated, readingStyle, Modifier.padding(bottom = (theme.textSize * 0.9f).dp)) { offset, long ->
                    val at = p.start + offset
                    val hit = highlights.firstOrNull { at >= it.start && at < it.end }
                    when {
                        long -> selection = Sentences.at(body, at)
                        selection != null -> selection = null
                        hit != null -> openHighlight = hit
                    }
                }
            }
            item {
                Spacer(Modifier.height(16.dp))
                if (index + 1 < count) {
                    AccentButton("Next chapter", Modifier.fillMaxWidth()) { onChapter(index + 1) }
                } else {
                    Text("The end.", style = headingStyle(20).copy(color = c.muted))
                }
            }
        }

        selection?.let { r ->
            SelectionBar(
                text = body.substring(r.first, r.last + 1),
                modifier = Modifier.align(Alignment.BottomCenter),
                onLess = { selection = Sentences.shrinkForward(body, r) },
                onBack = { selection = Sentences.extendBackward(body, r) },
                onMore = { selection = Sentences.extendForward(body, r) },
                onCancel = { selection = null },
                onHighlight = {
                    scope.launch { repo.addHighlight(chapter.id, r.first, r.last + 1, body.substring(r.first, r.last + 1)) }
                    selection = null
                },
            )
        }
    }

    openHighlight?.let { h ->
        var note by remember(h.id) { mutableStateOf(h.note.orEmpty()) }
        ModalBottomSheet(
            onDismissRequest = { openHighlight = null },
            containerColor = c.sheet,
            contentColor = c.onSheet,
            shape = SheetShape,
        ) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                Text(h.text, style = readingStyle.copy(color = c.onSheet))
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    note,
                    { note = it },
                    label = { Text("Note") },
                    colors =
                        androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedTextColor = c.onSheet,
                            unfocusedTextColor = c.onSheet,
                            focusedBorderColor = c.onSheet,
                            unfocusedBorderColor = c.onSheet.copy(alpha = 0.4f),
                            focusedLabelColor = c.onSheet,
                            unfocusedLabelColor = c.onSheet.copy(alpha = 0.7f),
                            cursorColor = c.onSheet,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        scope.launch { repo.deleteHighlight(h.id) }
                        openHighlight = null
                    }) { Text("Remove highlight", color = c.onSheet) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        scope.launch { repo.setNote(h.id, note) }
                        openHighlight = null
                    }) { Text("Save note", color = c.onSheet, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

/** A paragraph that reports taps and long-presses as character offsets. */
@Composable
private fun Paragraph(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier,
    onPress: (offset: Int, long: Boolean) -> Unit,
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text,
        style = style,
        onTextLayout = { layout = it },
        modifier =
            modifier.pointerInput(text) {
                detectTapGestures(
                    onLongPress = { pos -> layout?.let { onPress(it.getOffsetForPosition(pos), true) } },
                    onTap = { pos -> layout?.let { onPress(it.getOffsetForPosition(pos), false) } },
                )
            },
    )
}

@Composable
private fun SelectionBar(
    text: String,
    modifier: Modifier,
    onLess: () -> Unit,
    onBack: () -> Unit,
    onMore: () -> Unit,
    onCancel: () -> Unit,
    onHighlight: () -> Unit,
) {
    val c = LocalColors.current
    FCard(modifier.padding(16.dp).widthIn(max = 640.dp).fillMaxWidth(), fill = c.screen, outline = c.lines) {
        Column(Modifier.padding(16.dp)) {
            Text("“$text”", style = uiStyle(14, color = c.muted), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ChevronLeft, "Add the sentence before", tint = c.text) }
                TextButton(onClick = onLess) { Text("−", color = c.text, fontSize = 20.sp) }
                IconButton(onClick = onMore) { Icon(Icons.Rounded.ChevronRight, "Add the next sentence", tint = c.text) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onCancel) { Icon(Icons.Rounded.Close, "Cancel", tint = c.muted) }
                AccentButton("Highlight", onClick = onHighlight)
            }
        }
    }
}

@Composable
private fun TextSettings(theme: ThemeState) {
    val c = LocalColors.current
    val sliderColors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.lines)
    Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
        Text("Text", style = headingStyle(20))
        Spacer(Modifier.height(12.dp))
        Text("Size: ${theme.textSize.toInt()}", style = uiStyle(14, color = c.muted))
        Slider(theme.textSize, { theme.setText(it, theme.lineHeight) }, valueRange = 14f..26f, steps = 11, colors = sliderColors)
        Text("Line spacing: ${(theme.lineHeight * 100).toInt() / 100f}", style = uiStyle(14, color = c.muted))
        Slider(theme.lineHeight, { theme.setText(theme.textSize, it) }, valueRange = 1.3f..2.1f, steps = 7, colors = sliderColors)
        Spacer(Modifier.height(8.dp))
        Text("Theme", style = uiStyle(14, color = c.muted))
        Spacer(Modifier.height(8.dp))
        ThemePicker(theme)
        Spacer(Modifier.height(12.dp))
        FCard(Modifier.fillMaxWidth()) {
            Text(
                "In the shadow of the Second World War, a quiet revolution began.",
                style =
                    TextStyle(
                        fontFamily = LocalFonts.current.reading,
                        fontSize = theme.textSize.sp,
                        lineHeight = theme.lineHeight.em,
                        color = c.text,
                    ),
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
fun ThemePicker(theme: ThemeState) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ThemeId.entries.size) { i ->
            val t = ThemeId.entries[i]
            Pill(t.label, selected = theme.id == t) { theme.setTheme(t) }
        }
    }
}
