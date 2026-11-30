package app.fasaha.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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
import app.fasaha.Screen
import app.fasaha.data.Repository
import app.fasaha.db.Chapter
import app.fasaha.db.Hard_word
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

internal class Para(
    val index: Int,
    val start: Int,
    val text: String,
)

internal fun paragraphs(body: String): List<Para> {
    val out = mutableListOf<Para>()
    var pos = 0
    body.split("\n\n").forEachIndexed { i, p ->
        out += Para(i, pos, p)
        pos += p.length + 2
    }
    return out
}

/** What the selection covers: a word or phrase, or whole sentences. */
internal enum class SelMode { Word, Sentence }

internal data class Sel(
    val range: IntRange,
    val mode: SelMode,
)

/** The sheet open over the reader. */
internal sealed interface ReaderSheet {
    data class Word(
        val lemma: String,
        val surface: String,
        val kind: String,
        val sentence: String,
        val hard: Hard_word?,
    ) : ReaderSheet

    data class SentenceNote(
        val range: IntRange,
        val sentence: String,
    ) : ReaderSheet

    data class HighlightNote(
        val h: Highlight,
    ) : ReaderSheet

    data object Bookmarks : ReaderSheet

    data object Text : ReaderSheet
}

private fun isWordChar(c: Char) = c.isLetterOrDigit() || c == '\'' || c == '’' || c == '-'

/** The word under [offset] (letters, digits, apostrophes and hyphens). */
internal fun wordAt(
    body: String,
    offset: Int,
): IntRange? {
    if (body.isEmpty()) return null
    var o = offset.coerceIn(0, body.length - 1)
    if (!isWordChar(body[o]) && o > 0 && isWordChar(body[o - 1])) o--
    if (!isWordChar(body[o])) return null
    var s = o
    while (s > 0 && isWordChar(body[s - 1])) s--
    var e = o
    while (e + 1 < body.length && isWordChar(body[e + 1])) e++
    while (e > s && !body[e].isLetterOrDigit()) e--
    while (s < e && !body[s].isLetterOrDigit()) s++
    return s..e
}

/** [r] grown by one word on the right (or left), staying inside the paragraph. */
internal fun growWord(
    body: String,
    r: IntRange,
    right: Boolean,
): IntRange {
    if (right) {
        var n = r.last + 1
        while (n < body.length && !isWordChar(body[n]) && body[n] != '\n') n++
        if (n >= body.length || body[n] == '\n') return r
        return r.first..(wordAt(body, n)?.last ?: r.last)
    }
    var p = r.first - 1
    while (p >= 0 && !isWordChar(body[p]) && body[p] != '\n') p--
    if (p < 0 || body[p] == '\n') return r
    return (wordAt(body, p)?.first ?: r.first)..r.last
}

@Composable
fun ReaderScreen(
    repo: Repository,
    nav: Nav,
    theme: ThemeState,
    scriptId: Long,
    startChapter: Int?,
    startAt: Int?,
) {
    var script by remember { mutableStateOf<Script?>(null) }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var chapterIdx by remember { mutableIntStateOf(-1) }
    var startParagraph by remember { mutableIntStateOf(0) }
    var jumps by remember { mutableIntStateOf(0) }
    var focus by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<ReaderSheet?>(null) }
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
        startParagraph =
            when {
                startAt != null -> startAt
                startChapter == null || startChapter == last -> s.last_paragraph.toInt()
                else -> 0
            }
    }
    val s = script ?: return
    val chapter = chapters.getOrNull(chapterIdx) ?: return
    val c = LocalColors.current

    fun goTo(
        ch: Int,
        para: Int,
    ) {
        chapterIdx = ch
        startParagraph = para
        jumps++
    }

    val listen by repo.listener.state.collectAsState()
    val listeningThis = listen.active && listen.scriptId == s.id
    // When Listen moves on to the next chapter, the reader follows.
    LaunchedEffect(listen.chapterIdx, listeningThis) {
        if (listeningThis && listen.chapterIdx != chapterIdx) goTo(listen.chapterIdx, 0)
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (!focus) {
                TopBar(chapter.title, onBack = { nav.back() }) {
                    IconButton(onClick = {
                        if (listeningThis) repo.listener.toggle() else repo.listener.resumeOrPlay(s.id, chapterIdx)
                    }) {
                        Icon(
                            if (listeningThis && listen.playing) Icons.Rounded.PauseCircle else Icons.Rounded.Headphones,
                            "Listen",
                            tint = c.text,
                        )
                    }
                    IconButton(onClick = { focus = true }) { Icon(Icons.Rounded.CenterFocusStrong, "Focus mode", tint = c.text) }
                    IconButton(onClick = { sheet = ReaderSheet.Bookmarks }) { Icon(Icons.Rounded.Bookmarks, "Bookmarks", tint = c.text) }
                    IconButton(onClick = { sheet = ReaderSheet.Text }) { Icon(Icons.Rounded.FormatSize, "Text settings", tint = c.text) }
                }
                ChapterTabs(chapters, chapterIdx) { goTo(it, 0) }
            }
            key(chapter.id, jumps) {
                ChapterView(
                    repo = repo,
                    nav = nav,
                    theme = theme,
                    script = s,
                    chapter = chapter,
                    index = chapterIdx,
                    count = chapters.size,
                    startParagraph = startParagraph,
                    focus = focus,
                    onExitFocus = { focus = false },
                    onChapter = { goTo(it, 0) },
                    sheet = sheet,
                    onSheet = { sheet = it },
                )
            }
        }
        if (listeningThis) MiniPlayer(repo.listener, Modifier.align(Alignment.BottomCenter))
    }
    when (sheet) {
        ReaderSheet.Text -> TextSheet(theme) { sheet = null }
        ReaderSheet.Bookmarks ->
            BookmarksSheet(repo, s.id, onPick = { ch, p ->
                sheet = null
                goTo(ch, p)
            }) { sheet = null }
        else -> Unit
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

/** One underline under part of a paragraph. */
private class Mark(
    val start: Int,
    val end: Int,
    val color: Color,
    val dotted: Boolean,
)

@OptIn(FlowPreview::class)
@Composable
private fun ChapterView(
    repo: Repository,
    nav: Nav,
    theme: ThemeState,
    script: Script,
    chapter: Chapter,
    index: Int,
    count: Int,
    startParagraph: Int,
    focus: Boolean,
    onExitFocus: () -> Unit,
    onChapter: (Int) -> Unit,
    sheet: ReaderSheet?,
    onSheet: (ReaderSheet?) -> Unit,
) {
    val c = LocalColors.current
    val scope = rememberCoroutineScope()
    val words = repo.words
    val body = chapter.body
    val paras = remember(body) { paragraphs(body) }
    val highlights by repo.chapterHighlights(chapter.id).collectAsState(emptyList())
    val hardWords by words.hardWords(chapter.id).collectAsState(emptyList())
    val saved by words.savedLemmas().collectAsState(emptyList())
    val bookmarks by words.chapterBookmarks(script.id, chapter.id).collectAsState(emptyList())
    val summary by words.summary(chapter.id).collectAsState(null)
    val pending by words.pending.collectAsState()
    val listen by repo.listener.state.collectAsState()
    val listenHere = listen.active && listen.scriptId == script.id && listen.chapterIdx == index
    val spoken = if (listenHere) listen.range else IntRange.EMPTY
    val list = rememberLazyListState(initialFirstVisibleItemIndex = if (startParagraph > 0) startParagraph + 1 else 0)
    var sel by remember { mutableStateOf<Sel?>(null) }
    var summaryOpen by remember { mutableStateOf(false) }
    val current by remember {
        derivedStateOf {
            (
                list.firstVisibleItemIndex - 1 +
                    if (list.firstVisibleItemScrollOffset >
                        200
                    ) {
                        1
                    } else {
                        0
                    }
            ).coerceAtLeast(0)
        }
    }

    // While listening, keep the spoken sentence on screen.
    LaunchedEffect(spoken) {
        if (spoken.isEmpty()) return@LaunchedEffect
        val pi = paras.indexOfFirst { spoken.first < it.start + it.text.length }
        if (pi < 0) return@LaunchedEffect
        val visible = list.layoutInfo.visibleItemsInfo.map { it.index }
        if ((pi + 1) !in visible.dropLast(2)) list.animateScrollToItem(pi + 1)
    }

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
    val savedColor = c.muted.copy(alpha = 0.8f)
    // Underlines per paragraph: dotted accent for hard words, solid and softer for saved ones.
    val markMap =
        remember(paras, hardWords, saved, c) {
            val savedSet = saved.toSet()
            paras.associate { p ->
                val end = p.start + p.text.length
                p.index to
                    hardWords.filter { it.start < end && it.end > p.start }.map { h ->
                        val isSaved = h.lemma in savedSet
                        Mark(
                            maxOf(h.start.toInt(), p.start) - p.start,
                            minOf(h.end.toInt(), end) - p.start,
                            if (isSaved) savedColor else c.accent,
                            dotted = !isSaved,
                        )
                    }
            }
        }

    fun sentenceOf(r: IntRange): String = Sentences.at(body, r.first).let { body.substring(it.first, it.last + 1) }

    fun openWord(
        r: IntRange,
        hard: Hard_word?,
    ) {
        val surface = body.substring(r.first, r.last + 1)
        val lemma = hard?.lemma ?: surface.lowercase()
        val kind = hard?.kind ?: if (surface.contains(' ')) "phrase" else "word"
        onSheet(ReaderSheet.Word(lemma, surface, kind, sentenceOf(r), hard))
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().widthIn(max = 700.dp).align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 8.dp, end = 24.dp, top = if (focus) 48.dp else 8.dp, bottom = 200.dp),
        ) {
            item {
                Column(Modifier.padding(start = 16.dp).alpha(if (focus) 0.35f else 1f)) {
                    Text("Chapter ${index + 1} of $count", style = uiStyle(13, FontWeight.Medium, c.muted))
                    Text(chapter.title, style = headingStyle(28), modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
                    if (words.summariesOn && summary != null) {
                        FCard(Modifier.fillMaxWidth().padding(bottom = 16.dp), onClick = { summaryOpen = !summaryOpen }) {
                            Column(Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Summary", style = uiStyle(13, FontWeight.Bold, c.accent), modifier = Modifier.weight(1f))
                                    Icon(if (summaryOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = c.muted)
                                }
                                if (summaryOpen) {
                                    Text(
                                        summary.orEmpty(),
                                        style = uiStyle(14, color = c.text),
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }
                        }
                    } else if (!chapter.scanned.toBool() && pending > 0) {
                        Text("Marking hard words…", style = uiStyle(12, color = c.muted), modifier = Modifier.padding(bottom = 12.dp))
                    }
                }
            }
            itemsIndexed(paras, key = { _, p -> p.index }) { i, p ->
                val end = p.start + p.text.length
                val marked = bookmarks.any { it.chapter_id == chapter.id && it.paragraph.toInt() == p.index }
                val annotated =
                    remember(p, highlights, sel, c, spoken) {
                        buildAnnotatedString {
                            append(p.text)
                            if (!spoken.isEmpty()) {
                                val a = maxOf(spoken.first, p.start)
                                val b = minOf(spoken.last + 1, end)
                                if (a < b) addStyle(SpanStyle(background = c.accent.copy(alpha = 0.22f)), a - p.start, b - p.start)
                            }
                            for (h in highlights) {
                                val a = maxOf(h.start.toInt(), p.start)
                                val b = minOf(h.end.toInt(), end)
                                if (a < b) addStyle(SpanStyle(background = c.highlight), a - p.start, b - p.start)
                            }
                            sel?.range?.let { r ->
                                val a = maxOf(r.first, p.start)
                                val b = minOf(r.last + 1, end)
                                if (a < b) addStyle(SpanStyle(background = selectionColor), a - p.start, b - p.start)
                            }
                        }
                    }
                val marks = markMap[p.index].orEmpty()
                Row(Modifier.alpha(if (focus && i != current) 0.3f else 1f)) {
                    // The margin: tap to drop or lift a bookmark.
                    Box(
                        Modifier
                            .width(16.dp)
                            .height((theme.textSize * theme.lineHeight * 1.2f).dp)
                            .clickable { scope.launch { words.toggleBookmark(chapter.id, p.index, !marked) } },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        if (marked) {
                            Icon(
                                Icons.Rounded.Bookmark,
                                "Bookmarked",
                                tint = c.card3,
                                modifier = Modifier.size(14.dp).padding(top = 4.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Paragraph(
                        annotated,
                        marks,
                        readingStyle,
                        Modifier.weight(1f).padding(bottom = (theme.textSize * 0.9f).dp),
                    ) { offset, long ->
                        val at = p.start + offset
                        val hard = hardWords.firstOrNull { at >= it.start && at < it.end }
                        val hit = highlights.firstOrNull { at >= it.start && at < it.end }
                        when {
                            long -> {
                                val r = hard?.let { it.start.toInt() until it.end.toInt() } ?: wordAt(body, at)
                                sel = r?.let { Sel(it, SelMode.Word) } ?: Sel(Sentences.at(body, at), SelMode.Sentence)
                            }
                            sel != null -> sel = null
                            hard != null -> openWord(hard.start.toInt() until hard.end.toInt(), hard)
                            hit != null -> onSheet(ReaderSheet.HighlightNote(hit))
                            listenHere -> repo.listener.play(script.id, index, at)
                        }
                    }
                }
            }
            item {
                Column(Modifier.padding(start = 24.dp)) {
                    Spacer(Modifier.height(16.dp))
                    if (index + 1 < count) {
                        AccentButton("Next chapter", Modifier.fillMaxWidth()) { onChapter(index + 1) }
                    } else {
                        Text("The end.", style = headingStyle(20).copy(color = c.muted))
                    }
                }
            }
        }

        if (focus) {
            // Tap the top edge to leave focus mode.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clickable(onClick = onExitFocus)
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.Center,
            ) { Text("Tap here to leave focus", style = uiStyle(11, color = c.muted.copy(alpha = 0.6f))) }
        }

        sel?.let { s ->
            val r = s.range
            val hardHere = hardWords.firstOrNull { it.start.toInt() == r.first && it.end.toInt() == r.last + 1 }
            SelectionBar(
                text = body.substring(r.first, r.last + 1),
                mode = s.mode,
                marked = hardHere != null,
                modifier = Modifier.align(Alignment.BottomCenter),
                onGrow = { right ->
                    sel =
                        s.copy(
                            range =
                                if (s.mode == SelMode.Word) {
                                    growWord(body, r, right)
                                } else if (right) {
                                    Sentences.extendForward(body, r)
                                } else {
                                    Sentences.extendBackward(body, r)
                                },
                        )
                },
                onShrink = {
                    sel =
                        s.copy(
                            range =
                                if (s.mode == SelMode.Sentence) {
                                    Sentences.shrinkForward(body, r)
                                } else {
                                    wordAt(body, r.last)?.let { w ->
                                        if (w.first >
                                            r.first
                                        ) {
                                            r.first..(w.first - 2).coerceAtLeast(r.first)
                                        } else {
                                            r
                                        }
                                    }
                                        ?: r
                                }.let { nr -> nr.first..body.substring(nr).trimEnd().let { nr.first + it.length - 1 } },
                        )
                },
                onMode = {
                    sel =
                        if (s.mode ==
                            SelMode.Word
                        ) {
                            Sel(Sentences.at(body, r.first), SelMode.Sentence)
                        } else {
                            wordAt(body, r.first)?.let { Sel(it, SelMode.Word) }
                        }
                },
                onCancel = { sel = null },
                onHighlight = {
                    scope.launch { repo.addHighlight(chapter.id, r.first, r.last + 1, body.substring(r.first, r.last + 1)) }
                    sel = null
                },
                onExplain = {
                    sel = null
                    if (s.mode ==
                        SelMode.Word
                    ) {
                        openWord(r, hardHere)
                    } else {
                        onSheet(ReaderSheet.SentenceNote(r, body.substring(r.first, r.last + 1)))
                    }
                },
                onMark = {
                    val surface = body.substring(r.first, r.last + 1)
                    scope.launch {
                        if (hardHere !=
                            null
                        ) {
                            words.unmark(hardHere)
                        } else {
                            words.mark(chapter.id, body, surface, if (surface.contains(' ')) "phrase" else "word")
                        }
                    }
                    sel = null
                },
            )
        }
    }

    when (val sh = sheet) {
        is ReaderSheet.Word ->
            WordSheet(repo, sh, script.id, chapter, onOpen = { sid, ch ->
                onSheet(null)
                nav.go(Screen.Reader(sid, ch))
            }) { onSheet(null) }
        is ReaderSheet.SentenceNote -> SentenceSheet(repo, chapter, sh) { onSheet(null) }
        is ReaderSheet.HighlightNote -> HighlightSheet(repo, sh.h, readingStyle) { onSheet(null) }
        else -> Unit
    }
}

private fun Long.toBool() = this != 0L

/** A paragraph that draws word underlines and reports taps and long-presses as character offsets. */
@Composable
private fun Paragraph(
    text: AnnotatedString,
    marks: List<Mark>,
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
            modifier
                .drawWithContent {
                    drawContent()
                    val l = layout ?: return@drawWithContent
                    val stroke = 1.6.dp.toPx()
                    val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 3.dp.toPx()))
                    for (m in marks) {
                        if (m.end <= m.start || m.end > l.layoutInput.text.length) continue
                        val first = l.getLineForOffset(m.start)
                        val last = l.getLineForOffset(m.end - 1)
                        for (line in first..last) {
                            val x1 = if (line == first) l.getHorizontalPosition(m.start, true) else l.getLineLeft(line)
                            val x2 = if (line == last) l.getHorizontalPosition(m.end, true) else l.getLineRight(line)
                            val y = l.getLineBaseline(line) + 3.dp.toPx()
                            drawLine(m.color, Offset(x1, y), Offset(x2, y), stroke, StrokeCap.Round, if (m.dotted) dash else null)
                        }
                    }
                }.pointerInput(text) {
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
    mode: SelMode,
    marked: Boolean,
    modifier: Modifier,
    onGrow: (right: Boolean) -> Unit,
    onShrink: () -> Unit,
    onMode: () -> Unit,
    onCancel: () -> Unit,
    onHighlight: () -> Unit,
    onExplain: () -> Unit,
    onMark: () -> Unit,
) {
    val c = LocalColors.current
    FCard(modifier.padding(12.dp).widthIn(max = 640.dp).fillMaxWidth(), fill = c.screen, outline = c.lines) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "“$text”",
                    style = uiStyle(14, color = c.muted),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onCancel) { Icon(Icons.Rounded.Close, "Cancel", tint = c.muted) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val unit = if (mode == SelMode.Word) "word" else "sentence"
                IconButton(onClick = { onGrow(false) }) { Icon(Icons.Rounded.ChevronLeft, "Add the $unit before", tint = c.text) }
                IconButton(onClick = onShrink) { Icon(Icons.Rounded.Remove, "Remove the last $unit", tint = c.text) }
                IconButton(onClick = { onGrow(true) }) { Icon(Icons.Rounded.ChevronRight, "Add the next $unit", tint = c.text) }
                Spacer(Modifier.weight(1f))
                Pill(if (mode == SelMode.Word) "Whole sentence" else "Words") { onMode() }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (mode == SelMode.Word) {
                    TextButton(onClick = onMark) { Text(if (marked) "Unmark" else "Mark as hard", color = c.text) }
                    TextButton(onClick = onExplain) { Text("Explain", color = c.text) }
                } else {
                    TextButton(onClick = onExplain) { Text("Explain sentence", color = c.text) }
                }
                Spacer(Modifier.weight(1f))
                AccentButton("Highlight", onClick = onHighlight)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TextSheet(
    theme: ThemeState,
    onClose: () -> Unit,
) {
    val c = LocalColors.current
    ModalBottomSheet(onDismissRequest = onClose, containerColor = c.screen, shape = SheetShape) {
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
