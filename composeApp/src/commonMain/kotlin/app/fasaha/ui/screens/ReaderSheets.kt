package app.fasaha.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.fasaha.ai.HighlightCard
import app.fasaha.data.Repository
import app.fasaha.data.Sighting
import app.fasaha.db.Chapter
import app.fasaha.db.Highlight
import app.fasaha.db.Sentence_note
import app.fasaha.db.Word_entry
import app.fasaha.listen.Speech
import app.fasaha.ui.SheetShape
import app.fasaha.ui.headingStyle
import app.fasaha.ui.rememberFlowState
import app.fasaha.ui.theme.FasahaColors
import app.fasaha.ui.theme.LocalColors
import app.fasaha.ui.theme.LocalFonts
import app.fasaha.ui.uiStyle
import kotlinx.coroutines.launch

/** The sheet in the theme's sheet colour, with its outline on OLED. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sheet(
    onClose: () -> Unit,
    content: @Composable (FasahaColors, Color) -> Unit,
) {
    val c = LocalColors.current
    ModalBottomSheet(onDismissRequest = onClose, containerColor = c.sheet, contentColor = c.onSheet, shape = SheetShape) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            content(c, c.onSheet)
        }
    }
}

@Composable
private fun SheetButton(
    text: String,
    ink: Color,
    bold: Boolean = false,
    onClick: () -> Unit,
) {
    TextButton(onClick = onClick) { Text(text, color = ink, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium) }
}

/** The hidden Arabic: tap عربي to show it, tap again to hide. */
@Composable
private fun ArabicToggle(
    ink: Color,
    load: suspend () -> String,
) {
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = {
            open = !open
            if (open && text == null) {
                scope.launch { runCatching { load() }.onSuccess { text = it }.onFailure { error = it.message } }
            }
        }) { Text("عربي", color = ink, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
        if (open) {
            when {
                text != null ->
                    Text(
                        text!!,
                        style = TextStyle(color = ink, fontSize = 17.sp, textDirection = TextDirection.Rtl),
                        modifier = Modifier.weight(1f),
                    )
                error != null -> Text(error!!, style = uiStyle(13, color = ink.copy(alpha = 0.7f)))
                else -> CircularProgressIndicator(color = ink, modifier = Modifier.padding(4.dp).height(18.dp))
            }
        }
    }
}

@Composable
internal fun WordSheet(
    repo: Repository,
    req: ReaderSheet.Word,
    scriptId: Long,
    chapter: Chapter,
    onOpen: (scriptId: Long, chapterIdx: Int) -> Unit,
    onClose: () -> Unit,
) {
    val words = repo.words
    val scope = rememberCoroutineScope()
    val savedList by rememberFlowState(emptyList()) { words.saved() }
    val savedRow = savedList.firstOrNull { it.lemma == req.lemma }
    val isSaved = savedRow != null
    var mnemoMsg by remember { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var entry by remember { mutableStateOf<Word_entry?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var more by remember { mutableStateOf(false) }
    var sightings by remember { mutableStateOf<List<Sighting>>(emptyList()) }
    LaunchedEffect(req) {
        sightings = words.sightings(req.lemma, req.surface, chapter.id)
        runCatching { words.explain(req.lemma, req.surface, req.sentence) }
            .onSuccess { entry = it }
            .onFailure { error = it.message }
    }
    Sheet(onClose) { _, ink ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(req.surface, style = headingStyle(30).copy(color = ink))
                entry?.let { e ->
                    Text(
                        listOf(
                            e.pos,
                            e.ipa
                                .takeIf {
                                    it.isNotBlank()
                                }?.let { "/$it/" },
                        ).filterNotNull().joinToString("  "),
                        style = uiStyle(15, color = ink.copy(alpha = 0.75f)),
                    )
                }
            }
            IconButton(onClick = { Speech.speak(req.surface) }) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Say it", tint = ink) }
        }
        Spacer(Modifier.height(12.dp))
        val e = entry
        when {
            e != null -> {
                Text(e.meaning, style = uiStyle(17, FontWeight.Medium, ink))
                Spacer(Modifier.height(10.dp))
                Text(e.example, style = uiStyle(15, color = ink.copy(alpha = 0.85f)).copy(fontStyle = FontStyle.Italic))
                Spacer(Modifier.height(12.dp))
                Text(
                    buildAnnotatedString {
                        val i = req.sentence.indexOf(req.surface, ignoreCase = true)
                        if (i < 0) {
                            append(req.sentence)
                        } else {
                            append(req.sentence.substring(0, i))
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(req.sentence.substring(i, i + req.surface.length)) }
                            append(req.sentence.substring(i + req.surface.length))
                        }
                    },
                    style =
                        TextStyle(
                            fontFamily = LocalFonts.current.reading,
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            color = ink.copy(alpha = 0.8f),
                        ),
                )
                ArabicToggle(ink) { words.arabic(req.lemma, req.surface, req.sentence) }
                val x = words.extra(e)
                TextButton(onClick = { more = !more }) { Text(if (more) "Less" else "Word family, synonyms, collocations", color = ink) }
                if (more) {
                    if (x.family.isNotEmpty()) Labeled("Word family", x.family.joinToString(", "), ink)
                    if (x.synonyms.isNotEmpty() || x.opposites.isNotEmpty()) {
                        Labeled(
                            "Synonyms and opposites",
                            buildString {
                                append(x.synonyms.joinToString(", "))
                                if (x.opposites.isNotEmpty()) append("  ≠ " + x.opposites.joinToString(", "))
                                if (x.strength.isNotBlank()) append("\n" + x.strength)
                            },
                            ink,
                        )
                    }
                    if (x.collocations.isNotEmpty()) Labeled("Collocations", x.collocations.joinToString(" · "), ink)
                }
            }
            error != null -> Text(error!!, style = uiStyle(15, color = ink))
            else -> CircularProgressIndicator(color = ink)
        }
        if (sightings.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            val n = sightings.map { it.scriptId }.distinct().size
            Text("You met this word in $n ${if (n == 1) "script" else "scripts"}", style = uiStyle(13, FontWeight.Bold, ink))
            sightings.take(4).forEach { s ->
                TextButton(onClick = { onOpen(s.scriptId, s.chapterIdx) }) {
                    Text("“${s.sentence}” — ${s.scriptTitle}", color = ink.copy(alpha = 0.85f), fontSize = 13.sp, maxLines = 2)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            SheetButton("I know this word", ink) {
                scope.launch {
                    words.markKnown(req.lemma)
                    req.hard?.let { words.unmark(it) }
                }
                onClose()
            }
            Spacer(Modifier.weight(1f))
            if (isSaved) {
                SheetButton("Saved ✓", ink) { scope.launch { words.unsave(req.lemma) } }
            } else {
                SheetButton("Save word", ink, bold = true) {
                    scope.launch {
                        val level =
                            when {
                                req.hard == null || req.hard.marked_by == "me" -> "mine"
                                else -> chapter.level?.lowercase() ?: "b2"
                            }
                        words.save(req.lemma, req.surface, req.kind, req.sentence, scriptId, chapter.id, level)
                        if (req.hard == null) words.mark(chapter.id, chapter.body, req.surface, req.kind)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            when {
                savedRow?.mnemo_note_id != null -> SheetButton("Added to Mnemo ✓", ink) {}
                sending -> CircularProgressIndicator(color = ink, modifier = Modifier.padding(8.dp).height(18.dp))
                else ->
                    SheetButton("Add to Mnemo", ink, bold = true) {
                        scope.launch {
                            sending = true
                            mnemoMsg = null
                            runCatching {
                                if (!isSaved) {
                                    val level =
                                        when {
                                            req.hard == null || req.hard.marked_by == "me" -> "mine"
                                            else -> chapter.level?.lowercase() ?: "b2"
                                        }
                                    words.save(req.lemma, req.surface, req.kind, req.sentence, scriptId, chapter.id, level)
                                    if (req.hard == null) words.mark(chapter.id, chapter.body, req.surface, req.kind)
                                }
                                words.sendToMnemo(req.lemma)
                            }.onSuccess { dup -> if (dup) mnemoMsg = "It was already in Mnemo, so no second card was made." }
                                .onFailure { mnemoMsg = it.message ?: "Couldn't reach Mnemo." }
                            sending = false
                        }
                    }
            }
        }
        mnemoMsg?.let { Text(it, style = uiStyle(12, color = ink.copy(alpha = 0.7f))) }
    }
}

@Composable
private fun Labeled(
    label: String,
    text: String,
    ink: Color,
) {
    Text(label, style = uiStyle(12, FontWeight.Bold, ink.copy(alpha = 0.7f)), modifier = Modifier.padding(top = 8.dp))
    Text(text, style = uiStyle(15, color = ink))
}

@Composable
internal fun SentenceSheet(
    repo: Repository,
    chapter: Chapter,
    req: ReaderSheet.SentenceNote,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var note by remember { mutableStateOf<Sentence_note?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(req) {
        runCatching { repo.words.explainSentence(chapter.id, req.range, req.sentence) }.onSuccess { note = it }.onFailure {
            error =
                it.message
        }
    }
    Sheet(onClose) { _, ink ->
        Text(
            "“${req.sentence}”",
            style =
                TextStyle(
                    fontFamily = LocalFonts.current.reading,
                    fontSize = 16.sp,
                    lineHeight = 25.sp,
                    color = ink.copy(alpha = 0.8f),
                ),
        )
        Spacer(Modifier.height(14.dp))
        val n = note
        when {
            n != null -> {
                Text("In plain English", style = uiStyle(12, FontWeight.Bold, ink.copy(alpha = 0.7f)))
                Text(n.plain, style = uiStyle(17, FontWeight.Medium, ink))
                Spacer(Modifier.height(10.dp))
                Text("What it means", style = uiStyle(12, FontWeight.Bold, ink.copy(alpha = 0.7f)))
                Text(n.meaning, style = uiStyle(15, color = ink))
                ArabicToggle(ink) { repo.words.sentenceArabic(n, req.sentence) }
            }
            error != null -> Text(error!!, style = uiStyle(15, color = ink))
            else -> CircularProgressIndicator(color = ink)
        }
        Row {
            Spacer(Modifier.weight(1f))
            SheetButton("Highlight", ink) {
                scope.launch { repo.addHighlight(chapter.id, req.range.first, req.range.last + 1, req.sentence) }
                onClose()
            }
            SheetButton("Close", ink, bold = true, onClick = onClose)
        }
    }
}

@Composable
internal fun HighlightSheet(
    repo: Repository,
    h: Highlight,
    scriptId: Long,
    chapterBody: String,
    readingStyle: TextStyle,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var note by remember(h.id) { mutableStateOf(h.note.orEmpty()) }
    // Make a card: null = not started; then loading, a preview, or an error.
    var card by remember(h.id) { mutableStateOf<HighlightCard?>(null) }
    var cardBusy by remember(h.id) { mutableStateOf(false) }
    var cardMsg by remember(h.id) { mutableStateOf<String?>(null) }

    fun make(blank: Boolean) {
        cardBusy = true
        cardMsg = null
        scope.launch {
            val ctx =
                chapterBody
                    .split("\n\n")
                    .firstOrNull { it.contains(h.text.take(40)) } ?: h.text
            runCatching { repo.learn.makeCard(h.text, ctx, blank) }
                .onSuccess { card = it }
                .onFailure { cardMsg = it.message ?: "The card could not be made." }
            cardBusy = false
        }
    }
    Sheet(onClose) { _, ink ->
        Text(h.text, style = readingStyle.copy(color = ink))
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            note,
            { note = it },
            label = { Text("Note") },
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedTextColor = ink,
                    unfocusedTextColor = ink,
                    focusedBorderColor = ink,
                    unfocusedBorderColor = ink.copy(alpha = 0.4f),
                    focusedLabelColor = ink,
                    unfocusedLabelColor = ink.copy(alpha = 0.7f),
                    cursorColor = ink,
                ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Row {
            SheetButton("Remove highlight", ink) {
                scope.launch { repo.deleteHighlight(h.id) }
                onClose()
            }
            Spacer(Modifier.weight(1f))
            SheetButton("Save note", ink, bold = true) {
                scope.launch { repo.setNote(h.id, note) }
                onClose()
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(ink.copy(alpha = 0.15f)))
        Spacer(Modifier.height(12.dp))
        Text("Make a Mnemo card", style = uiStyle(13, FontWeight.Bold, ink.copy(alpha = 0.7f)))
        val shown = card
        when {
            cardBusy -> Text("Making the card…", style = uiStyle(14, color = ink), modifier = Modifier.padding(vertical = 10.dp))
            shown != null -> {
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ink.copy(alpha = 0.08f))
                        .padding(14.dp),
                ) {
                    Text(shown.front, style = uiStyle(15, FontWeight.Bold, ink))
                    Spacer(Modifier.height(8.dp))
                    Text(shown.back, style = uiStyle(14, color = ink.copy(alpha = 0.8f)))
                }
                Spacer(Modifier.height(8.dp))
                Row {
                    SheetButton("Cancel", ink) { card = null }
                    Spacer(Modifier.weight(1f))
                    SheetButton("Send to Mnemo", ink, bold = true) {
                        scope.launch {
                            runCatching { repo.learn.sendCard(shown, h.text, scriptId) }
                                .onSuccess {
                                    card = null
                                    cardMsg = if (it.duplicate) "Mnemo already has this card." else "Sent to Mnemo."
                                }.onFailure { cardMsg = it.message ?: "Couldn't reach Mnemo." }
                        }
                    }
                }
            }
            else ->
                Row {
                    SheetButton("Fill in the blank", ink) { make(true) }
                    Spacer(Modifier.weight(1f))
                    SheetButton("In your own words", ink) { make(false) }
                }
        }
        cardMsg?.let { Text(it, style = uiStyle(13, color = ink.copy(alpha = 0.8f)), modifier = Modifier.padding(top = 6.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookmarksSheet(
    repo: Repository,
    scriptId: Long,
    onPick: (chapterIdx: Int, paragraph: Int) -> Unit,
    onClose: () -> Unit,
) {
    val c = LocalColors.current
    val marks by rememberFlowState(emptyList(), scriptId) { repo.words.bookmarks(scriptId) }
    ModalBottomSheet(onDismissRequest = onClose, containerColor = c.screen, shape = SheetShape) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            Text("Bookmarks", style = headingStyle(20))
            if (marks.isEmpty()) {
                Text(
                    "Tap the margin to the left of any paragraph to bookmark it.",
                    style = uiStyle(14, color = c.muted),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            marks.forEach { b ->
                val para =
                    b.body
                        .split("\n\n")
                        .getOrNull(b.paragraph.toInt())
                        .orEmpty()
                TextButton(onClick = { onPick(b.chapter_idx.toInt(), b.paragraph.toInt()) }) {
                    Column(Modifier.fillMaxWidth()) {
                        Text(b.chapter_title, style = uiStyle(12, FontWeight.Bold, c.accent))
                        Text(para.take(120) + if (para.length > 120) "…" else "", style = uiStyle(14, color = c.text), maxLines = 2)
                    }
                }
            }
        }
    }
}
