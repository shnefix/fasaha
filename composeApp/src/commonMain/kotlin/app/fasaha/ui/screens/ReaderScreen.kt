package app.fasaha.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import app.fasaha.Nav
import app.fasaha.Screen
import app.fasaha.data.Repository
import app.fasaha.data.Words
import app.fasaha.db.Chapter
import app.fasaha.db.Hard_word
import app.fasaha.db.Highlight
import app.fasaha.db.Script
import app.fasaha.domain.Sentences
import app.fasaha.platform.nowMillis
import app.fasaha.ui.AccentButton
import app.fasaha.ui.FCard
import app.fasaha.ui.Pill
import app.fasaha.ui.SheetShape
import app.fasaha.ui.TopBar
import app.fasaha.ui.headingStyle
import app.fasaha.ui.rememberFlowState
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.LocalFonts
import app.fasaha.ui.theme.ThemeId
import app.fasaha.ui.theme.ThemeState
import app.fasaha.ui.theme.colorsFor
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

internal class Para(
    val index: Int,
    val start: Int,
    val text: String,
)

internal fun wordCount(text: String): Int = text.split(Regex("""\s+""")).count { it.isNotBlank() }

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
        // A finished story opened from the shelf starts again at the beginning.
        if (s.finished_at != null && startChapter == null && startAt == null) {
            repo.startAgain(scriptId)
            script = repo.script(scriptId) ?: s
            chapterIdx = 0
            startParagraph = 0
            return@LaunchedEffect
        }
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

    // Reading time for stats and the streak: counted while the reader is open and in front,
    // and you touched it in the last 3 minutes (or Listen is playing).
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifeState by lifecycle.currentStateAsState()
    val inFront = lifeState.isAtLeast(Lifecycle.State.RESUMED)
    var lastTouch by remember { mutableStateOf(nowMillis()) }
    LaunchedEffect(inFront) {
        if (!inFront) return@LaunchedEffect
        while (true) {
            delay(15_000)
            val l = repo.listener.state.value
            if (nowMillis() - lastTouch < 180_000 || (l.active && l.playing)) repo.learn.log(15)
        }
    }

    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial)
                    lastTouch = nowMillis()
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            if (!focus) {
                // The chapter name is on its tab below, so the bar stays short: Back, place, Listen, Aa.
                TopBar("Chapter ${chapterIdx + 1} of ${chapters.size}", onBack = { nav.back() }) {
                    IconButton(onClick = {
                        if (listeningThis) repo.listener.toggle() else repo.listener.resumeOrPlay(s.id, chapterIdx)
                    }) {
                        Icon(
                            if (listeningThis && listen.playing) Icons.Rounded.PauseCircle else Icons.Rounded.Headphones,
                            "Listen",
                            tint = c.text,
                        )
                    }
                    IconButton(onClick = { sheet = ReaderSheet.Text }) { Icon(Icons.Rounded.FormatSize, "Text settings", tint = c.text) }
                }
                ChapterTabs(chapters, chapterIdx) { goTo(it, 0) }
            }
            // Changing chapter fades the text across instead of jumping.
            AnimatedContent(
                targetState = Triple(chapter, chapterIdx, jumps),
                contentKey = { (ch, _, j) -> ch.id to j },
                transitionSpec = {
                    fadeIn(
                        tween(240, delayMillis = 40),
                    ).togetherWith(
                        fadeOut(
                            tween(120),
                        ),
                    )
                },
                label = "chapter",
                modifier = Modifier.weight(1f),
            ) { (ch, idx, _) ->
                ChapterView(
                    repo = repo,
                    nav = nav,
                    theme = theme,
                    script = s,
                    chapter = ch,
                    index = idx,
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
        ReaderSheet.Text ->
            TextSheet(
                theme,
                onFocus = {
                    sheet = null
                    focus = true
                },
                onBookmarks = { sheet = ReaderSheet.Bookmarks },
            ) { sheet = null }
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
    val highlights by rememberFlowState(emptyList(), chapter.id) { repo.chapterHighlights(chapter.id) }
    val hardWords by rememberFlowState(emptyList(), chapter.id) { words.hardWords(chapter.id) }
    val saved by rememberFlowState(emptyList()) { words.savedLemmas() }
    val bookmarks by rememberFlowState(emptyList(), script.id, chapter.id) { words.chapterBookmarks(script.id, chapter.id) }
    val summary by rememberFlowState(null, chapter.id) { words.summary(chapter.id) }
    val pending by words.pending.collectAsState()
    val listen by repo.listener.state.collectAsState()
    val listenHere = listen.active && listen.scriptId == script.id && listen.chapterIdx == index
    val spoken = if (listenHere) listen.range else IntRange.EMPTY
    val list = rememberLazyListState(initialFirstVisibleItemIndex = if (startParagraph > 0) startParagraph + 1 else 0)
    var sel by remember { mutableStateOf<Sel?>(null) }
    var summaryOpen by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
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
        // Words read: the words of each paragraph you scroll past, counted once per visit.
        var furthest = startParagraph
        snapshotFlow { list.firstVisibleItemIndex to list.canScrollForward }
            .debounce(500)
            .collect { (first, more) ->
                val p = (first - 1).coerceIn(0, paras.size - 1)
                repo.savePosition(script.id, index, p)
                val reached = if (!more) paras.size else p
                if (!more && index == count - 1) repo.markFinished(script.id)
                if (reached > furthest) {
                    val n = (furthest until reached).sumOf { i -> wordCount(paras[i].text) }
                    furthest = reached
                    repo.learn.log(0, n.toLong())
                }
            }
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
    // Words Mnemo counts as learned get a solid underline in the success colour, in every script.
    val learned by rememberFlowState(emptyList()) { repo.learn.learnedLemmas() }
    val learnedRegex = remember(learned) { Words.anyOf(learned) }
    val markMap =
        remember(paras, hardWords, saved, learned, c) {
            val savedSet = saved.toSet()
            val learnedSet = learned.toSet()
            paras.associate { p ->
                val end = p.start + p.text.length
                val hard =
                    hardWords.filter { it.start < end && it.end > p.start }.map { h ->
                        val isSaved = h.lemma in savedSet
                        Mark(
                            maxOf(h.start.toInt(), p.start) - p.start,
                            minOf(h.end.toInt(), end) - p.start,
                            when {
                                h.lemma in learnedSet -> c.success
                                isSaved -> savedColor
                                else -> c.accent
                            },
                            dotted = !isSaved,
                        )
                    }
                // Learned words that this chapter didn't mark as hard (one search for all of them).
                val extra =
                    learnedRegex
                        ?.findAll(p.text)
                        ?.map { it.range }
                        ?.filter { r -> hard.none { it.start < r.last + 1 && it.end > r.first } }
                        ?.map { r -> Mark(r.first, r.last + 1, c.success, dotted = false) }
                        ?.toList()
                        .orEmpty()
                p.index to hard + extra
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
                    // The margin shows a bookmark; tapping it lifts the bookmark. Bookmarks are
                    // dropped from the selection bar, so a stray tap here never adds one.
                    Box(
                        Modifier
                            .width(16.dp)
                            .height((theme.textSize * theme.lineHeight * 1.2f).dp)
                            .then(
                                if (marked) {
                                    Modifier.clickable {
                                        scope.launch {
                                            words.toggleBookmark(
                                                chapter.id,
                                                p.index,
                                                false,
                                            )
                                        }
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        if (marked) {
                            Icon(
                                Icons.Rounded.Bookmark,
                                "Remove bookmark",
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
                    // Optional, never forced: 3 questions and a word match for this chapter.
                    if (words.hasKey()) {
                        Spacer(Modifier.height(10.dp))
                        Pill("Quick check: 3 questions and a word game", modifier = Modifier.fillMaxWidth()) { checking = true }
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
            val selPara = (paras.lastOrNull { it.start <= r.first } ?: paras.first()).index
            SelectionBar(
                text = body.substring(r.first, r.last + 1),
                mode = s.mode,
                marked = hardHere != null,
                bookmarked = bookmarks.any { it.chapter_id == chapter.id && it.paragraph.toInt() == selPara },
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
                onBookmark = { on ->
                    scope.launch { words.toggleBookmark(chapter.id, selPara, on) }
                    sel = null
                },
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

    if (checking) QuickCheckSheet(repo, chapter) { checking = false }
    when (val sh = sheet) {
        is ReaderSheet.Word ->
            WordSheet(repo, sh, script.id, chapter, onOpen = { sid, ch ->
                onSheet(null)
                nav.go(Screen.Reader(sid, ch))
            }) { onSheet(null) }
        is ReaderSheet.SentenceNote -> SentenceSheet(repo, chapter, sh) { onSheet(null) }
        is ReaderSheet.HighlightNote -> HighlightSheet(repo, sh.h, script.id, body, readingStyle) { onSheet(null) }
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
    bookmarked: Boolean,
    modifier: Modifier,
    onGrow: (right: Boolean) -> Unit,
    onShrink: () -> Unit,
    onMode: () -> Unit,
    onCancel: () -> Unit,
    onBookmark: (on: Boolean) -> Unit,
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
                IconButton(onClick = { onBookmark(!bookmarked) }) {
                    Icon(
                        if (bookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        if (bookmarked) "Remove the bookmark here" else "Bookmark this paragraph",
                        tint = if (bookmarked) c.card3 else c.text,
                    )
                }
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
    onFocus: () -> Unit,
    onBookmarks: () -> Unit,
    onClose: () -> Unit,
) {
    val c = LocalColors.current
    ModalBottomSheet(onDismissRequest = onClose, containerColor = c.screen, shape = SheetShape) {
        val sliderColors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.lines)
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Text("Reading", style = headingStyle(20))
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Focus mode", onClick = onFocus)
                Pill("Bookmarks", onClick = onBookmarks)
            }
            Spacer(Modifier.height(16.dp))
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

/** The 5 themes as colour swatches: the theme's screen colour, its accent and sun, and the name. */
@Composable
fun ThemePicker(theme: ThemeState) {
    val c = LocalColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeId.entries.forEach { t ->
            val tc =
                colorsFor(t)
            val on = theme.id == t
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { theme.setTheme(t) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tc.screen)
                        .border(if (on) 2.dp else 1.dp, if (on) c.accent else c.lines, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(tc.accent))
                        Box(Modifier.size(18.dp).clip(CircleShape).background(tc.card3))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    t.label,
                    style = uiStyle(11, if (on) FontWeight.Bold else FontWeight.Normal, if (on) c.text else c.muted),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
